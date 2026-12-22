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
                "time": "2026-01-15T10:30",
                "temperature_2m": 18.4,
                "weather_code": 2,
                "wind_speed_10m": 11.2
              },
              "daily": {
                "temperature_2m_max": [20.1],
                "temperature_2m_min": [11.2]
              },
              "hourly": {
                "time": [
                  "2026-01-15T10:00",
                  "2026-01-15T11:00",
                  "2026-01-15T12:00",
                  "2026-01-15T13:00",
                  "2026-01-15T14:00"
                ],
                "temperature_2m": [18.0, 18.4, 19.0, 19.5, 20.0],
                "weather_code": [2, 2, 3, 61, 0]
              }
            }
        """.trimIndent()
        val location = GeoLocation("Paris, France", 48.8566, 2.3522)

        val weather = WeatherJsonParser.parseWeather(json, location)

        assertEquals("Paris, France", weather.city)
        assertEquals(18.4, weather.temperatureCelsius, 0.0001)
        assertEquals(2, weather.weatherCode)
        assertEquals(11.2, weather.windSpeedKmh, 0.0001)
        assertEquals(20.1, weather.highCelsius, 0.0001)
        assertEquals(11.2, weather.lowCelsius, 0.0001)
        assertEquals(4, weather.hourly.size)
        assertEquals("11h", weather.hourly[0].timeLabel)
        assertEquals(18.4, weather.hourly[0].temperatureCelsius, 0.0001)
        assertEquals(2, weather.hourly[0].weatherCode)
    }
}
