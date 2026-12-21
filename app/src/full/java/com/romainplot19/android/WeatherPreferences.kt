package com.romainplot19.android

import android.content.Context

object WeatherPreferences {
    private const val PREFERENCES_NAME = "weather_preferences"
    private const val KEY_CITY = "city"

    fun getCity(context: Context): String {
        val defaultCity = context.getString(R.string.default_city)
        return context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CITY, defaultCity)
            ?.takeIf { it.isNotBlank() }
            ?: defaultCity
    }

    fun setCity(context: Context, city: String) {
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CITY, city)
            .apply()
    }
}
