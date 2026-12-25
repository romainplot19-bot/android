package com.romainplot19.weatheragenda

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import android.widget.RemoteViews
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.round

class WidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateAll(context)
        WidgetUpdateWorker.enqueue(context)
    }

    override fun onDisabled(context: Context) {
        WidgetUpdateWorker.cancel(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            updateAll(context)
            WidgetUpdateWorker.enqueue(context)
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.romainplot19.weatheragenda.action.REFRESH"

        private val weatherPackages = listOf(
            "com.google.android.apps.weather",
            "com.sec.android.app.weather",
            "com.msn.weather",
            "com.accuweather.android"
        )

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, WidgetProvider::class.java)
            )
            val store = SettingsStore(context)
            for (id in ids) {
                manager.updateAppWidget(id, buildViews(context, store))
            }
        }

        private fun buildViews(context: Context, store: SettingsStore): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_weather_agenda)
            views.setTextViewText(
                R.id.widget_city,
                store.cityName ?: "Ville non configurée"
            )

            val temperature = store.weatherTemperature
            val weather = when {
                temperature != null -> {
                    val value = round(temperature.toDouble()).toInt()
                    "${store.weatherSymbol} $value° · ${store.weatherLabel}"
                }
                !store.weatherError.isNullOrBlank() -> store.weatherError
                else -> "Météo non configurée"
            }
            views.setTextViewText(R.id.widget_weather, weather)

            val event = when {
                !store.eventTitle.isNullOrBlank() -> {
                    val time = store.eventTime
                    if (time.isNullOrBlank()) store.eventTitle else "${store.eventTitle}\n$time"
                }
                !store.eventError.isNullOrBlank() -> store.eventError
                else -> "Aucun événement à venir"
            }
            views.setTextViewText(R.id.widget_event, event)

            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            val settingsClick = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                flags
            )
            views.setOnClickPendingIntent(R.id.widget_settings, settingsClick)

            val refreshClick = PendingIntent.getBroadcast(
                context,
                3,
                Intent(context, WidgetProvider::class.java).setAction(ACTION_REFRESH),
                flags
            )
            views.setOnClickPendingIntent(R.id.widget_refresh, refreshClick)

            val weatherClick = PendingIntent.getActivity(
                context,
                1,
                weatherIntent(context, store),
                flags
            )
            views.setOnClickPendingIntent(R.id.widget_city, weatherClick)
            views.setOnClickPendingIntent(R.id.widget_weather, weatherClick)

            val calendarClick = PendingIntent.getActivity(
                context,
                2,
                calendarIntent(context),
                flags
            )
            views.setOnClickPendingIntent(R.id.widget_event_label, calendarClick)
            views.setOnClickPendingIntent(R.id.widget_event, calendarClick)
            return views
        }

        private fun calendarIntent(context: Context): Intent {
            val packageManager = context.packageManager
            val googleCalendar = packageManager.getLaunchIntentForPackage("com.google.android.calendar")
            if (googleCalendar != null) {
                return googleCalendar
            }
            val genericCalendarApp = packageManager.getLaunchIntentForPackage("com.android.calendar")
            if (genericCalendarApp != null) {
                return genericCalendarApp
            }
            val timeUri = CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build()
            val calendarIntent = Intent(Intent.ACTION_VIEW, timeUri)
            return if (calendarIntent.resolveActivity(packageManager) != null) {
                calendarIntent
            } else {
                Intent(context, MainActivity::class.java)
            }
        }

        private fun weatherIntent(context: Context, store: SettingsStore): Intent {
            val packageManager = context.packageManager
            val weatherPackage = findWeatherPackage(context)
            if (weatherPackage != null) {
                val launchIntent = packageManager.getLaunchIntentForPackage(weatherPackage)
                if (launchIntent != null) {
                    return launchIntent
                }
            }
            val location = if (store.hasLocation) {
                "${store.latitude},${store.longitude}"
            } else {
                store.cityName.orEmpty()
            }
            val query = URLEncoder.encode("météo $location", Charsets.UTF_8.name())
            val browserIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://www.google.com/search?q=$query")
            )
            return if (browserIntent.resolveActivity(packageManager) != null) {
                browserIntent
            } else {
                Intent(context, MainActivity::class.java)
            }
        }

        private fun findWeatherPackage(context: Context): String? {
            val packageManager = context.packageManager
            for (packageName in weatherPackages) {
                if (packageManager.getLaunchIntentForPackage(packageName) != null) {
                    return packageName
                }
            }
            val weatherApp = packageManager.getInstalledApplications(0).firstOrNull { app ->
                if (app.packageName == context.packageName) {
                    return@firstOrNull false
                }
                val label = packageManager.getApplicationLabel(app).toString().lowercase(Locale.ROOT)
                label.contains("weather") || label.contains("météo") || label.contains("meteo")
            }
            val packageName = weatherApp?.packageName ?: return null
            return if (packageManager.getLaunchIntentForPackage(packageName) != null) {
                packageName
            } else {
                null
            }
        }
    }
}
