package com.romainplot19.rerc.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class RerCScheduleParserTest {
    @Test
    fun usesMorningSchedulesBetweenFiveAndTen() {
        val now = timestamp("2026-01-15T08:00:00Z")
        val json = json(
            rerCMorning = listOf(
                timestamp("2026-01-15T08:05:00Z") to "Dourdan",
                timestamp("2026-01-15T08:10:00Z") to "Invalides"
            ),
            rerCOther = listOf(
                timestamp("2026-01-15T08:05:00Z") to "Dourdan"
            ),
            lineLMorning = listOf(
                timestamp("2026-01-15T08:05:00Z") to "Gare Saint-Lazare",
                timestamp("2026-01-15T08:06:00Z") to "Nanterre Université",
                timestamp("2026-01-15T08:10:00Z") to "Bécon-les-Bruyères"
            ),
            lineLOther = listOf(
                timestamp("2026-01-15T08:05:00Z") to "Gare Saint-Lazare"
            )
        )

        val selections = RerCScheduleParser.parse(json, now)

        assertEquals("Saint-Chéron", selections.rerC.station)
        assertEquals(timestamp("2026-01-15T08:10:00Z"), selections.rerC.departure?.timeEpochMillis)
        assertEquals("Invalides", selections.rerC.departure?.destination)
        assertEquals("Gare Saint-Lazare", selections.lineL.station)
        assertEquals(timestamp("2026-01-15T08:10:00Z"), selections.lineL.departure?.timeEpochMillis)
        assertEquals("Bécon-les-Bruyères", selections.lineL.departure?.destination)
    }

    @Test
    fun usesOtherSchedulesAfterTen() {
        val now = timestamp("2026-01-15T09:00:00Z")
        val json = json(
            rerCMorning = listOf(
                timestamp("2026-01-15T09:05:00Z") to "Invalides"
            ),
            rerCOther = listOf(
                timestamp("2026-01-15T09:05:00Z") to "Invalides",
                timestamp("2026-01-15T09:10:00Z") to "Dourdan"
            ),
            lineLMorning = listOf(
                timestamp("2026-01-15T09:05:00Z") to "Nanterre Université"
            ),
            lineLOther = listOf(
                timestamp("2026-01-15T09:05:00Z") to "Nanterre Université",
                timestamp("2026-01-15T09:10:00Z") to "Gare Saint-Lazare"
            )
        )

        val selections = RerCScheduleParser.parse(json, now)

        assertEquals("Bibliothèque François Mitterrand", selections.rerC.station)
        assertEquals(timestamp("2026-01-15T09:10:00Z"), selections.rerC.departure?.timeEpochMillis)
        assertEquals("Dourdan", selections.rerC.departure?.destination)
        assertEquals("Gare de Bécon-les-Bruyères", selections.lineL.station)
        assertEquals(timestamp("2026-01-15T09:10:00Z"), selections.lineL.departure?.timeEpochMillis)
        assertEquals("Gare Saint-Lazare", selections.lineL.departure?.destination)
    }

    @Test
    fun usesOtherSchedulesBeforeFive() {
        val now = timestamp("2026-01-15T03:00:00Z")
        val json = json(
            rerCMorning = listOf(
                timestamp("2026-01-15T03:05:00Z") to "Invalides"
            ),
            rerCOther = listOf(
                timestamp("2026-01-15T03:05:00Z") to "Dourdan"
            ),
            lineLMorning = listOf(
                timestamp("2026-01-15T03:05:00Z") to "Nanterre Université"
            ),
            lineLOther = listOf(
                timestamp("2026-01-15T03:05:00Z") to "Gare Saint-Lazare"
            )
        )

        val selections = RerCScheduleParser.parse(json, now)

        assertEquals("Bibliothèque François Mitterrand", selections.rerC.station)
        assertEquals("Dourdan", selections.rerC.departure?.destination)
        assertEquals("Gare de Bécon-les-Bruyères", selections.lineL.station)
        assertEquals("Gare Saint-Lazare", selections.lineL.departure?.destination)
    }

    @Test
    fun returnsSelectionsWithoutDeparturesWhenNoFutureTrainIsAvailable() {
        val now = timestamp("2026-01-15T08:00:00Z")
        val json = json(
            rerCMorning = listOf(
                timestamp("2026-01-15T07:59:00Z") to "Invalides"
            ),
            rerCOther = emptyList(),
            lineLMorning = listOf(
                timestamp("2026-01-15T07:59:00Z") to "Bécon-les-Bruyères"
            ),
            lineLOther = emptyList()
        )

        val selections = RerCScheduleParser.parse(json, now)

        assertEquals("Saint-Chéron", selections.rerC.station)
        assertNull(selections.rerC.departure)
        assertEquals("Gare Saint-Lazare", selections.lineL.station)
        assertNull(selections.lineL.departure)
    }

    private fun timestamp(value: String): Long = Instant.parse(value).toEpochMilli()

    private fun json(
        rerCMorning: List<Pair<Long, String>>,
        rerCOther: List<Pair<Long, String>>,
        lineLMorning: List<Pair<Long, String>>,
        lineLOther: List<Pair<Long, String>>
    ): String {
        return """
            {
              "rerC": {
                "morning": ${scheduleJson("Saint-Chéron", "Paris / Invalides", rerCMorning)},
                "other": ${scheduleJson("Bibliothèque François Mitterrand", "Dourdan", rerCOther)}
              },
              "lineL": {
                "morning": ${scheduleJson("Gare Saint-Lazare", "Bécon-les-Bruyères", lineLMorning)},
                "other": ${scheduleJson("Gare de Bécon-les-Bruyères", "Gare Saint-Lazare", lineLOther)}
              }
            }
        """.trimIndent()
    }

    private fun scheduleJson(
        station: String,
        direction: String,
        departures: List<Pair<Long, String>>
    ): String {
        return """
            {
              "station": "$station",
              "direction": "$direction",
              "departures": ${departuresJson(departures)}
            }
        """.trimIndent()
    }

    private fun departuresJson(departures: List<Pair<Long, String>>): String {
        return departures.joinToString(", ", "[", "]") { (timeEpochMillis, destination) ->
            """{"timeEpochMillis":$timeEpochMillis,"destination":"$destination"}"""
        }
    }
}
