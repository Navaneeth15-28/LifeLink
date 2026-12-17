package com.example.lifelink.model

import com.google.firebase.firestore.IgnoreExtraProperties

@IgnoreExtraProperties
data class Report(
    val reportId: String = "",
    val reporterId: String = "",
    val targetType: String = "",   // "donor" or "request"
    val targetId: String = "",
    val reason: String = "",
    val note: String = "",
    val status: String = "Open",   // "Open" or "Reviewed"
    val createdAt: Long = 0L,
    val reviewedAt: Long = 0L,
    val reviewedBy: String = ""
)
