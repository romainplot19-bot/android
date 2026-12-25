package com.romainplot19.rerc.widget

import org.json.JSONObject
import java.text.Normalizer
import java.util.Locale

object RerCScheduleParser {
    private const val EXCLUDED_DIRECTION = "dourdan"
    private const val FALLBACK_DESTINATION = "Paris / Invalides"

    fun parse(json: String, nowEpochMillis: Long): Departure? {
        val root = JSONObject(json)
        val departures = root.optJSONArray("departures") ?: return null
        var next: Departure? = null

        for (index in 0 until departures.length()) {
            val item = departures.optJSONObject(index) ?: continue
            val timeEpochMillis = item.optLong("timeEpochMillis", 0L)
            if (timeEpochMillis <= 0L || timeEpochMillis < nowEpochMillis) continue

            val destination = item.optString("destination")
                .ifBlank { FALLBACK_DESTINATION }
            if (normalize(destination).contains(EXCLUDED_DIRECTION)) continue

            val departure = Departure(timeEpochMillis, destination)
            if (next == null || departure.timeEpochMillis < next.timeEpochMillis) {
                next = departure
            }
        }

        return next
    }

    private fun normalize(value: String): String {
        val normalized = Normalizer.normalize(value, Normalizer.Form.NFD)
        return normalized.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .lowercase(Locale.ROOT)
    }
}
