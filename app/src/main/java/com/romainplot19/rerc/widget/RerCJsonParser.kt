package com.romainplot19.rerc.widget

import org.json.JSONArray
import org.json.JSONObject
import java.text.Normalizer
import java.time.OffsetDateTime
import java.time.format.DateTimeParseException
import java.util.Locale

object RerCJsonParser {
    private const val RER_C_LINE_REF = "STIF:Line::C01727:"
    private const val EXCLUDED_DIRECTION = "dourdan"
    private const val FALLBACK_DESTINATION = "Paris / Invalides"

    fun parse(json: String, nowEpochMillis: Long): Departure? {
        val root = JSONObject(json)
        val deliveries = root.optJSONArray("StopMonitoringDelivery") ?: return null
        val departures = mutableListOf<Departure>()

        for (deliveryIndex in 0 until deliveries.length()) {
            val visits = deliveries.optJSONObject(deliveryIndex)
                ?.optJSONArray("MonitoredStopVisit") ?: continue
            for (visitIndex in 0 until visits.length()) {
                val journey = visits.optJSONObject(visitIndex)
                    ?.optJSONObject("MonitoredVehicleJourney") ?: continue
                val lineRef = journey.optJSONObject("LineRef")?.optString("value") ?: continue
                if (lineRef != RER_C_LINE_REF) continue

                val call = journey.optJSONObject("MonitoredCall") ?: continue
                if (call.optString("DepartureStatus").equals("cancelled", ignoreCase = true)) continue

                val destinationNames = readValues(journey.optJSONArray("DestinationName"))
                val directionNames = readValues(journey.optJSONArray("DirectionName"))
                val displayNames = readValues(call.optJSONArray("DestinationDisplay"))
                if ((destinationNames + directionNames + displayNames).any { direction ->
                        normalize(direction).contains(EXCLUDED_DIRECTION)
                    }) {
                    continue
                }

                val timeValue = call.optString("ExpectedDepartureTime")
                    .ifBlank { call.optString("AimedDepartureTime") }
                if (timeValue.isBlank()) continue
                val timeEpochMillis = parseTime(timeValue) ?: continue
                if (timeEpochMillis < nowEpochMillis) continue

                val destination = displayNames.firstOrNull()
                    ?: destinationNames.firstOrNull()
                    ?: directionNames.firstOrNull()
                    ?: FALLBACK_DESTINATION
                departures += Departure(timeEpochMillis, destination)
            }
        }

        return departures.minByOrNull { it.timeEpochMillis }
    }

    private fun readValues(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        return (0 until array.length()).mapNotNull { index ->
            when (val item = array.opt(index)) {
                is JSONObject -> item.optString("value").takeIf { it.isNotBlank() }
                is String -> item.takeIf { it.isNotBlank() }
                else -> null
            }
        }
    }

    private fun parseTime(value: String): Long? = try {
        OffsetDateTime.parse(value).toInstant().toEpochMilli()
    } catch (exception: DateTimeParseException) {
        null
    }

    internal fun normalize(value: String): String {
        val normalized = Normalizer.normalize(value, Normalizer.Form.NFD)
        return normalized.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .lowercase(Locale.ROOT)
    }
}
