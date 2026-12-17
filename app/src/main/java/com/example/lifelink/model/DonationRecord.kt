package com.example.lifelink.model

data class DonationRecord(
    val donationId: String = "",
    val donorId: String = "",
    val requestId: String = "",
    val patientName: String = "",
    val hospitalName: String = "",
    val bloodGroup: String = "",
    val date: Long = System.currentTimeMillis()
)