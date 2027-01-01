package com.romainplot19.atome

import org.junit.Assert.assertEquals
import org.junit.Test

class PowerFormatterTest {
    @Test
    fun formatsWattsBelowOneKilowatt() {
        assertEquals("950 W", PowerFormatter.formatWatts(950.0))
    }

    @Test
    fun formatsKilowattsWithFrenchDecimalSeparator() {
        assertEquals("1,50 kW", PowerFormatter.formatWatts(1500.0))
    }
}
