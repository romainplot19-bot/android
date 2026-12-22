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
        val end = now + TimeUnit.DAYS.toMillis(30)
        return try {
            CalendarContract.Instances.query(
                context.contentResolver,
                arrayOf(
                    CalendarContract.Events.TITLE,
                    CalendarContract.Instances.BEGIN
                ),
                now,
                end,
                "${CalendarContract.Instances.BEGIN} ASC"
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val title = cursor.getString(
                        cursor.getColumnIndexOrThrow(CalendarContract.Events.TITLE)
                    ) ?: ""
                    val startTime = cursor.getLong(
                        cursor.getColumnIndexOrThrow(CalendarContract.Instances.BEGIN)
                    )
                    CalendarEvent(title, startTime)
                } else {
                    null
                }
            }
        } catch (exception: SecurityException) {
            null
        }
    }
}
