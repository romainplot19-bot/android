package com.romainplot19.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TvJsonParserTest {
    @Test
    fun parsesCurrentAndNextPrograms() {
        val json = """
            {
              "channels": {
                "TF1.fr": [
                  {"s": 1000, "e": 2000, "t": "Avant"},
                  {"s": 2000, "e": 3000, "t": "Journal", "st": "Édition du soir"},
                  {"s": 3000, "e": 4000, "t": "Film"}
                ],
                "France2.fr": []
              }
            }
        """.trimIndent()
        val channels = listOf(
            TvChannel("TF1.fr", "TF1"),
            TvChannel("France2.fr", "France 2")
        )

        val schedule = TvJsonParser.parseSchedule(json, channels, now = 2500)

        assertEquals(2, schedule.size)
        assertEquals("TF1", schedule[0].channelName)
        assertEquals("Journal", schedule[0].current?.title)
        assertEquals("Édition du soir", schedule[0].current?.subtitle)
        assertEquals("Film", schedule[0].next?.title)
        assertNull(schedule[1].current)
        assertNull(schedule[1].next)
    }
}
