package com.example.lifelink.utils

object Constants {

    // Cooldown between donations (change here if your guide wants other values)
    const val COOLDOWN_DAYS_MALE = 90
    const val COOLDOWN_DAYS_FEMALE = 120   // also used for "Other"

    // Requests older than this are hidden from the lists
    const val REQUEST_EXPIRY_DAYS = 7

    // Request statuses
    const val STATUS_PENDING = "Pending"
    const val STATUS_ACCEPTED = "Accepted"
    const val STATUS_FULFILLED = "Fulfilled"
    const val STATUS_CANCELLED = "Cancelled"

    val BLOOD_GROUPS = listOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-")
    val GENDERS = listOf("Male", "Female", "Other")
    val URGENCY_LEVELS = listOf("Normal", "Urgent", "Critical")

    // Fixed city list so searches always match (add more if you need)
    val CITIES = listOf(
        "Bengaluru", "Mysuru", "Mangaluru", "Hubballi", "Belagavi",
        "Hyderabad", "Chennai", "Mumbai", "Pune", "Delhi",
        "Kolkata", "Ahmedabad", "Jaipur", "Kochi"
    )
}
