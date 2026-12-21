package com.romainplot19.android

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException

class WeatherJsonParserTest {
    @Test
    fun parsesLocation() {
        val json = """
            {
              "results": [
                {
                  "name": "Paris",
                  "country": "France",
                  "latitude": 48.8566,
                  "longitude": 2.3522
                }
              ]
            }
        """.trimIndent()

        val location = WeatherJsonParser.parseLocation(json)

        assertEquals("Paris, France", location.displayName)
        assertEquals(48.8566, location.latitude, 0.0001)
        assertEquals(2.3522, location.longitude, 0.0001)
    }

    @Test(expected = IOException::class)
    fun rejectsUnknownCity() {
        WeatherJsonParser.parseLocation("""{"results":[]}""")
    }

    @Test
    fun parsesWeather() {
        val json = """
            {
              "current": {
                "temperature_2m": 18.4,
                "weather_code": 2,
                "wind_speed_10m": 11.2
              }
            }
        """.trimIndent()
        val location = GeoLocation("Paris, France", 48.8566, 2.3522)

        val weather = WeatherJsonParser.parseWeather(json, location)

        assertEquals("Paris, France", weather.city)
        assertEquals(18.4, weather.temperatureCelsius, 0.0001)
        assertEquals(2, weather.weatherCode)
        assertEquals(11.2, weather.windSpeedKmh, 0.0001)
    }
}
