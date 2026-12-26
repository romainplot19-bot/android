package com.romainplot19.weatheragenda

import android.content.Context
import android.database.Cursor
import android.provider.CalendarContract
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class CalendarEvent(
    val title: String,
    val startEpochMillis: Long,
    val endEpochMillis: Long?,
    val allDay: Boolean
)

class CalendarRepository(private val context: Context) {
    fun nextEvent(): CalendarEvent? {
        val now = System.currentTimeMillis()
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val startOfToday = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = now + 365L * 24 * 60 * 60 * 1000
        val rangeUri = CalendarContract.Instances.CONTENT_URI.buildUpon()
            .appendPath(startOfToday.toString())
            .appendPath(end.toString())
            .build()
        val projection = arrayOf(
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY
        )
        val cursor = context.contentResolver.query(
            rangeUri,
            projection,
            null,
            null,
            "${CalendarContract.Instances.BEGIN} ASC"
        ) ?: return null
        try {
            val upcoming = mutableListOf<CalendarEvent>()
            while (cursor.moveToNext()) {
                val event = cursor.toCalendarEvent() ?: continue
                val startDate = Instant.ofEpochMilli(event.startEpochMillis)
                    .atZone(zone)
                    .toLocalDate()
                val include = if (event.allDay) {
                    val endDate = event.endEpochMillis?.let {
                        Instant.ofEpochMilli(it).atZone(zone).toLocalDate()
                    } ?: startDate
                    !startDate.isBefore(today) || endDate.isAfter(today)
                } else {
                    !startDate.isBefore(today) ||
                        (event.endEpochMillis ?: event.startEpochMillis) >= now
                }
                if (include) {
                    upcoming += event
                }
            }
            return upcoming.minByOrNull { it.startEpochMillis }
        } finally {
            cursor.close()
        }
    }

    private fun Cursor.toCalendarEvent(): CalendarEvent? {
        val titleIndex = getColumnIndex(CalendarContract.Instances.TITLE)
        val startIndex = getColumnIndex(CalendarContract.Instances.BEGIN)
        if (titleIndex < 0 || startIndex < 0 || isNull(startIndex)) {
            return null
        }
        val title = getString(titleIndex)?.ifBlank { "Sans titre" } ?: "Sans titre"
        val start = getLong(startIndex)
        val endIndex = getColumnIndex(CalendarContract.Instances.END)
        val end = if (endIndex >= 0 && !isNull(endIndex)) {
            getLong(endIndex).takeIf { it > 0 }
        } else {
            null
        }
        val allDayIndex = getColumnIndex(CalendarContract.Instances.ALL_DAY)
        val allDay = allDayIndex >= 0 && getInt(allDayIndex) == 1
        return CalendarEvent(
            title = title,
            startEpochMillis = start,
            endEpochMillis = end,
            allDay = allDay
        )
    }
}
