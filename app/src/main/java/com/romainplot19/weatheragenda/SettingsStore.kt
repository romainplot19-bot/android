package com.romainplot19.weatheragenda

import android.content.Context

class SettingsStore(context: Context) {
    private val preferences = context.getSharedPreferences("widget_settings", Context.MODE_PRIVATE)

    var cityName: String?
        get() = preferences.getString(KEY_CITY_NAME, null)
        set(value) = preferences.edit().putString(KEY_CITY_NAME, value).apply()

    var latitude: Double
        get() = preferences.getFloat(KEY_LATITUDE, 0f).toDouble()
        set(value) = preferences.edit().putFloat(KEY_LATITUDE, value.toFloat()).apply()

    var longitude: Double
        get() = preferences.getFloat(KEY_LONGITUDE, 0f).toDouble()
        set(value) = preferences.edit().putFloat(KEY_LONGITUDE, value.toFloat()).apply()

    var hasLocation: Boolean
        get() = preferences.getBoolean(KEY_HAS_LOCATION, false)
        set(value) = preferences.edit().putBoolean(KEY_HAS_LOCATION, value).apply()

    var calendarEnabled: Boolean
        get() = preferences.getBoolean(KEY_CALENDAR_ENABLED, false)
        set(value) = preferences.edit().putBoolean(KEY_CALENDAR_ENABLED, value).apply()

    val weatherTemperature: Float?
        get() = if (preferences.contains(KEY_WEATHER_TEMPERATURE)) {
            preferences.getFloat(KEY_WEATHER_TEMPERATURE, 0f)
        } else {
            null
        }

    val weatherLabel: String?
        get() = preferences.getString(KEY_WEATHER_LABEL, null)

    val weatherSymbol: String?
        get() = preferences.getString(KEY_WEATHER_SYMBOL, null)

    val weatherError: String?
        get() = preferences.getString(KEY_WEATHER_ERROR, null)

    val eventTitle: String?
        get() = preferences.getString(KEY_EVENT_TITLE, null)

    val eventTime: String?
        get() = preferences.getString(KEY_EVENT_TIME, null)

    val eventError: String?
        get() = preferences.getString(KEY_EVENT_ERROR, null)

    fun saveLocation(latitude: Double, longitude: Double, cityName: String) {
        preferences.edit()
            .putBoolean(KEY_HAS_LOCATION, true)
            .putFloat(KEY_LATITUDE, latitude.toFloat())
            .putFloat(KEY_LONGITUDE, longitude.toFloat())
            .putString(KEY_CITY_NAME, cityName)
            .remove(KEY_WEATHER_TEMPERATURE)
            .remove(KEY_WEATHER_LABEL)
            .remove(KEY_WEATHER_SYMBOL)
            .remove(KEY_WEATHER_ERROR)
            .apply()
    }

    fun saveWeather(temperatureC: Float, label: String, symbol: String) {
        preferences.edit()
            .putFloat(KEY_WEATHER_TEMPERATURE, temperatureC)
            .putString(KEY_WEATHER_LABEL, label)
            .putString(KEY_WEATHER_SYMBOL, symbol)
            .remove(KEY_WEATHER_ERROR)
            .apply()
    }

    fun saveWeatherError(error: String) {
        preferences.edit()
            .putString(KEY_WEATHER_ERROR, error)
            .remove(KEY_WEATHER_TEMPERATURE)
            .remove(KEY_WEATHER_LABEL)
            .remove(KEY_WEATHER_SYMBOL)
            .apply()
    }

    fun saveEvent(title: String?, time: String?) {
        preferences.edit()
            .putString(KEY_EVENT_TITLE, title)
            .putString(KEY_EVENT_TIME, time)
            .remove(KEY_EVENT_ERROR)
            .apply()
    }

    fun saveEventError(error: String) {
        preferences.edit()
            .putString(KEY_EVENT_ERROR, error)
            .remove(KEY_EVENT_TITLE)
            .remove(KEY_EVENT_TIME)
            .apply()
    }

    private companion object {
        const val KEY_CITY_NAME = "city_name"
        const val KEY_LATITUDE = "latitude"
        const val KEY_LONGITUDE = "longitude"
        const val KEY_HAS_LOCATION = "has_location"
        const val KEY_CALENDAR_ENABLED = "calendar_enabled"
        const val KEY_WEATHER_TEMPERATURE = "weather_temperature"
        const val KEY_WEATHER_LABEL = "weather_label"
        const val KEY_WEATHER_SYMBOL = "weather_symbol"
        const val KEY_WEATHER_ERROR = "weather_error"
        const val KEY_EVENT_TITLE = "event_title"
        const val KEY_EVENT_TIME = "event_time"
        const val KEY_EVENT_ERROR = "event_error"
    }
}
