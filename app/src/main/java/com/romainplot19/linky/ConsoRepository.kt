package com.romainplot19.linky

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ConsoRepository(context: Context) {
    private val applicationContext = context.applicationContext
    private val credentialStore = ConsoCredentialStore(applicationContext)

    suspend fun fetchLatestReading(): ConsoPowerPoint {
        val credentials = credentialStore.load()
            ?: throw ConsoAuthenticationException("Conso API credentials are not configured")
        return withContext(Dispatchers.IO) {
            ConsoApiClient(credentials).fetchLatestReading()
        }
    }
}
