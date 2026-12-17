package com.example.lifelink.utils

object Constants {

    // Cooldown between donations
    const val COOLDOWN_DAYS_MALE = 90
    const val COOLDOWN_DAYS_FEMALE = 120   // also used for "Other"

    // Requests older than this are hidden from the lists
    const val REQUEST_EXPIRY_DAYS = 7

    // Request statuses
    const val STATUS_PENDING = "Pending"
    const val STATUS_ACCEPTED = "Accepted"
    const val STATUS_DONATED = "Donated"
    const val STATUS_FULFILLED = "Fulfilled"
    const val STATUS_CANCELLED = "Cancelled"

    // Donor can self-confirm a Donated request 72 hours after reporting donation
    const val SELF_CONFIRM_WINDOW_MILLIS = 72L * 60L * 60L * 1000L

    val BLOOD_GROUPS = listOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-")
    val GENDERS = listOf("Male", "Female", "Other")
    val URGENCY_LEVELS = listOf("Normal", "Urgent", "Critical")

    val SEARCH_RADII_KM = listOf(5, 10, 25, 50)
    val REQUEST_RADII_KM = listOf(3, 5, 10, 15)
}
