package com.example.xtreamplayer

import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import com.example.xtreamplayer.auth.AuthConfig
import com.example.xtreamplayer.content.VodPlaybackStateRepository
import com.example.xtreamplayer.content.resolveContinueWatchingMinWatchMs
import com.example.xtreamplayer.content.shouldStoreContinueWatchingEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** True when the player moved between queue items, by Next, Previous or auto-play. */
internal fun isEpisodeChange(
    oldPosition: Player.PositionInfo,
    newPosition: Player.PositionInfo,
    reason: Int
): Boolean =
    (reason == Player.DISCONTINUITY_REASON_SEEK ||
        reason == Player.DISCONTINUITY_REASON_AUTO_TRANSITION) &&
        oldPosition.mediaItem?.mediaId != newPosition.mediaItem?.mediaId

/**
 * Saves the spot in the episode being left and jumps to the saved spot of the one arrived at.
 * A finished or barely started episode has nothing saved and plays from the beginning.
 * Cancel the returned job if the viewer seeks first, so their choice is not overridden.
 */
internal fun CoroutineScope.resumeAcrossEpisodes(
    player: Player,
    repository: VodPlaybackStateRepository,
    config: AuthConfig,
    oldPosition: Player.PositionInfo,
    newPosition: Player.PositionInfo,
    oldTitle: String?,
    oldSubtitle: PlaybackSubtitleState?
): Job? {
    val oldId = oldPosition.mediaItem?.mediaId ?: return null
    val newId = newPosition.mediaItem?.mediaId ?: return null
    val timeline = player.currentTimeline
    val oldDuration =
        if (oldPosition.mediaItemIndex < timeline.windowCount) {
            timeline.getWindow(oldPosition.mediaItemIndex, Timeline.Window()).durationMs
        } else {
            C.TIME_UNSET
        }
    launch {
        val old = repository.entryForMediaId(config, oldId).first()
        val position = oldPosition.positionMs
        if (oldTitle != null && oldDuration > 0 &&
            shouldStoreContinueWatchingEntry(position, oldDuration)
        ) {
            repository.updateProgress(
                config = config,
                mediaId = oldId,
                title = oldTitle,
                positionMs = position,
                durationMs = oldDuration,
                subtitleFileName = oldSubtitle?.fileName ?: old?.subtitleFileName,
                subtitleLanguage = oldSubtitle?.language ?: old?.subtitleLanguage,
                subtitleLabel = oldSubtitle?.label ?: old?.subtitleLabel,
                subtitleOffsetMs = oldSubtitle?.offsetMs ?: old?.subtitleOffsetMs ?: 0L
            )
        } else if (oldDuration > 0 && position >= resolveContinueWatchingMinWatchMs(oldDuration)) {
            // Watched to the end: forget the old spot, or it would be resumed later.
            repository.removeEntry(config, oldId)
        }
    }
    // An explicit starting point wins over the saved one.
    if (newPosition.positionMs > 0) return null
    return launch {
        val saved = repository.entryForMediaId(config, newId).first() ?: return@launch
        if (player.currentMediaItem?.mediaId == newId &&
            shouldStoreContinueWatchingEntry(saved.positionMs, saved.durationMs)
        ) {
            player.seekTo(saved.positionMs)
        }
    }
}
