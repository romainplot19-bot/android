package com.romainplot19.linky

import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class ConsoApiClientTest {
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
    fun fetchLatestReadingRequestsLoadCurveAndReturnsLatestPoint() {
        server.enqueue(
            MockResponse().setBody(
                """
                {
                  "grandeur": [
                    {
                      "grandeurMetier": "CONS",
                      "grandeurPhysique": "PA",
                      "unite": "W",
                      "points": [
                        {"v": "110", "d": "2026-04-01 00:30:00", "p": "PT30M"},
                        {"v": "2720", "d": "2026-04-02 23:30:00", "p": "PT30M"},
                        {"v": null, "d": "2026-04-03 00:00:00", "p": "PT30M"}
                      ]
                    }
                  ]
                }
                """.trimIndent()
            )
        )
        val clock = Clock.fixed(
            Instant.parse("2026-04-03T12:00:00Z"),
            ZoneId.of("Europe/Paris")
        )
        val client = ConsoApiClient(credentials(), server.url("/"), clock)

        val reading = client.fetchLatestReading()

        assertEquals(2720.0, reading.averagePowerWatts, 0.0)
        assertEquals(LocalDateTime.of(2026, 4, 2, 23, 30), reading.timestamp)
        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals(
            "/api/courbe_de_charge_consommation?pointId=12345678901234&dateDebut=2026-03-31&dateFin=2026-04-03",
            request.path
        )
        assertEquals("Bearer test-token", request.getHeader("Authorization"))
        assertEquals("github.com/romainplot19-bot/android", request.getHeader("User-Agent"))
    }

    @Test
    fun invalidTokenFails() {
        server.enqueue(MockResponse().setResponseCode(401))
        val client = ConsoApiClient(credentials(), server.url("/"))

        assertThrows(ConsoAuthenticationException::class.java) {
            client.fetchLatestReading()
        }
    }

    @Test
    fun emptyLoadCurveFails() {
        server.enqueue(MockResponse().setBody("{\"grandeur\":[]}"))
        val client = ConsoApiClient(credentials(), server.url("/"))

        assertThrows(ConsoResponseException::class.java) {
            client.fetchLatestReading()
        }
    }

    @Test
    fun parserConvertsKilowattsAndIgnoresOtherGrandeurs() {
        val client = ConsoApiClient(credentials(), server.url("/"))

        val points = client.parseLoadCurve(
            """
            {
              "grandeur": [
                {
                  "grandeurMetier": "PROD",
                  "unite": "W",
                  "points": [{"v": "999", "d": "2026-04-01 00:30:00"}]
                },
                {
                  "grandeurMetier": "CONS",
                  "unite": "kW",
                  "points": [
                    {"v": 1.5, "d": "2026-04-01 01:00:00"},
                    {"v": null, "d": "2026-04-01 01:30:00"}
                  ]
                }
              ]
            }
            """.trimIndent()
        )

        assertEquals(1, points.size)
        assertEquals(1500.0, points[0].averagePowerWatts, 0.0)
        assertEquals(LocalDateTime.of(2026, 4, 1, 1, 0), points[0].timestamp)
    }

    private fun credentials() = ConsoCredentials(
        token = "test-token",
        pointId = "12345678901234"
    )
}
