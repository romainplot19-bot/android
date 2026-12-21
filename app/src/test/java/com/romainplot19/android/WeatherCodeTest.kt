package com.romainplot19.android

import org.junit.Assert.assertEquals
import org.junit.Test

class WeatherCodeTest {
    @Test
    fun mapsWeatherCodes() {
        assertEquals("Ciel dégagé", WeatherCode.label(0))
        assertEquals("Partiellement nuageux", WeatherCode.label(2))
        assertEquals("Pluie modérée", WeatherCode.label(63))
        assertEquals("Orage avec grêle", WeatherCode.label(99))
    }

    @Test
    fun handlesUnknownCode() {
        assertEquals("Conditions inconnues", WeatherCode.label(-1))
    }

    @Test
    fun mapsWeatherIcons() {
        assertEquals("☀️", WeatherCode.emoji(0))
        assertEquals("🌧️", WeatherCode.emoji(63))
        assertEquals("🌡️", WeatherCode.emoji(-1))
    }
}
