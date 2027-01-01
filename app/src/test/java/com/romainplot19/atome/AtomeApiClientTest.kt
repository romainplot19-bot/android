package com.romainplot19.atome

import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AtomeApiClientTest {
    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun fetchLiveReadingLogsInAndParsesPower() {
        server.enqueue(
            MockResponse()
                .setResponseCode(302)
                .addHeader("Set-Cookie", "PHPSESSID=abc; Path=/; HttpOnly")
        )
        server.enqueue(
            MockResponse().setBody(
                "{\"last\":1234.5,\"subscribed\":6000,\"isConnected\":true}"
            )
        )
        val client = AtomeApiClient(credentials(), server.url("/"))

        val reading = client.fetchLiveReading()

        assertEquals(1234.5, reading.powerWatts, 0.0)
        assertEquals(6000.0, reading.subscribedPowerWatts!!, 0.0)
        assertTrue(reading.isConnected)
        val loginRequest = server.takeRequest()
        assertEquals("POST", loginRequest.method)
        assertEquals("/login_check", loginRequest.path)
        val loginBody = loginRequest.body.readUtf8()
        assertTrue(loginBody.contains("_username=user%40example.com"))
        assertTrue(loginBody.contains("_password=secret"))
        val liveRequest = server.takeRequest()
        assertEquals("/api/subscription/123/ABC/measure/live.json", liveRequest.path)
        assertEquals("PHPSESSID=abc", liveRequest.getHeader("Cookie"))
    }

    @Test
    fun loginWithoutSessionCookieFails() {
        server.enqueue(MockResponse().setResponseCode(401))
        val client = AtomeApiClient(credentials(), server.url("/"))

        assertThrows(AtomeAuthenticationException::class.java) {
            client.fetchLiveReading()
        }
    }

    @Test
    fun invalidLiveResponseFails() {
        server.enqueue(
            MockResponse().addHeader("Set-Cookie", "PHPSESSID=abc; Path=/")
        )
        server.enqueue(MockResponse().setBody("{}"))
        val client = AtomeApiClient(credentials(), server.url("/"))

        assertThrows(AtomeResponseException::class.java) {
            client.fetchLiveReading()
        }
    }

    @Test
    fun optionalLiveFieldsHaveDefaults() {
        val client = AtomeApiClient(credentials(), server.url("/"))

        val reading = client.parseLiveReading("{\"last\":950}")

        assertEquals(950.0, reading.powerWatts, 0.0)
        assertNull(reading.subscribedPowerWatts)
        assertFalse(reading.isConnected)
    }

    private fun credentials() = AtomeCredentials(
        username = "user@example.com",
        password = "secret",
        userId = "123",
        accountId = "ABC"
    )
}
