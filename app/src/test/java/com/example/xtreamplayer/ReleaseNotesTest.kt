package com.example.xtreamplayer

import com.example.xtreamplayer.update.releaseNoteLines
import org.junit.Assert.assertEquals
import org.junit.Test

class ReleaseNotesTest {

    @Test
    fun releaseMarkdownBecomesPlainBullets() {
        val lines = releaseNoteLines("# Changes:\r\n\r\n- Added **rewind** to `Live` TV.\r\n* See [notes](https://x.y).\r\n")

        assertEquals(listOf("Added rewind to Live TV.", "See notes."), lines.map { it.text })
        assertEquals(listOf(true, true), lines.map { it.isBullet })
    }

    @Test
    fun otherHeadingsAreKept() {
        assertEquals(true, releaseNoteLines("## Fixes").single().isHeading)
    }
}
