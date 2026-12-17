package com.example.lifelink.utils

import com.example.lifelink.model.BloodRequest

/**
 * Pure Kotlin helpers for local matching-request alerts:
 * - Quiet hours (10 PM to 7 AM)
 * - Deduplicating & capping notified request IDs at 200
 * - Privacy-safe notification summary text (no phone, patient name, or exact address)
 */
object AlertUtils {

    const val MAX_STORED_IDS = 200

    /** Quiet hours: 22:00 (10 PM) inclusive through 06:59 (before 7 AM). */
    fun isQuietHours(hourOfDay: Int): Boolean {
        return hourOfDay >= 22 || hourOfDay < 7
    }

    fun filterNewIds(candidateIds: List<String>, alreadyNotifiedIds: List<String>): List<String> {
        if (candidateIds.isEmpty()) return emptyList()
        val seen = alreadyNotifiedIds.toHashSet()
        return candidateIds.filter { it.isNotEmpty() && it !in seen }.distinct()
    }

    fun mergeNotifiedIds(
        existingIds: List<String>,
        newlyNotifiedIds: List<String>,
        maxCap: Int = MAX_STORED_IDS
    ): List<String> {
        if (maxCap <= 0) return emptyList()
        val combined = LinkedHashSet<String>(existingIds.size + newlyNotifiedIds.size)
        combined.addAll(existingIds.filter { it.isNotEmpty() })
        combined.addAll(newlyNotifiedIds.filter { it.isNotEmpty() })
        val list = combined.toList()
        return if (list.size > maxCap) {
            list.takeLast(maxCap)
        } else {
            list
        }
    }

    /**
     * Builds a privacy-safe summary line ordered by highest urgency first.
     * Never includes phone numbers, patient names, or exact addresses.
     */
    fun buildSummaryBody(newRequests: List<BloodRequest>): String {
        if (newRequests.isEmpty()) return ""
        fun urgencyRank(u: String): Int = when {
            u.equals("Critical", ignoreCase = true) -> 0
            u.equals("Urgent", ignoreCase = true) -> 1
            else -> 2
        }
        val top = newRequests.minByOrNull { urgencyRank(it.urgency) } ?: newRequests.first()
        val urgencyLabel = top.urgency.ifEmpty { "Normal" }
        val groupLabel = top.bloodGroup.ifEmpty { "Blood" }
        return if (newRequests.size == 1) {
            "$urgencyLabel: $groupLabel (${top.unitsNeeded} unit${if (top.unitsNeeded > 1) "s" else ""}) needed nearby"
        } else {
            "Highest urgency: $urgencyLabel ($groupLabel). Tap to view all requests."
        }
    }
}
