package com.example.lifelink.utils

object BloodCompatibility {

    // Recipient group -> groups that can GIVE blood to them
    private val donorsForRecipient = mapOf(
        "A+"  to listOf("A+", "A-", "O+", "O-"),
        "A-"  to listOf("A-", "O-"),
        "B+"  to listOf("B+", "B-", "O+", "O-"),
        "B-"  to listOf("B-", "O-"),
        "AB+" to listOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-"),
        "AB-" to listOf("A-", "B-", "AB-", "O-"),
        "O+"  to listOf("O+", "O-"),
        "O-"  to listOf("O-")
    )

    /** SEARCH direction: I need "A+" -> which donor groups can help? */
    fun compatibleDonorGroups(recipientGroup: String): List<String> =
        donorsForRecipient[recipientGroup] ?: listOf(recipientGroup)

    /** ALL REQUESTS direction: I am donor "O-" -> which recipient groups can I give to? */
    fun compatibleRecipientGroups(donorGroup: String): List<String> =
        donorsForRecipient.filter { donorGroup in it.value }.keys.toList()
}
