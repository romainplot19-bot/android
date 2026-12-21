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
}
