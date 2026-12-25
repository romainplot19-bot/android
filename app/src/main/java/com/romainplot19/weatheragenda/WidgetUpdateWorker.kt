package com.romainplot19.weatheragenda

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.google.android.gms.auth.UserRecoverableAuthException
import com.google.api.client.googleapis.extensions.android.gms.auth.UserRecoverableAuthIOException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit

class WidgetUpdateWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val store = SettingsStore(applicationContext)
        if (store.hasLocation) {
            try {
                val weather = WeatherRepository().currentWeather(store.latitude, store.longitude)
                store.saveWeather(weather.temperatureC.toFloat(), weather.label, weather.symbol)
            } catch (exception: Exception) {
                store.saveWeatherError("Météo indisponible")
            }
        } else {
            store.saveWeatherError("Choisissez une ville dans l’application")
        }

        val accountName = store.accountName
        if (accountName.isNullOrBlank()) {
            store.saveEventError("Connectez Google Agenda dans l’application")
        } else {
            try {
                val event = CalendarRepository(applicationContext).nextEvent(accountName)
                if (event == null) {
                    store.saveEvent(null, null)
                } else {
                    store.saveEvent(event.title, formatEventTime(event))
                }
            } catch (exception: UserRecoverableAuthException) {
                store.saveEventError("Autorisation Google requise")
            } catch (exception: UserRecoverableAuthIOException) {
                store.saveEventError("Autorisation Google requise")
            } catch (exception: Exception) {
                store.saveEventError("Agenda indisponible")
            }
        }

        WidgetProvider.updateAll(applicationContext)
        return Result.success()
    }

    private fun formatEventTime(event: CalendarEvent): String {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        if (event.allDay) {
            val date = Instant.ofEpochMilli(event.startEpochMillis)
                .atZone(ZoneOffset.UTC)
                .toLocalDate()
            val day = when (date) {
                today -> "Aujourd’hui"
                today.plusDays(1) -> "Demain"
                else -> date.format(DateTimeFormatter.ofPattern("d MMM", Locale.FRENCH))
            }
            return "$day · Journée"
        }
        val start = Instant.ofEpochMilli(event.startEpochMillis).atZone(zone)
        val day = when (start.toLocalDate()) {
            today -> "Aujourd’hui"
            today.plusDays(1) -> "Demain"
            else -> start.format(DateTimeFormatter.ofPattern("d MMM", Locale.FRENCH))
        }
        val time = start.format(DateTimeFormatter.ofPattern("HH:mm", Locale.FRENCH))
        return "$day · $time"
    }

    companion object {
        private const val IMMEDIATE_WORK = "widget_immediate_update"
        private const val PERIODIC_WORK = "widget_periodic_update"

        fun enqueue(context: Context) {
            val workManager = WorkManager.getInstance(context)
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            workManager.enqueueUniquePeriodicWork(
                PERIODIC_WORK,
                ExistingPeriodicWorkPolicy.UPDATE,
                PeriodicWorkRequestBuilder<WidgetUpdateWorker>(30, TimeUnit.MINUTES)
                    .setConstraints(constraints)
                    .build()
            )
            workManager.enqueueUniqueWork(
                IMMEDIATE_WORK,
                ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<WidgetUpdateWorker>()
                    .setConstraints(constraints)
                    .build()
            )
        }

        fun cancel(context: Context) {
            val workManager = WorkManager.getInstance(context)
            workManager.cancelUniqueWork(IMMEDIATE_WORK)
            workManager.cancelUniqueWork(PERIODIC_WORK)
        }
    }
}
