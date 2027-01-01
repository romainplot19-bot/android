package com.romainplot19.linky

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class ConsoCredentialStore(context: Context) {
    private val preferences = EncryptedSharedPreferences.create(
        context,
        PREFERENCES_NAME,
        MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun save(credentials: ConsoCredentials) {
        preferences.edit()
            .putString(KEY_TOKEN, credentials.token)
            .putString(KEY_POINT_ID, credentials.pointId)
            .apply()
    }

    fun load(): ConsoCredentials? {
        val token = preferences.getString(KEY_TOKEN, null) ?: return null
        val pointId = preferences.getString(KEY_POINT_ID, null) ?: return null
        return ConsoCredentials(token = token, pointId = pointId)
    }

    fun clear() {
        preferences.edit().clear().apply()
    }

    private companion object {
        const val PREFERENCES_NAME = "conso_credentials"
        const val KEY_TOKEN = "token"
        const val KEY_POINT_ID = "point_id"
    }
}
