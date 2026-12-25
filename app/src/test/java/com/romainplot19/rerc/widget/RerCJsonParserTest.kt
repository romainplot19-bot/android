package com.romainplot19.rerc.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class RerCJsonParserTest {
    private val now = Instant.parse("2026-01-15T10:00:00Z").toEpochMilli()

    @Test
    fun returnsNextDepartureOutsideDourdanDirection() {
        val json = json(
            visit(destination = "Dourdan la Forêt", time = "2026-01-15T10:05:00Z"),
            visit(destination = "Invalides", time = "2026-01-15T10:10:00Z"),
            visit(destination = "Invalides", time = "2026-01-15T10:01:00Z", status = "cancelled"),
            visit(
                destination = "Invalides",
                time = "2026-01-15T10:03:00Z",
                lineRef = "STIF:Line::C01851:"
            ),
            visit(destination = "Invalides", time = "2026-01-15T09:59:00Z")
        )

        val departure = RerCJsonParser.parse(json, now)

        assertEquals(Instant.parse("2026-01-15T10:10:00Z").toEpochMilli(), departure?.timeEpochMillis)
        assertEquals("Invalides", departure?.destination)
    }

    @Test
    fun returnsNullWhenOnlyDourdanDeparturesAreAvailable() {
        val json = json(
            visit(destination = "Dourdan-la-Forêt", time = "2026-01-15T10:05:00Z"),
            visit(destination = "Invalides", time = "2026-01-15T09:59:00Z")
        )

        assertNull(RerCJsonParser.parse(json, now))
    }

    @Test
    fun usesAimedDepartureTimeWhenExpectedTimeIsMissing() {
        val json = json(
            visit(
                destination = "Saint-Quentin-en-Yvelines",
                time = "2026-01-15T10:20:00Z",
                useAimedTime = true
            )
        )

        val departure = RerCJsonParser.parse(json, now)

        assertEquals(Instant.parse("2026-01-15T10:20:00Z").toEpochMilli(), departure?.timeEpochMillis)
        assertEquals("Saint-Quentin-en-Yvelines", departure?.destination)
    }

    private fun visit(
        destination: String,
        time: String,
        lineRef: String = "STIF:Line::C01727:",
        status: String = "onTime",
        useAimedTime: Boolean = false
    ): String {
        val timeField = if (useAimedTime) "AimedDepartureTime" else "ExpectedDepartureTime"
        return """
            {
              "MonitoredVehicleJourney": {
                "LineRef": {"value": "$lineRef"},
                "DestinationName": [{"value": "$destination"}],
                "MonitoredCall": {
                  "DestinationDisplay": [{"value": "$destination"}],
                  "$timeField": "$time",
                  "DepartureStatus": "$status"
                }
              }
            }
        """.trimIndent()
    }

    private fun json(vararg visits: String): String = """
        {
          "StopMonitoringDelivery": [
            {
              "MonitoredStopVisit": [${visits.joinToString(",")}]
            }
          ]
        }
    """.trimIndent()
}
