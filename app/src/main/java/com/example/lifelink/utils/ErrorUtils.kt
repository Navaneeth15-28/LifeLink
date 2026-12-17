package com.example.lifelink.utils

import android.util.Log
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.firestore.FirebaseFirestoreException

object ErrorUtils {

    const val TAG = "LifeLink"

    /**
     * Converts Firestore, Auth, and network exceptions into friendly,
     * human-readable messages so raw error codes are never shown to users.
     */
    fun friendlyMessage(throwable: Throwable?): String {
        if (throwable == null) return "Something went wrong. Please try again."

        val firestoreEx = findCause<FirebaseFirestoreException>(throwable)
        if (firestoreEx != null) {
            return when (firestoreEx.code) {
                FirebaseFirestoreException.Code.NOT_FOUND ->
                    "Profile not found, please complete your profile"
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    "You don't have permission for this action"
                FirebaseFirestoreException.Code.UNAVAILABLE ->
                    "No internet connection"
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                    "Connection timed out. Please try again."
                FirebaseFirestoreException.Code.FAILED_PRECONDITION ->
                    firestoreEx.message?.takeIf { it.isNotBlank() }
                        ?: "Action cannot be completed right now."
                else -> firestoreEx.localizedMessage ?: "Database error. Please try again."
            }
        }

        if (findCause<FirebaseNetworkException>(throwable) != null) {
            return "No internet connection"
        }

        val authEx = findCause<FirebaseAuthException>(throwable)
        if (authEx != null) {
            return authEx.localizedMessage ?: "Authentication error. Please try again."
        }

        return throwable.localizedMessage?.takeIf { it.isNotBlank() }
            ?: "Something went wrong. Please try again."
    }

    fun logAndFriendly(where: String, throwable: Throwable): String {
        Log.e(TAG, "$where failed: ${throwable.message}", throwable)
        return friendlyMessage(throwable)
    }

    private inline fun <reified T : Throwable> findCause(t: Throwable): T? {
        var cur: Throwable? = t
        while (cur != null) {
            if (cur is T) return cur
            cur = cur.cause
        }
        return null
    }
}
