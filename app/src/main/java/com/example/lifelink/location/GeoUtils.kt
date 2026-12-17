package com.example.lifelink.location

import com.firebase.geofire.GeoFireUtils
import com.firebase.geofire.GeoLocation
import kotlin.math.roundToInt

object GeoUtils {

    /**
     * Rounds a coordinate to 2 decimal places (~1.1 km precision)
     * so a donor's exact home address is never saved or exposed.
     */
    fun approximate(value: Double): Double =
        Math.round(value * 100.0) / 100.0

    fun geohash(lat: Double, lng: Double): String =
        GeoFireUtils.getGeoHashForLocation(GeoLocation(lat, lng))

    fun distanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double =
        GeoFireUtils.getDistanceBetween(
            GeoLocation(lat1, lng1),
            GeoLocation(lat2, lng2)
        ) / 1000.0

    fun formatDistance(km: Double): String {
        if (km < 1.0) return "Less than 1 km"
        return "about ${km.roundToInt()} km"
    }
}
