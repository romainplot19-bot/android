package com.romainplot19.systemwidget

import android.app.ActivityManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Environment
import android.os.StatFs
import android.util.Log
import android.widget.RemoteViews
import java.io.File
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.URL
import java.util.Locale
import java.util.concurrent.Executors

class SystemWidgetProvider : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != AppWidgetManager.ACTION_APPWIDGET_UPDATE) {
            super.onReceive(context, intent)
            return
        }

        val appContext = context.applicationContext
        val appWidgetManager = AppWidgetManager.getInstance(appContext)
        val appWidgetIds = intent.getIntArrayExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS)
            ?: appWidgetManager.getAppWidgetIds(
                ComponentName(appContext, SystemWidgetProvider::class.java)
            )
        val pendingResult = goAsync()

        executor.execute {
            try {
                updateWidgets(appContext, appWidgetManager, appWidgetIds)
            } catch (e: Exception) {
                Log.e("SystemWidgetProvider", "Unable to update widget", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun updateWidgets(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val availableRam = formatBytes(getAvailableRam(context))
        val availableStorage = formatBytes(getAvailableStorage())
        val cpuTemperature = getCpuTemperature()?.let(::formatTemperature)
            ?: context.getString(R.string.unavailable)
        val localIp = getLocalIpAddress() ?: context.getString(R.string.unavailable)
        val publicIp = getPublicIpAddress() ?: context.getString(R.string.unavailable)

        for (appWidgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.system_widget)
            views.setTextViewText(R.id.ram_value, availableRam)
            views.setTextViewText(R.id.storage_value, availableStorage)
            views.setTextViewText(R.id.cpu_temperature_value, cpuTemperature)
            views.setTextViewText(R.id.local_ip_value, localIp)
            views.setTextViewText(R.id.public_ip_value, publicIp)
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

    private fun getCpuTemperature(): Float? {
        val zones = File("/sys/class/thermal").listFiles()
            ?.filter { it.name.startsWith("thermal_zone") }
            ?.sortedBy { it.name }
            .orEmpty()

        for (zone in zones) {
            val type = File(zone, "type").readTextIfExists()?.lowercase().orEmpty()
            if (!type.contains("cpu") && !type.contains("soc") &&
                !type.contains("core") && !type.contains("package") &&
                !type.contains("die")
            ) {
                continue
            }

            val rawTemperature = File(zone, "temp").readTextIfExists()?.toFloatOrNull()
                ?: continue
            val celsius = if (rawTemperature > 1000.0f) {
                rawTemperature / 1000.0f
            } else {
                rawTemperature
            }
            if (celsius in 1.0f..150.0f) return celsius
        }

        return null
    }

    private fun File.readTextIfExists(): String? {
        return try {
            if (isFile) readText().trim() else null
        } catch (e: Exception) {
            null
        }
    }

    private fun getLocalIpAddress(): String? {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
            while (interfaces.hasMoreElements()) {
                val networkInterface = interfaces.nextElement()
                if (!networkInterface.isUp || networkInterface.isLoopback) continue

                val addresses = networkInterface.inetAddresses
                while (addresses.hasMoreElements()) {
                    val address = addresses.nextElement()
                    if (address is Inet4Address &&
                        !address.isLoopbackAddress &&
                        !address.isLinkLocalAddress
                    ) {
                        return address.hostAddress
                    }
                }
            }
            null
        } catch (e: Exception) {
            null
        }
    }

    private fun getPublicIpAddress(): String? {
        return try {
            val connection = URL(PUBLIC_IP_URL).openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = 5000
                connection.readTimeout = 5000
                connection.requestMethod = "GET"
                val response = connection.inputStream.bufferedReader().use {
                    it.readText().trim()
                }
                response.takeIf(::isIpAddress)
            } finally {
                connection.disconnect()
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun isIpAddress(value: String): Boolean {
        if (value.isEmpty() || value.length > 64) return false

        if (value.contains(':')) {
            return value.count { it == ':' } >= 2 &&
                value.all {
                    it.isDigit() || it == ':' || it in 'a'..'f' || it in 'A'..'F'
                }
        }

        val parts = value.split('.')
        return parts.size == 4 && parts.all { part ->
            part.isNotEmpty() &&
                part.length <= 3 &&
                part.all { it.isDigit() } &&
                part.toIntOrNull()?.let { it in 0..255 } == true
        }
    }

    companion object {
        private val executor = Executors.newSingleThreadExecutor()
        private const val PUBLIC_IP_URL = "https://api.ipify.org?format=text"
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

internal fun formatTemperature(celsius: Float): String {
    return String.format(Locale.getDefault(), "%.1f °C", celsius.toDouble())
}
