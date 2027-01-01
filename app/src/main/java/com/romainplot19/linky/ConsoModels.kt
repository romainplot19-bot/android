package com.romainplot19.linky

import java.time.LocalDateTime

data class ConsoCredentials(
    val token: String,
    val pointId: String
)

data class ConsoPowerPoint(
    val timestamp: LocalDateTime,
    val averagePowerWatts: Double
)

data class ConsoLoadCurve(
    val points: List<ConsoPowerPoint>
) {
    fun latest(): ConsoPowerPoint {
        return points.maxByOrNull { it.timestamp }
            ?: throw ConsoResponseException("No consumption measure found")
    }
}

open class ConsoException(message: String, cause: Throwable? = null) : Exception(message, cause)

class ConsoAuthenticationException(message: String) : ConsoException(message)

class ConsoNetworkException(message: String, cause: Throwable) : ConsoException(message, cause)

class ConsoResponseException(message: String) : ConsoException(message)
