package com.romainplot19.weatheragenda

import android.content.Context
import com.google.api.client.extensions.android.http.AndroidHttp
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential
import com.google.api.client.googleapis.json.GoogleJsonResponseException
import com.google.api.client.json.gson.GsonFactory
import com.google.api.client.util.ExponentialBackOff
import com.google.api.client.util.DateTime
import com.google.api.services.calendar.Calendar
import com.google.api.services.calendar.CalendarScopes
import com.google.api.services.calendar.model.Event as GoogleEvent
import java.util.Collections

data class CalendarEvent(
    val title: String,
    val startEpochMillis: Long,
    val endEpochMillis: Long?,
    val allDay: Boolean
)

class CalendarRepository(private val context: Context) {
    fun nextEvent(accountName: String): CalendarEvent? {
        val credential = GoogleAccountCredential.usingOAuth2(
            context,
            Collections.singletonList(CalendarScopes.CALENDAR_READONLY)
        )
            .setBackOff(ExponentialBackOff())
            .setSelectedAccountName(accountName)
        val service = Calendar.Builder(
            AndroidHttp.newCompatibleTransport(),
            GsonFactory.getDefaultInstance(),
            credential
        )
            .setApplicationName("Meteo Agenda Widget")
            .build()
        val nowMillis = System.currentTimeMillis()
        val entries = service.calendarList().list()
            .setMaxResults(100)
            .execute()
            .getItems()
            .orEmpty()
        val selected = entries.filter { it.getSelected() != false || it.getPrimary() == true }
        val calendars = (if (selected.isEmpty()) entries else selected).take(20)
        val upcoming = mutableListOf<CalendarEvent>()

        for (calendar in calendars) {
            val calendarId = calendar.getId() ?: continue
            try {
                val events = service.events().list(calendarId)
                    .setTimeMin(DateTime(nowMillis))
                    .setMaxResults(10)
                    .setSingleEvents(true)
                    .setOrderBy("startTime")
                    .execute()
                    .getItems()
                    .orEmpty()
                upcoming += events.mapNotNull { it.toCalendarEvent() }
            } catch (exception: GoogleJsonResponseException) {
                if (exception.statusCode != 404 && exception.statusCode != 403) {
                    throw exception
                }
            }
        }

        return upcoming
            .filter { (it.endEpochMillis ?: it.startEpochMillis) >= nowMillis }
            .minByOrNull { it.startEpochMillis }
    }

    private fun GoogleEvent.toCalendarEvent(): CalendarEvent? {
        val start = getStart() ?: return null
        val startDateTime = start.getDateTime()
        val startDate = start.getDate()
        if (startDateTime == null && startDate == null) {
            return null
        }
        val end = getEnd()
        val endDateTime = end?.getDateTime()
        val endDate = end?.getDate()
        val endEpochMillis = when {
            endDateTime != null -> endDateTime.value
            endDate != null -> endDate.value
            else -> null
        }
        return CalendarEvent(
            title = getSummary()?.ifBlank { "Sans titre" } ?: "Sans titre",
            startEpochMillis = startDateTime?.value ?: startDate?.value ?: return null,
            endEpochMillis = endEpochMillis,
            allDay = startDateTime == null
        )
    }
}
