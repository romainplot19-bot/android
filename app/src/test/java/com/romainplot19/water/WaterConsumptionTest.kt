package com.romainplot19.water

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WaterConsumptionTest {
    @Test
    fun validConsumptionIsCreated() {
        val consumption = WaterConsumption.from(12.345, "m³", 1000L)!!
        assertEquals(12.345, consumption.value, 0.0)
        assertEquals("m³", consumption.unit)
        assertEquals(1000L, consumption.timestamp)
    }

    @Test
    fun negativeConsumptionIsRejected() {
        assertNull(WaterConsumption.from(-1.0, "m³", 1000L))
    }

    @Test
    fun nonFiniteConsumptionIsRejected() {
        assertNull(WaterConsumption.from(Double.NaN, "m³", 1000L))
        assertNull(WaterConsumption.from(Double.POSITIVE_INFINITY, "m³", 1000L))
    }

    @Test
    fun blankUnitUsesCubicMeter() {
        val consumption = WaterConsumption.from(1.0, " ", 1000L)
        assertEquals("m³", consumption?.unit)
    }
}
