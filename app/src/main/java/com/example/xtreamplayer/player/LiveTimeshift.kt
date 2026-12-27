package com.example.xtreamplayer.player

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import timber.log.Timber
import java.io.File
import java.io.IOException
import java.io.InterruptedIOException
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit

/** Records one live stream over a single provider connection into a [LiveTimeshiftBuffer]. */
internal class LiveTimeshiftSession(
    val url: String,
    client: OkHttpClient,
    directory: File,
    private val userAgent: String
) {
    val buffer = LiveTimeshiftBuffer(directory)

    /** Where the next open of the player's data source starts. Null means the oldest data. */
    @Volatile var start: TimeshiftPoint? = null

    /** How far the reader has got, for resuming after a break. */
    @Volatile var readOffset = 0L

    /** The reader is waiting at a reconnect or an evicted range and needs reopening. */
    @Volatile var stalled = false

    /** Bumped by every jump so a superseded reader cannot overwrite the new position. */
    @Volatile var generation = 0

    /** Set when recording or reading it back fails; the player then plays it directly. */
    @Volatile var unsupported = false
        private set

    private val client = client.newBuilder().readTimeout(15, TimeUnit.SECONDS).build()
    @Volatile private var stopped = false
    @Volatile private var call: Call? = null
    private val writer = Thread(::record, "live-timeshift").apply { isDaemon = true; start() }

    /** Moves the next open to [point] and retires whatever reader is running. */
    @Synchronized
    fun jumpTo(point: TimeshiftPoint) {
        generation++
        stalled = false
        start = point
        readOffset = point.offset
    }

    @Synchronized
    fun beginRead(): Pair<Int, TimeshiftPoint?> {
        stalled = false
        return generation to start
    }

    /** Position and stall reports from a retired reader are ignored. */
    @Synchronized
    fun reportRead(reader: Int, offset: Long) {
        if (reader == generation) readOffset = offset
    }

    @Synchronized
    fun reportStall(reader: Int) {
        if (reader == generation) stalled = true
    }

    fun recordingUnreadable() {
        Timber.w("Live timeshift cannot read its recording")
        unsupported = true
    }

    fun stop() {
        stopped = true
        call?.cancel()
        writer.interrupt()
        buffer.close()
    }

    private fun record() {
        var failures = 0
        var lastProgressMs = nowMs()
        var sinceProgress = 0L
        while (!stopped) {
            try {
                val request = Request.Builder().url(url).header("User-Agent", userAgent).build()
                val current = client.newCall(request).also { call = it }
                current.execute().use { response ->
                    if (!response.isSuccessful) throw IOException("Live stream HTTP ${response.code}")
                    val input = response.body?.byteStream() ?: throw IOException("Empty live stream")
                    val chunk = ByteArray(64 * 1024)
                    var first = true
                    while (!stopped) {
                        val count = input.read(chunk)
                        if (count < 0) break
                        if (first && count > 0) {
                            first = false
                            if (chunk[0] != 0x47.toByte()) {
                                unsupported = true
                                buffer.fail(IOException("Live stream is not MPEG-TS"))
                                return
                            }
                        }
                        try {
                            buffer.append(chunk, count)
                        } catch (error: IOException) {
                            // Storage trouble will not fix itself by reconnecting.
                            Timber.w("Live timeshift cannot write: %s", error.javaClass.simpleName)
                            giveUp("Unable to record live stream")
                            return
                        }
                        sinceProgress += count
                        if (sinceProgress >= PROGRESS_BYTES) {
                            sinceProgress = 0L
                            failures = 0
                            lastProgressMs = nowMs()
                        } else if (nowMs() - lastProgressMs > GIVE_UP_MS) {
                            giveUp("Live stream is too slow to record")
                            return
                        }
                    }
                }
            } catch (error: IOException) {
                if (stopped) return
                Timber.w("Live timeshift connection lost: %s", error.javaClass.simpleName)
            }
            if (stopped) return
            failures++
            buffer.markBreak()
            if ((!buffer.hasData() && failures >= 3) || nowMs() - lastProgressMs > GIVE_UP_MS) {
                Timber.w("Live timeshift giving up: %d failures, %d s without data",
                    failures, (nowMs() - lastProgressMs) / 1000)
                giveUp("Unable to open live stream")
                return
            }
            try {
                Thread.sleep(minOf(500L * failures, 5_000L))
            } catch (_: InterruptedException) {
                return
            }
        }
    }

    private fun giveUp(reason: String) {
        unsupported = true
        buffer.fail(IOException(reason))
    }

    private fun nowMs() = System.nanoTime() / 1_000_000

    private companion object {
        const val PROGRESS_BYTES = 128L * 1024
        const val GIVE_UP_MS = 30_000L
    }
}

/**
 * Serves registered live URLs from a timeshift session and passes everything else upstream.
 * At most one session exists, so there is never more than one live provider connection.
 */
