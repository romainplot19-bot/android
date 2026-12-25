package com.romainplot19.rerc.widget

import android.content.Context

object ApiKeyStore {
    private const val PREFERENCES_NAME = "rer_c_settings"
    private const val KEY_API_KEY = "idfm_api_key"

    fun get(context: Context): String =
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
            .getString(KEY_API_KEY, "")
            ?.trim()
            .orEmpty()

    fun set(context: Context, apiKey: String) {
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_API_KEY, apiKey.trim())
            .apply()
    }
}
