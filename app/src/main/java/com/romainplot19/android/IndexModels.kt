package com.romainplot19.android

data class IndexSpec(
    val key: String,
    val name: String,
    val symbol: String,
    val currency: String
)

data class PricePoint(
    val timestamp: Long,
    val close: Double
)

data class IndexQuote(
    val spec: IndexSpec,
    val currency: String,
    val current: Double,
    val previousClose: Double,
    val prices: List<PricePoint>
) {
    val change: Double
        get() = current - previousClose

    val changePercent: Double
        get() = change / previousClose * 100.0
}

object IndexSpecs {
    val all = listOf(
        IndexSpec("cac40", "CAC 40", "^FCHI", "EUR"),
        IndexSpec("msci_world", "MSCI World", "^990100-USD-STRD", "USD"),
        IndexSpec("ftse100", "FTSE 100", "^FTSE", "GBP")
    )
}
