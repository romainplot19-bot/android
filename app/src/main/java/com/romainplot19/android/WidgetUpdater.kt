package com.romainplot19.android

import android.Manifest
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.text.format.DateFormat
import android.widget.RemoteViews
import java.util.Calendar
import java.util.Date

object WidgetUpdater {
    private val hourTimeIds = intArrayOf(
        R.id.hour_1_time,
        R.id.hour_2_time,
        R.id.hour_3_time,
        R.id.hour_4_time
    )
    private val hourIconIds = intArrayOf(
        R.id.hour_1_icon,
        R.id.hour_2_icon,
        R.id.hour_3_icon,
        R.id.hour_4_icon
    )
    private val hourTemperatureIds = intArrayOf(
        R.id.hour_1_temperature,
        R.id.hour_2_temperature,
        R.id.hour_3_temperature,
        R.id.hour_4_temperature
    )

    fun showLoading(context: Context, appWidgetIds: IntArray) {
        update(
            context = context,
            appWidgetIds = appWidgetIds,
            city = WeatherPreferences.getCity(context),
            condition = context.getString(R.string.loading),
            weather = null
        )
    }

    fun showError(context: Context) {
        update(
            context = context,
            appWidgetIds = allWidgetIds(context),
            city = WeatherPreferences.getCity(context),
            condition = context.getString(R.string.error),
            weather = null
        )
    }

    fun showWeather(context: Context, weather: Weather, nextEvent: CalendarEvent?) {
        update(
            context = context,
            appWidgetIds = allWidgetIds(context),
            city = weather.city,
            condition = WeatherCode.label(weather.weatherCode),
            weather = weather,
            nextEvent = nextEvent
        )
    }

    private fun allWidgetIds(context: Context): IntArray {
        val componentName = ComponentName(context, WeatherAppWidgetProvider::class.java)
        return AppWidgetManager.getInstance(context).getAppWidgetIds(componentName)
    }

    private fun update(
        context: Context,
        appWidgetIds: IntArray,
        city: String,
        condition: String,
        weather: Weather?,
        nextEvent: CalendarEvent? = null
    ) {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val (nextEventTitle, nextEventTime) = if (weather == null) {
            Pair("", "")
        } else if (context.checkSelfPermission(Manifest.permission.READ_CALENDAR) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            Pair(context.getString(R.string.calendar_permission_required), "")
        } else if (nextEvent != null) {
            Pair(
                nextEvent.title.ifBlank { context.getString(R.string.untitled_event) },
                formatEventTime(context, nextEvent.startTime)
            )
        } else {
            Pair(context.getString(R.string.no_event), "")
        }
        appWidgetIds.forEach { appWidgetId ->
            val views = RemoteViews(context.packageName, R.layout.weather_widget)
            views.setTextViewText(R.id.city_text, city)
            views.setTextViewText(
                R.id.temperature_text,
                weather?.let {
                    context.getString(R.string.temperature_format, it.temperatureCelsius)
                } ?: context.getString(R.string.temperature_placeholder)
            )
            views.setTextViewText(
                R.id.condition_icon_text,
                weather?.let { WeatherCode.emoji(it.weatherCode) }
                    ?: context.getString(R.string.weather_icon_placeholder)
            )
            views.setTextViewText(R.id.condition_text, condition)
            views.setTextViewText(
                R.id.high_low_text,
                weather?.let {
                    context.getString(
                        R.string.high_low_format,
                        it.highCelsius,
                        it.lowCelsius
                    )
                } ?: ""
            )
            views.setTextViewText(
                R.id.wind_text,
                weather?.let {
                    context.getString(R.string.wind_format, it.windSpeedKmh)
                } ?: ""
            )
            views.setTextViewText(R.id.next_event_title, nextEventTitle)
            views.setTextViewText(R.id.next_event_time, nextEventTime)
            hourTimeIds.indices.forEach { index ->
                val hour = weather?.hourly?.getOrNull(index)
                views.setTextViewText(
                    hourTimeIds[index],
                    hour?.timeLabel ?: context.getString(R.string.hour_placeholder)
                )
                views.setTextViewText(
                    hourIconIds[index],
                    hour?.let { WeatherCode.emoji(it.weatherCode) } ?: ""
                )
                views.setTextViewText(
                    hourTemperatureIds[index],
                    hour?.let {
                        context.getString(R.string.temperature_format, it.temperatureCelsius)
                    } ?: context.getString(R.string.temperature_placeholder)
                )
            }
            views.setOnClickPendingIntent(
                R.id.refresh_button,
                refreshPendingIntent(context, appWidgetId)
            )
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    private fun formatEventTime(context: Context, startTime: Long): String {
        val date = Date(startTime)
        val time = DateFormat.getTimeFormat(context).format(date)
        val now = Calendar.getInstance()
        val event = Calendar.getInstance().apply { timeInMillis = startTime }
        return if (
            now.get(Calendar.YEAR) == event.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) == event.get(Calendar.DAY_OF_YEAR)
        ) {
            time
        } else {
            "${DateFormat.getMediumDateFormat(context).format(date)} · $time"
        }
    }

    private fun refreshPendingIntent(context: Context, appWidgetId: Int): PendingIntent {
        val intent = Intent(context, WeatherAppWidgetProvider::class.java).apply {
            action = WeatherAppWidgetProvider.ACTION_REFRESH
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(appWidgetId))
        }
        return PendingIntent.getBroadcast(
            context,
            appWidgetId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
