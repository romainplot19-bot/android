package com.romainplot19.android

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

object IndexQuoteFormatter {
    fun value(quote: IndexQuote, locale: Locale = Locale.FRANCE): String {
        val format = NumberFormat.getNumberInstance(locale)
        format.minimumFractionDigits = 2
        format.maximumFractionDigits = 2
        return format.format(quote.current)
    }

    fun change(quote: IndexQuote, locale: Locale = Locale.FRANCE): String {
        val format = DecimalFormat("0.00", DecimalFormatSymbols(locale))
        return "${signed(quote.change, format)} (${signed(quote.changePercent, format)} %)"
    }

    private fun signed(value: Double, format: DecimalFormat): String {
        val formatted = format.format(abs(value))
        return when {
            value > 0.0 -> "+$formatted"
            value < 0.0 -> "-$formatted"
            else -> formatted
        }
    }
}
