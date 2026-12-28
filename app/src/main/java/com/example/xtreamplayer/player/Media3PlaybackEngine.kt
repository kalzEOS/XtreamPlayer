package com.example.xtreamplayer.player

import com.example.xtreamplayer.R
import android.widget.Toast
import android.os.Looper
import android.os.Handler
import android.os.SystemClock
import android.content.Context
import android.app.ActivityManager
import android.net.Uri
import android.media.audiofx.LoudnessEnhancer
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaItem.SubtitleConfiguration
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.example.xtreamplayer.PlaybackQueueItem
import com.example.xtreamplayer.settings.LiveBufferMode
import com.example.xtreamplayer.settings.SettingsState
import okhttp3.OkHttpClient
import timber.log.Timber

@OptIn(UnstableApi::class)
class Media3PlaybackEngine(
    context: Context,
    private val httpClient: OkHttpClient
) : PlaybackEngine {
    private val appContext = context.applicationContext
    private val playbackDataSourceFactory =
        DefaultDataSource.Factory(
            appContext,
            OkHttpDataSource.Factory(httpClient)
                .setUserAgent(PLAYBACK_USER_AGENT)
        )
    private val mediaSourceFactory = DefaultMediaSourceFactory(playbackDataSourceFactory)
    private val timeshift = LiveTimeshiftDataSourceFactory(
        playbackDataSourceFactory,
        httpClient,
        java.io.File(appContext.cacheDir, "live-timeshift"),
        PLAYBACK_USER_AGENT
    )
    private val mainMediaSourceFactory = DefaultMediaSourceFactory(timeshift)

    /** Stream time the current timeshift reader started at. */
    private var timeshiftAnchorMs = 0L
    /** Normal distance between the newest data and the picture when watching live. */
    private var timeshiftLiveLagMs = 0L
    private var timeshifted = false
    /** The viewer rewound or paused; until then a live channel is kept at live. */
    private var holdingDelay = false
    private var liveMediaIds: Set<String> = emptySet()
    private val freezeGuard = LiveFreezeGuard()
    /**
     * Set by the player view. True keeps the last frame up while the same channel reloads;
     * false lets a new channel start from black.
     */
    var holdPicture: (Boolean) -> Unit = {}
    /** Dual screen retries its tiles itself, so the freeze guard stays out of it. */
    var dualScreen = false
    // Delay behind live = base delay + wall time passed - stream time played since the mark.
    private var behindBaseMs = 0L
    private var markClockMs = 0L
    private var markPositionMs = 0L
    private var settling = false
    private var deadCandidateMediaId: String? = null
    private var openGeneration = 0
    private var lastJumpClockMs = 0L
    private var nativeLiveBaselineMs: Long? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val renderersFactory = DefaultRenderersFactory(appContext)
        .setEnableDecoderFallback(true)
        .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
    private var bufferProfile: BufferProfile = BufferProfile.VOD
    private val audioAttributes = AudioAttributes.Builder()
        .setUsage(C.USAGE_MEDIA)
        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
        .build()
    private val playerListener =
        object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                updateLoudnessEnhancer(audioSessionId)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) deadCandidateMediaId = null
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (!playWhenReady && timeshiftSession() != null) holdingDelay = true
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                Timber.w("Player error: %s", error.errorCodeName)
                // Only the direct attempt after a failed recording is reported here.
                val mediaId = player.currentMediaItem?.mediaId ?: return
                if (mediaId != deadCandidateMediaId) return
                deadCandidateMediaId = null
                Toast.makeText(appContext, R.string.live_channel_not_responding, Toast.LENGTH_LONG)
                    .show()
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int
            ) {
                // Live repeats its item, so a source that only has a short clip loops it forever
                // with the picture moving. A long run that ends is left to repeat as before.
                if (reason != Player.DISCONTINUITY_REASON_AUTO_TRANSITION) return
                if (oldPosition.mediaItemIndex != newPosition.mediaItemIndex) return
                if (dualScreen || newPosition.mediaItem?.mediaId !in liveMediaIds) return
                if (oldPosition.positionMs >= SHORT_LOOP_MS) return
                mainHandler.post(::restartLoopingChannel)
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED) return
                holdPicture(false)
                timeshift.restore()
                resetTimeshiftPosition()
            }
        }
    private var lastSettings: SettingsState = SettingsState()
    private var currentLiveTargetOffsetMs: Long? = null
    var player: ExoPlayer = buildPlayer(buildLoadControl(bufferProfile, lastSettings))
    private var currentMedia: Uri? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var loudnessSessionId: Int = C.AUDIO_SESSION_ID_UNSET
    private var boostDb: Float = 0f
    private var hasAppliedSettings = false
    private var appliedFrameRateStrategy: Int = C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_OFF
    private var subtitleTrackSelectionListener: Player.Listener? = null

    init {
        updateLoudnessEnhancer(player.audioSessionId)
    }

    fun setMedia(uri: Uri) {
        if (currentMedia == uri) return
        currentMedia = uri
        val mediaItem =
            MediaItem.Builder()
                .setUri(uri)
                .setMimeType(guessMimeType(uri))
                .build()
        player.setMediaItem(mediaItem)
        player.prepare()
    }

    fun setQueue(items: List<PlaybackQueueItem>, startIndex: Int, liveTargetOffsetMs: Long? = null) {
        if (items.isEmpty()) return
        currentLiveTargetOffsetMs = liveTargetOffsetMs
        holdPicture(false)
        resetTimeshiftPosition()
        liveMediaIds = items
            .filter { it.type == com.example.xtreamplayer.content.ContentType.LIVE }
            .map { it.mediaId }
            .toSet()
        // Raw transport streams are recorded locally; HLS keeps its own seekable window.
        timeshift.register(
            items.filter { liveRewindEnabled && it.type == com.example.xtreamplayer.content.ContentType.LIVE }
                .map { it.uri.toString() }
                .filterNot { it.substringBefore('?').endsWith(".m3u8", ignoreCase = true) }
                .toSet()
        )
        mainHandler.removeCallbacks(stallCheck)
        mainHandler.post(stallCheck)
        val liveConfig = buildLiveConfiguration(liveTargetOffsetMs)
        val mediaItems = items.map { item ->
            MediaItem.Builder()
                .setUri(item.uri)
                .setMediaId(item.mediaId)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(item.title)
                        .build()
                )
                .setMimeType(guessMimeType(item.uri))
                .setLiveConfiguration(liveConfig)
                .build()
        }
        val safeIndex = startIndex.coerceIn(0, mediaItems.lastIndex)
        player.setMediaItems(mediaItems, safeIndex, 0L)
        player.prepare()
    }

    @OptIn(UnstableApi::class)
    override fun applySettings(settings: SettingsState) {
        val previousSettings = lastSettings
        val isFirstApply = !hasAppliedSettings
        lastSettings = settings
        hasAppliedSettings = true

        // Auto-play is handled manually in UI for series episodes only.
        // Only reset on first apply — subsequent applies must not clobber a repeat-mode pin
        // set by dual-screen mode (which uses REPEAT_MODE_ONE to prevent live queue advance).
        if (isFirstApply) {
            player.repeatMode = Player.REPEAT_MODE_OFF
        }

        if (isFirstApply || previousSettings.matchFrameRateEnabled != settings.matchFrameRateEnabled) {
            val targetStrategy = desiredFrameRateStrategy(settings.matchFrameRateEnabled)
            applyFrameRateStrategyIfNeeded(targetStrategy)
        }

        if (isFirstApply || previousSettings.subtitlesEnabled != settings.subtitlesEnabled) {
            val builder = player.trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !settings.subtitlesEnabled)
                .setAudioOffloadPreferences(
                    TrackSelectionParameters.AudioOffloadPreferences.Builder()
                        .setAudioOffloadMode(
                            TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_DISABLED
                        )
                        .build()
                )
            player.trackSelectionParameters = builder.build()
        }

        if (
            previousSettings.vodBufferEnabled != settings.vodBufferEnabled ||
                previousSettings.vodBufferSeconds != settings.vodBufferSeconds
        ) {
            if (bufferProfile == BufferProfile.VOD) {
                rebuildPlayerPreservingState()
            }
        }

        if (previousSettings.liveBufferMode != settings.liveBufferMode) {
            if (bufferProfile == BufferProfile.LIVE ||
                bufferProfile == BufferProfile.LIVE_HIGH ||
                bufferProfile == BufferProfile.LIVE_VERY_HIGH
            ) {
                currentLiveTargetOffsetMs = when (settings.liveBufferMode) {
                    LiveBufferMode.NORMAL -> null
                    LiveBufferMode.HIGH -> 15_000L
                    LiveBufferMode.VERY_HIGH -> 30_000L
                }
                rebuildPlayerPreservingState()
            }
        }
    }

    val liveRewindEnabled: Boolean get() = lastSettings.liveRewindEnabled

    /** How far back playback can go and how far behind live it is; null if it cannot rewind. */
    fun liveRewindState(): LiveRewindState? {
        if (!liveRewindEnabled) return null
        val session = timeshiftSession()
        if (session == null) {
            if (!player.isCurrentMediaItemLive || !player.isCurrentMediaItemSeekable) return null
            val offset = player.currentLiveOffset.takeIf { it != C.TIME_UNSET } ?: return null
            // Measured once per channel: it must not move as the viewer rewinds.
            val normal = currentLiveTargetOffsetMs
                ?: nativeLiveBaselineMs
                ?: offset.coerceAtMost(10_000L).also { nativeLiveBaselineMs = it }
            val behind = (offset - normal).coerceAtLeast(0L)
            val available = minOf(LIVE_REWIND_LIMIT_MS - behind, player.currentPosition)
            return LiveRewindState(behind, available.coerceAtLeast(0L))
        }
        if (!session.buffer.hasData()) return null
        val position = timeshiftAnchorMs + player.currentPosition
        val measured = timeshiftBehindMs(session, position)
        val behind = if (holdingDelay) measured else 0L
        val available = minOf(LIVE_REWIND_LIMIT_MS - behind, position - session.buffer.oldestTimeMs())
        return LiveRewindState(behind, available.coerceAtLeast(0L))
    }

    private fun timeshiftBehindMs(session: LiveTimeshiftSession, position: Long): Long {
        val playing = player.isPlaying
        if (settling) {
            if (!playing && player.playWhenReady) return behindBaseMs
            settling = false
            markTimeshift(position)
        }
        if (!timeshifted && playing) {
            timeshiftLiveLagMs = (session.buffer.latestTimeMs() - position).coerceAtLeast(0L)
            behindBaseMs = 0L
            markTimeshift(position)
        }
        if (markClockMs == 0L) return 0L
        val behind = (behindBaseMs + SystemClock.elapsedRealtime() - markClockMs -
            (position - markPositionMs)).coerceAtLeast(0L)
        if (behind >= LIVE_BEHIND_THRESHOLD_MS) timeshifted = true
        return behind
    }

    private fun markTimeshift(position: Long) {
        markClockMs = SystemClock.elapsedRealtime()
        markPositionMs = position
    }

    fun seekLive(deltaMs: Long): Boolean {
        val state = liveRewindState() ?: return false
        if (deltaMs < 0 && state.availableMs < 3_000L) return false
        if (deltaMs > 0 && state.behindMs <= deltaMs + 1_000L) {
            returnToLive()
            return true
        }
        val step = if (deltaMs < 0) -minOf(-deltaMs, state.availableMs) else deltaMs
        val session = timeshiftSession()
        if (session == null) {
            player.seekTo((player.currentPosition + step).coerceAtLeast(0L))
        } else {
            val position = timeshiftAnchorMs + player.currentPosition
            // Going forward must move: never land at or before the current position.
            val floor = if (step < 0) position - state.availableMs else position + 1L
            val point = session.buffer.pointAt(position + step, floor, forward = step > 0)
            behindBaseMs = (state.behindMs + position - point.timeMs).coerceIn(0L, LIVE_REWIND_LIMIT_MS)
            timeshifted = true
            holdingDelay = true
            openTimeshiftAt(session, point)
        }
        return true
    }

    fun returnToLive() {
        val session = timeshiftSession()
        if (session == null) {
            player.seekToDefaultPosition()
        } else {
            timeshifted = false
            holdingDelay = false
            behindBaseMs = 0L
            // Keep at least the buffer setting's cushion so live playback does not stall.
            val lag = maxOf(timeshiftLiveLagMs, bufferProfile.bufferForPlaybackAfterRebufferMs.toLong())
            openTimeshiftAt(session, session.buffer.pointNearLive(lag))
        }
        player.play()
    }

    private fun timeshiftSession(): LiveTimeshiftSession? =
        timeshift.sessionFor(player.currentMediaItem?.localConfiguration?.uri?.toString())

    private fun openTimeshiftAt(
        session: LiveTimeshiftSession,
        point: TimeshiftPoint,
        retryIfStuck: Boolean = true
    ) {
        val generation = ++openGeneration
        if (retryIfStuck) {
            mainHandler.postDelayed({ reopenIfStuck(session, point, generation) }, STUCK_REOPEN_DELAY_MS)
        }
        session.jumpTo(point)
        lastJumpClockMs = SystemClock.elapsedRealtime()
        timeshiftAnchorMs = point.timeMs
        settling = true
        holdPicture(true)
        // Rebuilding the playlist reopens the source without passing through an idle player.
        val items = (0 until player.mediaItemCount).map(player::getMediaItemAt)
        player.setMediaItems(items, player.currentMediaItemIndex, 0L)
        player.prepare()
    }

    /** Safety net for a jump that never starts showing: reload it once. */
    private fun reopenIfStuck(session: LiveTimeshiftSession, point: TimeshiftPoint, generation: Int) {
        if (generation != openGeneration || timeshiftSession() !== session) return
        val state = player.playbackState
        if (!player.playWhenReady || state == Player.STATE_IDLE) return
        if (player.currentPosition >= 500L) return
        Timber.w(
            "Live timeshift stuck after jump: state=%d position=%d buffered=%d",
            state, player.currentPosition, player.bufferedPosition
        )
        val floor = point.timeMs - (LIVE_REWIND_LIMIT_MS - behindBaseMs).coerceAtLeast(0L)
        val retry = session.buffer.pointAt(point.timeMs - 2_000L, floor)
        behindBaseMs += (point.timeMs - retry.timeMs).coerceAtLeast(0L)
        openTimeshiftAt(session, retry, retryIfStuck = false)
    }

    /** Why a rewind press did nothing, as a message for the viewer. */
    fun liveRewindRefusal(): Int {
        val state = liveRewindState()
        return when {
            state != null && state.behindMs >= LIVE_REWIND_LIMIT_MS - 3_000L -> R.string.live_rewind_maximum
            state != null || timeshiftSession()?.unsupported == false -> R.string.live_rewind_warming_up
            else -> R.string.live_rewind_unavailable
        }
    }

    /** Reloads the channel once playback has drained up to a reconnect or evicted range. */
    private fun resumeStalledTimeshift() {
        val session = timeshiftSession() ?: return
        if (!player.playWhenReady || player.playbackState != Player.STATE_BUFFERING) return
        // The recorder gave up. The player does not reliably report that on a live stream.
        if (session.unsupported) return playDirectly(session)
        if (!session.stalled) return
        // A jump reads up to a break before its picture starts; give it time to show.
        if (SystemClock.elapsedRealtime() - lastJumpClockMs < JUMP_GRACE_MS) return
        val point = session.buffer.pointFrom(session.readOffset)
        if (!session.buffer.hasDataAt(point.offset)) return
        if (!holdingDelay) return catchUpToLive("after a reconnect")
        val behind = liveRewindState()?.behindMs ?: 0L
        val position = timeshiftAnchorMs + player.currentPosition
        behindBaseMs = (behind - (point.timeMs - position)).coerceAtLeast(0L)
        timeshifted = behindBaseMs >= LIVE_BEHIND_THRESHOLD_MS
        Timber.i("Live timeshift resuming after a break: behind %d ms to %d ms", behind, behindBaseMs)
        openTimeshiftAt(session, point)
    }

    private fun playDirectly(session: LiveTimeshiftSession) {
        Timber.w("Live timeshift unavailable, playing the channel directly")
        deadCandidateMediaId = player.currentMediaItem?.mediaId
        timeshift.unregister(session.url)
        resetTimeshiftPosition()
        player.stop()
        player.seekToDefaultPosition()
        player.prepare()
    }

    /** Freezes add delay. Returns to live, or back inside the limit when a delay was chosen. */
    private fun limitLiveDelay() {
        val session = timeshiftSession() ?: return
        if (!session.buffer.hasData()) return
        // Measured during a freeze too, but only acted on once the picture moves again.
        val behind = timeshiftBehindMs(session, timeshiftAnchorMs + player.currentPosition)
        if (!player.isPlaying || settling) return
        if (SystemClock.elapsedRealtime() - lastJumpClockMs < JUMP_GRACE_MS) return
        if (!holdingDelay) {
            if (behind >= CATCH_UP_AFTER_MS) catchUpToLive("after $behind ms behind")
        } else if (behind > LIVE_REWIND_LIMIT_MS + CATCH_UP_AFTER_MS) {
            Timber.i("Live delay over the limit: %d ms", behind)
            seekLive(behind - LIVE_REWIND_LIMIT_MS)
            showMessage(R.string.live_delay_limit)
        }
    }

    private fun catchUpToLive(reason: String) {
        Timber.i("Live catching up %s", reason)
        returnToLive()
        showMessage(R.string.live_caught_up)
    }

    private fun checkForFreeze() {
        val mediaId = player.currentMediaItem?.mediaId?.takeIf { it in liveMediaIds }
        val state = player.playbackState
        // An idle player without an error was stopped on purpose. A live stream never ends on
        // purpose.
        val shouldPlay = mediaId != null && player.playWhenReady && !dualScreen &&
            (state != Player.STATE_IDLE || player.playerError != null) &&
            player.playbackSuppressionReason == Player.PLAYBACK_SUPPRESSION_REASON_NONE
        val now = SystemClock.elapsedRealtime()
        when (freezeGuard.tick(shouldPlay, mediaId, pictureProgress(), now)) {
            LiveFreezeGuard.Action.NONE -> Unit
            LiveFreezeGuard.Action.RECONNECT -> {
                Timber.w("Live picture frozen (state=%d), reconnecting", state)
                reconnectLive()
                showMessage(R.string.live_reconnecting)
            }
            LiveFreezeGuard.Action.GIVE_UP -> {
                Timber.w("Live picture still frozen (state=%d), giving up", state)
                showMessage(R.string.live_keeps_freezing)
            }
        }
    }

    /**
     * Video frames drawn, because the position keeps advancing with the sound when only the
     * picture is stuck. Audio channels, and video nobody can see, go by position.
     */
    private fun pictureProgress(): Long {
        val process = ActivityManager.RunningAppProcessInfo()
        ActivityManager.getMyMemoryState(process)
        val onScreen =
            process.importance <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
        val frames = player.videoDecoderCounters?.takeIf { onScreen && player.videoFormat != null }
            ?: return player.currentPosition
        frames.ensureUpdated()
        return frames.renderedOutputBufferCount.toLong()
    }

    /** Claims one of the shared reconnects for a player error; false once they are used up. */
    fun claimLiveRetry(): Boolean =
        when (freezeGuard.retry(player.currentMediaItem?.mediaId)) {
            LiveFreezeGuard.Action.RECONNECT -> true
            LiveFreezeGuard.Action.GIVE_UP -> {
                showMessage(R.string.live_keeps_freezing)
                false
            }
            LiveFreezeGuard.Action.NONE -> false
        }

    private fun restartLoopingChannel() {
        val action = freezeGuard.retry(player.currentMediaItem?.mediaId)
        Timber.w("Live stream is looping: %s", action)
        if (action == LiveFreezeGuard.Action.RECONNECT) {
            reconnectLive()
            showMessage(R.string.live_reconnecting)
        } else {
            player.stop()
            showMessage(R.string.live_keeps_freezing)
        }
    }

    private var suspended = false

    /** Lets go of the provider connection while the app is off screen. */
    fun suspendLive() {
        if (player.playbackState == Player.STATE_IDLE && player.playerError == null) return
        suspended = true
        player.stop()
        timeshift.stop()
        resetTimeshiftPosition()
    }

    /** Back on screen: the channel starts again at live, still paused if it was paused. */
    fun resumeLive() {
        if (!suspended) return
        suspended = false
        timeshift.restore()
        player.seekToDefaultPosition()
        player.prepare()
    }

    /** Swaps the playing item for another source and keeps the rest of the channel list. */
    fun replaceCurrentItem(item: MediaItem) {
        val items = MutableList(player.mediaItemCount, player::getMediaItemAt)
        val index = player.currentMediaItemIndex
        if (index !in items.indices) return
        items[index] = item
        player.setMediaItems(items, index, C.TIME_UNSET)
    }

    /** What leaving the channel and opening it again does: a new connection, at live. */
    private fun reconnectLive() {
        holdPicture(true)
        player.stop()
        timeshift.stop()
        timeshift.restore()
        resetTimeshiftPosition()
        player.seekToDefaultPosition()
        player.prepare()
    }

    private fun showMessage(message: Int) {
        Toast.makeText(appContext, message, Toast.LENGTH_LONG).show()
    }

    private val stallCheck = object : Runnable {
        override fun run() {
            resumeStalledTimeshift()
            limitLiveDelay()
            checkForFreeze()
            if (liveMediaIds.isNotEmpty()) mainHandler.postDelayed(this, 500L)
        }
    }

    private fun resetTimeshiftPosition() {
        nativeLiveBaselineMs = null
        timeshiftAnchorMs = 0L
        timeshiftLiveLagMs = 0L
        timeshifted = false
        holdingDelay = false
        behindBaseMs = 0L
        markClockMs = 0L
        settling = false
    }

    private var openScreens = 0
    private var released = false

    /** The engine outlives the screen that released it, so a reopened app needs a new player. */
    fun attach() {
        openScreens++
        if (released) {
            released = false
            reset()
        }
    }

    /** Android can destroy the old screen after the new one opened, so the last one releases. */
    fun detach(closing: Boolean) {
        openScreens--
        if (closing && openScreens == 0) {
            released = true
            release()
        }
    }

    private fun release() {
        mainHandler.removeCallbacksAndMessages(null)
        timeshift.stop()
        clearSubtitleTrackSelectionListener(player)
        player.removeListener(playerListener)
        loudnessEnhancer?.release()
        loudnessEnhancer = null
        player.release()
    }

    fun reset() {
        timeshift.stop()
        val oldPlayer = player
        clearSubtitleTrackSelectionListener(oldPlayer)
        oldPlayer.removeListener(playerListener)
        oldPlayer.release()
        loudnessEnhancer?.release()
        loudnessEnhancer = null
        loudnessSessionId = C.AUDIO_SESSION_ID_UNSET
        currentMedia = null
        player = buildPlayer(buildLoadControl(bufferProfile, lastSettings))
        updateLoudnessEnhancer(player.audioSessionId)
        // A new player has none of the settings the old one was given.
        appliedFrameRateStrategy = C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_OFF
        hasAppliedSettings = false
        applySettings(lastSettings)
        setAudioBoostDb(boostDb)
    }

    fun setBufferProfile(profile: BufferProfile) {
        if (bufferProfile == profile) return
        bufferProfile = profile
        rebuildPlayerPreservingState()
    }

    fun createSecondaryLivePlayer(): ExoPlayer {
        return buildPlayer(
            loadControl = buildLoadControl(BufferProfile.LIVE_SECONDARY, lastSettings),
            handleAudioFocus = false,
            attachEngineListener = false
        ).apply {
            volume = 0f
        }
    }

    fun getAudioBoostDb(): Float = boostDb

    fun setAudioBoostDb(db: Float) {
        boostDb = db.coerceIn(0f, MAX_BOOST_DB)
        val targetGainMb = (boostDb * 100).toInt()
        val enhancer = loudnessEnhancer
        if (enhancer != null) {
            val applyResult = runCatching {
                enhancer.setTargetGain(targetGainMb)
                enhancer.enabled = boostDb > 0f
            }
            if (applyResult.isFailure) {
                Timber.w(
                    applyResult.exceptionOrNull(),
                    "Failed to apply loudness boost; resetting enhancer"
                )
                runCatching { enhancer.release() }
                loudnessEnhancer = null
                loudnessSessionId = C.AUDIO_SESSION_ID_UNSET
            }
        }
    }

    private fun updateLoudnessEnhancer(sessionId: Int) {
        if (sessionId == C.AUDIO_SESSION_ID_UNSET || sessionId == loudnessSessionId) {
            return
        }
        loudnessSessionId = sessionId
        loudnessEnhancer?.release()
        loudnessEnhancer =
            runCatching {
                LoudnessEnhancer(sessionId).apply {
                    enabled = boostDb > 0f
                    setTargetGain((boostDb * 100).toInt())
                }
            }.getOrNull()
    }

    companion object {
        private const val MAX_BOOST_DB = 12f
        private const val MAX_TRACK_CHANGES_WITHOUT_SUBTITLE_SELECTION = 6
        private const val PLAYBACK_USER_AGENT = "XtreamPlayer"
        const val LIVE_REWIND_LIMIT_MS = 40_000L
        const val LIVE_BEHIND_THRESHOLD_MS = 3_000L
        private const val JUMP_GRACE_MS = 2_000L
        private const val CATCH_UP_AFTER_MS = 5_000L
        private const val SHORT_LOOP_MS = 30_000L
        private const val STUCK_REOPEN_DELAY_MS = 6_000L
    }

    private fun clearSubtitleTrackSelectionListener(targetPlayer: Player) {
        subtitleTrackSelectionListener?.let { listener ->
            runCatching { targetPlayer.removeListener(listener) }
            subtitleTrackSelectionListener = null
        }
    }

    private fun buildPlayer(
        loadControl: DefaultLoadControl,
        handleAudioFocus: Boolean = true,
        attachEngineListener: Boolean = true
    ): ExoPlayer {
        return ExoPlayer.Builder(appContext, renderersFactory)
            .setLoadControl(loadControl)
            // Only the main player records; a second screen streams directly.
            .setMediaSourceFactory(if (attachEngineListener) mainMediaSourceFactory else mediaSourceFactory)
            .setSeekBackIncrementMs(SEEK_BACK_INCREMENT_MS)
            .setSeekForwardIncrementMs(SEEK_FORWARD_INCREMENT_MS)
            .build()
            .apply {
                setAudioAttributes(audioAttributes, handleAudioFocus)
                setHandleAudioBecomingNoisy(true)
                volume = 1f
                if (attachEngineListener) {
                    addListener(playerListener)
                }
            }
    }

    private fun rebuildPlayerPreservingState() {
        val oldPlayer = player
        val mediaItems =
            if (oldPlayer.mediaItemCount > 0) {
                (0 until oldPlayer.mediaItemCount).map { index ->
                    oldPlayer.getMediaItemAt(index)
                }
            } else {
                emptyList()
            }
        val currentIndex = oldPlayer.currentMediaItemIndex
        val currentPosition = oldPlayer.currentPosition
        val playWhenReady = oldPlayer.playWhenReady
        val trackParameters = oldPlayer.trackSelectionParameters

        clearSubtitleTrackSelectionListener(oldPlayer)
        oldPlayer.removeListener(playerListener)
        oldPlayer.release()
        loudnessEnhancer?.release()
        loudnessEnhancer = null
        loudnessSessionId = C.AUDIO_SESSION_ID_UNSET

        player = buildPlayer(buildLoadControl(bufferProfile, lastSettings))
        player.trackSelectionParameters = trackParameters
        updateLoudnessEnhancer(player.audioSessionId)
        setAudioBoostDb(boostDb)
        appliedFrameRateStrategy = C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_OFF
        hasAppliedSettings = false
        applySettings(lastSettings)

        if (mediaItems.isNotEmpty()) {
            val safeIndex = currentIndex.coerceAtLeast(0)
            val liveConfig = buildLiveConfiguration(currentLiveTargetOffsetMs)
            val rebuiltItems = mediaItems.map { it.buildUpon().setLiveConfiguration(liveConfig).build() }
            player.setMediaItems(rebuiltItems, safeIndex, currentPosition)
            player.prepare()
            player.playWhenReady = playWhenReady
        }
    }

    private fun buildLiveConfiguration(targetOffsetMs: Long?): MediaItem.LiveConfiguration {
        return targetOffsetMs?.let { targetMs ->
            MediaItem.LiveConfiguration.Builder()
                .setTargetOffsetMs(targetMs)
                .setMinOffsetMs((targetMs * 2 / 3).coerceAtLeast(5_000L))
                .setMaxOffsetMs(targetMs * 2)
                .build()
        } ?: MediaItem.LiveConfiguration.UNSET
    }

    private fun guessMimeType(uri: Uri): String? {
        val candidate = uri.toString().lowercase()
        return if (candidate.contains(".m3u8")) {
            MimeTypes.APPLICATION_M3U8
        } else {
            null
        }
    }

    @OptIn(UnstableApi::class)
    fun getAvailableAudioTracks(): List<AudioTrackInfo> {
        val tracks = mutableListOf<AudioTrackInfo>()
        val currentTracks = player.currentTracks

        currentTracks.groups.forEachIndexed { groupIndex, trackGroup ->
            if (trackGroup.type == C.TRACK_TYPE_AUDIO) {
                for (i in 0 until trackGroup.length) {
                    val format = trackGroup.getTrackFormat(i)
                    val languageCode = format.language ?: "und"
                    val languageName = getLanguageName(languageCode)
                    val label = buildAudioTrackLabel(format, languageName)
                    val isSelected = trackGroup.isTrackSelected(i)
                    val isSupported = trackGroup.isTrackSupported(i)
                    tracks.add(
                        AudioTrackInfo(
                            groupIndex,
                            i,
                            label,
                            languageName,
                            isSelected,
                            isSupported
                        )
                    )
                }
            }
        }
        return tracks
    }

    fun isVideoOverrideActive(): Boolean {
        val overrides = player.trackSelectionParameters.overrides
        if (overrides.isEmpty()) return false
        return player.currentTracks.groups.any { group ->
            group.type == C.TRACK_TYPE_VIDEO && overrides.containsKey(group.mediaTrackGroup)
        }
    }

    @OptIn(UnstableApi::class)
    fun getAvailableSubtitleTracks(): List<SubtitleTrackInfo> {
        val tracks = mutableListOf<SubtitleTrackInfo>()
        val currentTracks = player.currentTracks

        currentTracks.groups.forEachIndexed { groupIndex, trackGroup ->
            if (trackGroup.type == C.TRACK_TYPE_TEXT) {
                for (i in 0 until trackGroup.length) {
                    val format = trackGroup.getTrackFormat(i)
                    val languageCode = format.language ?: "und"
                    val languageName = getLanguageName(languageCode)
                    val isForced =
                        (format.selectionFlags and C.SELECTION_FLAG_FORCED) != 0 ||
                            format.label?.contains("forced", ignoreCase = true) == true
                    val label = buildSubtitleTrackLabel(format, languageName, isForced)
                    val isSelected = trackGroup.isTrackSelected(i)
                    val isSupported = trackGroup.isTrackSupported(i)
                    tracks.add(
                        SubtitleTrackInfo(
                            groupIndex = groupIndex,
                            trackIndex = i,
                            label = label,
                            language = languageName,
                            isSelected = isSelected,
                            isSupported = isSupported,
                            isForced = isForced
                        )
                    )
                }
            }
        }
        return tracks
    }

    @OptIn(UnstableApi::class)
    fun getAvailableVideoTracks(): List<VideoTrackInfo> {
        val tracks = mutableListOf<VideoTrackInfo>()
        val currentTracks = player.currentTracks

        currentTracks.groups.forEachIndexed { groupIndex, trackGroup ->
            if (trackGroup.type == C.TRACK_TYPE_VIDEO) {
                for (i in 0 until trackGroup.length) {
                    val format = trackGroup.getTrackFormat(i)
                    val label = buildVideoTrackLabel(format)
                    val isSelected = trackGroup.isTrackSelected(i)
                    val isSupported = trackGroup.isTrackSupported(i)
                    tracks.add(
                        VideoTrackInfo(
                            groupIndex,
                            i,
                            label,
                            format.width,
                            format.height,
                            format.bitrate,
                            isSelected,
                            isSupported
                        )
                    )
                }
            }
        }
        return tracks
    }

    @OptIn(UnstableApi::class)
    fun selectAudioTrack(groupIndex: Int, trackIndex: Int) {
        val currentTracks = player.currentTracks
        if (groupIndex >= currentTracks.groups.size) return

        val trackGroup = currentTracks.groups[groupIndex]
        if (trackGroup.type != C.TRACK_TYPE_AUDIO) return
        if (trackIndex < 0 || trackIndex >= trackGroup.length) return
        if (!trackGroup.isTrackSupported(trackIndex)) return

        // Preserve playback state
        val wasPlaying = player.isPlaying

        val builder = player.trackSelectionParameters.buildUpon()
        builder.setOverrideForType(
            TrackSelectionOverride(
                trackGroup.mediaTrackGroup,
                listOf(trackIndex)
            )
        )
        player.trackSelectionParameters = builder.build()

        // Restore playback state
        if (wasPlaying && !player.isPlaying) {
            player.play()
        }
    }

    @OptIn(UnstableApi::class)
    fun applyAccessibilityAudioPreference() {
        val currentTracks = player.currentTracks
        if (currentTracks.groups.isEmpty()) return
        val selected = findSelectedAudioTrack(currentTracks)

        if (selected != null && !selected.isAccessibilityAudio) return
        val preferredLanguage = selected?.format?.language
        val candidate =
            findAudioTrackCandidate(
                tracks = currentTracks,
                requireAccessibilityAudio = false,
                preferredLanguage = preferredLanguage
            )
                ?: findAudioTrackCandidate(
                    tracks = currentTracks,
                    requireAccessibilityAudio = false,
                    preferredLanguage = null
                )
        if (candidate != null) {
            selectAudioTrack(candidate.groupIndex, candidate.trackIndex)
        }
    }

    @OptIn(UnstableApi::class)
    fun selectVideoTrack(groupIndex: Int, trackIndex: Int) {
        val currentTracks = player.currentTracks
        if (groupIndex >= currentTracks.groups.size) return

        val trackGroup = currentTracks.groups[groupIndex]
        if (trackGroup.type != C.TRACK_TYPE_VIDEO) return
        if (trackIndex < 0 || trackIndex >= trackGroup.length) return
        if (!trackGroup.isTrackSupported(trackIndex)) return

        val wasPlaying = player.isPlaying
        val builder = player.trackSelectionParameters.buildUpon()
        builder.setOverrideForType(
            TrackSelectionOverride(
                trackGroup.mediaTrackGroup,
                listOf(trackIndex)
            )
        )
        player.trackSelectionParameters = builder.build()

        if (wasPlaying && !player.isPlaying) {
            player.play()
        }
    }

    @OptIn(UnstableApi::class)
    fun selectSubtitleTrack(groupIndex: Int, trackIndex: Int) {
        val currentTracks = player.currentTracks
        if (groupIndex >= currentTracks.groups.size) return

        val trackGroup = currentTracks.groups[groupIndex]
        if (trackGroup.type != C.TRACK_TYPE_TEXT) return
        if (trackIndex < 0 || trackIndex >= trackGroup.length) return
        if (!trackGroup.isTrackSupported(trackIndex)) return

        val wasPlaying = player.isPlaying
        val builder = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .setOverrideForType(
                TrackSelectionOverride(
                    trackGroup.mediaTrackGroup,
                    listOf(trackIndex)
                )
            )
        player.trackSelectionParameters = builder.build()

        if (wasPlaying && !player.isPlaying) {
            player.play()
        }
    }

    @OptIn(UnstableApi::class)
    fun addSubtitle(
        subtitleUri: Uri,
        language: String = "en",
        label: String = "Downloaded",
        mimeType: String = MimeTypes.APPLICATION_SUBRIP,
        // False attaches and picks the track but leaves subtitles switched off.
        enabled: Boolean = true,
        reload: Boolean = true,
        // Which track to end up on, when it is not the file being attached.
        pick: Pair<String, String>? = null
    ) {
        val currentItem = player.currentMediaItem ?: return
        clearSubtitleTrackSelectionListener(player)

        Timber.d("Adding subtitle: uri=$subtitleUri, language=$language, mimeType=$mimeType")

        // Verify file exists if it's a file URI
        if (subtitleUri.scheme == "file") {
            val file = java.io.File(subtitleUri.path ?: "")
            if (file.exists()) {
                Timber.d("Subtitle file exists: ${file.absolutePath}, size=${file.length()} bytes")
            } else {
                Timber.e("Subtitle file does not exist: ${file.absolutePath}")
                return
            }
        }

        val subtitleConfig = SubtitleConfiguration.Builder(subtitleUri)
            .setMimeType(mimeType)
            .setLanguage(language)
            .setLabel(label)
            .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
            .build()

        val alreadyConfigured =
            currentItem.localConfiguration
                ?.subtitleConfigurations
                ?.any { existing ->
                    existing.uri == subtitleUri &&
                        existing.mimeType == mimeType &&
                        existing.language == language
                } == true
        // A file is reloaded to pick up changes, unless the caller only wants it selected.
        val keepItem = alreadyConfigured && (subtitleUri.scheme != "file" || !reload)

        val newItem = currentItem.buildUpon()
            .setSubtitleConfigurations(listOf(subtitleConfig))
            .build()

        // Verify subtitle was added to MediaItem
        val subtitleConfigs = newItem.localConfiguration?.subtitleConfigurations ?: emptyList()
        Timber.d("New MediaItem subtitle configs: ${subtitleConfigs.size}")
        subtitleConfigs.forEach { config ->
            Timber.d("  Subtitle config: uri=${config.uri}, mimeType=${config.mimeType}, lang=${config.language}")
        }

        // Enable text tracks BEFORE replacing media item
        val builder = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !enabled)
            .setPreferredTextLanguage(language)
        player.trackSelectionParameters = builder.build()

        fun selectTextTrack(tracks: androidx.media3.common.Tracks): Boolean {
            Timber.d("Checking text tracks (groupCount=${tracks.groups.size})")
            data class Candidate(
                val groupIndex: Int,
                val trackIndex: Int,
                val trackGroup: androidx.media3.common.Tracks.Group,
                val format: Format,
                val score: Int
            )

            val desiredLanguage = (pick?.second ?: language).trim().lowercase()
            val desiredLanguageBase = desiredLanguage.substringBefore('-')
            val desiredLabel = (pick?.first ?: label).trim().lowercase()
            var fallback: Candidate? = null
            var best: Candidate? = null

            tracks.groups.forEachIndexed { groupIndex, trackGroup ->
                if (trackGroup.type != C.TRACK_TYPE_TEXT) return@forEachIndexed
                Timber.d(
                    "Found text track group: groupIndex=$groupIndex, length=${trackGroup.length}"
                )
                for (i in 0 until trackGroup.length) {
                    val format = trackGroup.getTrackFormat(i)
                    val supported = trackGroup.isTrackSupported(i)
                    val selected = trackGroup.isTrackSelected(i)
                    val trackLabel = format.label?.trim().orEmpty()
                    val trackLabelLower = trackLabel.lowercase()
                    val trackLanguage = format.language?.trim().orEmpty().lowercase()
                    val trackLanguageBase = trackLanguage.substringBefore('-')
                    val isForced =
                        (format.selectionFlags and C.SELECTION_FLAG_FORCED) != 0 ||
                            trackLabelLower.contains("forced")
                    Timber.d(
                        "  Track $i: supported=$supported, selected=$selected, label=${format.label}, lang=${format.language}, mimeType=${format.sampleMimeType}, forced=$isForced"
                    )
                    if (!supported) continue

                    var score = 0
                    if (desiredLabel.isNotBlank()) {
                        if (trackLabelLower == desiredLabel) {
                            score += 1000
                        } else if (trackLabelLower.contains(desiredLabel)) {
                            score += 800
                        }
                    }
                    if (desiredLanguage.isNotBlank()) {
                        if (trackLanguage == desiredLanguage) {
                            score += 500
                        } else if (
                            desiredLanguageBase.isNotBlank() &&
                                trackLanguageBase == desiredLanguageBase
                        ) {
                            score += 350
                        }
                    }
                    if (isForced) {
                        score -= 500
                    } else {
                        score += 120
                    }

                    val candidate = Candidate(groupIndex, i, trackGroup, format, score)
                    if (fallback == null) {
                        fallback = candidate
                    }
                    if (best == null || candidate.score > (best?.score ?: Int.MIN_VALUE)) {
                        best = candidate
                    }
                }
            }

            val selectedCandidate = best ?: fallback
            if (selectedCandidate == null) {
                Timber.d("No supported text tracks found in ${tracks.groups.size} total groups")
                return false
            }

            Timber.d(
                "Selecting text track: groupIndex=${selectedCandidate.groupIndex}, trackIndex=${selectedCandidate.trackIndex}, score=${selectedCandidate.score}, label=${selectedCandidate.format.label}, lang=${selectedCandidate.format.language}, mimeType=${selectedCandidate.format.sampleMimeType}"
            )
            val newBuilder = player.trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !enabled)
                .setPreferredTextLanguage(pick?.second ?: language)
                .setOverrideForType(
                    TrackSelectionOverride(
                        selectedCandidate.trackGroup.mediaTrackGroup,
                        listOf(selectedCandidate.trackIndex)
                    )
                )
            player.trackSelectionParameters = newBuilder.build()
            Timber.d("Text track selected successfully")
            return true
        }

        // Register listener before replacing to avoid missing an early tracks update.
        var trackChangesWithoutSelection = 0
        val listener = object : Player.Listener {
            override fun onTracksChanged(tracks: androidx.media3.common.Tracks) {
                Timber.d("onTracksChanged: ${tracks.groups.size} groups")
                if (selectTextTrack(tracks)) {
                    // Verify selection
                    val currentTracks = player.currentTracks
                    val textSelected = currentTracks.groups.any { group ->
                        group.type == C.TRACK_TYPE_TEXT && (0 until group.length).any { group.isTrackSelected(it) }
                    }
                    Timber.d("After selection - text track selected: $textSelected")
                    clearSubtitleTrackSelectionListener(player)
                    return
                }
                trackChangesWithoutSelection++
                if (trackChangesWithoutSelection >= MAX_TRACK_CHANGES_WITHOUT_SUBTITLE_SELECTION) {
                    Timber.w(
                        "Subtitle track selection timed out after $trackChangesWithoutSelection track updates"
                    )
                    clearSubtitleTrackSelectionListener(player)
                }
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                Timber.e(error, "Player error during subtitle loading")
                clearSubtitleTrackSelectionListener(player)
            }
        }
        subtitleTrackSelectionListener = listener
        player.addListener(listener)

        if (!keepItem) replaceMediaItemPreservingState(newItem)

        // Verify the replacement
        val currentMediaItem = player.currentMediaItem
        val currentSubConfigs = currentMediaItem?.localConfiguration?.subtitleConfigurations ?: emptyList()
        Timber.d("After replacement - current MediaItem subtitle configs: ${currentSubConfigs.size}")
        if (currentSubConfigs.isEmpty()) {
            Timber.e("WARNING: Subtitle configuration was NOT preserved after replacement!")
        }

        // Try immediately in case tracks are already available.
        if (selectTextTrack(player.currentTracks)) {
            clearSubtitleTrackSelectionListener(player)
        }
    }

    @OptIn(UnstableApi::class)
    fun setSubtitlesEnabled(enabled: Boolean) {
        val builder = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !enabled)
        if (!enabled) {
            builder.setPreferredTextLanguage(null)
        }
        player.trackSelectionParameters = builder.build()
    }

    fun refreshMediaItem() {
        val currentItem = player.currentMediaItem ?: return
        replaceMediaItemPreservingState(currentItem)
    }

    @OptIn(UnstableApi::class)
    fun clearExternalSubtitles() {
        val currentItem = player.currentMediaItem ?: return
        val hasSubtitles = currentItem.localConfiguration
            ?.subtitleConfigurations
            ?.isNotEmpty() == true

        if (hasSubtitles) {
            val newItem = currentItem.buildUpon()
                .setSubtitleConfigurations(emptyList())
                .build()
            replaceMediaItemPreservingState(newItem)
        }

        setSubtitlesEnabled(false)
    }

    private fun replaceMediaItemPreservingState(item: MediaItem) {
        val currentPosition = player.currentPosition
        val wasPlayWhenReady = player.playWhenReady
        // Swap only the current item, so Next and Previous survive. replaceMediaItem would
        // update in place and never load the new subtitle file.
        val index = player.currentMediaItemIndex
        val items = List(player.mediaItemCount) { if (it == index) item else player.getMediaItemAt(it) }
        player.setMediaItems(items, index, currentPosition.coerceAtLeast(0L))
        player.prepare()
        player.playWhenReady = wasPlayWhenReady
    }

    private fun desiredFrameRateStrategy(matchFrameRateEnabled: Boolean): Int {
        return if (matchFrameRateEnabled) {
            C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_ONLY_IF_SEAMLESS
        } else {
            C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_OFF
        }
    }

    private fun applyFrameRateStrategyIfNeeded(strategy: Int) {
        if (appliedFrameRateStrategy == strategy) return
        player.setVideoChangeFrameRateStrategy(strategy)
        appliedFrameRateStrategy = strategy
    }

    private fun getLanguageName(languageCode: String): String {
        return when (languageCode.lowercase()) {
            "en", "eng" -> "English"
            "es", "spa" -> "Spanish"
            "fr", "fra", "fre" -> "French"
            "de", "deu", "ger" -> "German"
            "it", "ita" -> "Italian"
            "pt", "por" -> "Portuguese"
            "ru", "rus" -> "Russian"
            "ja", "jpn" -> "Japanese"
            "zh", "chi", "zho" -> "Chinese"
            "ko", "kor" -> "Korean"
            "ar", "ara" -> "Arabic"
            "hi", "hin" -> "Hindi"
            "tr", "tur" -> "Turkish"
            "nl", "nld", "dut" -> "Dutch"
            "pl", "pol" -> "Polish"
            "sv", "swe" -> "Swedish"
            "no", "nor" -> "Norwegian"
            "da", "dan" -> "Danish"
            "fi", "fin" -> "Finnish"
            "cs", "ces", "cze" -> "Czech"
            "el", "ell", "gre" -> "Greek"
            "he", "heb" -> "Hebrew"
            "th", "tha" -> "Thai"
            "vi", "vie" -> "Vietnamese"
            "id", "ind" -> "Indonesian"
            "ms", "msa", "may" -> "Malay"
            "ro", "ron", "rum" -> "Romanian"
            "hu", "hun" -> "Hungarian"
            "uk", "ukr" -> "Ukrainian"
            "bg", "bul" -> "Bulgarian"
            "hr", "hrv" -> "Croatian"
            "sr", "srp" -> "Serbian"
            "sk", "slk", "slo" -> "Slovak"
            "ca", "cat" -> "Catalan"
            "fa", "fas", "per" -> "Persian"
            "und" -> "Unknown"
            else -> languageCode.uppercase()
        }
    }

    private fun buildAudioTrackLabel(format: Format, languageName: String): String {
        val parts = mutableListOf<String>()
        val baseLabel =
            format.label?.takeIf { it.isNotBlank() }
                ?: languageName.takeIf { it != "Unknown" }
                ?: "Audio"
        parts.add(baseLabel)

        val channels = formatChannelCount(format.channelCount)
        if (channels != null) {
            parts.add(channels)
        }

        val codec = formatAudioCodec(format)
        if (codec != null) {
            parts.add(codec)
        }

        return parts.joinToString(" \u2022 ")
    }

    @OptIn(UnstableApi::class)
    private fun findSelectedAudioTrack(tracks: androidx.media3.common.Tracks): AudioTrackCandidate? {
        tracks.groups.forEachIndexed { groupIndex, trackGroup ->
            if (trackGroup.type != C.TRACK_TYPE_AUDIO) return@forEachIndexed
            for (trackIndex in 0 until trackGroup.length) {
                if (!trackGroup.isTrackSupported(trackIndex) || !trackGroup.isTrackSelected(trackIndex)) {
                    continue
                }
                val format = trackGroup.getTrackFormat(trackIndex)
                return AudioTrackCandidate(
                    groupIndex = groupIndex,
                    trackIndex = trackIndex,
                    format = format,
                    isAccessibilityAudio = isAccessibilityAudioFormat(format)
                )
            }
        }
        return null
    }

    @OptIn(UnstableApi::class)
    private fun findAudioTrackCandidate(
        tracks: androidx.media3.common.Tracks,
        requireAccessibilityAudio: Boolean,
        preferredLanguage: String?
    ): AudioTrackCandidate? {
        var firstLanguageMatch: AudioTrackCandidate? = null
        var firstAnyMatch: AudioTrackCandidate? = null

        tracks.groups.forEachIndexed { groupIndex, trackGroup ->
            if (trackGroup.type != C.TRACK_TYPE_AUDIO) return@forEachIndexed
            for (trackIndex in 0 until trackGroup.length) {
                if (!trackGroup.isTrackSupported(trackIndex)) continue
                val format = trackGroup.getTrackFormat(trackIndex)
                val isAccessibilityAudio = isAccessibilityAudioFormat(format)
                if (isAccessibilityAudio != requireAccessibilityAudio) continue

                val candidate =
                    AudioTrackCandidate(
                        groupIndex = groupIndex,
                        trackIndex = trackIndex,
                        format = format,
                        isAccessibilityAudio = isAccessibilityAudio
                    )

                if (preferredLanguage != null && format.language == preferredLanguage) {
                    if (firstLanguageMatch == null) firstLanguageMatch = candidate
                } else if (firstAnyMatch == null) {
                    firstAnyMatch = candidate
                }
            }
        }

        return firstLanguageMatch ?: firstAnyMatch
    }

    private fun isAccessibilityAudioFormat(format: Format): Boolean {
        if ((format.roleFlags and C.ROLE_FLAG_DESCRIBES_VIDEO) != 0) return true
        val normalizedLabel = format.label?.lowercase().orEmpty()
        return normalizedLabel.contains("audio description") ||
            normalizedLabel.contains("descriptive") ||
            normalizedLabel.contains("describes video") ||
            normalizedLabel.contains("narration") ||
            normalizedLabel.contains("visually impaired")
    }

    private data class AudioTrackCandidate(
        val groupIndex: Int,
        val trackIndex: Int,
        val format: Format,
        val isAccessibilityAudio: Boolean
    )

    private fun buildSubtitleTrackLabel(
        format: Format,
        languageName: String,
        isForced: Boolean
    ): String {
        val parts = mutableListOf<String>()
        val baseLabel =
            format.label?.takeIf { it.isNotBlank() }
                ?: languageName.takeIf { it != "Unknown" }
                ?: "Subtitle"
        parts.add(baseLabel)

        if (isForced) {
            parts.add("Forced")
        } else if ((format.selectionFlags and C.SELECTION_FLAG_DEFAULT) != 0) {
            parts.add("Default")
        }

        return parts.joinToString(" \u2022 ")
    }

    private fun formatChannelCount(channelCount: Int): String? {
        if (channelCount <= 0) return null
        return when (channelCount) {
            1 -> "1.0"
            2 -> "2.0"
            3 -> "2.1"
            4 -> "4.0"
            5 -> "5.0"
            6 -> "5.1"
            7 -> "6.1"
            8 -> "7.1"
            else -> "${channelCount}.0"
        }
    }

    private fun formatAudioCodec(format: Format): String? {
        val codec = format.codecs ?: format.sampleMimeType ?: return null
        val normalized = codec.lowercase()
        return when {
            normalized.contains("ec-3") || normalized.contains("eac3") -> "E-AC3"
            normalized.contains("ac-3") || normalized.contains("ac3") -> "AC-3"
            normalized.contains("truehd") -> "TrueHD"
            normalized.contains("dts") -> "DTS"
            normalized.contains("flac") -> "FLAC"
            normalized.contains("opus") -> "Opus"
            normalized.contains("mp4a") || normalized.contains("aac") -> "AAC"
            normalized.contains("mp3") -> "MP3"
            normalized.contains("vorbis") -> "Vorbis"
            else -> format.sampleMimeType?.uppercase()
        }
    }

    private fun buildVideoTrackLabel(format: Format): String {
        val parts = mutableListOf<String>()
        val height = format.height
        val width = format.width
        val resolution =
            when {
                height > 0 -> "${height}p"
                width > 0 -> "${width}w"
                else -> "Unknown"
            }
        parts.add(resolution)
        if (width > 0 && height > 0) {
            parts.add("${width}x${height}")
        }
        if (format.bitrate > 0) {
            parts.add("${format.bitrate / 1000} kbps")
        }
        return parts.joinToString(" \u2022 ")
    }
}

