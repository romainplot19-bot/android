package com.romainplot19.android

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

object WidgetUpdater {
    fun showLoading(context: Context, appWidgetIds: IntArray) {
        update(
            context = context,
            appWidgetIds = appWidgetIds,
            city = WeatherPreferences.getCity(context),
            temperature = context.getString(R.string.temperature_placeholder),
            condition = context.getString(R.string.loading),
            wind = ""
        )
    }

    fun showError(context: Context) {
        update(
            context = context,
            appWidgetIds = allWidgetIds(context),
            city = WeatherPreferences.getCity(context),
            temperature = context.getString(R.string.temperature_placeholder),
            condition = context.getString(R.string.error),
            wind = ""
        )
    }

    fun showWeather(context: Context, weather: Weather) {
        update(
            context = context,
            appWidgetIds = allWidgetIds(context),
            city = weather.city,
            temperature = context.getString(
                R.string.temperature_format,
                weather.temperatureCelsius
            ),
            condition = WeatherCode.label(weather.weatherCode),
            wind = context.getString(R.string.wind_format, weather.windSpeedKmh)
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
        temperature: String,
        condition: String,
        wind: String
    ) {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        appWidgetIds.forEach { appWidgetId ->
            val views = RemoteViews(context.packageName, R.layout.weather_widget)
            views.setTextViewText(R.id.city_text, city)
            views.setTextViewText(R.id.temperature_text, temperature)
            views.setTextViewText(R.id.condition_text, condition)
            views.setTextViewText(R.id.wind_text, wind)
            views.setOnClickPendingIntent(
                R.id.refresh_button,
                refreshPendingIntent(context, appWidgetId)
            )
            appWidgetManager.updateAppWidget(appWidgetId, views)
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
