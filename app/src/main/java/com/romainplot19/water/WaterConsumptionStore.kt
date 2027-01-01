package com.romainplot19.water

import android.content.Context

class WaterConsumptionStore(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    val consumption: WaterConsumption?
        get() {
            val value = preferences.getString(KEY_CONSUMPTION_VALUE, null)?.toDoubleOrNull()
                ?: return null
            val timestamp = preferences.getLong(KEY_CONSUMPTION_TIMESTAMP, 0L)
            val unit = preferences.getString(KEY_CONSUMPTION_UNIT, null)
            return WaterConsumption.from(value, unit, timestamp)
        }

    var httpShortcutsDeepLink: String?
        get() = preferences.getString(KEY_HTTP_SHORTCUTS_DEEP_LINK, null)
        set(value) {
            preferences.edit().putString(KEY_HTTP_SHORTCUTS_DEEP_LINK, value).apply()
        }

    fun save(consumption: WaterConsumption) {
        preferences.edit()
            .putString(KEY_CONSUMPTION_VALUE, consumption.value.toString())
            .putString(KEY_CONSUMPTION_UNIT, consumption.unit)
            .putLong(KEY_CONSUMPTION_TIMESTAMP, consumption.timestamp)
            .apply()
    }

    private companion object {
        const val PREFERENCES_NAME = "water_consumption"
        const val KEY_CONSUMPTION_VALUE = "consumption_value"
        const val KEY_CONSUMPTION_UNIT = "consumption_unit"
        const val KEY_CONSUMPTION_TIMESTAMP = "consumption_timestamp"
        const val KEY_HTTP_SHORTCUTS_DEEP_LINK = "http_shortcuts_deep_link"
    }
}
