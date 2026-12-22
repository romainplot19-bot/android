package com.romainplot19.android

data class GeoLocation(
    val displayName: String,
    val latitude: Double,
    val longitude: Double
)

data class HourlyWeather(
    val timeLabel: String,
    val temperatureCelsius: Double,
    val weatherCode: Int
)

data class Weather(
    val city: String,
    val temperatureCelsius: Double,
    val weatherCode: Int,
    val windSpeedKmh: Double,
    val highCelsius: Double,
    val lowCelsius: Double,
    val hourly: List<HourlyWeather>
)
