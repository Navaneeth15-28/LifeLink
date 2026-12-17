package com.example.lifelink.model

import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties

/**
 * Represents a blood request posted by a hospital or patient family.
 *
 * NOTE: [contactPhone] is annotated with @get:Exclude so it is NOT saved in the public
 * Firestore `requests/{id}` document. It is stored securely in `requests/{id}/private/requesterContact`
 * and only revealed once a donor accepts the request.
 */
@IgnoreExtraProperties
data class BloodRequest(
    val requestId: String = "",
    val requesterId: String = "",
    val requesterName: String = "",
    val patientName: String = "",
    val bloodGroup: String = "",
    val unitsNeeded: Int = 1,
    val hospitalName: String = "",
    val hospitalCity: String = "",       // Hospital town / city name
    val hospitalDistrict: String = "",
    val hospitalState: String = "",
    val hospitalArea: String = "",
    val hospitalLatitude: Double = 0.0,
    val hospitalLongitude: Double = 0.0,
    val hospitalGeohash: String = "",

    @get:Exclude val contactPhone: String = "",

    val urgency: String = "Normal",
    val status: String = "Pending",       // Pending, Accepted, Donated, Fulfilled, Cancelled
    val notes: String = "",
    val acceptedBy: String = "",          // donor uid, empty until accepted
    val acceptedByName: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val acceptedAt: Long = 0L,
    val donatedAt: Long = 0L,
    val fulfilledAt: Long = 0L,
    val cancelledAt: Long = 0L,
    @field:JvmField val selfConfirmed: Boolean = false
)