internal class LiveTimeshiftDataSourceFactory(
    private val upstreamFactory: DataSource.Factory,
    private val client: OkHttpClient,
    private val directory: File,
    private val userAgent: String
) : DataSource.Factory {
    @Volatile private var urls: Set<String> = emptySet()
    private var registered: Set<String> = emptySet()
    val hasLiveQueue: Boolean get() = registered.isNotEmpty()
    private var session: LiveTimeshiftSession? = null
    private var readers = 0
    private var idleStop: ScheduledFuture<*>? = null
    private val scheduler = Executors.newSingleThreadScheduledExecutor { task ->
        Thread(task, "live-timeshift-idle").apply { isDaemon = true }
    }

    fun register(liveUrls: Set<String>) {
        stop()
        // Nothing to record: also drop anything a killed app left behind.
        if (liveUrls.isEmpty()) directory.deleteRecursively()
        registered = liveUrls
        urls = liveUrls
    }

    /** Gives channels that fell back to direct playback another chance to record. */
    fun restore() {
        urls = registered
    }

    fun unregister(url: String) {
        urls = urls - url
        stop()
    }

    @Synchronized
    fun sessionFor(url: String?): LiveTimeshiftSession? = session?.takeIf { it.url == url }

    @Synchronized
    fun stop() {
        idleStop?.cancel(false)
        session?.stop()
        session = null
    }

    @Synchronized
    private fun acquire(url: String): LiveTimeshiftSession {
        idleStop?.cancel(false)
        if (session?.url != url) {
            session?.stop()
            directory.deleteRecursively()
            session = LiveTimeshiftSession(
                url, client, File(directory, System.nanoTime().toString()), userAgent
            )
        }
        readers++
        return session!!
    }

    /** Stops recording shortly after the player lets go (playback closed or stopped). */
    @Synchronized
    private fun release() {
        readers--
        if (readers > 0) return
        idleStop?.cancel(false)
        idleStop = scheduler.schedule({ synchronized(this) { if (readers == 0) stop() } }, 3, TimeUnit.SECONDS)
    }

    @Synchronized
    private fun stopIfIdle() {
        if (readers == 0) stop()
    }

    override fun createDataSource(): DataSource {
        val upstream = upstreamFactory.createDataSource()
        val local = TimeshiftDataSource()
        return object : DataSource {
            private var active: DataSource = upstream

            override fun addTransferListener(transferListener: TransferListener) {
                upstream.addTransferListener(transferListener)
                local.addTransferListener(transferListener)
            }

            override fun open(dataSpec: DataSpec): Long {
                active = if (dataSpec.uri.toString() in urls) {
                    local
                } else {
                    stopIfIdle()
                    upstream
                }
                return active.open(dataSpec)
            }

            override fun read(buffer: ByteArray, offset: Int, length: Int) =
                active.read(buffer, offset, length)

            override fun getUri(): Uri? = active.uri

            override fun getResponseHeaders(): Map<String, List<String>> = active.responseHeaders

            override fun close() = active.close()
        }
    }

    private inner class TimeshiftDataSource : BaseDataSource(true) {
        private var session: LiveTimeshiftSession? = null
        private var uri: Uri? = null
        private var tables = ByteArray(0)
        private var tablePosition = 0
        private var from = 0L
        private var position = 0L
        private var generation = 0

        override fun open(dataSpec: DataSpec): Long {
            transferInitializing(dataSpec)
            val current = acquire(dataSpec.uri.toString())
            session = current
            val (reader, point) = current.beginRead()
            generation = reader
            uri = dataSpec.uri
            tables = if (point == null) ByteArray(0) else current.buffer.tables()
            tablePosition = minOf(dataSpec.position, tables.size.toLong()).toInt()
            from = point?.offset ?: 0L
            position = from + (dataSpec.position - tables.size).coerceAtLeast(0L)
            transferStarted(dataSpec)
            return C.LENGTH_UNSET.toLong()
        }

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
            if (length == 0) return 0
            val current = session ?: throw IOException("Live timeshift is closed")
            val count = if (tablePosition < tables.size) {
                minOf(length, tables.size - tablePosition).also {
                    tables.copyInto(buffer, offset, tablePosition, tablePosition + it)
                    tablePosition += it
                }
            } else {
                val read = try {
                    current.buffer.read(position, buffer, offset, length, from)
                } catch (_: InterruptedException) {
                    throw InterruptedIOException()
                } catch (_: IOException) {
                    // The player retries errors silently, replaying old data. The engine
                    // sees the session is unsupported once playback runs dry.
                    current.recordingUnreadable()
                    awaitReopen(current)
                }
                if (read < 0) awaitReopen(current)
                position += read
                current.reportRead(generation, position)
                read
            }
            bytesTransferred(count)
            return count
        }

        /**
         * Never reports end of input: that would move the playlist on to the next channel.
         * Waits until the player reopens or cancels this load.
         */
        private fun awaitReopen(current: LiveTimeshiftSession): Nothing {
            current.reportStall(generation)
            while (true) {
                try {
                    Thread.sleep(200L)
                } catch (_: InterruptedException) {
                    throw InterruptedIOException()
                }
            }
        }

        override fun getUri(): Uri? = uri

        override fun close() {
            if (session == null) return
            session = null
            uri = null
            release()
            transferEnded()
        }
    }
}
