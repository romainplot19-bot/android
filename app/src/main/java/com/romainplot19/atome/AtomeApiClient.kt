package com.romainplot19.atome

import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class AtomeApiClient(
    private val credentials: AtomeCredentials,
    private val baseUrl: HttpUrl = DEFAULT_BASE_URL
) {
    private val cookieJar = SessionCookieJar()
    private val client = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    fun fetchLiveReading(): AtomeLiveReading {
        login()
        return getLiveReading()
    }

    fun login() {
        val url = baseUrl.newBuilder()
            .addPathSegment("login_check")
            .build()
        val body = FormBody.Builder()
            .add("_username", credentials.username)
            .add("_password", credentials.password)
            .build()
        val request = Request.Builder()
            .url(url)
            .post(body)
            .build()
        try {
            client.newCall(request).execute().use { response ->
                val hasSession = response.headers("Set-Cookie")
                    .any { it.startsWith("PHPSESSID=") }
                if (!hasSession) {
                    throw AtomeAuthenticationException("Atome login failed")
                }
                if (response.code >= 400) {
                    throw AtomeNetworkException(
                        "Atome login returned HTTP ${response.code}",
                        IOException("HTTP ${response.code}")
                    )
                }
            }
        } catch (error: AtomeException) {
            throw error
        } catch (error: IOException) {
            throw AtomeNetworkException("Atome network error", error)
        }
    }

    fun getLiveReading(): AtomeLiveReading {
        val url = baseUrl.newBuilder()
            .addPathSegment("api")
            .addPathSegment("subscription")
            .addPathSegment(credentials.userId)
            .addPathSegment(credentials.accountId)
            .addPathSegment("measure")
            .addPathSegment("live.json")
            .build()
        val request = Request.Builder().url(url).get().build()
        try {
            client.newCall(request).execute().use { response ->
                if (response.code == 403) {
                    throw AtomeAuthenticationException("Atome session expired")
                }
                if (!response.isSuccessful) {
                    throw AtomeNetworkException(
                        "Atome live request returned HTTP ${response.code}",
                        IOException("HTTP ${response.code}")
                    )
                }
                val responseBody = response.body?.string()
                    ?: throw AtomeResponseException("Atome returned an empty response")
                return parseLiveReading(responseBody)
            }
        } catch (error: AtomeException) {
            throw error
        } catch (error: IOException) {
            throw AtomeNetworkException("Atome network error", error)
        }
    }

    internal fun parseLiveReading(body: String): AtomeLiveReading {
        try {
            val json = JSONObject(body)
            if (!json.has("last") || json.isNull("last")) {
                throw AtomeResponseException("Atome response has no last power value")
            }
            val subscribedPower = if (json.has("subscribed") && !json.isNull("subscribed")) {
                json.getDouble("subscribed")
            } else {
                null
            }
            val isConnected = if (json.has("isConnected") && !json.isNull("isConnected")) {
                json.getBoolean("isConnected")
            } else {
                false
            }
            return AtomeLiveReading(
                powerWatts = json.getDouble("last"),
                subscribedPowerWatts = subscribedPower,
                isConnected = isConnected
            )
        } catch (error: JSONException) {
            throw AtomeResponseException("Invalid Atome response")
        }
    }

    private companion object {
        val DEFAULT_BASE_URL: HttpUrl = "https://esoftlink.esoftthings.com/".toHttpUrl()
    }
}

private class SessionCookieJar : CookieJar {
    private val cookies = ConcurrentHashMap<String, Cookie>()

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        cookies.forEach { this.cookies[it.name] = it }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        return cookies.values.filter { it.matches(url) }
    }
}
