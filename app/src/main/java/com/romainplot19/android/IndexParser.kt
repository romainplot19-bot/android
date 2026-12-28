package com.romainplot19.android

import org.json.JSONObject

object IndexParser {
    fun parse(spec: IndexSpec, rawJson: String): IndexQuote {
        val root = JSONObject(rawJson)
        val chart = root.optJSONObject("chart")
            ?: throw IllegalArgumentException("Missing chart")
        val result = chart.optJSONArray("result")?.optJSONObject(0)
            ?: throw IllegalArgumentException("Missing chart result")
        val meta = result.optJSONObject("meta")
            ?: throw IllegalArgumentException("Missing metadata")
        val quote = result.optJSONObject("indicators")
            ?.optJSONArray("quote")
            ?.optJSONObject(0)
            ?: throw IllegalArgumentException("Missing quote")
        val closes = quote.optJSONArray("close")
            ?: throw IllegalArgumentException("Missing closing prices")
        val timestamps = result.optJSONArray("timestamp")
        val prices = buildList {
            for (index in 0 until closes.length()) {
                if (closes.isNull(index)) continue
                val close = closes.optDouble(index, Double.NaN)
                if (!close.isFinite() || close <= 0.0) continue
                val timestamp = timestamps?.optLong(index, 0L) ?: 0L
                add(PricePoint(timestamp, close))
            }
        }
        require(prices.size >= 2) { "Not enough closing prices" }

        val current = meta.positiveDouble("regularMarketPrice") ?: prices.last().close
        val previousClose = meta.positiveDouble("previousClose")
            ?: prices[prices.lastIndex - 1].close
        val currency = meta.optString("currency", spec.currency).ifBlank { spec.currency }

        return IndexQuote(
            spec = spec,
            currency = currency,
            current = current,
            previousClose = previousClose,
            prices = prices
        )
    }

    private fun JSONObject.positiveDouble(name: String): Double? {
        if (!has(name) || isNull(name)) return null
        val value = optDouble(name, Double.NaN)
        return value.takeIf { it.isFinite() && it > 0.0 }
    }
}
