package com.romainplot19.android

import android.content.Context

data class CachedIndex(
    val rawJson: String,
    val timestamp: Long
)

class IndexCache(context: Context) {
    private val preferences = context.getSharedPreferences("market_indices_cache", Context.MODE_PRIVATE)

    fun get(spec: IndexSpec): CachedIndex? {
        val rawJson = preferences.getString(key(spec), null) ?: return null
        return CachedIndex(rawJson, preferences.getLong(timestampKey(spec), 0L))
    }

    fun put(spec: IndexSpec, rawJson: String) {
        preferences.edit()
            .putString(key(spec), rawJson)
            .putLong(timestampKey(spec), System.currentTimeMillis())
            .apply()
    }

    private fun key(spec: IndexSpec) = "quote_${spec.key}"

    private fun timestampKey(spec: IndexSpec) = "timestamp_${spec.key}"
}
