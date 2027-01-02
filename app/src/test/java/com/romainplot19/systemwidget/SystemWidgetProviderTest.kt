package com.romainplot19.systemwidget

import java.util.Locale
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class SystemWidgetProviderTest {
    private lateinit var previousLocale: Locale

    @Before
    fun setUp() {
        previousLocale = Locale.getDefault()
        Locale.setDefault(Locale.US)
    }

    @After
    fun tearDown() {
        Locale.setDefault(previousLocale)
    }

    @Test
    fun formatBytesUsesBinaryUnits() {
        assertEquals("0 o", formatBytes(0L))
        assertEquals("512 o", formatBytes(512L))
        assertEquals("1.0 Ko", formatBytes(1024L))
        assertEquals("1.5 Go", formatBytes(1_610_612_736L))
    }

    @Test
    fun formatTemperatureUsesCelsius() {
        assertEquals("45.0 °C", formatTemperature(45.0f))
        assertEquals("52.5 °C", formatTemperature(52.5f))
    }

    @Test
    fun availablePercentIsClamped() {
        assertEquals(50, availablePercent(200L, 100L))
        assertEquals(0, availablePercent(0L, 100L))
        assertEquals(100, availablePercent(100L, 200L))
    }
}
