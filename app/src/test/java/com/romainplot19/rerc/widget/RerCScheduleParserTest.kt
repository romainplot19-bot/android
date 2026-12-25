package com.romainplot19.rerc.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class RerCScheduleParserTest {
    @Test
    fun usesSaintCheronBetweenFiveAndTen() {
        val now = timestamp("2026-01-15T08:00:00Z")
        val json = json(
            morning = listOf(
                timestamp("2026-01-15T08:05:00Z") to "Dourdan",
                timestamp("2026-01-15T08:10:00Z") to "Invalides"
            ),
            afternoon = listOf(
                timestamp("2026-01-15T08:05:00Z") to "Dourdan"
            )
        )

        val selection = RerCScheduleParser.parse(json, now)

        assertEquals("Saint-Chéron", selection.station)
        assertEquals(timestamp("2026-01-15T08:10:00Z"), selection.departure?.timeEpochMillis)
        assertEquals("Invalides", selection.departure?.destination)
    }

    @Test
    fun usesFrancoisMitterrandAfterTen() {
        val now = timestamp("2026-01-15T09:00:00Z")
        val json = json(
            morning = listOf(
                timestamp("2026-01-15T09:05:00Z") to "Invalides"
            ),
            afternoon = listOf(
                timestamp("2026-01-15T09:05:00Z") to "Invalides",
                timestamp("2026-01-15T09:10:00Z") to "Dourdan"
            )
        )

        val selection = RerCScheduleParser.parse(json, now)

        assertEquals("Bibliothèque François Mitterrand", selection.station)
        assertEquals(timestamp("2026-01-15T09:10:00Z"), selection.departure?.timeEpochMillis)
        assertEquals("Dourdan", selection.departure?.destination)
    }

    @Test
    fun usesFrancoisMitterrandBeforeFive() {
        val now = timestamp("2026-01-15T03:00:00Z")
        val json = json(
            morning = listOf(
                timestamp("2026-01-15T03:05:00Z") to "Invalides"
            ),
            afternoon = listOf(
                timestamp("2026-01-15T03:05:00Z") to "Dourdan"
            )
        )

        val selection = RerCScheduleParser.parse(json, now)

        assertEquals("Bibliothèque François Mitterrand", selection.station)
        assertEquals("Dourdan", selection.departure?.destination)
    }

    @Test
    fun returnsSelectionWithoutDepartureWhenNoFutureTrainIsAvailable() {
        val now = timestamp("2026-01-15T08:00:00Z")
        val json = json(
            morning = listOf(
                timestamp("2026-01-15T07:59:00Z") to "Invalides"
            ),
            afternoon = emptyList()
        )

        val selection = RerCScheduleParser.parse(json, now)

        assertEquals("Saint-Chéron", selection.station)
        assertNull(selection.departure)
    }

    private fun timestamp(value: String): Long = Instant.parse(value).toEpochMilli()

    private fun json(
        morning: List<Pair<Long, String>>,
        afternoon: List<Pair<Long, String>>
    ): String {
        return """
            {
              "saintCheron": {
                "station": "Saint-Chéron",
                "direction": "Paris / Invalides",
                "departures": ${departuresJson(morning)}
              },
              "francoisMitterrand": {
                "station": "Bibliothèque François Mitterrand",
                "direction": "Dourdan",
                "departures": ${departuresJson(afternoon)}
              }
            }
        """.trimIndent()
    }

    private fun departuresJson(departures: List<Pair<Long, String>>): String {
        return departures.joinToString(", ", "[", "]") { (timeEpochMillis, destination) ->
            """{"timeEpochMillis":$timeEpochMillis,"destination":"$destination"}"""
        }
    }
}
