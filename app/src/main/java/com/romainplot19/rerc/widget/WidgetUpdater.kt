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
        showMessage(context, appWidgetIds, context.getString(R.string.loading))
    }

    fun showError(context: Context) {
        showMessage(
            context,
            allWidgetIds(context),
            context.getString(R.string.error_data)
        )
    }

    fun showSelections(context: Context, selections: WidgetSelections) {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        allWidgetIds(context).forEach { appWidgetId ->
            val views = RemoteViews(context.packageName, R.layout.rer_c_widget)
            setSelection(
                views = views,
                context = context,
                titleId = R.id.rer_c_title,
                timeId = R.id.rer_c_time,
                destinationId = R.id.rer_c_destination,
                titleFormatRes = R.string.rer_c_title_format,
                selection = selections.rerC
            )
            setSelection(
                views = views,
                context = context,
                titleId = R.id.line_l_title,
                timeId = R.id.line_l_time,
                destinationId = R.id.line_l_destination,
                titleFormatRes = R.string.line_l_title_format,
                selection = selections.lineL
            )
            views.setOnClickPendingIntent(
                R.id.refresh_icon,
                refreshPendingIntent(context, appWidgetId)
            )
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    private fun setSelection(
        views: RemoteViews,
        context: Context,
        titleId: Int,
        timeId: Int,
        destinationId: Int,
        titleFormatRes: Int,
        selection: ScheduleSelection
    ) {
        views.setTextViewText(titleId, context.getString(titleFormatRes, selection.station))
        val departure = selection.departure
        if (departure == null) {
            views.setTextViewText(timeId, context.getString(R.string.time_placeholder))
            views.setTextViewText(destinationId, context.getString(R.string.no_departure))
        } else {
            val time = DateFormat.getTimeFormat(context).format(Date(departure.timeEpochMillis))
            views.setTextViewText(timeId, time)
            views.setTextViewText(
                destinationId,
                context.getString(R.string.destination_format, departure.destination)
            )
        }
    }

    private fun showMessage(context: Context, appWidgetIds: IntArray, message: String) {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        appWidgetIds.forEach { appWidgetId ->
            val views = RemoteViews(context.packageName, R.layout.rer_c_widget)
            views.setTextViewText(R.id.rer_c_title, context.getString(R.string.rer_c_title))
            views.setTextViewText(R.id.line_l_title, context.getString(R.string.line_l_title))
            views.setTextViewText(R.id.rer_c_time, context.getString(R.string.time_placeholder))
            views.setTextViewText(R.id.line_l_time, context.getString(R.string.time_placeholder))
            views.setTextViewText(R.id.rer_c_destination, message)
            views.setTextViewText(R.id.line_l_destination, message)
            views.setOnClickPendingIntent(
                R.id.refresh_icon,
                refreshPendingIntent(context, appWidgetId)
            )
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    private fun allWidgetIds(context: Context): IntArray {
        val componentName = ComponentName(context, RerCAppWidgetProvider::class.java)
        return AppWidgetManager.getInstance(context).getAppWidgetIds(componentName)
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
