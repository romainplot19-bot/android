package com.romainplot19.android

import android.content.Context

object TvScheduleCache {
    private const val PREFERENCES_NAME = "tv_schedule"
    private const val KEY_JSON = "json"

    fun save(context: Context, json: String) {
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_JSON, json)
            .apply()
    }

    fun load(context: Context): String? {
        return context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
            .getString(KEY_JSON, null)
    }
}
