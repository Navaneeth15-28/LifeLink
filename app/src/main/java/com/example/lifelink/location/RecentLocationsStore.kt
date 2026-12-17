package com.example.lifelink.location

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Stores up to 5 recently selected locations locally in SharedPreferences
 * so the user can switch places in one tap without typing again.
 */
object RecentLocationsStore {

    private const val PREFS_NAME = "lifelink_recent_locations"
    private const val KEY_RECENT = "recent_places"
    private const val MAX_ITEMS = 5

    fun getRecent(context: Context): List<PlaceInfo> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_RECENT, null) ?: return emptyList()

        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<PlaceInfo>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    PlaceInfo(
                        town = obj.optString("town"),
                        district = obj.optString("district"),
                        state = obj.optString("state"),
                        latitude = obj.optDouble("latitude", 0.0),
                        longitude = obj.optDouble("longitude", 0.0)
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveRecent(context: Context, place: PlaceInfo) {
        if (place.latitude == 0.0 && place.longitude == 0.0) return

        val existing = getRecent(context)
            .filterNot {
                it.town.equals(place.town, ignoreCase = true) &&
                        it.district.equals(place.district, ignoreCase = true)
            }
        val updated = (listOf(place) + existing).take(MAX_ITEMS)

        val arr = JSONArray()
        updated.forEach { p ->
            arr.put(JSONObject().apply {
                put("town", p.town)
                put("district", p.district)
                put("state", p.state)
                put("latitude", p.latitude)
                put("longitude", p.longitude)
            })
        }

        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_RECENT, arr.toString())
            .apply()
    }

    /** Clears all saved recent locations (e.g., when deleting an account). */
    fun clear(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
    }
}
