package com.romainplot19.atome

import android.content.Context

class WidgetStateStore(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun setConfigured(configured: Boolean) {
        preferences.edit().putBoolean(KEY_CONFIGURED, configured).apply()
    }

    fun isConfigured(): Boolean = preferences.getBoolean(KEY_CONFIGURED, false)

    fun saveReading(reading: AtomeLiveReading) {
        preferences.edit()
            .putBoolean(KEY_CONFIGURED, true)
            .putBoolean(KEY_ERROR, false)
            .putString(KEY_POWER, reading.powerWatts.toString())
            .putString(KEY_SUBSCRIBED_POWER, reading.subscribedPowerWatts?.toString())
            .putBoolean(KEY_CONNECTED, reading.isConnected)
            .putLong(KEY_TIMESTAMP, System.currentTimeMillis())
            .apply()
    }

    fun saveError() {
        preferences.edit().putBoolean(KEY_ERROR, true).apply()
    }

    fun loadReading(): AtomeLiveReading? {
        val power = preferences.getString(KEY_POWER, null)?.toDoubleOrNull() ?: return null
        val subscribedPower = preferences.getString(KEY_SUBSCRIBED_POWER, null)?.toDoubleOrNull()
        return AtomeLiveReading(
            powerWatts = power,
            subscribedPowerWatts = subscribedPower,
            isConnected = preferences.getBoolean(KEY_CONNECTED, false)
        )
    }

    fun loadTimestamp(): Long = preferences.getLong(KEY_TIMESTAMP, 0L)

    fun hasError(): Boolean = preferences.getBoolean(KEY_ERROR, false)

    fun clear() {
        preferences.edit().clear().apply()
    }

    private companion object {
        const val PREFERENCES_NAME = "atome_widget_state"
        const val KEY_CONFIGURED = "configured"
        const val KEY_ERROR = "error"
        const val KEY_POWER = "power"
        const val KEY_SUBSCRIBED_POWER = "subscribed_power"
        const val KEY_CONNECTED = "connected"
        const val KEY_TIMESTAMP = "timestamp"
    }
}
