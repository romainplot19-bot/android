package com.romainplot19.atome

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AtomeRepository(context: Context) {
    private val applicationContext = context.applicationContext
    private val credentialStore = CredentialStore(applicationContext)

    suspend fun fetchLiveReading(): AtomeLiveReading {
        val credentials = credentialStore.load()
            ?: throw AtomeAuthenticationException("Atome credentials are not configured")
        return withContext(Dispatchers.IO) {
            AtomeApiClient(credentials).fetchLiveReading()
        }
    }
}
