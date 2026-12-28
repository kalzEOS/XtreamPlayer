package com.example.xtreamplayer.player

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.Player

/** Whether the file at [uri] is already part of the current media item. */
internal fun Player.hasSubtitleFile(uri: Uri): Boolean =
    currentMediaItem?.localConfiguration?.subtitleConfigurations?.any { it.uri == uri } == true

/** The label and language of a built-in text track; null for a downloaded file or no track. */
internal fun Player.builtInTrackAt(groupIndex: Int, trackIndex: Int): Pair<String, String>? {
    val group = currentTracks.groups.getOrNull(groupIndex) ?: return null
    if (group.type != C.TRACK_TYPE_TEXT || trackIndex !in 0 until group.length) return null
    val format = group.getTrackFormat(trackIndex)
    val downloaded = currentMediaItem?.localConfiguration?.subtitleConfigurations.orEmpty()
    if (downloaded.any { it.label == format.label }) return null
    return format.label.orEmpty() to format.language.orEmpty()
}

/** Labels of the text tracks now selected; an unlabelled track gives null. */
internal fun Player.selectedTextLabels(): List<String?> =
    currentTracks.groups
        .filter { it.type == C.TRACK_TYPE_TEXT }
        .flatMap { group ->
            (0 until group.length)
                .filter(group::isTrackSelected)
                .map { group.getTrackFormat(it).label }
        }
