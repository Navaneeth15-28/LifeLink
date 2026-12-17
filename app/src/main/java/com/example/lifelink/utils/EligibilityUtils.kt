package com.example.lifelink.utils

import java.util.concurrent.TimeUnit

object EligibilityUtils {

    // 90 days for Male, 120 days for Female (standard blood bank guidelines)
    fun getCooldownDays(gender: String): Int {
        return if (gender.equals("Female", ignoreCase = true)) 120 else 90
    }

    /**
     * Checks if the donor is eligible to donate blood today.
     * @param lastDonationDate Timestamp in milliseconds of the last donation (0L if never)
     * @param gender "Male" or "Female"
     */
    fun isEligible(lastDonationDate: Long, gender: String): Boolean {
        if (lastDonationDate == 0L) return true

        val cooldownDays = getCooldownDays(gender)
        val cooldownMillis = TimeUnit.DAYS.toMillis(cooldownDays.toLong())
        val currentTime = System.currentTimeMillis()

        return (currentTime - lastDonationDate) >= cooldownMillis
    }

    /**
     * Returns the exact number of days remaining in the cooldown period.
     * Returns 0 if the user is fully eligible.
     */
    fun getRemainingCooldownDays(lastDonationDate: Long, gender: String): Int {
        if (lastDonationDate == 0L) return 0

        val cooldownDays = getCooldownDays(gender)
        val cooldownMillis = TimeUnit.DAYS.toMillis(cooldownDays.toLong())
        val currentTime = System.currentTimeMillis()
        val elapsedMillis = currentTime - lastDonationDate

        if (elapsedMillis >= cooldownMillis) return 0

        val remainingMillis = cooldownMillis - elapsedMillis
        return TimeUnit.MILLISECONDS.toDays(remainingMillis).toInt() + 1
    }
}