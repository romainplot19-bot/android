package com.romainplot19.weatheragenda

import android.content.Context
import android.database.Cursor
import android.provider.CalendarContract

data class CalendarEvent(
    val title: String,
    val startEpochMillis: Long,
    val endEpochMillis: Long?,
    val allDay: Boolean
)

class CalendarRepository(private val context: Context) {
    fun nextEvent(): CalendarEvent? {
        val now = System.currentTimeMillis()
        return queryCalendarIds()
            .mapNotNull { calendarId -> queryNextEvent(calendarId, now) }
            .minByOrNull { it.startEpochMillis }
    }

    private fun queryCalendarIds(): List<Long> {
        val resolver = context.contentResolver
        val projection = arrayOf(CalendarContract.Calendars._ID)
        val cursor = resolver.query(
            CalendarContract.Calendars.CONTENT_URI,
            projection,
            null,
            null,
            null
        ) ?: return emptyList()
        try {
            val idColumn = cursor.getColumnIndexOrThrow(CalendarContract.Calendars._ID)
            val ids = mutableListOf<Long>()
            while (cursor.moveToNext()) {
                ids += cursor.getLong(idColumn)
            }
            return ids
        } finally {
            cursor.close()
        }
    }

    private fun queryNextEvent(calendarId: Long, now: Long): CalendarEvent? {
        val resolver = context.contentResolver
        val projection = arrayOf(
            CalendarContract.Events.TITLE,
            CalendarContract.Events.DTSTART,
            CalendarContract.Events.DTEND,
            CalendarContract.Events.ALL_DAY
        )
        val selection = "${CalendarContract.Events.CALENDAR_ID}=? AND (${CalendarContract.Events.DTEND}>=? OR ${CalendarContract.Events.DTEND} IS NULL)"
        val cursor = resolver.query(
            CalendarContract.Events.CONTENT_URI,
            projection,
            selection,
            arrayOf(calendarId.toString(), now.toString()),
            "${CalendarContract.Events.DTSTART} ASC"
        ) ?: return null
        try {
            val upcoming = mutableListOf<CalendarEvent>()
            while (cursor.moveToNext()) {
                val event = cursor.toCalendarEvent() ?: continue
                val end = event.endEpochMillis ?: event.startEpochMillis
                if (end >= now) {
                    upcoming += event
                }
            }
            return upcoming.minByOrNull { it.startEpochMillis }
        } finally {
            cursor.close()
        }
    }

    private fun Cursor.toCalendarEvent(): CalendarEvent? {
        val titleIndex = getColumnIndex(CalendarContract.Events.TITLE)
        val startIndex = getColumnIndex(CalendarContract.Events.DTSTART)
        if (titleIndex < 0 || startIndex < 0 || isNull(startIndex)) {
            return null
        }
        val title = getString(titleIndex)?.ifBlank { "Sans titre" } ?: "Sans titre"
        val start = getLong(startIndex)
        val endIndex = getColumnIndex(CalendarContract.Events.DTEND)
        val end = if (endIndex >= 0 && !isNull(endIndex)) {
            getLong(endIndex).takeIf { it > 0 }
        } else {
            null
        }
        val allDayIndex = getColumnIndex(CalendarContract.Events.ALL_DAY)
        val allDay = allDayIndex >= 0 && getInt(allDayIndex) == 1
        return CalendarEvent(
            title = title,
            startEpochMillis = start,
            endEpochMillis = end,
            allDay = allDay
        )
    }
}
