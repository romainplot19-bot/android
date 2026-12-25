package com.romainplot19.rerc.widget

import org.json.JSONObject
import java.text.Normalizer
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

object RerCScheduleParser {
    private const val RER_C_KEY = "rerC"
    private const val LINE_L_KEY = "lineL"
    private const val MORNING_KEY = "morning"
    private const val OTHER_KEY = "other"
    private const val DEFAULT_SAINT_CHERON = "Saint-Chéron"
    private const val DEFAULT_MITTERRAND = "Bibliothèque François Mitterrand"
    private const val DEFAULT_SAINT_LAZARE = "Gare Saint-Lazare"
    private const val DEFAULT_BECON = "Gare de Bécon-les-Bruyères"
    private const val DOURDAN = "dourdan"
    private const val SAINT_LAZARE = "saint lazare"
    private const val DIRECTION_PARIS = "paris"
    private const val DIRECTION_DOURDAN = "dourdan"
    private const val DIRECTION_ALL_EXCEPT_SAINT_LAZARE = "all_except_saint_lazare"
    private const val DIRECTION_SAINT_LAZARE = "saint_lazare"
    private val PARIS_ZONE: ZoneId = ZoneId.of("Europe/Paris")

    fun parse(json: String, nowEpochMillis: Long): WidgetSelections {
        val root = JSONObject(json)
        val useMorning = isMorningWindow(nowEpochMillis)
        val periodKey = if (useMorning) MORNING_KEY else OTHER_KEY
        val rerC = parseSchedule(
            schedule = root.optJSONObject(RER_C_KEY)?.optJSONObject(periodKey),
            defaultStation = if (useMorning) DEFAULT_SAINT_CHERON else DEFAULT_MITTERRAND,
            nowEpochMillis = nowEpochMillis,
            direction = if (useMorning) DIRECTION_PARIS else DIRECTION_DOURDAN
        )
        val lineL = parseSchedule(
            schedule = root.optJSONObject(LINE_L_KEY)?.optJSONObject(periodKey),
            defaultStation = if (useMorning) DEFAULT_SAINT_LAZARE else DEFAULT_BECON,
            nowEpochMillis = nowEpochMillis,
            direction = if (useMorning) {
                DIRECTION_ALL_EXCEPT_SAINT_LAZARE
            } else {
                DIRECTION_SAINT_LAZARE
            }
        )
        return WidgetSelections(rerC, lineL)
    }

    private fun parseSchedule(
        schedule: JSONObject?,
        defaultStation: String,
        nowEpochMillis: Long,
        direction: String
    ): ScheduleSelection {
        val station = schedule?.optString("station")?.takeIf { it.isNotBlank() } ?: defaultStation
        val departures = schedule?.optJSONArray("departures")
        var next: Departure? = null

        if (departures != null) {
            for (index in 0 until departures.length()) {
                val item = departures.optJSONObject(index) ?: continue
                val timeEpochMillis = item.optLong("timeEpochMillis", 0L)
                if (timeEpochMillis <= 0L || timeEpochMillis < nowEpochMillis) continue

                val destination = item.optString("destination")
                if (destination.isBlank() || !matchesDirection(destination, direction)) continue

                val departure = Departure(timeEpochMillis, destination)
                if (next == null || departure.timeEpochMillis < next.timeEpochMillis) {
                    next = departure
                }
            }
        }

        return ScheduleSelection(station, next)
    }

    private fun matchesDirection(destination: String, direction: String): Boolean {
        val normalized = normalize(destination)
        return when (direction) {
            DIRECTION_PARIS -> !normalized.contains(DOURDAN)
            DIRECTION_DOURDAN -> normalized.contains(DOURDAN)
            DIRECTION_ALL_EXCEPT_SAINT_LAZARE -> !normalized.contains(SAINT_LAZARE)
            DIRECTION_SAINT_LAZARE -> normalized.contains(SAINT_LAZARE)
            else -> true
        }
    }

    private fun isMorningWindow(nowEpochMillis: Long): Boolean {
        val local = Instant.ofEpochMilli(nowEpochMillis).atZone(PARIS_ZONE)
        val minutes = local.hour * 60 + local.minute
        return minutes >= 5 * 60 && minutes < 10 * 60
    }

    private fun normalize(value: String): String {
        val normalized = Normalizer.normalize(value, Normalizer.Form.NFD)
        return normalized.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .lowercase(Locale.ROOT)
            .replace('-', ' ')
            .replace(Regex("\\s+"), " ")
    }
}
