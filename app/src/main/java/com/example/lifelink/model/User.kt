package com.example.lifelink.model

import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties

/**
 * Represents a registered LifeLink user (Donor / Requester).
 *
 * NOTE: [phone], [email], and [age] are annotated with @get:Exclude so they are NEVER
 * saved in the public Firestore `users/{uid}` document. They are stored securely in
 * `users/{uid}/private/contact` and loaded only for the logged-in user.
 *
 * Coordinates ([latitude], [longitude]) are rounded to ~1 km for donor privacy.
 */
@IgnoreExtraProperties
data class User(
    val uid: String = "",
    val fullName: String = "",
    @get:Exclude val email: String = "",
    @get:Exclude val phone: String = "",
    @get:Exclude val age: Int = 0,
    val bloodGroup: String = "",
    val gender: String = "",
    val city: String = "",          // Town / city / village name
    val district: String = "",
    val state: String = "",
    val area: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val geohash: String = "",
    @field:JvmField val shareLocation: Boolean = false,
    val locationUpdatedAt: Long = 0L,

    @field:JvmField val isAvailable: Boolean = true,
    val lastDonationDate: Long = 0L,   // 0 = never donated
    val totalDonations: Int = 0,
    val lastDonationRequestId: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
