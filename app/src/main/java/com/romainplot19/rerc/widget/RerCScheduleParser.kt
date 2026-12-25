package com.romainplot19.rerc.widget

import org.json.JSONObject
import java.text.Normalizer
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

object RerCScheduleParser {
    private const val SAINT_CHERON_KEY = "saintCheron"
    private const val MITTERRAND_KEY = "francoisMitterrand"
    private const val DEFAULT_SAINT_CHERON = "Saint-Chéron"
    private const val DEFAULT_MITTERRAND = "Bibliothèque François Mitterrand"
    private const val DOURDAN = "dourdan"
    private const val FALLBACK_DESTINATION = "Paris / Invalides"
    private val PARIS_ZONE: ZoneId = ZoneId.of("Europe/Paris")

    fun parse(json: String, nowEpochMillis: Long): ScheduleSelection {
        val root = JSONObject(json)
        val useSaintCheron = isSaintCheronWindow(nowEpochMillis)
        val key = if (useSaintCheron) SAINT_CHERON_KEY else MITTERRAND_KEY
        val defaultStation = if (useSaintCheron) DEFAULT_SAINT_CHERON else DEFAULT_MITTERRAND
        val schedule = root.optJSONObject(key)
        val station = schedule?.optString("station")?.takeIf { it.isNotBlank() } ?: defaultStation
        val departures = schedule?.optJSONArray("departures")
        var next: Departure? = null

        if (departures != null) {
            for (index in 0 until departures.length()) {
                val item = departures.optJSONObject(index) ?: continue
                val timeEpochMillis = item.optLong("timeEpochMillis", 0L)
                if (timeEpochMillis <= 0L || timeEpochMillis < nowEpochMillis) continue

                val destination = item.optString("destination")
                    .ifBlank { FALLBACK_DESTINATION }
                val isDourdan = normalize(destination).contains(DOURDAN)
                if (useSaintCheron && isDourdan) continue
                if (!useSaintCheron && !isDourdan) continue

                val departure = Departure(timeEpochMillis, destination)
                if (next == null || departure.timeEpochMillis < next.timeEpochMillis) {
                    next = departure
                }
            }
        }

        return ScheduleSelection(station, next)
    }

    private fun isSaintCheronWindow(nowEpochMillis: Long): Boolean {
        val local = Instant.ofEpochMilli(nowEpochMillis).atZone(PARIS_ZONE)
        val minutes = local.hour * 60 + local.minute
        return minutes >= 5 * 60 && minutes < 10 * 60
    }

    private fun normalize(value: String): String {
        val normalized = Normalizer.normalize(value, Normalizer.Form.NFD)
        return normalized.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .lowercase(Locale.ROOT)
    }
}
