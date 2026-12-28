package com.romainplot19.android

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class IndexRepository {
    fun fetch(spec: IndexSpec): String {
        val symbol = URLEncoder.encode(spec.symbol, "UTF-8")
        val url = URL("https://query1.finance.yahoo.com/v8/finance/chart/$symbol?range=1mo&interval=1d")
        val connection = url.openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 5_000
            connection.readTimeout = 5_000
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("User-Agent", "Mozilla/5.0")
            val status = connection.responseCode
            if (status !in 200..299) throw IOException("HTTP $status")
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}
