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
        val root = JSONObject(json)
        val current = root.getJSONObject("current")
        val daily = root.getJSONObject("daily")
        val hourly = root.getJSONObject("hourly")
        val times = hourly.getJSONArray("time")
        val temperatures = hourly.getJSONArray("temperature_2m")
        val weatherCodes = hourly.getJSONArray("weather_code")
        val currentTime = current.getString("time")
        val hourlyWeather = mutableListOf<HourlyWeather>()
        for (index in 0 until times.length()) {
            if (hourlyWeather.size == 4) {
                break
            }
            val time = times.getString(index)
            if (time >= currentTime) {
                hourlyWeather += HourlyWeather(
                    timeLabel = time.substring(11, 13) + "h",
                    temperatureCelsius = temperatures.getDouble(index),
                    weatherCode = weatherCodes.getInt(index)
                )
            }
        }
        return Weather(
            city = location.displayName,
            temperatureCelsius = current.getDouble("temperature_2m"),
            weatherCode = current.getInt("weather_code"),
            windSpeedKmh = current.getDouble("wind_speed_10m"),
            highCelsius = daily.getJSONArray("temperature_2m_max").getDouble(0),
            lowCelsius = daily.getJSONArray("temperature_2m_min").getDouble(0),
            hourly = hourlyWeather
        )
    }
}
