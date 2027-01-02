package com.romainplot19.systemwidget

import android.Manifest
import android.app.ActivityManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.location.LocationManager
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.telephony.TelephonyManager
import android.util.Log
import android.widget.RemoteViews
import java.io.File
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.URL
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.roundToInt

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
        val memoryInfo = getMemoryInfo(context)
        val statFs = getStorageStats()
        val batteryLevel = getBatteryLevel(context)
        val cpuTemperature = getCpuTemperature()?.let(::formatTemperature)
            ?: context.getString(R.string.unavailable)
        val localIp = getLocalIpAddress() ?: context.getString(R.string.unavailable)
        val publicIp = getPublicIpAddress() ?: context.getString(R.string.unavailable)
        val network = getNetworkName(context)
        val unavailable = context.getString(R.string.unavailable)
        val batteryText = batteryLevel?.let { "$it %" } ?: unavailable

        for (appWidgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.system_widget)
            views.setTextViewText(R.id.ram_value, formatBytes(memoryInfo.availMem))
            views.setProgressBar(
                R.id.ram_progress,
                100,
                availablePercent(memoryInfo.totalMem, memoryInfo.availMem),
                false
            )
            views.setTextViewText(R.id.storage_value, formatBytes(statFs.availableBytes))
            views.setProgressBar(
                R.id.storage_progress,
                100,
                availablePercent(statFs.totalBytes, statFs.availableBytes),
                false
            )
            views.setTextViewText(R.id.battery_value, batteryText)
            views.setProgressBar(R.id.battery_progress, 100, batteryLevel ?: 0, false)
            views.setTextViewText(R.id.cpu_temperature_value, cpuTemperature)
            views.setTextViewText(R.id.local_ip_value, localIp)
            views.setTextViewText(R.id.public_ip_value, publicIp)
            views.setTextViewText(R.id.network_value, network)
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
        if (!hasLocationPermission(context)) {
            return PendingIntent.getActivity(
                context,
                appWidgetId,
                Intent(context, LocationPermissionActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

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

    private fun getMemoryInfo(context: Context): ActivityManager.MemoryInfo {
        val activityManager =
            context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memoryInfo)
        return memoryInfo
    }

    private fun getStorageStats(): StatFs {
        return StatFs(Environment.getDataDirectory().absolutePath)
    }

    private fun getBatteryLevel(context: Context): Int? {
        val batteryManager =
            context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val level = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        return level.takeIf { it in 0..100 }
    }

    private fun getNetworkName(context: Context): String {
        val connectivityManager =
            context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivityManager.activeNetwork
            ?: return context.getString(R.string.network_offline)
        val capabilities = connectivityManager.getNetworkCapabilities(network)
            ?: return context.getString(R.string.network_offline)

        return when {
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ->
                getWifiName(context, capabilities)
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ->
                getMobileNetworkName(context)
            else -> context.getString(R.string.unavailable)
        }
    }

    private fun hasLocationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return true
        if (!isLocationEnabled(context)) return false
        val foregroundGranted = context.checkSelfPermission(
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val backgroundGranted = context.checkSelfPermission(
            Manifest.permission.ACCESS_BACKGROUND_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return foregroundGranted && backgroundGranted
    }

    private fun isLocationEnabled(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return true
        val locationManager =
            context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        return locationManager.isLocationEnabled
    }

    @Suppress("DEPRECATION")
    private fun getWifiName(context: Context, capabilities: NetworkCapabilities): String {
        if (!isLocationEnabled(context)) {
            return context.getString(R.string.location_required)
        }
        if (!hasLocationPermission(context)) {
            return context.getString(R.string.wifi_permission_required)
        }

        val transportSsid = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                (capabilities.getTransportInfo() as? WifiInfo)?.ssid
            }.getOrNull()
        } else {
            null
        }
        val transportName = transportSsid?.trim('"').orEmpty()
        if (transportName.isNotBlank() && transportName != "<unknown ssid>") {
            return transportName
        }

        val fallbackSsid = runCatching {
            val wifiManager = context.getSystemService(Context.WIFI_SERVICE) as WifiManager
            wifiManager.connectionInfo.ssid
        }.getOrNull()?.trim('"').orEmpty()
        return if (fallbackSsid.isBlank() || fallbackSsid == "<unknown ssid>") {
            context.getString(R.string.network_wifi)
        } else {
            fallbackSsid
        }
    }

    private fun getMobileNetworkName(context: Context): String {
        val telephonyManager =
            context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
        val operatorName = telephonyManager.networkOperatorName.orEmpty().ifBlank {
            telephonyManager.simOperatorName.orEmpty()
        }
        return operatorName.ifBlank { context.getString(R.string.network_mobile) }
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

internal fun availablePercent(total: Long, available: Long): Int {
    if (total <= 0L) return 0
    return (available.toDouble() / total.toDouble() * 100.0)
        .roundToInt()
        .coerceIn(0, 100)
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
