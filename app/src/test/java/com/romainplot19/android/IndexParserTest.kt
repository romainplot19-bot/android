package com.romainplot19.android

import org.junit.Assert.assertEquals
import org.junit.Test

class IndexParserTest {
    private val spec = IndexSpecs.all.first()

    @Test
    fun parsesQuoteAndFiltersMissingClosingPrices() {
        val rawJson = """
            {
              "chart": {
                "result": [{
                  "meta": {
                    "currency": "EUR",
                    "regularMarketPrice": 101.5,
                    "previousClose": 100.0
                  },
                  "timestamp": [1, 2, 3, 4],
                  "indicators": {
                    "quote": [{"close": [100.0, null, 102.0, 101.5]}]
                  }
                }],
                "error": null
              }
            }
        """.trimIndent()

        val quote = IndexParser.parse(spec, rawJson)

        assertEquals(101.5, quote.current, 0.0)
        assertEquals(100.0, quote.previousClose, 0.0)
        assertEquals(1.5, quote.change, 0.0)
        assertEquals(1.5, quote.changePercent, 0.0)
        assertEquals(3, quote.prices.size)
        assertEquals(101.5, quote.prices.last().close, 0.0)
        assertEquals("EUR", quote.currency)
    }

    @Test
    fun fallsBackToPreviousClosingPrice() {
        val rawJson = """
            {
              "chart": {
                "result": [{
                  "meta": {"currency": "EUR"},
                  "timestamp": [1, 2, 3],
                  "indicators": {
                    "quote": [{"close": [100.0, 102.0, 101.0]}]
                  }
                }]
              }
            }
        """.trimIndent()

        val quote = IndexParser.parse(spec, rawJson)

        assertEquals(101.0, quote.current, 0.0)
        assertEquals(102.0, quote.previousClose, 0.0)
        assertEquals(-1.0, quote.change, 0.0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsMissingResult() {
        IndexParser.parse(spec, "{\"chart\":{\"result\":null}}")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsInsufficientClosingPrices() {
        val rawJson = """
            {
              "chart": {
                "result": [{
                  "meta": {},
                  "indicators": {"quote": [{"close": [100.0]}]}
                }]
              }
            }
        """.trimIndent()

        IndexParser.parse(spec, rawJson)
    }
}
