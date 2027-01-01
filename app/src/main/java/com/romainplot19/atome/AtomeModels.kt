package com.romainplot19.atome

data class AtomeCredentials(
    val username: String,
    val password: String,
    val userId: String,
    val accountId: String
)

data class AtomeLiveReading(
    val powerWatts: Double,
    val subscribedPowerWatts: Double?,
    val isConnected: Boolean
)

open class AtomeException(message: String, cause: Throwable? = null) : Exception(message, cause)

class AtomeAuthenticationException(message: String) : AtomeException(message)

class AtomeNetworkException(message: String, cause: Throwable) : AtomeException(message, cause)

class AtomeResponseException(message: String) : AtomeException(message)
