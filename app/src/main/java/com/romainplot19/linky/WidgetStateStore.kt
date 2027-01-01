package com.romainplot19.linky

import android.content.Context
import java.time.LocalDateTime
import java.time.format.DateTimeParseException

class WidgetStateStore(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun setConfigured(configured: Boolean) {
        preferences.edit().putBoolean(KEY_CONFIGURED, configured).apply()
    }

    fun isConfigured(): Boolean = preferences.getBoolean(KEY_CONFIGURED, false)

    fun saveReading(reading: ConsoPowerPoint) {
        preferences.edit()
            .putBoolean(KEY_CONFIGURED, true)
            .putBoolean(KEY_ERROR, false)
            .putString(KEY_POWER, reading.averagePowerWatts.toString())
            .putString(KEY_TIMESTAMP, reading.timestamp.toString())
            .apply()
    }

    fun saveError() {
        preferences.edit().putBoolean(KEY_ERROR, true).apply()
    }

    fun loadReading(): ConsoPowerPoint? {
        val power = preferences.getString(KEY_POWER, null)?.toDoubleOrNull() ?: return null
        val timestamp = preferences.getString(KEY_TIMESTAMP, null) ?: return null
        return try {
            ConsoPowerPoint(
                timestamp = LocalDateTime.parse(timestamp),
                averagePowerWatts = power
            )
        } catch (error: DateTimeParseException) {
            null
        }
    }

    fun hasError(): Boolean = preferences.getBoolean(KEY_ERROR, false)

    fun clear() {
        preferences.edit().clear().apply()
    }

    private companion object {
        const val PREFERENCES_NAME = "linky_widget_state"
        const val KEY_CONFIGURED = "configured"
        const val KEY_ERROR = "error"
        const val KEY_POWER = "power"
        const val KEY_TIMESTAMP = "timestamp"
    }
}
