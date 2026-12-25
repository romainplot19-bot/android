package com.romainplot19.weatheragenda

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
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

    companion object {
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

            val intent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
            return views
        }
    }
}
