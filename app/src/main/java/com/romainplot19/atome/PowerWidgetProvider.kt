package com.romainplot19.atome

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.text.DateFormat
import java.util.Date

class PowerWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        AtomeRefreshWorker.schedule(context)
        updateAll(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            AtomeRefreshWorker.refreshNow(context)
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.romainplot19.atome.action.REFRESH"

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val widgetIds = manager.getAppWidgetIds(
                ComponentName(context, PowerWidgetProvider::class.java)
            )
            if (widgetIds.isEmpty()) return
            val stateStore = WidgetStateStore(context)
            widgetIds.forEach { widgetId ->
                manager.updateAppWidget(widgetId, buildViews(context, widgetId, stateStore))
            }
        }

        private fun buildViews(
            context: Context,
            widgetId: Int,
            stateStore: WidgetStateStore
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_power)
            val openIntent = Intent(context, MainActivity::class.java)
            val openPendingIntent = PendingIntent.getActivity(
                context,
                0,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPendingIntent)
            val refreshIntent = Intent(context, PowerWidgetProvider::class.java)
                .setAction(ACTION_REFRESH)
            val refreshPendingIntent = PendingIntent.getBroadcast(
                context,
                widgetId,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_refresh, refreshPendingIntent)
            when {
                !stateStore.isConfigured() -> {
                    views.setTextViewText(
                        R.id.widget_power,
                        context.getString(R.string.power_unconfigured)
                    )
                    views.setTextViewText(R.id.widget_status, "")
                }
                stateStore.hasError() -> {
                    views.setTextViewText(
                        R.id.widget_power,
                        context.getString(R.string.power_error)
                    )
                    views.setTextViewText(R.id.widget_status, "")
                }
                else -> {
                    val reading = stateStore.loadReading()
                    if (reading == null) {
                        views.setTextViewText(
                            R.id.widget_power,
                            context.getString(R.string.power_loading)
                        )
                        views.setTextViewText(R.id.widget_status, "")
                    } else {
                        showReading(views, context, stateStore, reading)
                    }
                }
            }
            return views
        }

        private fun showReading(
            views: RemoteViews,
            context: Context,
            stateStore: WidgetStateStore,
            reading: AtomeLiveReading
        ) {
            views.setTextViewText(
                R.id.widget_power,
                PowerFormatter.formatWatts(reading.powerWatts)
            )
            val status = StringBuilder()
            status.append(
                if (reading.isConnected) {
                    context.getString(R.string.power_connected)
                } else {
                    context.getString(R.string.power_disconnected)
                }
            )
            reading.subscribedPowerWatts?.let {
                status.append('\n')
                status.append(
                    context.getString(
                        R.string.power_subscribed,
                        PowerFormatter.formatWatts(it)
                    )
                )
            }
            val timestamp = stateStore.loadTimestamp()
            if (timestamp > 0) {
                status.append('\n')
                status.append(
                    context.getString(
                        R.string.last_updated,
                        DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(timestamp))
                    )
                )
            }
            views.setTextViewText(R.id.widget_status, status.toString())
        }
    }
}
