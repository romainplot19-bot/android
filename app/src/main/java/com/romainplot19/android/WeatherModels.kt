package com.romainplot19.android

data class GeoLocation(
    val displayName: String,
    val latitude: Double,
    val longitude: Double
)

data class Weather(
    val city: String,
    val temperatureCelsius: Double,
    val weatherCode: Int,
    val windSpeedKmh: Double
)
