package com.example.lifelink.model

data class BloodBankEntry(
    val name: String = "",
    val type: String = "",       // Blood Bank | Hospital | Helpline
    val town: String = "",
    val district: String = "",
    val state: String = "",
    val address: String = "",
    val phone: String = "",
    val note: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0
)
