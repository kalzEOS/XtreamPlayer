package com.example.xtreamplayer.player

import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import kotlin.math.abs

/** A place in the buffer where playback can start: stream time and byte offset. */
internal data class TimeshiftPoint(val timeMs: Long, val offset: Long, val keyframe: Boolean)

/**
 * Rolling on-disk copy of a live MPEG-TS stream. One writer appends; readers follow it from any
 * retained [TimeshiftPoint]. Stream time comes from the PCR clock, or arrival time without one.
 */
internal class LiveTimeshiftBuffer(
    private val directory: File,
    private val retainMs: Long = 100_000L,
    private val maxBytes: Long = 256L * 1024 * 1024,
    private val chunkBytes: Long = 2L * 1024 * 1024,
    private val clockMs: () -> Long = { System.nanoTime() / 1_000_000 }
) {
    private class Chunk(val start: Long, val file: File, val firstTimeMs: Long) {
        var length = 0L
    }

    private val lock = Object()
    private val chunks = ArrayDeque<Chunk>()
    private val points = ArrayDeque<TimeshiftPoint>()
    private val breaks = ArrayList<Long>()
    private var output: RandomAccessFile? = null
    private var endOffset = 0L
    private var carry = ByteArray(0)
    private var closed = false
    private var failure: IOException? = null

    private var pat: ByteArray? = null
    private var pmt: ByteArray? = null
    private var pmtPid = -1
    private var videoPid = -1
    private var layout: ByteArray? = null
    private var pcrPid = -1
    private var lastPcr = -1L
    private var timeMs = 0L
    private var arrivalStartMs = -1L
    private var lastDataMs = 0L
    private var resumingAfterBreak = false

    init { directory.mkdirs() }

    fun latestTimeMs(): Long = synchronized(lock) { timeMs }

    fun oldestTimeMs(): Long = synchronized(lock) { points.firstOrNull()?.timeMs ?: 0L }

    fun hasData(): Boolean = synchronized(lock) { endOffset > 0L }

    /** PAT and PMT, replayed in front of a mid-stream start so the demuxer knows the tracks. */
    fun tables(): ByteArray = synchronized(lock) { (pat ?: ByteArray(0)) + (pmt ?: ByteArray(0)) }

    fun hasDataAt(offset: Long): Boolean = synchronized(lock) { endOffset > offset }

    /**
     * The keyframe nearest [targetMs], else the last point before it. Never earlier than
     * [floorMs] while anything newer exists, so a rewind cannot overshoot its limit. A [forward]
     * jump into footage missed during a reconnect lands after the hole instead of before it,
     * and a backward one lands far enough before it to have something to play.
     */
    fun pointAt(
        targetMs: Long,
        floorMs: Long = 0L,
        forward: Boolean = false
    ): TimeshiftPoint = synchronized(lock) {
        val point = nearest(targetMs, floorMs, forward)
        if (forward) point else backedOffFromBreak(point, floorMs)
    }

    private fun nearest(targetMs: Long, floorMs: Long, forward: Boolean): TimeshiftPoint =
        points.filter { it.keyframe && it.timeMs >= floorMs && abs(it.timeMs - targetMs) <= 4_000L }
            .minByOrNull { abs(it.timeMs - targetMs) }
            ?: points.firstOrNull { forward && it.timeMs >= maxOf(targetMs, floorMs) }
            ?: points.lastOrNull { it.timeMs in floorMs..targetMs }
            ?: points.firstOrNull { it.timeMs >= floorMs }
            ?: points.lastOrNull()
            ?: TimeshiftPoint(timeMs, endOffset, false)

    /** Moves [point] earlier if it sits so close to a reconnect that playback could not start. */
    private fun backedOffFromBreak(point: TimeshiftPoint, floorMs: Long): TimeshiftPoint {
        val stop = breaks.firstOrNull { it > point.offset } ?: return point
        val end = points.lastOrNull { it.offset < stop } ?: return point
        if (end.timeMs - point.timeMs >= MIN_PLAYABLE_MS) return point
        val start = breaks.lastOrNull { it <= point.offset } ?: 0L
        val earlier = points.filter { it.offset >= start && it.offset < stop && it.timeMs >= floorMs }
        val target = end.timeMs - MIN_PLAYABLE_MS
        return earlier.lastOrNull { it.keyframe && it.timeMs <= target }
            ?: earlier.lastOrNull { it.timeMs <= target }
            ?: earlier.firstOrNull()
            ?: point
    }

    /**
     * Where Return to Live starts: [lagMs] behind the newest data, but never before the last
     * reconnect. While nothing has arrived since a break, the last recorded footage is used.
     */
    fun pointNearLive(lagMs: Long): TimeshiftPoint = synchronized(lock) {
        val start = breaks.lastOrNull() ?: 0L
        val newest = points.filter { it.offset >= start }
        val target = timeMs - lagMs
        if (newest.isEmpty()) return pointAt(target)
        newest.filter { it.keyframe && abs(it.timeMs - target) <= 4_000L }
            .minByOrNull { abs(it.timeMs - target) }
            ?: newest.lastOrNull { it.timeMs <= target }
            ?: newest.first()
    }

    /** First point at or after [offset]; used to resume past a reconnect or an evicted range. */
    fun pointFrom(offset: Long): TimeshiftPoint = synchronized(lock) {
        points.firstOrNull { it.offset >= offset } ?: TimeshiftPoint(timeMs, endOffset, false)
    }

    fun append(data: ByteArray, count: Int) {
        synchronized(lock) {
            if (closed) return
            // Keep the timeline honest about broadcast time missed while disconnected.
            if (resumingAfterBreak) {
                timeMs += (clockMs() - lastDataMs).coerceAtLeast(0L)
                resumingAfterBreak = false
            }
            lastDataMs = clockMs()
            val bytes = if (carry.isEmpty()) data else carry + data.copyOf(count)
            val size = if (carry.isEmpty()) count else bytes.size
            var cursor = 0
            var runStart = 0
            while (cursor + PACKET <= size) {
                if (bytes[cursor] != SYNC) {
                    write(bytes, runStart, cursor - runStart)
                    cursor++
                    runStart = cursor
                    continue
                }
                val point = inspect(bytes, cursor)
                if (point != null) {
                    write(bytes, runStart, cursor - runStart)
                    runStart = cursor
                    points.addLast(point.copy(offset = endOffset))
                }
                cursor += PACKET
            }
            write(bytes, runStart, cursor - runStart)
            carry = bytes.copyOfRange(cursor, size)
            evict()
            lock.notifyAll()
        }
    }

    /** The upstream connection restarted: readers stop here and reopen on the new data. */
    fun markBreak() = synchronized(lock) {
        carry = ByteArray(0)
        // The new connection may use another clock; rediscover it and continue the timeline.
        lastPcr = -1L
        pcrPid = -1
        arrivalStartMs = -1L
        if (endOffset > 0L) resumingAfterBreak = true
        if (endOffset > 0L && breaks.lastOrNull() != endOffset) breaks += endOffset
        lock.notifyAll()
    }

    fun fail(error: IOException) = synchronized(lock) {
        failure = error
        lock.notifyAll()
    }

    /** Blocks until data exists at [offset]. Returns -1 at a break, after eviction, or on close. */
    @Throws(InterruptedException::class, IOException::class)
    fun read(offset: Long, target: ByteArray, targetOffset: Int, length: Int, from: Long): Int {
        synchronized(lock) {
            while (true) {
                if (closed) return -1
                if (offset < (chunks.firstOrNull()?.start ?: 0L)) return -1
                val stop = breaks.firstOrNull { it > from }
                if (stop != null && offset >= stop) return -1
                if (offset < endOffset) {
                    val chunk = chunks.last { it.start <= offset }
                    val available = minOf(chunk.start + chunk.length, stop ?: Long.MAX_VALUE) - offset
                    return RandomAccessFile(chunk.file, "r").use {
                        it.seek(offset - chunk.start)
                        it.read(target, targetOffset, minOf(length.toLong(), available).toInt())
                    }
                }
                failure?.let { throw it }
                lock.wait(500L)
            }
        }
    }

    fun close() = synchronized(lock) {
        closed = true
        output?.close()
        output = null
        directory.deleteRecursively()
        lock.notifyAll()
    }

    private fun write(bytes: ByteArray, start: Int, length: Int) {
        if (length <= 0) return
        var chunk = chunks.lastOrNull()
        if (chunk == null || chunk.length >= chunkBytes) {
            // Publish the chunk only once its file is open.
            val next = Chunk(endOffset, File(directory, "$endOffset.ts"), timeMs)
            val file = RandomAccessFile(next.file, "rw")
            output?.close()
            output = file
            chunks.addLast(next)
            chunk = next
        }
        output!!.write(bytes, start, length)
        chunk.length += length
        endOffset += length
    }

    private fun evict() {
        while (chunks.size > 1 &&
            (timeMs - chunks[1].firstTimeMs > retainMs || endOffset - chunks[0].start > maxBytes)
        ) {
            chunks.removeFirst().file.delete()
        }
        val start = chunks.firstOrNull()?.start ?: return
        while (points.isNotEmpty() && points.first().offset < start) points.removeFirst()
        breaks.removeAll { it < start }
    }

    /** Updates the tables and clock from one packet; returns a point if playback could start here. */
    private fun inspect(b: ByteArray, at: Int): TimeshiftPoint? {
        fun u(index: Int) = b[at + index].toInt() and 0xff
        val pid = ((u(1) and 0x1f) shl 8) or u(2)
        val unitStart = u(1) and 0x40 != 0
        val hasAdaptation = u(3) and 0x20 != 0
        if (unitStart && (pid == 0 || pid == pmtPid)) readTable(b.copyOfRange(at, at + PACKET), pid)
        val now = clockMs()
        if (arrivalStartMs < 0) arrivalStartMs = now - timeMs
        var keyframe = false
        if (hasAdaptation && u(4) > 0) {
            val flags = u(5)
            keyframe = pid == videoPid && flags and 0x40 != 0
            if (flags and 0x10 != 0 && u(4) >= 7 && (pcrPid < 0 || pid == pcrPid)) {
                pcrPid = pid
                val pcr = (u(6).toLong() shl 25) or (u(7).toLong() shl 17) or
                    (u(8).toLong() shl 9) or (u(9).toLong() shl 1) or (u(10).toLong() shr 7)
                val step = if (lastPcr < 0) -1L else (pcr - lastPcr) / 90L
                if (step in 0L..5_000L) {
                    timeMs += step
                    lastPcr += step * 90L
                } else {
                    lastPcr = pcr
                }
            }
        }
        if (pcrPid < 0) timeMs = now - arrivalStartMs
        val last = points.lastOrNull()
        return if (last == null || keyframe || timeMs - last.timeMs >= 500L) {
            TimeshiftPoint(timeMs, 0L, keyframe)
        } else {
            null
        }
    }

    private fun readTable(packet: ByteArray, pid: Int) {
        fun u(index: Int) = packet[index].toInt() and 0xff
        var cursor = if (u(3) and 0x20 != 0) 5 + u(4) else 4
        if (cursor >= PACKET) return
        cursor += 1 + u(cursor)
        if (cursor + 12 > PACKET) return
        val end = minOf(cursor + 3 + (((u(cursor + 1) and 0x0f) shl 8) or u(cursor + 2)) - 4, PACKET)
        if (pid == 0) {
            var entry = cursor + 8
            while (entry + 4 <= end) {
                if ((u(entry) shl 8 or u(entry + 1)) != 0) {
                    pmtPid = ((u(entry + 2) and 0x1f) shl 8) or u(entry + 3)
                    pat = packet
                    return
                }
                entry += 4
            }
        } else {
            pmt = packet
            // Clock PID and stream list, without the version number or checksum.
            if (end > cursor + 8) {
                val next = packet.copyOfRange(cursor + 8, end)
                // A changed layout makes older positions undecodable with the new tables.
                if (layout?.contentEquals(next) == false) points.clear()
                layout = next
            }
            var entry = cursor + 12 + (((u(cursor + 10) and 0x0f) shl 8) or u(cursor + 11))
            while (entry + 5 <= end) {
                if (u(entry) in VIDEO_TYPES) {
                    videoPid = ((u(entry + 1) and 0x1f) shl 8) or u(entry + 2)
                    return
                }
                entry += 5 + (((u(entry + 3) and 0x0f) shl 8) or u(entry + 4))
            }
        }
    }

    private companion object {
        const val MIN_PLAYABLE_MS = 10_000L
        const val PACKET = 188
        const val SYNC = 0x47.toByte()
        val VIDEO_TYPES = setOf(0x01, 0x02, 0x1b, 0x24)
    }
}
