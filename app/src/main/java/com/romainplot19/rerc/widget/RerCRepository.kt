package com.romainplot19.rerc.widget

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class RerCRepository(
    private val apiKey: String,
    private val endpoint: String = DEFAULT_ENDPOINT
) {
    fun fetchNextDeparture(nowEpochMillis: Long = System.currentTimeMillis()): Departure? {
        require(apiKey.isNotBlank()) { "Clé API IDFM manquante" }
        val monitoringRef = URLEncoder.encode(STOP_AREA, "UTF-8")
        val connection = URL("$endpoint?MonitoringRef=$monitoringRef").openConnection() as HttpURLConnection

        return try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 15_000
            connection.readTimeout = 15_000
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("apiKey", apiKey)

            val responseCode = connection.responseCode
            if (responseCode !in 200..299) {
                throw IOException("IDFM API HTTP $responseCode")
            }

            val json = connection.inputStream.bufferedReader().use { it.readText() }
            RerCJsonParser.parse(json, nowEpochMillis)
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        const val STOP_AREA = "STIF:StopArea:SP:47952:"
        private const val DEFAULT_ENDPOINT =
            "https://prim.iledefrance-mobilites.fr/marketplace/stop-monitoring"
    }
}
