package com.example.lifelink.utils

object CooldownUtils {

    private const val DAY_MS = 24L * 60 * 60 * 1000

    /** Male = 90 days. Female, Other or unknown = 120 days. */
    fun getCooldownDays(gender: String): Int =
        if (gender.equals("Male", ignoreCase = true)) Constants.COOLDOWN_DAYS_MALE
        else Constants.COOLDOWN_DAYS_FEMALE

    /** Returns the next date (millis) the donor may donate, or null if never donated. */
    fun getNextEligibleDate(lastDonationDate: Long, gender: String): Long? =
        if (lastDonationDate <= 0L) null
        else lastDonationDate + getCooldownDays(gender) * DAY_MS

    /** True if the donor can donate today. */
    fun isEligible(
        lastDonationDate: Long,
        gender: String,
        now: Long = System.currentTimeMillis()
    ): Boolean {
        val next = getNextEligibleDate(lastDonationDate, gender) ?: return true
        return now >= next
    }

    /** Days left in cooldown (0 if already eligible). Handy for the profile screen. */
    fun daysRemaining(
        lastDonationDate: Long,
        gender: String,
        now: Long = System.currentTimeMillis()
    ): Int {
        val next = getNextEligibleDate(lastDonationDate, gender) ?: return 0
        return if (now >= next) 0 else ((next - now) / DAY_MS).toInt() + 1
    }
}
