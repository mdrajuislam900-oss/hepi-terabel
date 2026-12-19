package com.example.data.remote

import com.example.data.model.Landmark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.math.abs

/**
 * Free OpenStreetMap Nominatim forward & reverse geocoding client.
 * Requires no API key; includes User-Agent per Nominatim usage policy.
 */
class NominatimGeocodingClient {
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    suspend fun searchPlaces(query: String): List<Landmark> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 3) return@withContext emptyList()
        try {
            val encoded = URLEncoder.encode(trimmed, "UTF-8")
            val url = "https://nominatim.openstreetmap.org/search?format=jsonv2&q=$encoded&countrycodes=in&limit=5&addressdetails=1"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext emptyList()
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return@withContext emptyList()
                val array = JSONArray(body)
                val results = mutableListOf<Landmark>()
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    val lat = item.optString("lat").toDoubleOrNull() ?: continue
                    val lon = item.optString("lon").toDoubleOrNull() ?: continue
                    val displayName = item.optString("display_name", trimmed)
                    val shortName = item.optString("name").ifBlank {
                        displayName.split(",").firstOrNull()?.trim().orEmpty()
                    }.ifBlank { trimmed }
                    val addressObj = item.optJSONObject("address")
                    val area = addressObj?.optString("suburb").orEmpty()
                        .ifBlank { addressObj?.optString("city").orEmpty() }
                        .ifBlank { addressObj?.optString("town").orEmpty() }
                        .ifBlank { addressObj?.optString("state").orEmpty() }
                        .ifBlank { displayName.split(",").drop(1).take(2).joinToString(", ").trim() }

                    val (mx, my) = latLngToMockMap(lat, lon)
                    results.add(
                        Landmark(
                            id = "nom_${item.optLong("place_id", i.toLong())}",
                            name = shortName,
                            area = area.ifBlank { "India" },
                            mapX = mx,
                            mapY = my,
                            lat = lat,
                            lng = lon
                        )
                    )
                }
                results
            }
        } catch (_: IOException) {
            emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun reverseGeocode(lat: Double, lng: Double): Landmark = withContext(Dispatchers.IO) {
        val fallbackName = "GPS Location (${String.format(java.util.Locale.US, "%.4f", lat)}, ${String.format(java.util.Locale.US, "%.4f", lng)})"
        val (mx, my) = latLngToMockMap(lat, lng)
        try {
            val url = "https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=$lat&lon=$lng&zoom=16&addressdetails=1"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Landmark("gps_current", fallbackName, "Current GPS", mx, my, lat, lng)
                }
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) {
                    return@withContext Landmark("gps_current", fallbackName, "Current GPS", mx, my, lat, lng)
                }
                val obj = JSONObject(body)
                val address = obj.optJSONObject("address")
                val road = address?.optString("road").orEmpty()
                val neighbourhood = address?.optString("neighbourhood").orEmpty()
                    .ifBlank { address?.optString("suburb").orEmpty() }
                val city = address?.optString("city").orEmpty()
                    .ifBlank { address?.optString("town").orEmpty() }
                    .ifBlank { address?.optString("village").orEmpty() }
                    .ifBlank { address?.optString("state").orEmpty() }
                val name = listOf(road, neighbourhood).filter { it.isNotBlank() }.joinToString(", ")
                    .ifBlank { obj.optString("name") }
                    .ifBlank { obj.optString("display_name").split(",").take(2).joinToString(",").trim() }
                    .ifBlank { fallbackName }
                Landmark(
                    id = "gps_current",
                    name = name,
                    area = city.ifBlank { "Current GPS" },
                    mapX = mx,
                    mapY = my,
                    lat = lat,
                    lng = lng
                )
            }
        } catch (_: Exception) {
            Landmark("gps_current", fallbackName, "Current GPS", mx, my, lat, lng)
        }
    }

    private fun latLngToMockMap(lat: Double, lng: Double): Pair<Float, Float> {
        val hash = abs((lat * 10000).toInt() xor (lng * 10000).toInt())
        val mx = 0.14f + ((hash % 72) / 100f)
        val my = 0.16f + (((hash / 73) % 68) / 100f)
        return mx to my
    }

    companion object {
        private const val USER_AGENT = "HepiTerabelAndroid/1.0"
    }
}
