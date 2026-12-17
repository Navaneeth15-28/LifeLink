package com.example.lifelink.model

import com.google.firebase.firestore.IgnoreExtraProperties

@IgnoreExtraProperties
data class PrivateContact(
    val uid: String = "",
    val phone: String = "",
    val email: String = "",
    val age: Int = 0
)
