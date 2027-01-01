package com.romainplot19.linky

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.concurrent.TimeUnit

class ConsoApiClient(
    private val credentials: ConsoCredentials,
    private val baseUrl: HttpUrl = DEFAULT_BASE_URL,
    private val clock: Clock = Clock.system(ZoneId.of("Europe/Paris"))
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    fun fetchLatestReading(): ConsoPowerPoint {
        val today = LocalDate.now(clock)
        val curve = fetchLoadCurve(
            dateDebut = today.minusDays(3).toString(),
            dateFin = today.toString()
        )
        return curve.latest()
    }

    fun fetchLoadCurve(dateDebut: String, dateFin: String): ConsoLoadCurve {
        val url = baseUrl.newBuilder()
            .addPathSegment("api")
            .addPathSegment("courbe_de_charge_consommation")
            .addQueryParameter("pointId", credentials.pointId)
            .addQueryParameter("dateDebut", dateDebut)
            .addQueryParameter("dateFin", dateFin)
            .build()
        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer ${credentials.token}")
            .header("Accept", "application/json")
            .header("User-Agent", USER_AGENT)
            .get()
            .build()
        try {
            client.newCall(request).execute().use { response ->
                when (response.code) {
                    401 -> throw ConsoAuthenticationException("Invalid Conso API token")
                    404 -> throw ConsoResponseException("No consumption data found")
                    in 400..499 -> throw ConsoResponseException("Invalid Conso API request")
                }
                if (!response.isSuccessful) {
                    throw ConsoNetworkException(
                        "Conso API returned HTTP ${response.code}",
                        IOException("HTTP ${response.code}")
                    )
                }
                val responseBody = response.body?.string()
                    ?: throw ConsoResponseException("Empty Conso API response")
                return ConsoLoadCurve(parseLoadCurve(responseBody))
            }
        } catch (error: ConsoException) {
            throw error
        } catch (error: IOException) {
            throw ConsoNetworkException("Conso API network error", error)
        }
    }

    internal fun parseLoadCurve(body: String): List<ConsoPowerPoint> {
        try {
            val root = JSONObject(body)
            val grandeurs = root.optJSONArray("grandeur")
                ?: throw ConsoResponseException("Conso API response has no grandeur")
            val result = mutableListOf<ConsoPowerPoint>()
            for (i in 0 until grandeurs.length()) {
                val grandeur = grandeurs.getJSONObject(i)
                if (grandeur.optString("grandeurMetier") != "CONS") continue
                val unit = grandeur.optString("unite")
                if (!unit.equals("W", ignoreCase = true) &&
                    !unit.equals("kW", ignoreCase = true)
                ) {
                    continue
                }
                val points = grandeur.optJSONArray("points") ?: continue
                for (j in 0 until points.length()) {
                    val point = points.getJSONObject(j)
                    if (!point.has("v") || point.isNull("v")) continue
                    val value = point.get("v").toString().toDouble()
                    val watts = if (unit.equals("kW", ignoreCase = true)) value * 1000 else value
                    val timestamp = LocalDateTime.parse(point.getString("d"), DATE_TIME_FORMAT)
                    result += ConsoPowerPoint(
                        timestamp = timestamp,
                        averagePowerWatts = watts
                    )
                }
            }
            if (result.isEmpty()) {
                throw ConsoResponseException("No consumption measure found")
            }
            return result
        } catch (error: JSONException) {
            throw ConsoResponseException("Invalid Conso API response")
        } catch (error: NumberFormatException) {
            throw ConsoResponseException("Invalid consumption value")
        } catch (error: DateTimeParseException) {
            throw ConsoResponseException("Invalid consumption date")
        }
    }

    private companion object {
        val DEFAULT_BASE_URL: HttpUrl = "https://conso.boris.sh/".toHttpUrl()
        const val USER_AGENT = "github.com/romainplot19-bot/android"
        val DATE_TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
    }
}
