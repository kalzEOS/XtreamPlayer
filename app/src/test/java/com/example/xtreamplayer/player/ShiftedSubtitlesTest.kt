package com.example.xtreamplayer.player

import org.junit.Assert.assertEquals
import org.junit.Test

class ShiftedSubtitlesTest {
    private val entries = listOf(Timed(1_000L, 3_000L, "a"), Timed(2_000L, 4_000L, "b"))

    @Test
    fun returnsEveryEntryCoveringTheTime() {
        assertEquals(emptyList<String>(), activeAt(entries, 999L))
        assertEquals(listOf("a"), activeAt(entries, 1_000L))
        assertEquals(listOf("a", "b"), activeAt(entries, 2_500L))
        assertEquals(listOf("b"), activeAt(entries, 3_000L))
        assertEquals(emptyList<String>(), activeAt(entries, 4_000L))
    }
}
