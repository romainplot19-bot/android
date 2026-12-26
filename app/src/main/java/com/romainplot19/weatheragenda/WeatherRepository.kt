package com.romainplot19.weatheragenda

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class GeoPoint(
    val latitude: Double,
    val longitude: Double,
    val displayName: String
)

data class Weather(
    val temperatureC: Double,
    val label: String,
    val symbol: String
)

class WeatherRepository {
    fun geocode(city: String): GeoPoint {
        val encodedCity = URLEncoder.encode(city, Charsets.UTF_8.name())
        val url = "https://geocoding-api.open-meteo.com/v1/search?name=$encodedCity&count=1&language=fr&format=json"
        val results = get(url).getJSONArray("results")
        if (results.length() == 0) {
            throw IllegalArgumentException("Ville introuvable")
        }
        val place = results.getJSONObject(0)
        val name = place.getString("name")
        val country = place.optString("country")
        val displayName = if (country.isBlank()) name else "$name, $country"
        return GeoPoint(
            latitude = place.getDouble("latitude"),
            longitude = place.getDouble("longitude"),
            displayName = displayName
        )
    }

    fun currentWeather(latitude: Double, longitude: Double): Weather {
        val url = "https://api.open-meteo.com/v1/forecast?latitude=$latitude&longitude=$longitude&current=temperature_2m,weather_code,is_day&timezone=auto"
        val current = get(url).getJSONObject("current")
        val code = current.getInt("weather_code")
        val isDay = current.getInt("is_day") == 1
        return Weather(
            temperatureC = current.getDouble("temperature_2m"),
            label = label(code),
            symbol = symbol(code, isDay)
        )
    }

    private fun get(url: String): JSONObject {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.requestMethod = "GET"
        connection.connectTimeout = 15_000
        connection.readTimeout = 15_000
        val responseCode = connection.responseCode
        if (responseCode != HttpURLConnection.HTTP_OK) {
            connection.disconnect()
            throw IllegalStateException("HTTP $responseCode")
        }
        return connection.inputStream.bufferedReader().use { reader ->
            val body = reader.readText()
            connection.disconnect()
            JSONObject(body)
        }
    }

    private fun label(code: Int): String = when (code) {
        0 -> "Ciel dégagé"
        1 -> "Plutôt dégagé"
        2 -> "Partiellement nuageux"
        3 -> "Couvert"
        45, 48 -> "Brouillard"
        51, 53, 55 -> "Bruine"
        56, 57 -> "Bruine verglaçante"
        61, 63, 65 -> "Pluie"
        66, 67 -> "Pluie verglaçante"
        71, 73, 75, 77 -> "Neige"
        80, 81, 82 -> "Averses"
        85, 86 -> "Averses de neige"
        95 -> "Orage"
        96, 99 -> "Orage avec grêle"
        else -> "Météo inconnue"
    }

    private fun symbol(code: Int, isDay: Boolean): String = when (code) {
        0 -> if (isDay) "☀️" else "🌙"
        1 -> if (isDay) "🌤️" else "🌙"
        2 -> "⛅"
        3 -> "☁️"
        45, 48 -> "🌫️"
        51, 53, 55, 56, 57 -> "🌦️"
        61, 63, 65, 66, 67 -> "🌧️"
        71, 73, 75, 77, 85, 86 -> "🌨️"
        80, 81, 82 -> "🌦️"
        95, 96, 99 -> "⛈️"
        else -> "🌡️"
    }
}
