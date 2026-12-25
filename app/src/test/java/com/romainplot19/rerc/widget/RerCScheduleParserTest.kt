package com.romainplot19.rerc.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class RerCScheduleParserTest {
    private val now = Instant.parse("2026-01-15T10:00:00Z").toEpochMilli()

    @Test
    fun returnsNextDepartureOutsideDourdanDirection() {
        val json = json(
            timestamp("2026-01-15T09:59:00Z") to "Invalides",
            timestamp("2026-01-15T10:05:00Z") to "Dourdan-la-Forêt",
            timestamp("2026-01-15T10:10:00Z") to "Invalides",
            timestamp("2026-01-15T10:20:00Z") to "Musée d’Orsay"
        )

        val departure = RerCScheduleParser.parse(json, now)

        assertEquals(timestamp("2026-01-15T10:10:00Z"), departure?.timeEpochMillis)
        assertEquals("Invalides", departure?.destination)
    }

    @Test
    fun returnsNullWhenNoFutureDepartureIsAvailable() {
        val json = json(
            timestamp("2026-01-15T09:59:00Z") to "Invalides",
            timestamp("2026-01-15T10:05:00Z") to "Dourdan"
        )

        assertNull(RerCScheduleParser.parse(json, now))
    }

    private fun timestamp(value: String): Long = Instant.parse(value).toEpochMilli()

    private fun json(vararg departures: Pair<Long, String>): String {
        val items = departures.joinToString(",") { (timeEpochMillis, destination) ->
            """{"timeEpochMillis":$timeEpochMillis,"destination":"$destination"}"""
        }
        return """{"departures":[$items]}"""
    }
}
