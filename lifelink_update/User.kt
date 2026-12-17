package com.example.lifelink.model

import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties

@IgnoreExtraProperties
data class User(
    val uid: String = "",
    val fullName: String = "",
    val email: String = "",

    // @get:Exclude => NOT saved in the public users/{uid} document.
    // The repository saves it in users/{uid}/private/contact instead.
    // It is filled in only for the logged-in user's own profile.
    @get:Exclude val phone: String = "",

    val age: Int = 0,
    val bloodGroup: String = "",
    val gender: String = "",
    val city: String = "",
    val area: String = "",
    @field:JvmField val isAvailable: Boolean = true,
    val lastDonationDate: Long = 0L,   // 0 = never donated
    val totalDonations: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)
