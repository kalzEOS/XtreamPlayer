package com.example.xtreamplayer.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LiveTimeshiftBufferTest {
    @get:Rule val folder = TemporaryFolder()

    /** A packet carrying a PCR for the given second. */
    private fun packet(second: Int): ByteArray {
        val bytes = ByteArray(188) { 0xff.toByte() }
        val pcr = second * 90_000L
        byteArrayOf(0x47, 0x01, 0x00, 0x30, 7, 0x10).copyInto(bytes)
        for (i in 0..3) bytes[6 + i] = (pcr shr (25 - 8 * i)).toByte()
        bytes[10] = ((pcr and 1L) shl 7).toByte()
        return bytes
    }

    private fun buffer(retainMs: Long = 100_000L) =
        LiveTimeshiftBuffer(folder.newFolder(), retainMs = retainMs, chunkBytes = 188L * 4, clockMs = { 0L })

    private fun LiveTimeshiftBuffer.feed(seconds: IntRange) =
        seconds.forEach { append(packet(it), 188) }

    @Test fun locatesEarlierPointsByStreamTime() {
        val buffer = buffer().apply { feed(0..30) }
        assertEquals(30_000L, buffer.latestTimeMs())
        assertEquals(20 * 188L, buffer.pointAt(20_000L).offset)
    }

    @Test fun dropsDataOlderThanTheRetentionWindow() {
        val buffer = buffer(retainMs = 10_000L).apply { feed(0..30) }
        assertTrue(buffer.oldestTimeMs() in 12_000L..20_000L)
        assertEquals(-1, buffer.read(0L, ByteArray(188), 0, 188, 0L))
    }

    @Test fun joinsPacketsSplitAcrossReads() {
        val buffer = buffer()
        val bytes = packet(0) + packet(1)
        buffer.append(bytes.copyOfRange(0, 100), 100)
        buffer.append(bytes.copyOfRange(100, bytes.size), bytes.size - 100)
        val out = ByteArray(188)
        assertEquals(188, buffer.read(188L, out, 0, 188, 0L))
        assertTrue(out.contentEquals(packet(1)))
    }

    @Test fun readerStopsAtAReconnect() {
        val buffer = buffer().apply { feed(0..1); markBreak(); feed(2..3) }
        assertEquals(-1, buffer.read(376L, ByteArray(188), 0, 188, 0L))
        assertEquals(188, buffer.read(376L, ByteArray(188), 0, 188, 376L))
    }

    @Test fun neverPicksAPointEarlierThanTheFloor() {
        val buffer = buffer().apply { feed(0..30) }
        assertEquals(12_000L, buffer.pointAt(10_000L, floorMs = 12_000L).timeMs)
    }

    @Test fun timeKeepsAdvancingWhenTheClockChangesAfterAReconnect() {
        val buffer = buffer().apply { feed(0..10); markBreak() }
        val other = packet(500).also { it[2] = 0x01 }
        buffer.append(other, 188)
        val later = packet(503).also { it[2] = 0x01 }
        buffer.append(later, 188)
        assertEquals(13_000L, buffer.latestTimeMs())
    }

    @Test fun aFailedWriteDoesNotPublishAChunk() {
        val directory = folder.newFolder()
        val buffer = LiveTimeshiftBuffer(directory, chunkBytes = 188L, clockMs = { 0L })
        buffer.append(packet(0), 188)
        directory.deleteRecursively()
        assertTrue(runCatching { buffer.append(packet(1), 188) }.isFailure)
        assertFalse(buffer.hasDataAt(188L))
    }

    /** A table packet: the PAT points at PID 0x1000, whose PMT names the video PID. */
    private fun table(pid: Int, vararg section: Int): ByteArray {
        val bytes = ByteArray(188) { 0xff.toByte() }
        val header = intArrayOf(0x47, 0x40 or (pid shr 8), pid and 0xff, 0x10, 0x00)
        (header + section).forEachIndexed { index, value -> bytes[index] = value.toByte() }
        return bytes
    }

    private val pat = table(0, 0x00, 0xb0, 13, 0, 1, 0xc1, 0, 0, 0, 1, 0xf0, 0x00, 0, 0, 0, 0)

    private fun pmt(videoPid: Int) = table(
        0x1000, 0x02, 0xb0, 18, 0, 1, 0xc1, 0, 0, 0xe1, 0x00, 0xf0, 0x00,
        0x1b, 0xe0 or (videoPid shr 8), videoPid and 0xff, 0xf0, 0x00, 0, 0, 0, 0
    )

    private fun LiveTimeshiftBuffer.add(bytes: ByteArray) = append(bytes, bytes.size)

    @Test fun keepsOldPointsWhileTheStreamLayoutStaysTheSame() {
        val buffer = buffer().apply { add(pat); add(pmt(0x100)); feed(0..5); add(pmt(0x100)); feed(6..8) }
        assertEquals(0L, buffer.oldestTimeMs())
    }

    @Test fun dropsOldPointsWhenTheStreamLayoutChanges() {
        val buffer = buffer().apply { add(pat); add(pmt(0x100)); feed(0..5); add(pmt(0x200)); feed(6..8) }
        assertTrue(buffer.oldestTimeMs() >= 5_000L)
    }

    @Test fun countsBroadcastTimeMissedDuringAReconnect() {
        var now = 0L
        val buffer = LiveTimeshiftBuffer(folder.newFolder(), clockMs = { now })
        buffer.feed(0..10)
        buffer.markBreak()
        now = 20_000L
        buffer.markBreak()
        buffer.feed(500..503)
        assertEquals(33_000L, buffer.latestTimeMs())
    }

    @Test fun seeksAcrossFootageMissedDuringAReconnect() {
        var now = 0L
        val buffer = LiveTimeshiftBuffer(folder.newFolder(), clockMs = { now })
        buffer.feed(0..30)
        buffer.markBreak()
        now = 20_000L
        buffer.feed(500..505)
        // Forward from 25s and from 30s both cross the hole.
        assertEquals(50_000L, buffer.pointAt(35_000L, floorMs = 25_001L, forward = true).timeMs)
        assertEquals(50_000L, buffer.pointAt(40_000L, floorMs = 30_001L, forward = true).timeMs)
        // Rewinding from 55s lands before the hole with 10s to play, inside the 40s limit.
        assertEquals(20_000L, buffer.pointAt(45_000L, floorMs = 15_000L).timeMs)
    }

    @Test fun returnToLiveStaysAfterTheLastReconnect() {
        var now = 0L
        val buffer = LiveTimeshiftBuffer(folder.newFolder(), clockMs = { now })
        buffer.feed(0..30)
        assertEquals(24_000L, buffer.pointNearLive(6_000L).timeMs)
        buffer.markBreak()
        // Nothing new yet: play the last recorded footage.
        assertEquals(20_000L, buffer.pointNearLive(6_000L).timeMs)
        now = 20_000L
        buffer.feed(500..505)
        // The cushion would reach into the hole, so start where the new footage starts.
        assertEquals(50_000L, buffer.pointNearLive(6_000L).timeMs)
        assertEquals(50_000L, buffer.pointNearLive(15_000L).timeMs)
        assertEquals(53_000L, buffer.pointNearLive(2_000L).timeMs)
    }

    @Test fun skipsAKeyframeThatWouldOvershootTheLimit() {
        val buffer = buffer().apply { add(pat); add(pmt(0x100)) }
        for (second in 0..30) {
            val bytes = packet(second)
            if (second == 7 || second == 16) bytes[5] = 0x50
            buffer.add(bytes)
        }
        assertEquals(7_000L, buffer.pointAt(10_000L).timeMs)
        assertEquals(10_000L, buffer.pointAt(10_000L, floorMs = 10_000L).timeMs)
    }

    @Test fun reportsAChunkThatCanNoLongerBeRead() {
        val directory = folder.newFolder()
        val buffer = LiveTimeshiftBuffer(directory, clockMs = { 0L })
        buffer.append(packet(0), 188)
        directory.listFiles()!!.forEach { it.delete() }
        assertTrue(runCatching { buffer.read(0L, ByteArray(188), 0, 188, 0L) }.isFailure)
    }
}
