package com.romainplot19.weatheragenda

import android.content.ContentValues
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

    fun repairSync(): Int {
        val resolver = context.contentResolver
        val ids = mutableListOf<Long>()
        resolver.query(
            CalendarContract.Calendars.CONTENT_URI,
            arrayOf(
                CalendarContract.Calendars._ID,
                CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
                CalendarContract.Calendars.ACCOUNT_NAME,
                CalendarContract.Calendars.VISIBLE,
                CalendarContract.Calendars.SYNC_EVENTS
            ),
            null,
            null,
            null
        )?.use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow(CalendarContract.Calendars._ID)
            val nameIndex = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME)
            val accountIndex = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.ACCOUNT_NAME)
            val visibleIndex = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.VISIBLE)
            val syncIndex = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.SYNC_EVENTS)
            while (cursor.moveToNext()) {
                val name = cursor.getString(nameIndex)
                val account = cursor.getString(accountIndex)
                val isPrimary = !name.isNullOrBlank() && name == account
                val needsRepair = cursor.getInt(visibleIndex) == 0 || cursor.getInt(syncIndex) == 0
                if (isPrimary && needsRepair) {
                    ids += cursor.getLong(idIndex)
                }
            }
        }
        var repaired = 0
        for (id in ids) {
            val values = ContentValues().apply {
                put(CalendarContract.Calendars.VISIBLE, 1)
                put(CalendarContract.Calendars.SYNC_EVENTS, 1)
            }
            val uri = CalendarContract.Calendars.CONTENT_URI.buildUpon()
                .appendPath(id.toString())
                .build()
            repaired += resolver.update(uri, values, null, null)
        }
        return repaired
    }

    fun diagnostic(): String {
        val resolver = context.contentResolver
        val calendars = mutableListOf<String>()
        resolver.query(
            CalendarContract.Calendars.CONTENT_URI,
            arrayOf(
                CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
                CalendarContract.Calendars.ACCOUNT_NAME,
                CalendarContract.Calendars.VISIBLE,
                CalendarContract.Calendars.SYNC_EVENTS
            ),
            null,
            null,
            null
        )?.use { cursor ->
            val nameIndex = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME)
            val accountIndex = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.ACCOUNT_NAME)
            val visibleIndex = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.VISIBLE)
            val syncIndex = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.SYNC_EVENTS)
            while (cursor.moveToNext()) {
                val name = cursor.getString(nameIndex) ?: "?"
                val account = cursor.getString(accountIndex) ?: "?"
                calendars += "$name ($account, visible=${cursor.getInt(visibleIndex)}, sync=${cursor.getInt(syncIndex)})"
            }
        }
        val zone = ZoneId.systemDefault()
        val now = System.currentTimeMillis()
        val start = LocalDate.now(zone).minusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val end = now + 30L * 24 * 60 * 60 * 1000
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon()
            .appendPath(start.toString())
            .appendPath(end.toString())
            .build()
        val events = mutableListOf<String>()
        resolver.query(
            uri,
            arrayOf(CalendarContract.Instances.TITLE, CalendarContract.Instances.BEGIN),
            null,
            null,
            "${CalendarContract.Instances.BEGIN} ASC"
        )?.use { cursor ->
            val titleIndex = cursor.getColumnIndexOrThrow(CalendarContract.Instances.TITLE)
            val beginIndex = cursor.getColumnIndexOrThrow(CalendarContract.Instances.BEGIN)
            var count = 0
            while (cursor.moveToNext() && count < 10) {
                val title = cursor.getString(titleIndex) ?: "Sans titre"
                val begin = cursor.getLong(beginIndex)
                val date = Instant.ofEpochMilli(begin).atZone(zone).toLocalDate()
                events += "$title ($date)"
                count++
            }
        }
        return "Calendriers : ${calendars.joinToString(" | ")}\nÉvénements : ${events.joinToString(" | ")}"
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
