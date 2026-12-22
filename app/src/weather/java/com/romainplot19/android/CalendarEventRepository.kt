package com.romainplot19.android

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import java.util.concurrent.TimeUnit

class CalendarEventRepository {
    fun findNextEvent(context: Context): CalendarEvent? {
        if (context.checkSelfPermission(Manifest.permission.READ_CALENDAR) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return null
        }
        val now = System.currentTimeMillis()
        val start = now - TimeUnit.DAYS.toMillis(30)
        val end = now + TimeUnit.DAYS.toMillis(30)
        return try {
            CalendarContract.Instances.query(
                context.contentResolver,
                arrayOf(
                    CalendarContract.Events.TITLE,
                    CalendarContract.Instances.BEGIN,
                    CalendarContract.Instances.END
                ),
                start,
                end,
                "${CalendarContract.Instances.BEGIN} ASC"
            )?.use { cursor ->
                var nextEvent: CalendarEvent? = null
                while (cursor.moveToNext()) {
                    val endTime = cursor.getLong(
                        cursor.getColumnIndexOrThrow(CalendarContract.Instances.END)
                    )
                    if (endTime >= now) {
                        val title = cursor.getString(
                            cursor.getColumnIndexOrThrow(CalendarContract.Events.TITLE)
                        ) ?: ""
                        val startTime = cursor.getLong(
                            cursor.getColumnIndexOrThrow(CalendarContract.Instances.BEGIN)
                        )
                        nextEvent = CalendarEvent(title, startTime)
                        break
                    }
                }
                nextEvent
            }
        } catch (exception: SecurityException) {
            null
        }
    }
}
