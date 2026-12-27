package com.obsidian.launcher.core

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object PublicApisClient {

    /**
     * Fetches daily life advice / quote (no API key, HTTPS).
     * Source: public-apis/public-apis (Advice Slip)
     */
    suspend fun fetchDailyAdvice(): String? = withContext(Dispatchers.IO) {
        val body = safeGet("https://api.adviceslip.com/advice") ?: return@withContext null
        try {
            JSONObject(body).getJSONObject("slip").getString("advice")
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Fetches public IP geolocation country code (no API key, HTTPS).
     * Source: public-apis/public-apis (Country.is)
     */
    suspend fun fetchCountryCode(): String? = withContext(Dispatchers.IO) {
        val body = safeGet("https://api.country.is/") ?: return@withContext null
        try {
            JSONObject(body).optString("country").takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Fetches live temperature in Celsius via Open-Meteo (no API key, HTTPS).
     * Source: public-apis/public-apis (Environment / Weather)
     */
    suspend fun fetchCurrentTempC(lat: Double, lon: Double): Double? = withContext(Dispatchers.IO) {
        val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current_weather=true"
        val body = safeGet(url) ?: return@withContext null
        try {
            JSONObject(body).getJSONObject("current_weather").optDouble("temperature")
                .takeIf { !it.isNaN() }
        } catch (_: Exception) {
            null
        }
    }

    private fun safeGet(urlString: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 4_000
                readTimeout = 4_000
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else null
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }
}
