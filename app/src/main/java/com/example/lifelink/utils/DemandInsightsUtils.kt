package com.example.lifelink.utils

import com.example.lifelink.location.GeoUtils
import com.example.lifelink.model.BloodRequest

data class DemandSummary(
    val totalRequests: Int,
    val countsByGroup: Map<String, Int>,
    val urgentOrCriticalCount: Int,
    val urgentOrCriticalPercent: Int
)

/**
 * Computes plain aggregate statistics from recent requests near the user's saved area.
 * Never exposes patient or hospital details.
 */
object DemandInsightsUtils {

    private const val THIRTY_DAYS_MILLIS = 30L * 24L * 60L * 60L * 1000L

    fun compute(
        requests: List<BloodRequest>,
        userLat: Double,
        userLng: Double,
        radiusKm: Int = 25,
        nowMillis: Long = System.currentTimeMillis()
    ): DemandSummary {
        val cutoff = nowMillis - THIRTY_DAYS_MILLIS
        val nearbyRecent = requests.filter { req ->
            req.createdAt >= cutoff &&
                (req.hospitalLatitude != 0.0 || req.hospitalLongitude != 0.0) &&
                GeoUtils.distanceKm(userLat, userLng, req.hospitalLatitude, req.hospitalLongitude) <= radiusKm
        }

        val counts = linkedMapOf<String, Int>()
        Constants.BLOOD_GROUPS.forEach { counts[it] = 0 }
        nearbyRecent.forEach { req ->
            if (req.bloodGroup in counts) {
                counts[req.bloodGroup] = (counts[req.bloodGroup] ?: 0) + 1
            }
        }

        val total = nearbyRecent.size
        val urgentCount = nearbyRecent.count {
            it.urgency.equals("Critical", ignoreCase = true) ||
                it.urgency.equals("Urgent", ignoreCase = true)
        }
        val urgentPct = if (total > 0) (urgentCount * 100) / total else 0

        return DemandSummary(
            totalRequests = total,
            countsByGroup = counts,
            urgentOrCriticalCount = urgentCount,
            urgentOrCriticalPercent = urgentPct
        )
    }
}
