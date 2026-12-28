package com.example.xtreamplayer.player

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.text.Cue
import androidx.media3.common.util.UnstableApi
import androidx.media3.extractor.text.DefaultSubtitleParserFactory
import androidx.media3.extractor.text.SubtitleParser

internal data class Timed<T>(val startUs: Long, val endUs: Long, val value: T)

internal fun <T> activeAt(entries: List<Timed<T>>, timeUs: Long): List<T> =
    entries.filter { timeUs >= it.startUs && timeUs < it.endUs }.map { it.value }

/** A subtitle file to draw [offsetMs] later (negative: earlier) than its own timestamps. */
data class ShiftedSubtitles internal constructor(
    internal val entries: List<Timed<List<Cue>>>,
    val label: String,
    val offsetMs: Long
) {
    internal fun cuesAt(positionMs: Long): List<Cue> =
        activeAt(entries, (positionMs - offsetMs) * 1000).flatten()
}

/** Parses with the same parsers ExoPlayer uses; empty if the file cannot be read. */
@OptIn(UnstableApi::class)
internal fun parseSubtitleFile(data: ByteArray, mimeType: String): List<Timed<List<Cue>>> {
    val format = Format.Builder().setSampleMimeType(mimeType).build()
    val factory = DefaultSubtitleParserFactory()
    if (!factory.supportsFormat(format)) return emptyList()
    return runCatching {
        val entries = mutableListOf<Timed<List<Cue>>>()
        factory.create(format).parse(data, SubtitleParser.OutputOptions.allCues()) {
            val end = if (it.endTimeUs == C.TIME_UNSET) Long.MAX_VALUE else it.endTimeUs
            entries += Timed(it.startTimeUs, end, it.cues)
        }
        entries.toList()
    }.getOrDefault(emptyList())
}
