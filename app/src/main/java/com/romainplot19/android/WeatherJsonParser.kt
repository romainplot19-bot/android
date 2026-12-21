package com.romainplot19.android

import org.json.JSONObject
import java.io.IOException

object WeatherJsonParser {
    fun parseLocation(json: String): GeoLocation {
        val results = JSONObject(json).optJSONArray("results")
            ?: throw IOException("Ville introuvable")
        if (results.length() == 0) {
            throw IOException("Ville introuvable")
        }
        val result = results.getJSONObject(0)
        val name = result.getString("name")
        val country = result.optString("country")
        val displayName = if (country.isBlank()) name else "$name, $country"
        return GeoLocation(
            displayName = displayName,
            latitude = result.getDouble("latitude"),
            longitude = result.getDouble("longitude")
        )
    }

    fun parseWeather(json: String, location: GeoLocation): Weather {
        val current = JSONObject(json).getJSONObject("current")
        return Weather(
            city = location.displayName,
            temperatureCelsius = current.getDouble("temperature_2m"),
            weatherCode = current.getInt("weather_code"),
            windSpeedKmh = current.getDouble("wind_speed_10m")
        )
    }
}
