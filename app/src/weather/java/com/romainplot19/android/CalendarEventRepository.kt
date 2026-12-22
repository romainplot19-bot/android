package com.romainplot19.android

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import java.util.Calendar
import java.util.concurrent.TimeUnit

class CalendarEventRepository {
    fun findNextEvent(context: Context): CalendarEvent? {
        if (context.checkSelfPermission(Manifest.permission.READ_CALENDAR) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return null
        }
        val now = System.currentTimeMillis()
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val startOfToday = calendar.timeInMillis
        calendar.add(Calendar.DAY_OF_YEAR, 1)
        val endOfToday = calendar.timeInMillis
        val event = runCatching {
            queryEvents(context, now, startOfToday)
        }.getOrNull()
        val instance = runCatching {
            queryInstances(context, now, startOfToday, endOfToday)
        }.getOrNull()
        return listOfNotNull(event, instance).minByOrNull { it.startTime }
    }

    private fun queryEvents(
        context: Context,
        now: Long,
        startOfToday: Long
    ): CalendarEvent? {
        val selection = "${CalendarContract.Events.DTSTART} >= ? OR " +
            "${CalendarContract.Events.DTEND} >= ? OR " +
            "(${CalendarContract.Events.ALL_DAY} = 1 AND " +
            "${CalendarContract.Events.DTSTART} >= ?)"
        val selectionArgs = arrayOf(
            now.toString(),
            now.toString(),
            startOfToday.toString()
        )
        return context.contentResolver.query(
            CalendarContract.Events.CONTENT_URI,
            arrayOf(
                CalendarContract.Events.TITLE,
                CalendarContract.Events.DTSTART,
                CalendarContract.Events.DTEND,
                CalendarContract.Events.ALL_DAY
            ),
            selection,
            selectionArgs,
            "${CalendarContract.Events.DTSTART} ASC"
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val title = cursor.getString(
                    cursor.getColumnIndexOrThrow(CalendarContract.Events.TITLE)
                ) ?: ""
                val startTime = cursor.getLong(
                    cursor.getColumnIndexOrThrow(CalendarContract.Events.DTSTART)
                )
                CalendarEvent(title, startTime)
            } else {
                null
            }
        }
    }

    private fun queryInstances(
        context: Context,
        now: Long,
        startOfToday: Long,
        endOfToday: Long
    ): CalendarEvent? {
        val start = now - TimeUnit.DAYS.toMillis(30)
        val end = now + TimeUnit.DAYS.toMillis(30)
        return CalendarContract.Instances.query(
            context.contentResolver,
            arrayOf(
                CalendarContract.Events.TITLE,
                CalendarContract.Instances.BEGIN,
                CalendarContract.Instances.END,
                CalendarContract.Events.ALL_DAY
            ),
            start,
            end,
            "${CalendarContract.Instances.BEGIN} ASC"
        )?.use { cursor ->
            var nextEvent: CalendarEvent? = null
            while (cursor.moveToNext()) {
                val startTime = cursor.getLong(
                    cursor.getColumnIndexOrThrow(CalendarContract.Instances.BEGIN)
                )
                val endTime = cursor.getLong(
                    cursor.getColumnIndexOrThrow(CalendarContract.Instances.END)
                )
                val isAllDay = cursor.getInt(
                    cursor.getColumnIndexOrThrow(CalendarContract.Events.ALL_DAY)
                ) == 1
                val isToday = startTime >= startOfToday && startTime < endOfToday
                if (startTime >= now || endTime >= now || (isAllDay && isToday)) {
                    val title = cursor.getString(
                        cursor.getColumnIndexOrThrow(CalendarContract.Events.TITLE)
                    ) ?: ""
                    nextEvent = CalendarEvent(title, startTime)
                    break
                }
            }
            nextEvent
        }
    }
}