data class LiveRewindState(val behindMs: Long, val availableMs: Long)

data class AudioTrackInfo(
    val groupIndex: Int,
    val trackIndex: Int,
    val label: String,
    val language: String,
    val isSelected: Boolean,
    val isSupported: Boolean
)

data class VideoTrackInfo(
    val groupIndex: Int,
    val trackIndex: Int,
    val label: String,
    val width: Int,
    val height: Int,
    val bitrate: Int,
    val isSelected: Boolean,
    val isSupported: Boolean
)

data class SubtitleTrackInfo(
    val groupIndex: Int,
    val trackIndex: Int,
    val label: String,
    val language: String,
    val isSelected: Boolean,
    val isSupported: Boolean,
    val isForced: Boolean
)

enum class BufferProfile(
    val minBufferMs: Int,
    val maxBufferMs: Int,
    val bufferForPlaybackMs: Int,
    val bufferForPlaybackAfterRebufferMs: Int
) {
    LIVE(
        minBufferMs = 5_000,
        maxBufferMs = 25_000,
        bufferForPlaybackMs = 1_000,
        bufferForPlaybackAfterRebufferMs = 2_000
    ),
    LIVE_HIGH(
        minBufferMs = 15_000,
        maxBufferMs = 40_000,
        bufferForPlaybackMs = 2_000,
        bufferForPlaybackAfterRebufferMs = 4_000
    ),
    LIVE_VERY_HIGH(
        minBufferMs = 25_000,
        maxBufferMs = 60_000,
        bufferForPlaybackMs = 3_000,
        bufferForPlaybackAfterRebufferMs = 6_000
    ),
    // Smaller buffer for the secondary (muted/background) split-screen player.
    // Reduces peak memory when two streams run simultaneously on low-RAM devices.
    LIVE_SECONDARY(
        minBufferMs = 2_000,
        maxBufferMs = 8_000,
        bufferForPlaybackMs = 800,
        bufferForPlaybackAfterRebufferMs = 1_500
    ),
    VOD(
        minBufferMs = 25_000,
        maxBufferMs = 120_000,
        bufferForPlaybackMs = 2_500,
        bufferForPlaybackAfterRebufferMs = 5_000
    )
}

