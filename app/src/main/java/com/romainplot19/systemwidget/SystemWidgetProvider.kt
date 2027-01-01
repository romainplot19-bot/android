package com.romainplot19.systemwidget

import android.app.ActivityManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Environment
import android.os.StatFs
import android.widget.RemoteViews
import java.util.Locale

class SystemWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val availableRam = getAvailableRam(context)
        val availableStorage = getAvailableStorage()

        for (appWidgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.system_widget)
            views.setTextViewText(R.id.ram_value, formatBytes(availableRam))
            views.setTextViewText(R.id.storage_value, formatBytes(availableStorage))
            views.setOnClickPendingIntent(
                R.id.refresh_button,
                createRefreshPendingIntent(context, appWidgetId)
            )
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    private fun createRefreshPendingIntent(
        context: Context,
        appWidgetId: Int
    ): PendingIntent {
        val intent = Intent(context, SystemWidgetProvider::class.java).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(appWidgetId))
        }
        return PendingIntent.getBroadcast(
            context,
            appWidgetId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun getAvailableRam(context: Context): Long {
        val activityManager =
            context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memoryInfo)
        return memoryInfo.availMem
    }

    private fun getAvailableStorage(): Long {
        val statFs = StatFs(Environment.getDataDirectory().absolutePath)
        return statFs.availableBytes
    }
}

internal fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 o"

    val units = arrayOf("o", "Ko", "Mo", "Go", "To")
    var value = bytes.toDouble()
    var unitIndex = 0

    while (value >= 1024.0 && unitIndex < units.lastIndex) {
        value /= 1024.0
        unitIndex++
    }

    val formattedValue = if (unitIndex == 0) {
        bytes.toString()
    } else {
        String.format(Locale.getDefault(), "%.1f", value)
    }

    return "$formattedValue ${units[unitIndex]}"
}
