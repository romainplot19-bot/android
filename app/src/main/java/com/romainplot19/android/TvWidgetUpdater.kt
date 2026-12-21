package com.romainplot19.android

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

object TvWidgetUpdater {
    fun showLoading(context: Context, appWidgetIds: IntArray) {
        update(context, appWidgetIds, R.string.tv_loading)
    }

    fun showError(context: Context) {
        update(context, allWidgetIds(context), R.string.tv_error)
    }

    fun showSchedule(context: Context) {
        update(context, allWidgetIds(context), R.string.tv_no_program)
    }

    private fun allWidgetIds(context: Context): IntArray {
        val componentName = ComponentName(context, TvAppWidgetProvider::class.java)
        return AppWidgetManager.getInstance(context).getAppWidgetIds(componentName)
    }

    private fun update(
        context: Context,
        appWidgetIds: IntArray,
        emptyMessage: Int
    ) {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        appWidgetIds.forEach { appWidgetId ->
            val views = RemoteViews(context.packageName, R.layout.tv_widget)
            views.setRemoteAdapter(
                R.id.tv_list,
                Intent(context, TvRemoteViewsService::class.java)
            )
            views.setEmptyView(R.id.tv_list, R.id.tv_empty)
            views.setTextViewText(R.id.tv_empty, context.getString(emptyMessage))
            views.setOnClickPendingIntent(
                R.id.tv_refresh_button,
                refreshPendingIntent(context, appWidgetId)
            )
            appWidgetManager.updateAppWidget(appWidgetId, views)
            appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.tv_list)
        }
    }

    private fun refreshPendingIntent(context: Context, appWidgetId: Int): PendingIntent {
        val intent = Intent(context, TvAppWidgetProvider::class.java).apply {
            action = TvAppWidgetProvider.ACTION_REFRESH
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
