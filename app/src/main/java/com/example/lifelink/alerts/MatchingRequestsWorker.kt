package com.example.lifelink.alerts

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.lifelink.R
import com.example.lifelink.repository.FirebaseRepository
import com.example.lifelink.utils.AlertUtils
import com.example.lifelink.utils.CooldownUtils
import com.example.lifelink.utils.ErrorUtils
import com.google.firebase.auth.FirebaseAuth
import java.util.Calendar

/**
 * Periodic local alert check (every ~30 minutes when network is available).
 * Reads only; never accesses GPS. Respects 10 PM - 7 AM quiet hours and privacy rules.
 */
class MatchingRequestsWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            if (AlertUtils.isQuietHours(hour)) {
                return Result.success()
            }

            val authUser = FirebaseAuth.getInstance().currentUser ?: return Result.success()
            if (!authUser.isEmailVerified) {
                return Result.success()
            }

            val repository = FirebaseRepository()
            val user = repository.getUserProfile(authUser.uid) ?: return Result.success()

            val hasApproxLocation = user.latitude != 0.0 || user.longitude != 0.0
            if (!user.isAvailable || !user.shareLocation || !hasApproxLocation) {
                return Result.success()
            }
            if (!CooldownUtils.isEligible(user.lastDonationDate, user.gender)) {
                return Result.success()
            }

            val feed = repository.getRequestsNearDonor(user, radiusKm = 25)
            if (feed.isFallbackAll || feed.items.isEmpty()) {
                return Result.success()
            }

            val matchingRequests = feed.items.map { it.request }
            val alreadyNotified = AlertScheduler.getNotifiedIds(applicationContext)
            val newIds = AlertUtils.filterNewIds(
                matchingRequests.map { it.requestId },
                alreadyNotified
            )
            if (newIds.isEmpty()) {
                return Result.success()
            }

            val newIdSet = newIds.toHashSet()
            val newRequests = matchingRequests.filter { it.requestId in newIdSet }

            val title = if (newRequests.size == 1) {
                applicationContext.getString(R.string.alerts_notification_title_one)
            } else {
                applicationContext.getString(R.string.alerts_notification_title_many, newRequests.size)
            }
            val body = AlertUtils.buildSummaryBody(newRequests)

            NotificationHelper.showSummaryNotification(applicationContext, title, body)
            val merged = AlertUtils.mergeNotifiedIds(alreadyNotified, newIds, AlertUtils.MAX_STORED_IDS)
            AlertScheduler.saveNotifiedIds(applicationContext, merged)

            Result.success()
        } catch (e: Exception) {
            Log.e(ErrorUtils.TAG, "MatchingRequestsWorker failed: ${e.message}", e)
            Result.retry()
        }
    }
}
