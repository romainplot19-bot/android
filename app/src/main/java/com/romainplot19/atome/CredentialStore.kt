package com.romainplot19.atome

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class CredentialStore(context: Context) {
    private val preferences = EncryptedSharedPreferences.create(
        context,
        PREFERENCES_NAME,
        MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun save(credentials: AtomeCredentials) {
        preferences.edit()
            .putString(KEY_USERNAME, credentials.username)
            .putString(KEY_PASSWORD, credentials.password)
            .putString(KEY_USER_ID, credentials.userId)
            .putString(KEY_ACCOUNT_ID, credentials.accountId)
            .apply()
    }

    fun load(): AtomeCredentials? {
        val username = preferences.getString(KEY_USERNAME, null) ?: return null
        val password = preferences.getString(KEY_PASSWORD, null) ?: return null
        val userId = preferences.getString(KEY_USER_ID, null) ?: return null
        val accountId = preferences.getString(KEY_ACCOUNT_ID, null) ?: return null
        return AtomeCredentials(username, password, userId, accountId)
    }

    fun clear() {
        preferences.edit().clear().apply()
    }

    private companion object {
        const val PREFERENCES_NAME = "atome_credentials"
        const val KEY_USERNAME = "username"
        const val KEY_PASSWORD = "password"
        const val KEY_USER_ID = "user_id"
        const val KEY_ACCOUNT_ID = "account_id"
    }
}
