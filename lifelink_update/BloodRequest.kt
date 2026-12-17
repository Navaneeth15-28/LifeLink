package com.example.lifelink.model

import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties

@IgnoreExtraProperties
data class BloodRequest(
    val requestId: String = "",
    val requesterId: String = "",
    val requesterName: String = "",
    val patientName: String = "",
    val bloodGroup: String = "",
    val unitsNeeded: Int = 1,
    val hospitalName: String = "",
    val hospitalCity: String = "",
    val hospitalArea: String = "",

    // NOT saved in the public request document. The repository saves it in
    // requests/{id}/private/requesterContact instead.
    @get:Exclude val contactPhone: String = "",

    val urgency: String = "Normal",
    val status: String = "Pending",       // Pending, Accepted, Fulfilled, Cancelled
    val notes: String = "",
    val acceptedBy: String = "",          // donor uid, empty until accepted
    val acceptedByName: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
