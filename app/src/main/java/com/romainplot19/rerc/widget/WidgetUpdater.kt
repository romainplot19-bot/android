package com.romainplot19.rerc.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.text.format.DateFormat
import android.widget.RemoteViews
import java.util.Date

object WidgetUpdater {
    fun showLoading(context: Context, appWidgetIds: IntArray) {
        update(
            context = context,
            appWidgetIds = appWidgetIds,
            time = context.getString(R.string.time_placeholder),
            destination = context.getString(R.string.loading),
            station = null
        )
    }

    fun showMessage(context: Context, message: String, station: String? = null) {
        update(
            context = context,
            appWidgetIds = allWidgetIds(context),
            time = context.getString(R.string.time_placeholder),
            destination = message,
            station = station
        )
    }

    fun showDeparture(context: Context, station: String, departure: Departure) {
        val time = DateFormat.getTimeFormat(context).format(Date(departure.timeEpochMillis))
        val destination = context.getString(R.string.destination_format, departure.destination)
        update(
            context = context,
            appWidgetIds = allWidgetIds(context),
            time = time,
            destination = destination,
            station = station
        )
    }

    private fun allWidgetIds(context: Context): IntArray {
        val componentName = ComponentName(context, RerCAppWidgetProvider::class.java)
        return AppWidgetManager.getInstance(context).getAppWidgetIds(componentName)
    }

    private fun update(
        context: Context,
        appWidgetIds: IntArray,
        time: String,
        destination: String,
        station: String?
    ) {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        appWidgetIds.forEach { appWidgetId ->
            val views = RemoteViews(context.packageName, R.layout.rer_c_widget)
            val title = station?.let { context.getString(R.string.widget_title_format, it) }
                ?: context.getString(R.string.widget_title)
            views.setTextViewText(R.id.widget_title, title)
            views.setTextViewText(R.id.departure_time, time)
            views.setTextViewText(R.id.destination, destination)
            views.setOnClickPendingIntent(
                R.id.refresh_icon,
                refreshPendingIntent(context, appWidgetId)
            )
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    private fun refreshPendingIntent(context: Context, appWidgetId: Int): PendingIntent {
        val intent = Intent(context, RerCAppWidgetProvider::class.java).apply {
            action = RerCAppWidgetProvider.ACTION_REFRESH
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
