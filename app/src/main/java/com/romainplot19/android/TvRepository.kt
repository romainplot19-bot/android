package com.romainplot19.android

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class TvRepository {
    fun fetchJson(): String {
        return get("https://agence-buzzle.github.io/epg/fr/now.json")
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
