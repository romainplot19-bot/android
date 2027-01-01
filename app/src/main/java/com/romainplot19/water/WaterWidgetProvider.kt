package com.romainplot19.water

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.text.DateFormat
import java.util.Date
import java.util.Locale

class WaterWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { appWidgetId ->
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {
        fun updateWidgets(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(
                ComponentName(context, WaterWidgetProvider::class.java)
            )
            appWidgetIds.forEach { appWidgetId ->
                updateAppWidget(context, appWidgetManager, appWidgetId)
            }
        }

        private fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_water)
            val consumption = WaterConsumptionStore(context).consumption
            if (consumption == null) {
                views.setTextViewText(
                    R.id.widget_value,
                    context.getString(R.string.widget_value_empty)
                )
                views.setTextViewText(R.id.widget_unit, "")
                views.setTextViewText(
                    R.id.widget_timestamp,
                    context.getString(R.string.widget_waiting)
                )
            } else {
                views.setTextViewText(
                    R.id.widget_value,
                    String.format(Locale.getDefault(), "%.2f", consumption.value)
                )
                views.setTextViewText(R.id.widget_unit, consumption.unit)
                val formattedDate = DateFormat.getDateTimeInstance(
                    DateFormat.SHORT,
                    DateFormat.SHORT
                ).format(Date(consumption.timestamp))
                views.setTextViewText(
                    R.id.widget_timestamp,
                    context.getString(R.string.widget_updated, formattedDate)
                )
            }
            val openAppIntent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
