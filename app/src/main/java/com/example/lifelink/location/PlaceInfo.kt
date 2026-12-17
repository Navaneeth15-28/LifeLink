package com.example.lifelink.location

/**
 * Represents a human-readable place resolved from GPS or geocoder search.
 */
data class PlaceInfo(
    val town: String = "",
    val district: String = "",
    val state: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0
) {
    fun displayName(): String =
        listOf(town, district, state)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .joinToString(", ")
}
