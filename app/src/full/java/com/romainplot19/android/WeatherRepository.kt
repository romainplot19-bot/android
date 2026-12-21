package com.romainplot19.android

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class WeatherRepository {
    fun fetchWeather(city: String): Weather {
        val location = locate(city)
        val json = get(
            "https://api.open-meteo.com/v1/forecast" +
                "?latitude=${location.latitude}" +
                "&longitude=${location.longitude}" +
                "&current=temperature_2m,weather_code,wind_speed_10m" +
                "&hourly=temperature_2m,weather_code" +
                "&daily=temperature_2m_max,temperature_2m_min" +
                "&forecast_days=1" +
                "&timezone=auto"
        )
        return WeatherJsonParser.parseWeather(json, location)
    }

    private fun locate(city: String): GeoLocation {
        val encodedCity = URLEncoder.encode(city, "UTF-8")
        val json = get(
            "https://geocoding-api.open-meteo.com/v1/search" +
                "?name=$encodedCity&count=1&language=fr&format=json"
        )
        return WeatherJsonParser.parseLocation(json)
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
