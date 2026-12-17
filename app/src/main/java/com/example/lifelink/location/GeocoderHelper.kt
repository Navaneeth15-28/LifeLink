package com.example.lifelink.location

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import android.util.Log
import com.example.lifelink.utils.ErrorUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

object GeocoderHelper {

    @Suppress("DEPRECATION")
    suspend fun reverseGeocode(context: Context, lat: Double, lng: Double): PlaceInfo? {
        if (!Geocoder.isPresent()) {
            Log.e(ErrorUtils.TAG, "Geocoder is not present on this device")
            return null
        }
        val geocoder = Geocoder(context, Locale.getDefault())

        return try {
            val addresses: List<Address> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(lat, lng, 1, object : Geocoder.GeocodeListener {
                        override fun onGeocode(results: MutableList<Address>) {
                            if (cont.isActive) cont.resume(results)
                        }

                        override fun onError(errorMessage: String?) {
                            Log.e(ErrorUtils.TAG, "reverseGeocode error: $errorMessage")
                            if (cont.isActive) cont.resume(emptyList())
                        }
                    })
                }
            } else {
                withContext(Dispatchers.IO) {
                    geocoder.getFromLocation(lat, lng, 1) ?: emptyList()
                }
            }

            addresses.firstOrNull()?.toPlaceInfo(lat, lng)
        } catch (e: Exception) {
            Log.e(ErrorUtils.TAG, "reverseGeocode failed: ${e.message}", e)
            null
        }
    }

    @Suppress("DEPRECATION")
    suspend fun forwardGeocode(context: Context, query: String): List<PlaceInfo> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()

        if (!Geocoder.isPresent()) {
            Log.e(ErrorUtils.TAG, "Geocoder is not present on this device")
            return emptyList()
        }
        val geocoder = Geocoder(context, Locale.getDefault())

        return try {
            val addresses: List<Address> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocationName(trimmed, 5, object : Geocoder.GeocodeListener {
                        override fun onGeocode(results: MutableList<Address>) {
                            if (cont.isActive) cont.resume(results)
                        }

                        override fun onError(errorMessage: String?) {
                            Log.e(ErrorUtils.TAG, "forwardGeocode error: $errorMessage")
                            if (cont.isActive) cont.resume(emptyList())
                        }
                    })
                }
            } else {
                withContext(Dispatchers.IO) {
                    geocoder.getFromLocationName(trimmed, 5) ?: emptyList()
                }
            }

            addresses.mapNotNull { it.toPlaceInfo(it.latitude, it.longitude) }
        } catch (e: Exception) {
            Log.e(ErrorUtils.TAG, "forwardGeocode failed: ${e.message}", e)
            emptyList()
        }
    }

    private fun Address.toPlaceInfo(lat: Double, lng: Double): PlaceInfo {
        val street = thoroughfare?.trim()?.takeIf { it.isNotEmpty() && !it.all { ch -> ch.isDigit() } }
        val area = subLocality?.trim()?.takeIf { it.isNotEmpty() }
        val city = locality?.trim()?.takeIf { it.isNotEmpty() }
        val districtRaw = subAdminArea?.trim()?.takeIf { it.isNotEmpty() }
        val state = adminArea?.trim().orEmpty()

        // Build a specific, human-readable location label (e.g. "Indiranagar, Bengaluru")
        val specificParts = listOfNotNull(street, area, city)
            .distinctBy { it.lowercase() }

        val town = when {
            specificParts.isNotEmpty() -> specificParts.take(2).joinToString(", ")
            !districtRaw.isNullOrEmpty() -> districtRaw
            !featureName.isNullOrBlank() -> featureName.trim()
            else -> ""
        }

        val district = when {
            !city.isNullOrEmpty() && !town.contains(city, ignoreCase = true) -> city
            !districtRaw.isNullOrEmpty() && !town.contains(districtRaw, ignoreCase = true) -> districtRaw
            else -> ""
        }

        return PlaceInfo(
            town = town,
            district = district,
            state = state,
            latitude = lat,
            longitude = lng
        )
    }
}
