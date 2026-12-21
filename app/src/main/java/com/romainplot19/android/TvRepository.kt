package com.romainplot19.android

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class TvRepository {
    fun fetchSchedule(): List<TvChannelSchedule> {
        val json = get("https://agence-buzzle.github.io/epg/fr/now.json")
        return TvJsonParser.parseSchedule(
            json = json,
            channels = TvChannels.defaults,
            now = System.currentTimeMillis()
        )
    }

    private fun get(url: String): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        return try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            val responseCode = connection.responseCode
            if (responseCode !in 200..299) {
                throw IOException("HTTP $responseCode")
            }
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}