private const val SEEK_BACK_INCREMENT_MS = 15_000L
private const val SEEK_FORWARD_INCREMENT_MS = 30_000L

private data class BufferConfig(
    val minBufferMs: Int,
    val maxBufferMs: Int,
    val bufferForPlaybackMs: Int,
    val bufferForPlaybackAfterRebufferMs: Int
)

@OptIn(UnstableApi::class)
private fun buildLoadControl(profile: BufferProfile, settings: SettingsState): DefaultLoadControl {
    val bufferConfig = resolveBufferConfig(profile, settings)
    return DefaultLoadControl.Builder()
        .setBufferDurationsMs(
            bufferConfig.minBufferMs,
            bufferConfig.maxBufferMs,
            bufferConfig.bufferForPlaybackMs,
            bufferConfig.bufferForPlaybackAfterRebufferMs
        )
        .setPrioritizeTimeOverSizeThresholds(true)
        .build()
}

private fun resolveBufferConfig(profile: BufferProfile, settings: SettingsState): BufferConfig {
    if (profile != BufferProfile.VOD || !settings.vodBufferEnabled) {
        return BufferConfig(
            minBufferMs = profile.minBufferMs,
            maxBufferMs = profile.maxBufferMs,
            bufferForPlaybackMs = profile.bufferForPlaybackMs,
            bufferForPlaybackAfterRebufferMs = profile.bufferForPlaybackAfterRebufferMs
        )
    }

    val targetBufferMs = settings.vodBufferSeconds.coerceIn(5, 300) * 1_000
    val minBufferMs = (targetBufferMs / 2).coerceAtLeast(5_000).coerceAtMost(targetBufferMs)
    val startupBufferMs = (targetBufferMs / 12).coerceIn(1_500, 6_000)
    val rebufferMs = (targetBufferMs / 8).coerceIn(startupBufferMs, 8_000)
    return BufferConfig(
        minBufferMs = minBufferMs,
        maxBufferMs = targetBufferMs,
        bufferForPlaybackMs = startupBufferMs,
        bufferForPlaybackAfterRebufferMs = rebufferMs
    )
}
