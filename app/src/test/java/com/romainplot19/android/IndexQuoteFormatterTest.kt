package com.romainplot19.android

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class IndexQuoteFormatterTest {
    @Test
    fun formatsValueWithUsLocale() {
        val quote = quote(current = 101.25, previousClose = 100.0)

        assertEquals("101.25", IndexQuoteFormatter.value(quote, Locale.US))
    }

    @Test
    fun formatsPositiveChangeInFrench() {
        val quote = quote(current = 101.0, previousClose = 100.0)

        assertEquals("+1,00 (+1,00 %)", IndexQuoteFormatter.change(quote, Locale.FRANCE))
    }

    @Test
    fun formatsNegativeChangeInFrench() {
        val quote = quote(current = 98.0, previousClose = 100.0)

        assertEquals("-2,00 (-2,00 %)", IndexQuoteFormatter.change(quote, Locale.FRANCE))
    }

    private fun quote(current: Double, previousClose: Double) = IndexQuote(
        spec = IndexSpecs.all.first(),
        currency = "EUR",
        current = current,
        previousClose = previousClose,
        prices = listOf(
            PricePoint(1L, previousClose),
            PricePoint(2L, current)
        )
    )
}
