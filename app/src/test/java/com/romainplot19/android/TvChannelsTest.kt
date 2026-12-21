package com.romainplot19.android

import org.junit.Assert.assertEquals
import org.junit.Test

class TvChannelsTest {
    @Test
    fun containsAllNationalTntChannels() {
        assertEquals(26, TvChannels.all.size)
        assertEquals(26, TvChannels.all.map { it.id }.toSet().size)
    }
}
