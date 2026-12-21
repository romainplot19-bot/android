package com.romainplot19.android

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.text.format.DateFormat
import android.widget.RemoteViews
import java.util.Date

object TvWidgetUpdater {
    private val channelNameIds = intArrayOf(
        R.id.tv_channel_1_name,
        R.id.tv_channel_2_name,
        R.id.tv_channel_3_name,
        R.id.tv_channel_4_name
    )
    private val currentProgramIds = intArrayOf(
        R.id.tv_channel_1_current,
        R.id.tv_channel_2_current,
        R.id.tv_channel_3_current,
        R.id.tv_channel_4_current
    )
    private val nextProgramIds = intArrayOf(
        R.id.tv_channel_1_next,
        R.id.tv_channel_2_next,
        R.id.tv_channel_3_next,
        R.id.tv_channel_4_next
    )

    fun showLoading(context: Context, appWidgetIds: IntArray) {
        update(
            context = context,
            appWidgetIds = appWidgetIds,
            schedule = null,
            message = context.getString(R.string.tv_loading)
        )
    }

    fun showError(context: Context) {
        update(
            context = context,
            appWidgetIds = allWidgetIds(context),
            schedule = null,
            message = context.getString(R.string.tv_error)
        )
    }

    fun showSchedule(context: Context, schedule: List<TvChannelSchedule>) {
        update(
            context = context,
            appWidgetIds = allWidgetIds(context),
            schedule = schedule,
            message = null
        )
    }

    private fun allWidgetIds(context: Context): IntArray {
        val componentName = ComponentName(context, TvAppWidgetProvider::class.java)
        return AppWidgetManager.getInstance(context).getAppWidgetIds(componentName)
    }

    private fun update(
        context: Context,
        appWidgetIds: IntArray,
        schedule: List<TvChannelSchedule>?,
        message: String?
    ) {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        appWidgetIds.forEach { appWidgetId ->
            val views = RemoteViews(context.packageName, R.layout.tv_widget)
            channelNameIds.indices.forEach { index ->
                val channelSchedule = schedule?.getOrNull(index)
                views.setTextViewText(
                    channelNameIds[index],
                    channelSchedule?.channelName
                        ?: TvChannels.defaults.getOrNull(index)?.name
                        ?: context.getString(R.string.tv_channel_placeholder)
                )
                if (message != null) {
                    views.setTextViewText(currentProgramIds[index], message)
                    views.setTextViewText(nextProgramIds[index], "")
                } else {
                    views.setTextViewText(
                        currentProgramIds[index],
                        formatCurrentProgram(context, channelSchedule?.current)
                    )
                    views.setTextViewText(
                        nextProgramIds[index],
                        formatNextProgram(context, channelSchedule?.next)
                    )
                }
            }
            views.setOnClickPendingIntent(
                R.id.tv_refresh_button,
                refreshPendingIntent(context, appWidgetId)
            )
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    private fun formatCurrentProgram(context: Context, program: TvProgram?): String {
        if (program == null) {
            return context.getString(R.string.tv_no_program)
        }
        val time = DateFormat.getTimeFormat(context).format(Date(program.startTime))
        val title = program.title + program.subtitle?.let { " — $it" }.orEmpty()
        return context.getString(R.string.tv_current_format, time, title)
    }

    private fun formatNextProgram(context: Context, program: TvProgram?): String {
        if (program == null) {
            return ""
        }
        val time = DateFormat.getTimeFormat(context).format(Date(program.startTime))
        val title = program.title + program.subtitle?.let { " — $it" }.orEmpty()
        return context.getString(R.string.tv_next_format, time, title)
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
