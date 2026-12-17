package com.example.lifelink.repository

import android.content.Context
import android.util.Log
import com.example.lifelink.model.BloodBankEntry
import com.example.lifelink.utils.ErrorUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

/**
 * Reads the offline blood bank & helpline directory from assets/blood_banks.json
 * on Dispatchers.IO using built-in org.json. Never crashes if missing or malformed.
 */
object BloodBankProvider {

    private const val ASSET_FILE = "blood_banks.json"

    suspend fun loadEntries(context: Context): List<BloodBankEntry> = withContext(Dispatchers.IO) {
        try {
            val jsonText = context.assets.open(ASSET_FILE).bufferedReader().use { it.readText() }
            val array = JSONArray(jsonText)
            val result = mutableListOf<BloodBankEntry>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val name = obj.optString("name", "").trim()
                if (name.isEmpty()) continue
                result.add(
                    BloodBankEntry(
                        name = name,
                        type = obj.optString("type", "Blood Bank").trim(),
                        town = obj.optString("town", "").trim(),
                        district = obj.optString("district", "").trim(),
                        state = obj.optString("state", "").trim(),
                        address = obj.optString("address", "").trim(),
                        phone = obj.optString("phone", "").trim(),
                        note = obj.optString("note", "").trim(),
                        latitude = obj.optDouble("latitude", 0.0),
                        longitude = obj.optDouble("longitude", 0.0)
                    )
                )
            }
            result
        } catch (e: Exception) {
            Log.e(ErrorUtils.TAG, "Failed to load $ASSET_FILE: ${e.message}", e)
            emptyList()
        }
    }
}
