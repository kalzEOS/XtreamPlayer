package com.example.xtreamplayer

import androidx.compose.ui.res.stringResource
import com.example.xtreamplayer.player.LiveRewindState
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Color as AndroidColor
import android.hardware.display.DisplayManager
import android.net.Uri
import android.os.Build
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.neverEqualPolicy
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.MimeTypes
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.xtreamplayer.content.CategoryItem
import com.example.xtreamplayer.content.ContentItem
import com.example.xtreamplayer.content.ContentType
import com.example.xtreamplayer.content.LiveNowNextEpg
import com.example.xtreamplayer.content.LiveProgramInfo
import com.example.xtreamplayer.content.SearchNormalizer
import com.example.xtreamplayer.content.SubtitleRepository
import com.example.xtreamplayer.player.Media3PlaybackEngine
import com.example.xtreamplayer.player.XtreamPlayerView
import com.example.xtreamplayer.ui.AudioBoostDialog
import com.example.xtreamplayer.ui.AudioTrackDialog
import com.example.xtreamplayer.ui.NextEpisodeOverlay
import com.example.xtreamplayer.ui.PlaybackSettingsDialog
import com.example.xtreamplayer.ui.PlaybackSpeedDialog
import com.example.xtreamplayer.ui.SubtitleDialogState
import com.example.xtreamplayer.ui.SubtitleOffsetDialog
import com.example.xtreamplayer.ui.SubtitleOptionsDialog
import com.example.xtreamplayer.ui.SubtitleSearchDialog
import com.example.xtreamplayer.ui.SubtitleTrackDialog
import com.example.xtreamplayer.ui.VideoResolutionDialog
import com.example.xtreamplayer.ui.theme.AppTheme
import com.example.xtreamplayer.settings.SubtitleAppearanceSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private const val LIVE_EPG_REFRESH_INTERVAL_MS = 60_000L
private const val LIVE_EPG_CHANNEL_CHANGE_DEBOUNCE_MS = 250L
private const val LIVE_GUIDE_NOW_NEXT_CACHE_TTL_MS = 60_000L
private const val LIVE_GUIDE_NOW_NEXT_ERROR_RETRY_MS = 5_000L
private const val LIVE_GUIDE_ROW_LOGO_SIZE_DP = 34
private const val LIVE_GUIDE_CATEGORY_BADGE_SIZE_DP = 42
private const val LIVE_GUIDE_MIN_ROWS_VISIBLE = 6
private const val LIVE_GUIDE_MAX_ROWS_VISIBLE = 10
private const val NERD_STATS_REFRESH_INTERVAL_MS = 500L
private const val SUBTITLE_OFFSET_PREVIEW_DEBOUNCE_MS = 700L
private const val NEXT_EPISODE_COUNTDOWN_SECONDS = 15
private const val DUAL_MAX_RECONNECT_ATTEMPTS = 10

private fun dualReconnectDelayMs(attempt: Int): Long = when (attempt) {
    0 -> 1L
    1 -> 500L
    2 -> 1_000L
    3 -> 2_000L
    4 -> 4_000L
    else -> 8_000L
}
private val LANGUAGE_PREFIX_REGEX = Regex("^\\s*[A-Z]{2,3}\\s*-\\s*")
private val BRACKET_TEXT_REGEX = Regex("\\[[^\\]]*\\]")
private val PAREN_TEXT_REGEX = Regex("\\([^\\)]*\\)")
private val TRAILING_YEAR_DASH_REGEX = Regex("\\s+-\\s*\\d{4}\\s*$")
private val TRAILING_YEAR_REGEX = Regex("\\s+\\d{4}\\s*$")
private val TRAILING_SEASON_EPISODE_REGEX = Regex("\\s+S\\d+\\s*E\\d+.*$", RegexOption.IGNORE_CASE)
private val MULTI_SPACE_REGEX = Regex("\\s+")
private val LIVE_GUIDE_NON_ALNUM_REGEX = Regex("[^a-z0-9]+")
private val SRT_TIME_PATTERN = Regex("""(\d{2}):(\d{2}):(\d{2}),(\d{3})""")
private val VTT_TIME_PATTERN = Regex("""(?:(\d{2}):)?(\d{2}):(\d{2})[.](\d{3})""")
private val ASS_TIME_PATTERN = Regex("""(\d+):(\d{2}):(\d{2})[.](\d{2})""")
private val LIVE_PROGRAM_TIME_FORMATTER = ThreadLocal.withInitial {
    SimpleDateFormat("HH:mm", Locale.getDefault())
}

private enum class LiveGuideLevel {
    CATEGORIES,
    CHANNELS
}

private data class LiveGuideCategoryVisual(
        val badgeCode: String,
        val badgeFlag: String?,
        val groupCode: String?,
        val detailCode: String?
)

private sealed interface LiveGuideSearchRow {
    val stableKey: String

    data class CategoryRow(val category: CategoryItem) : LiveGuideSearchRow {
        override val stableKey: String = "category:${liveGuideCategoryUiKey(category)}"
    }

    data class ChannelRow(val channel: ContentItem) : LiveGuideSearchRow {
        override val stableKey: String = "channel:${liveGuideChannelCacheKey(channel)}"
    }
}

private fun liveGuideCategoryUiKey(category: CategoryItem): String {
    return "${category.id}::${category.name.trim().uppercase(Locale.ROOT)}"
}

private fun liveGuideChannelCacheKey(channel: ContentItem): String {
    return channel.streamId.takeIf { it.isNotBlank() } ?: channel.id
}

private fun buildLiveGuideSearchRows(
    normalizedQuery: String,
    categories: List<CategoryItem>,
    channelsByCategoryId: Map<String, List<ContentItem>>
): List<LiveGuideSearchRow> {
    if (normalizedQuery.isBlank()) return emptyList()
    val categoryRows =
        categories.asSequence()
            .filter { category -> SearchNormalizer.matchesTitle(category.name, normalizedQuery) }
            .map { category -> LiveGuideSearchRow.CategoryRow(category) }
            .toList()
    val channelRows =
        channelsByCategoryId.values
            .asSequence()
            .flatten()
            .filter { channel -> channel.contentType == ContentType.LIVE }
            .distinctBy(::liveGuideChannelCacheKey)
            .filter { channel -> SearchNormalizer.matchesTitle(channel.title, normalizedQuery) }
            .sortedBy { channel -> SearchNormalizer.normalizeTitle(channel.title) }
            .map { channel -> LiveGuideSearchRow.ChannelRow(channel) }
            .toList()
    return categoryRows + channelRows
}

private fun parseLiveGuideCategoryVisual(categoryName: String): LiveGuideCategoryVisual {
    val tokens = categoryName.split('|').map { it.trim() }.filter { it.isNotBlank() }
    val groupCode = tokens.firstOrNull()?.uppercase(Locale.ROOT)
    val badgeSource = tokens.getOrNull(1) ?: tokens.firstOrNull().orEmpty()
    val badgeCode = badgeSourceToCode(badgeSource)
    val flagCode = when (badgeCode) {
        "UK" -> "GB"
        else -> badgeCode
    }
    val detailCode = tokens.getOrNull(2)?.uppercase(Locale.ROOT)
    return LiveGuideCategoryVisual(
            badgeCode = badgeCode.ifBlank { "TV" },
            badgeFlag = countryCodeToFlagEmoji(flagCode),
            groupCode = groupCode,
            detailCode = detailCode
    )
}

private fun badgeSourceToCode(source: String): String {
    if (source.isBlank()) return ""
    val words = source.uppercase(Locale.ROOT)
            .replace(Regex("[^A-Z\\s]"), " ")
            .split(MULTI_SPACE_REGEX)
            .filter { it.isNotBlank() }
    if (words.isEmpty()) return ""
    if (words.size >= 2) {
        return "${words[0].first()}${words[1].first()}"
    }
    return words[0].take(2)
}

private fun countryCodeToFlagEmoji(code: String): String? {
    val normalized = code.uppercase(Locale.ROOT)
    if (normalized.length != 2 || normalized.any { it !in 'A'..'Z' }) return null
    val first = normalized[0].code - 'A'.code + 0x1F1E6
    val second = normalized[1].code - 'A'.code + 0x1F1E6
    return String(Character.toChars(first)) + String(Character.toChars(second))
}

private data class ActiveSubtitle(
    val uri: Uri,
    val language: String,
    val label: String,
    val fileName: String?,
    val originalContent: ByteArray? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ActiveSubtitle) return false
        return uri == other.uri && language == other.language && label == other.label && fileName == other.fileName
    }
    override fun hashCode(): Int = uri.hashCode()
}

private data class PlayerNerdStats(
    val matchFrameRateEnabled: Boolean,
    val sourceFrameRate: Float?,
    val displayRefreshRate: Float?,
    val frameRateMatched: Boolean?,
    val videoCodec: String?,
    val videoMimeType: String?,
    val videoBitrateKbps: Float?,
    val sourceResolution: String?,
    val outputResolution: String?,
    val audioCodec: String?,
    val audioMimeType: String?,
    val audioBitrateKbps: Float?,
    val audioLanguage: String?,
    val audioChannels: Int?,
    val audioSampleRateHz: Int?,
    val droppedFrames: Int,
    val bufferedPercent: Int,
    val playbackSpeed: Float
)

private fun sanitizeSubtitleQuery(rawTitle: String): String {
    if (rawTitle.isBlank()) return rawTitle
    var query = rawTitle
    query = query.replace(LANGUAGE_PREFIX_REGEX, "")
    query = query.replace(BRACKET_TEXT_REGEX, "")
    query = query.replace(PAREN_TEXT_REGEX, "")
    query = query.replace(TRAILING_YEAR_DASH_REGEX, "")
    query = query.replace(TRAILING_YEAR_REGEX, "")
    query = query.replace(TRAILING_SEASON_EPISODE_REGEX, "")
    query = query.replace(MULTI_SPACE_REGEX, " ").trim()
    return if (query.isBlank()) rawTitle.trim() else query
}

private fun subtitleMimeType(fileName: String?): String {
    val ext = fileName?.substringAfterLast('.', "")?.lowercase().orEmpty()
    return when (ext) {
        "vtt" -> MimeTypes.TEXT_VTT
        "ssa", "ass" -> MimeTypes.TEXT_SSA
        "ttml", "dfxp" -> MimeTypes.APPLICATION_TTML
        else -> MimeTypes.APPLICATION_SUBRIP
    }
}

private enum class SubtitleFormat {
    SRT,
    VTT,
    ASS,
    SSA,
    UNKNOWN
}

private fun subtitleFormat(fileName: String?): SubtitleFormat {
    return when (fileName?.substringAfterLast('.', "")?.lowercase()) {
        "srt" -> SubtitleFormat.SRT
        "vtt" -> SubtitleFormat.VTT
        "ass" -> SubtitleFormat.ASS
        "ssa" -> SubtitleFormat.SSA
        else -> SubtitleFormat.UNKNOWN
    }
}

private fun isOffsetSupported(fileName: String?): Boolean {
    return subtitleFormat(fileName) != SubtitleFormat.UNKNOWN
}

private data class DecodedSubtitle(val text: String, val charset: java.nio.charset.Charset)

private fun decodeSubtitle(content: ByteArray): DecodedSubtitle {
    val utf8 = content.toString(Charsets.UTF_8)
    return if (utf8.contains('\uFFFD')) {
        DecodedSubtitle(content.toString(Charsets.ISO_8859_1), Charsets.ISO_8859_1)
    } else {
        DecodedSubtitle(utf8, Charsets.UTF_8)
    }
}

private fun applySubtitleOffset(
    content: ByteArray,
    offsetMs: Long,
    format: SubtitleFormat
): ByteArray {
    if (offsetMs == 0L || format == SubtitleFormat.UNKNOWN) return content
    val decoded = decodeSubtitle(content)
    val adjustedText = when (format) {
        SubtitleFormat.SRT -> applySrtOffset(decoded.text, offsetMs)
        SubtitleFormat.VTT -> applyVttOffset(decoded.text, offsetMs)
        SubtitleFormat.ASS, SubtitleFormat.SSA -> applyAssOffset(decoded.text, offsetMs)
        SubtitleFormat.UNKNOWN -> decoded.text
    }
    return adjustedText.toByteArray(decoded.charset)
}

// Apply timing offset to SRT subtitle content
private fun applySrtOffset(text: String, offsetMs: Long): String {
    if (offsetMs == 0L) return text

    return SRT_TIME_PATTERN.replace(text) { match ->
        val hours = match.groupValues[1].toInt()
        val minutes = match.groupValues[2].toInt()
        val seconds = match.groupValues[3].toInt()
        val millis = match.groupValues[4].toInt()

        val totalMs = (hours * 3600000L) + (minutes * 60000L) + (seconds * 1000L) + millis + offsetMs
        val adjustedMs = maxOf(0L, totalMs)  // Don't go negative

        val newHours = (adjustedMs / 3600000).toInt()
        val newMinutes = ((adjustedMs % 3600000) / 60000).toInt()
        val newSeconds = ((adjustedMs % 60000) / 1000).toInt()
        val newMillis = (adjustedMs % 1000).toInt()

        formatSrtTimestamp(newHours, newMinutes, newSeconds, newMillis)
    }
}

private fun applyVttOffset(text: String, offsetMs: Long): String {
    return VTT_TIME_PATTERN.replace(text) { match ->
        val hasHours = match.groupValues[1].isNotEmpty()
        val hours = match.groupValues[1].toIntOrNull() ?: 0
        val minutes = match.groupValues[2].toInt()
        val seconds = match.groupValues[3].toInt()
        val millis = match.groupValues[4].toInt()
        val totalMs = (hours * 3600000L) + (minutes * 60000L) + (seconds * 1000L) + millis + offsetMs
        val adjustedMs = maxOf(0L, totalMs)
        val newHours = (adjustedMs / 3600000).toInt()
        val newMinutes = ((adjustedMs % 3600000) / 60000).toInt()
        val newSeconds = ((adjustedMs % 60000) / 1000).toInt()
        val newMillis = (adjustedMs % 1000).toInt()
        if (hasHours || newHours > 0) {
            formatVttTimestamp(newHours, newMinutes, newSeconds, newMillis)
        } else {
            val totalMinutes = (adjustedMs / 60000).toInt()
            formatVttTimestampNoHours(totalMinutes, newSeconds, newMillis)
        }
    }
}

private fun applyAssOffset(text: String, offsetMs: Long): String {
    return ASS_TIME_PATTERN.replace(text) { match ->
        val hours = match.groupValues[1].toInt()
        val minutes = match.groupValues[2].toInt()
        val seconds = match.groupValues[3].toInt()
        val centis = match.groupValues[4].toInt()
        val totalMs = (hours * 3600000L) + (minutes * 60000L) + (seconds * 1000L) + (centis * 10L) + offsetMs
        val adjustedMs = maxOf(0L, totalMs)
        val newHours = (adjustedMs / 3600000).toInt()
        val newMinutes = ((adjustedMs % 3600000) / 60000).toInt()
        val newSeconds = ((adjustedMs % 60000) / 1000).toInt()
        val newCentis = ((adjustedMs % 1000) / 10).toInt()
        formatAssTimestamp(newHours, newMinutes, newSeconds, newCentis)
    }
}

private fun StringBuilder.appendPadded(value: Int, width: Int) {
    val text = value.toString()
    repeat((width - text.length).coerceAtLeast(0)) { append('0') }
    append(text)
}

private fun formatSrtTimestamp(hours: Int, minutes: Int, seconds: Int, millis: Int): String {
    return buildString(12) {
        appendPadded(hours, 2)
        append(':')
        appendPadded(minutes, 2)
        append(':')
        appendPadded(seconds, 2)
        append(',')
        appendPadded(millis, 3)
    }
}

private fun formatVttTimestamp(hours: Int, minutes: Int, seconds: Int, millis: Int): String {
    return buildString(12) {
        appendPadded(hours, 2)
        append(':')
        appendPadded(minutes, 2)
        append(':')
        appendPadded(seconds, 2)
        append('.')
        appendPadded(millis, 3)
    }
}

private fun formatVttTimestampNoHours(totalMinutes: Int, seconds: Int, millis: Int): String {
    return buildString(9) {
        appendPadded(totalMinutes, 2)
        append(':')
        appendPadded(seconds, 2)
        append('.')
        appendPadded(millis, 3)
    }
}

private fun formatAssTimestamp(hours: Int, minutes: Int, seconds: Int, centis: Int): String {
    return buildString(11) {
        append(hours)
        append(':')
        appendPadded(minutes, 2)
        append(':')
        appendPadded(seconds, 2)
        append('.')
        appendPadded(centis, 2)
    }
}

internal enum class LocalMediaType {
    VIDEO,
    AUDIO
}

internal data class LocalFileItem(
        val uri: Uri,
        val displayName: String,
        val volumeName: String,
        val mediaType: LocalMediaType = LocalMediaType.VIDEO
)

data class PendingResume(
        val mediaId: String,
        val positionMs: Long,
        val shouldPlay: Boolean
)

private fun normalizeCategoryId(raw: String?): String? =
        raw?.trim()?.takeIf { it.isNotEmpty() }

private fun normalizeLiveGuideText(raw: String): String =
        raw.lowercase(Locale.US)
                .replace(LIVE_GUIDE_NON_ALNUM_REGEX, " ")
                .trim()
                .replace(MULTI_SPACE_REGEX, " ")

private fun tokenizeLiveGuideText(normalized: String): Set<String> =
        normalized.split(' ')
                .asSequence()
                .map { it.trim() }
                .filter { it.length >= 2 }
                .toSet()

private fun inferCategoryIdFromChannelTitles(
        categories: List<CategoryItem>,
        activeChannel: ContentItem?,
        channels: List<ContentItem>
): String? {
    val titles = buildList {
        activeChannel?.title?.takeIf { it.isNotBlank() }?.let(::add)
        channels.asSequence()
                .mapNotNull { it.title.takeIf(String::isNotBlank) }
                .take(12)
                .forEach(::add)
    }
    val normalizedTitles = titles.map(::normalizeLiveGuideText).filter { it.isNotBlank() }
    if (normalizedTitles.isEmpty()) return null
    val titleTokens = normalizedTitles.map(::tokenizeLiveGuideText)
    return categories
            .mapNotNull { category ->
                val categoryId = normalizeCategoryId(category.id) ?: return@mapNotNull null
                val normalizedName = normalizeLiveGuideText(category.name)
                val categoryTokens = tokenizeLiveGuideText(normalizedName)
                if (categoryTokens.isEmpty()) return@mapNotNull null
                val maxTokenOverlap =
                        titleTokens.maxOfOrNull { tokens ->
                            categoryTokens.count { it in tokens }
                        } ?: 0
                val totalTokenOverlap =
                        titleTokens.sumOf { tokens ->
                            categoryTokens.count { it in tokens }
                        }
                val phraseMatches = normalizedTitles.count { title -> title.contains(normalizedName) }
                if (maxTokenOverlap < 2 && phraseMatches == 0) {
                    null
                } else {
                    Quintuple(
                            categoryId = categoryId,
                            phraseMatches = phraseMatches,
                            maxTokenOverlap = maxTokenOverlap,
                            totalTokenOverlap = totalTokenOverlap,
                            tokenCount = categoryTokens.size
                    )
                }
            }
            .maxWithOrNull(
                    compareBy<Quintuple> { it.maxTokenOverlap }
                            .thenBy { it.totalTokenOverlap }
                            .thenBy { it.tokenCount }
                            .thenBy { it.phraseMatches }
            )
            ?.categoryId
}

private data class Quintuple(
        val categoryId: String,
        val phraseMatches: Int,
        val maxTokenOverlap: Int,
        val totalTokenOverlap: Int,
        val tokenCount: Int
)

@OptIn(UnstableApi::class)
@Composable
internal fun PlayerOverlay(
        title: String,
        activePlaybackItem: ContentItem?,
        activePlaybackItems: List<ContentItem>,
        persistedSubtitleState: PlaybackSubtitleState?,
        player: Player,
        playbackEngine: Media3PlaybackEngine,
        subtitleRepository: SubtitleRepository,
        subtitleAppearanceSettings: SubtitleAppearanceSettings,
        openSubtitlesApiKey: String,
        openSubtitlesUserAgent: String,
        mediaId: String,
        onRequestOpenSubtitlesApiKey: () -> Unit,
        onExit: () -> Unit,
        autoPlayNextEnabled: Boolean,
        matchFrameRateEnabled: Boolean,
        nextEpisodeThresholdSeconds: Int,
        currentContentType: ContentType?,
        nextEpisodeTitle: String?,
        hasNextEpisode: Boolean,
        onPlayNextEpisode: () -> Unit,
        onMatchFrameRateChange: (Boolean) -> Unit,
        onLiveChannelSwitch: (Int) -> Boolean,
        onLiveGuideChannelSelect: (ContentItem, List<ContentItem>) -> Unit,
        onSubtitleStateChanged: (PlaybackSubtitleState?) -> Unit,
        dualLiveEnabled: Boolean,
        loadLiveStreamUri: suspend (ContentItem) -> Uri?,
        loadLiveNowNext: suspend (ContentItem) -> Result<LiveNowNextEpg?>,
        loadLiveCategories: suspend () -> Result<List<CategoryItem>>,
        loadLiveCategoryChannels: suspend (CategoryItem) -> Result<List<ContentItem>>,
        loadLiveCategoryThumbnail: suspend (CategoryItem) -> Result<String?>
) {
    val context = LocalContext.current
    var controlsVisible by remember { mutableStateOf(false) }
    var resizeMode by remember { mutableStateOf(PlayerResizeMode.FIT) }
    var playerView by remember { mutableStateOf<XtreamPlayerView?>(null) }
    var showSubtitleDialog by remember { mutableStateOf(false) }
    var showSubtitleOptionsDialog by remember { mutableStateOf(false) }
    var showSubtitleTrackDialog by remember { mutableStateOf(false) }
    var showAudioTrackDialog by remember { mutableStateOf(false) }
    var showAudioBoostDialog by remember { mutableStateOf(false) }
    var showPlaybackSettingsDialog by remember { mutableStateOf(false) }
    var showPlaybackSpeedDialog by remember { mutableStateOf(false) }
    var showResolutionDialog by remember { mutableStateOf(false) }
    var showNerdStats by remember { mutableStateOf(false) }
    var nerdStats by remember { mutableStateOf<PlayerNerdStats?>(null) }
    var droppedVideoFrames by remember { mutableIntStateOf(0) }
    var subtitleDialogState by remember {
        mutableStateOf<SubtitleDialogState>(SubtitleDialogState.Idle)
    }
    var audioBoostDb by remember { mutableFloatStateOf(playbackEngine.getAudioBoostDb()) }
    val subtitleCoroutineScope = rememberCoroutineScope()
    var subtitlesEnabled by remember {
        mutableStateOf(isTextTrackEnabled(player.trackSelectionParameters))
    }
    var hasEmbeddedSubtitles by remember { mutableStateOf(false) }
    var activeSubtitle by remember { mutableStateOf<ActiveSubtitle?>(null, policy = neverEqualPolicy()) }
    var hasCachedSubtitle by remember { mutableStateOf(false) }
    var lastAppliedOffsetMs by remember { mutableLongStateOf(0L) }

    // Subtitle timing adjustment state
    var subtitleOffsetMs by remember { mutableLongStateOf(0L) }
    var subtitleTimingSessionStartOffsetMs by remember { mutableLongStateOf(0L) }
    var showSubtitleTimingDialog by remember { mutableStateOf(false) }
    var offsetApplyJob by remember { mutableStateOf<Job?>(null) }
    val hasModalOpen =
            showPlaybackSettingsDialog ||
                    showResolutionDialog ||
                    showAudioTrackDialog ||
                    showAudioBoostDialog ||
                    showPlaybackSpeedDialog ||
                    showSubtitleDialog ||
                    showSubtitleOptionsDialog ||
                    showSubtitleTrackDialog
    val isPlayerModalOpen = hasModalOpen || showSubtitleTimingDialog
    var showLiveGuide by remember { mutableStateOf(false) }
    var liveGuideLevel by remember { mutableStateOf(LiveGuideLevel.CHANNELS) }
    var liveGuideSelectedCategory by remember { mutableStateOf<CategoryItem?>(null) }
    var liveGuideCategories by remember { mutableStateOf<List<CategoryItem>>(emptyList()) }
    var liveGuideChannels by remember { mutableStateOf<List<ContentItem>>(emptyList()) }
    var liveGuideLoading by remember { mutableStateOf(false) }
    var liveGuideErrorMessage by remember { mutableStateOf<String?>(null) }
    var liveGuideCategoryIndex by remember { mutableIntStateOf(0) }
    var liveGuideChannelIndex by remember { mutableIntStateOf(0) }
    var liveGuideReturnCategoryAtTop by remember { mutableStateOf(false) }
    var liveGuidePreferredCategoryId by remember { mutableStateOf<String?>(null) }
    var liveGuideParentCategoryId by remember { mutableStateOf<String?>(null) }
    val liveGuideCategoryThumbnails = remember { mutableStateMapOf<String, String?>() }
    val liveGuideCategoryThumbnailRequested = remember { mutableStateMapOf<String, Boolean>() }
    val liveGuideNowNextByChannelKey = remember { mutableStateMapOf<String, LiveNowNextEpg?>() }
    val liveGuideNowNextFetchedAtMsByKey = remember { mutableStateMapOf<String, Long>() }
    val liveGuideNowNextLoadingByKey = remember { mutableStateMapOf<String, Boolean>() }
    val liveGuideSearchChannelsByCategoryId = remember { mutableStateMapOf<String, List<ContentItem>>() }
    val liveGuideSearchChannelsRequested = remember { mutableStateMapOf<String, Boolean>() }
    var liveGuideSearchChannelsLoading by remember { mutableStateOf(false) }
    var liveGuideSearchQuery by remember { mutableStateOf("") }
    var liveGuideSearchFocused by remember { mutableStateOf(false) }
    var liveGuideSearchEditing by remember { mutableStateOf(false) }
    var liveGuideSearchEditRequestNonce by remember { mutableIntStateOf(0) }
    var liveGuideSearchResultIndex by remember { mutableIntStateOf(0) }
    var liveGuideSearchReturnIndex by remember { mutableIntStateOf(0) }

    // Next episode overlay state
    var showNextEpisodeOverlay by remember { mutableStateOf(false) }
    var countdownRemaining by remember { mutableIntStateOf(NEXT_EPISODE_COUNTDOWN_SECONDS) }
    var shouldAutoPlayNext by remember { mutableStateOf(false) }
    var nextEpisodePromptDismissed by remember { mutableStateOf(false) }
    var nextEpisodeAdvanceTriggered by remember { mutableStateOf(false) }
    var hasStartedCurrentVodPlayback by remember { mutableStateOf(false) }
    var showVodStartupIndicator by remember { mutableStateOf(false) }
    var liveRewind by remember { mutableStateOf<LiveRewindState?>(null) }
    var liveRewindPresses by remember { mutableIntStateOf(0) }
    var showLiveRewindHud by remember { mutableStateOf(false) }
    var liveNowNextEpg by remember { mutableStateOf<LiveNowNextEpg?>(null) }
    val lastGoodLiveEpgByStream = remember { mutableStateMapOf<String, LiveNowNextEpg>() }
    var liveEpgGeneration by remember { mutableIntStateOf(0) }
    val nowPlayingInfoLabel = remember(title, activePlaybackItem, currentContentType, liveNowNextEpg) {
        buildNowPlayingInfoText(
            title = title,
            activeItem = activePlaybackItem,
            contentType = currentContentType,
            liveNowNextEpg = liveNowNextEpg
        )
    }
    val liveQueueItems = remember(activePlaybackItems) {
        activePlaybackItems.filter { it.contentType == ContentType.LIVE }
    }
    val selectedLiveGuideChannel =
        remember(liveGuideLevel, liveGuideChannelIndex, liveGuideChannels) {
            if (liveGuideLevel == LiveGuideLevel.CHANNELS) {
                liveGuideChannels.getOrNull(liveGuideChannelIndex)
            } else {
                null
            }
        }
    val selectedLiveGuideChannelKey =
        selectedLiveGuideChannel?.let(::liveGuideChannelCacheKey)
    val selectedLiveGuideNowNext =
        selectedLiveGuideChannelKey?.let { liveGuideNowNextByChannelKey[it] }
    val selectedLiveGuideTickerText = buildLiveGuideTickerLabel(selectedLiveGuideNowNext)
    val selectedLiveGuideTickerLoading =
        selectedLiveGuideChannelKey?.let { liveGuideNowNextLoadingByKey[it] == true } == true
    val normalizedLiveGuideSearchQuery =
        remember(liveGuideSearchQuery) { SearchNormalizer.normalizeQuery(liveGuideSearchQuery) }
    val liveGuideSearchRows =
        remember(
            normalizedLiveGuideSearchQuery,
            liveGuideCategories,
            liveGuideSearchChannelsByCategoryId
        ) {
            buildLiveGuideSearchRows(
                normalizedQuery = normalizedLiveGuideSearchQuery,
                categories = liveGuideCategories,
                channelsByCategoryId = liveGuideSearchChannelsByCategoryId
            )
        }
    val liveGuideSearchActive =
        liveGuideLevel == LiveGuideLevel.CATEGORIES && normalizedLiveGuideSearchQuery.isNotBlank()
    val liveGuideCategoryRowCount = if (liveGuideSearchActive) liveGuideSearchRows.size else liveGuideCategories.size
    fun toPlaybackSubtitleState(subtitle: ActiveSubtitle?, offsetMs: Long): PlaybackSubtitleState? {
        val safeSubtitle = subtitle ?: return null
        val fileName = safeSubtitle.fileName?.takeUnless { it.isBlank() } ?: return null
        return PlaybackSubtitleState(
            fileName = fileName,
            language = safeSubtitle.language.takeUnless { it.isBlank() },
            label = safeSubtitle.label.takeUnless { it.isBlank() },
            offsetMs = offsetMs
        )
    }
    fun publishSubtitleState(subtitle: ActiveSubtitle?, offsetMs: Long) {
        onSubtitleStateChanged(toPlaybackSubtitleState(subtitle, offsetMs))
    }
    val inputMethodManager =
            remember(context) {
                context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            }
    fun showLiveGuideSearchKeyboard() {
        // toggleSoftInput is more reliable on Android TV.
        @Suppress("DEPRECATION")
        inputMethodManager.toggleSoftInput(InputMethodManager.SHOW_FORCED, 0)
    }
    fun hideLiveGuideSearchKeyboard() {
        playerView?.windowToken?.let { token ->
            inputMethodManager.hideSoftInputFromWindow(token, 0)
        }
    }

    // --- Dual screen state ---
    var isDualScreenActive by remember { mutableStateOf(false) }
    var dualScreenFullscreenTile by remember { mutableStateOf<DualTile?>(null) }
    var dualScreenLeftClosed by remember { mutableStateOf(false) }
    var dualScreenRightChannel by remember { mutableStateOf<ContentItem?>(null) }
    var dualScreenRightChannels by remember { mutableStateOf<List<ContentItem>>(emptyList()) }
    var dualScreenFocusedTile by remember { mutableStateOf(DualTile.LEFT) }
    var dualLivePickerTarget by remember { mutableStateOf<DualTile?>(null) }
    // Action menu tile lives here so the parent BackHandler can dismiss it before exiting dual screen.
    var dualActionMenuTile by remember { mutableStateOf<DualTile?>(null) }
    var secondaryExoPlayer by remember { mutableStateOf<ExoPlayer?>(null) }
    var rightTileState by remember { mutableStateOf<DualTilePlayerState>(DualTilePlayerState.Idle) }
    var dualRightRetryCount by remember { mutableIntStateOf(0) }
    // Plain ref — only read/written in the reconnect handler, never drives recomposition.
    val dualLeftRetries = remember { object { var count = 0 } }
    var leftTileState by remember { mutableStateOf<DualTilePlayerState>(DualTilePlayerState.Ready) }
    var wasDualScreenActive by remember { mutableStateOf(false) }

    val closeLiveGuide: () -> Unit = {
        showLiveGuide = false
        liveGuideErrorMessage = null
        liveGuideSearchFocused = false
        liveGuideSearchEditing = false
        liveGuideSearchQuery = ""
        liveGuideSearchEditRequestNonce = 0
        liveGuideSearchResultIndex = 0
        liveGuideSearchReturnIndex = 0
        hideLiveGuideSearchKeyboard()
        if (!isDualScreenActive) {
            playerView?.let { view ->
                view.post {
                    view.useController = true
                    view.showController()
                    view.focusPlayPause()
                }
            }
        }
    }
    fun wrapIndex(index: Int, size: Int): Int {
        if (size <= 0) return 0
        return ((index % size) + size) % size
    }

    fun resolveCategoryIndexById(
            categories: List<CategoryItem>,
            categoryId: String?
    ): Int? {
        val normalizedId = normalizeCategoryId(categoryId) ?: return null
        return categories.indexOfFirst { normalizeCategoryId(it.id) == normalizedId }
                .takeIf { it >= 0 }
    }

    fun ensureLiveGuideCategoryThumbnail(category: CategoryItem) {
        val key = liveGuideCategoryUiKey(category)
        if (liveGuideCategoryThumbnailRequested[key] == true) return
        liveGuideCategoryThumbnailRequested[key] = true
        subtitleCoroutineScope.launch {
            val result =
                    runCatching { loadLiveCategoryThumbnail(category) }
                            .getOrElse { Result.failure(it) }
            if (result.isSuccess) {
                liveGuideCategoryThumbnails[key] = result.getOrNull()?.takeIf { it.isNotBlank() }
            } else {
                // Allow retry later on transient failures.
                liveGuideCategoryThumbnailRequested[key] = false
            }
        }
    }

    fun refreshLiveCategories() {
        subtitleCoroutineScope.launch {
            liveGuideLoading = true
            liveGuideErrorMessage = null
            val result = runCatching { loadLiveCategories() }.getOrElse { Result.failure(it) }
            result
                    .onSuccess { categories ->
                        liveGuideCategories = categories
                        val validKeys = categories.map(::liveGuideCategoryUiKey).toSet()
                        val validCategoryIds =
                                categories.mapNotNull { normalizeCategoryId(it.id) }.toSet()
                        liveGuideCategoryThumbnails.keys.retainAll(validKeys)
                        liveGuideCategoryThumbnailRequested.keys.retainAll(validKeys)
                        liveGuideSearchChannelsByCategoryId.keys.retainAll(validCategoryIds)
                        liveGuideSearchChannelsRequested.keys.retainAll(validCategoryIds)
                        categories.take(12).forEach(::ensureLiveGuideCategoryThumbnail)
                        val preferredCategoryId =
                                normalizeCategoryId(liveGuidePreferredCategoryId)
                                        ?: normalizeCategoryId(liveGuideParentCategoryId)
                                        ?: inferCategoryIdFromChannelTitles(
                                                categories = categories,
                                                activeChannel = activePlaybackItem,
                                                channels = liveGuideChannels
                                        )
                        val preferredIndex = resolveCategoryIndexById(categories, preferredCategoryId)
                        if (preferredIndex != null) {
                            liveGuideCategoryIndex = preferredIndex
                            liveGuideSelectedCategory = categories.getOrNull(preferredIndex)
                            liveGuidePreferredCategoryId =
                                    normalizeCategoryId(categories.getOrNull(preferredIndex)?.id)
                            liveGuideParentCategoryId = liveGuidePreferredCategoryId
                        } else {
                            liveGuideCategoryIndex =
                                    resolveCategoryIndexById(categories, liveGuideSelectedCategory?.id)
                                            ?: wrapIndex(liveGuideCategoryIndex, categories.size)
                        }
                        if (liveGuideSearchRows.isNotEmpty()) {
                            liveGuideSearchResultIndex =
                                    liveGuideSearchResultIndex.coerceIn(0, liveGuideSearchRows.lastIndex)
                        } else {
                            liveGuideSearchResultIndex = 0
                        }
                    }
                    .onFailure { error ->
                        liveGuideErrorMessage = error.message ?: "Failed to load categories"
                    }
            liveGuideLoading = false
        }
    }

    fun openCategoryChannels(category: CategoryItem) {
        subtitleCoroutineScope.launch {
            liveGuideLoading = true
            liveGuideErrorMessage = null
            val result = runCatching { loadLiveCategoryChannels(category) }.getOrElse { Result.failure(it) }
            result
                    .onSuccess { channels ->
                        val liveChannels = channels.filter { it.contentType == ContentType.LIVE }
                        val liveChannelsInCategory =
                                liveChannels.filter {
                                    normalizeCategoryId(it.categoryId) == normalizeCategoryId(category.id)
                                }
                        val resolvedChannels =
                                if (liveChannelsInCategory.isNotEmpty()) {
                                    liveChannelsInCategory
                                } else {
                                    liveChannels
                                }
                        val normalizedCategoryId = normalizeCategoryId(category.id)
                        liveGuidePreferredCategoryId = normalizedCategoryId
                        liveGuideParentCategoryId = normalizedCategoryId
                        liveGuideSelectedCategory = category
                        liveGuideCategoryIndex =
                                resolveCategoryIndexById(liveGuideCategories, normalizedCategoryId)
                                        ?: liveGuideCategoryIndex
                        normalizedCategoryId?.let { categoryId ->
                            liveGuideSearchChannelsByCategoryId[categoryId] = resolvedChannels
                            liveGuideSearchChannelsRequested[categoryId] = true
                        }
                        liveGuideChannels = resolvedChannels
                        // Always start at the top of a category channel list.
                        liveGuideChannelIndex = 0
                        liveGuideLevel = LiveGuideLevel.CHANNELS
                        liveGuideSearchFocused = false
                        liveGuideSearchEditing = false
                        liveGuideSearchQuery = ""
                        liveGuideSearchEditRequestNonce = 0
                        liveGuideSearchResultIndex = 0
                        liveGuideSearchReturnIndex = 0
                        hideLiveGuideSearchKeyboard()
                    }
                    .onFailure { error ->
                        liveGuideErrorMessage = error.message ?: "Failed to load channels"
                    }
            liveGuideLoading = false
        }
    }

    fun showLiveGuidePanel() {
        if (currentContentType != ContentType.LIVE || isPlayerModalOpen) {
            return
        }
        liveGuideSearchFocused = false
        liveGuideSearchEditing = false
        liveGuideSearchQuery = ""
        liveGuideSearchEditRequestNonce = 0
        liveGuideSearchResultIndex = 0
        liveGuideSearchReturnIndex = 0
        hideLiveGuideSearchKeyboard()
        val guideTarget =
                dualLivePickerTarget
                        ?: if (isDualScreenActive) dualScreenFocusedTile else null
        val guideReferenceChannel =
                if (guideTarget == DualTile.RIGHT) {
                    dualScreenRightChannel
                } else {
                    activePlaybackItem
                }
        val guideQueueItems =
                if (guideTarget == DualTile.RIGHT && dualScreenRightChannels.isNotEmpty()) {
                    dualScreenRightChannels
                } else {
                    liveQueueItems
                }
        val queueCategoryId =
                normalizeCategoryId(guideReferenceChannel?.categoryId)
                        ?: guideQueueItems
                                .mapNotNull { normalizeCategoryId(it.categoryId) }
                                .groupingBy { it }
                                .eachCount()
                                .maxByOrNull { it.value }
                                ?.key
                        ?: inferCategoryIdFromChannelTitles(
                                categories = liveGuideCategories,
                                activeChannel = guideReferenceChannel,
                                channels = guideQueueItems
                        )
                        ?: normalizeCategoryId(liveGuideParentCategoryId)
                        ?: normalizeCategoryId(liveGuidePreferredCategoryId)
        queueCategoryId?.let { categoryId ->
            liveGuidePreferredCategoryId = categoryId
            liveGuideParentCategoryId = categoryId
            val preferredIndex = resolveCategoryIndexById(liveGuideCategories, categoryId)
            if (preferredIndex != null) {
                liveGuideCategoryIndex = preferredIndex
                liveGuideSelectedCategory = liveGuideCategories[preferredIndex]
            }
        }
        if (guideQueueItems.size > 1) {
            liveGuideChannels = guideQueueItems
            liveGuideLevel = LiveGuideLevel.CHANNELS
            liveGuideChannelIndex =
                    guideQueueItems.indexOfFirst {
                        guideReferenceChannel != null &&
                                liveGuideChannelCacheKey(it) == liveGuideChannelCacheKey(guideReferenceChannel)
                    }.takeIf { it >= 0 } ?: 0
        } else {
            liveGuideLevel = LiveGuideLevel.CATEGORIES
        }
        showLiveGuide = true
        playerView?.hideController()
        if (!isDualScreenActive) {
            playerView?.resetControllerFocus()
            playerView?.requestFocus()
        }
        if (liveGuideCategories.isEmpty()) {
            refreshLiveCategories()
        } else {
            liveGuideCategories.take(12).forEach(::ensureLiveGuideCategoryThumbnail)
        }
    }

    fun navigateLiveGuideBackOneLevel() {
        if (liveGuideLevel == LiveGuideLevel.CHANNELS) {
            playerView?.hideController()
            liveGuideLevel = LiveGuideLevel.CATEGORIES
            liveGuideReturnCategoryAtTop = true
            liveGuideSearchFocused = false
            liveGuideSearchEditing = false
            liveGuideSearchEditRequestNonce = 0
            liveGuideSearchResultIndex = 0
            liveGuideSearchReturnIndex = 0
            hideLiveGuideSearchKeyboard()
            val preferredCategoryId =
                    normalizeCategoryId(liveGuideParentCategoryId)
                            ?: normalizeCategoryId(liveGuideSelectedCategory?.id)
                            ?: normalizeCategoryId(liveGuidePreferredCategoryId)
                            ?: normalizeCategoryId(activePlaybackItem?.categoryId)
                            ?: inferCategoryIdFromChannelTitles(
                                    categories = liveGuideCategories,
                                    activeChannel = activePlaybackItem,
                                    channels = liveGuideChannels
                            )
            liveGuideCategoryIndex =
                    resolveCategoryIndexById(liveGuideCategories, preferredCategoryId)
                            ?: wrapIndex(liveGuideCategoryIndex, liveGuideCategories.size)
            liveGuideSelectedCategory = liveGuideCategories.getOrNull(liveGuideCategoryIndex)
            if (liveGuideCategories.isEmpty() && !liveGuideLoading) {
                refreshLiveCategories()
            }
        }
    }

    fun currentCategorySelectionIndex(): Int {
        return if (liveGuideSearchActive) {
            liveGuideSearchResultIndex
        } else {
            liveGuideCategoryIndex
        }
    }

    fun updateCategorySelectionIndex(index: Int) {
        if (liveGuideSearchActive) {
            liveGuideSearchResultIndex = index
        } else {
            liveGuideCategoryIndex = index
        }
    }

    fun updateLiveGuideSearchQuery(query: String) {
        liveGuideSearchQuery = query
        liveGuideSearchResultIndex = 0
        liveGuideSearchReturnIndex = 0
    }

    fun focusLiveGuideSearchBar() {
        if (liveGuideLevel != LiveGuideLevel.CATEGORIES) return
        liveGuideSearchEditing = false
        hideLiveGuideSearchKeyboard()
        liveGuideSearchReturnIndex =
                currentCategorySelectionIndex()
                        .coerceIn(
                                0,
                                (liveGuideCategoryRowCount - 1).coerceAtLeast(0)
                        )
        liveGuideSearchFocused = true
    }

    fun moveLiveGuideSelection(delta: Int) {
        if (liveGuideLoading || !liveGuideErrorMessage.isNullOrBlank()) return
        if (delta == 0) return
        playerView?.hideController()
        if (liveGuideLevel == LiveGuideLevel.CATEGORIES) {
            val rowCount = liveGuideCategoryRowCount
            if (rowCount <= 0) {
                liveGuideSearchFocused = true
                return
            }
            if (liveGuideSearchFocused) {
                if (delta < 0) {
                    val bottomIndex = rowCount - 1
                    updateCategorySelectionIndex(bottomIndex)
                    liveGuideSearchReturnIndex = bottomIndex
                    liveGuideSearchFocused = false
                    liveGuideSearchEditing = false
                    hideLiveGuideSearchKeyboard()
                } else {
                    updateCategorySelectionIndex(liveGuideSearchReturnIndex.coerceIn(0, rowCount - 1))
                    liveGuideSearchFocused = false
                    liveGuideSearchEditing = false
                    hideLiveGuideSearchKeyboard()
                }
                return
            }
            val currentIndex = currentCategorySelectionIndex().coerceIn(0, rowCount - 1)
            val movingUpFromTop = delta < 0 && currentIndex == 0
            val movingDownFromBottom = delta > 0 && currentIndex == rowCount - 1
            if (movingUpFromTop || movingDownFromBottom) {
                liveGuideSearchReturnIndex = currentIndex
                liveGuideSearchFocused = true
                return
            }
            val nextIndex = (currentIndex + delta).coerceIn(0, rowCount - 1)
            updateCategorySelectionIndex(nextIndex)
            return
        }
        liveGuideSearchFocused = false
        liveGuideSearchEditing = false
        hideLiveGuideSearchKeyboard()
        if (liveGuideChannels.isEmpty()) return
        liveGuideChannelIndex = wrapIndex(liveGuideChannelIndex + delta, liveGuideChannels.size)
    }

    fun handleLiveGuideLeft(): Boolean {
        if (liveGuideLevel == LiveGuideLevel.CATEGORIES) {
            focusLiveGuideSearchBar()
            return true
        }
        navigateLiveGuideBackOneLevel()
        return true
    }

    fun handleLiveGuideSearchKey(event: KeyEvent): Boolean {
        if (liveGuideLevel != LiveGuideLevel.CATEGORIES || !liveGuideSearchFocused) return false
        if (!liveGuideSearchEditing) return false
        if (event.action != KeyEvent.ACTION_DOWN) return false
        when (event.keyCode) {
            KeyEvent.KEYCODE_DEL, KeyEvent.KEYCODE_FORWARD_DEL -> {
                if (liveGuideSearchQuery.isNotEmpty()) {
                    updateLiveGuideSearchQuery(liveGuideSearchQuery.dropLast(1))
                }
                return true
            }

            KeyEvent.KEYCODE_SPACE -> {
                updateLiveGuideSearchQuery("${liveGuideSearchQuery} ")
                return true
            }
        }
        val typedChar = event.unicodeChar.takeIf { it > 0 }?.toChar() ?: return false
        if (typedChar.isISOControl()) return false
        updateLiveGuideSearchQuery("$liveGuideSearchQuery$typedChar")
        return true
    }

    fun retryLiveGuideLoad() {
        val selectedCategory = liveGuideSelectedCategory
        if (liveGuideLevel == LiveGuideLevel.CHANNELS && selectedCategory != null) {
            openCategoryChannels(selectedCategory)
        } else {
            refreshLiveCategories()
        }
    }

    fun selectLiveGuideChannel(channel: ContentItem, siblingChannels: List<ContentItem>) {
        val pickerTarget =
                if (isDualScreenActive) {
                    dualLivePickerTarget ?: dualScreenFocusedTile
                } else {
                    null
                }
        if (isDualScreenActive && pickerTarget != null) {
            dualLivePickerTarget = null
            if (pickerTarget == DualTile.RIGHT) {
                dualScreenRightChannel = channel
                dualScreenRightChannels = siblingChannels
                dualScreenFocusedTile = DualTile.RIGHT
                closeLiveGuide()
            } else {
                dualScreenLeftClosed = false
                dualScreenFocusedTile = DualTile.LEFT
                closeLiveGuide()
                onLiveGuideChannelSelect(channel, siblingChannels)
            }
            return
        }
        onLiveGuideChannelSelect(channel, siblingChannels)
    }

    fun activateLiveGuideSelection() {
        if (liveGuideLoading) return
        playerView?.hideController()
        if (!liveGuideErrorMessage.isNullOrBlank()) {
            retryLiveGuideLoad()
            return
        }
        if (liveGuideLevel == LiveGuideLevel.CATEGORIES) {
            if (liveGuideSearchFocused) {
                if (!liveGuideSearchEditing) {
                    liveGuideSearchEditing = true
                    liveGuideSearchEditRequestNonce++
                    showLiveGuideSearchKeyboard()
                }
                return
            }
            if (liveGuideSearchActive) {
                val row = liveGuideSearchRows.getOrNull(liveGuideSearchResultIndex) ?: return
                when (row) {
                    is LiveGuideSearchRow.CategoryRow -> {
                        openCategoryChannels(row.category)
                    }

                    is LiveGuideSearchRow.ChannelRow -> {
                        val categoryId = normalizeCategoryId(row.channel.categoryId)
                        val siblingChannels =
                                categoryId?.let { liveGuideSearchChannelsByCategoryId[it] }
                                        ?.takeIf { it.isNotEmpty() }
                                        ?: liveGuideChannels.ifEmpty { listOf(row.channel) }
                        selectLiveGuideChannel(row.channel, siblingChannels)
                    }
                }
                return
            }
            val category = liveGuideCategories.getOrNull(liveGuideCategoryIndex) ?: return
            openCategoryChannels(category)
            return
        }
        val channel = liveGuideChannels.getOrNull(liveGuideChannelIndex) ?: return
        if (!isDualScreenActive && channel.id == activePlaybackItem?.id) {
            closeLiveGuide()
            return
        }
        selectLiveGuideChannel(channel, liveGuideChannels)
    }

    LaunchedEffect(currentContentType) {
        if (currentContentType != ContentType.LIVE) {
            dualLivePickerTarget = null
            showLiveGuide = false
        }
    }

    LaunchedEffect(currentContentType, liveGuideChannels, activePlaybackItem?.id, activePlaybackItem?.streamId) {
        if (currentContentType != ContentType.LIVE) {
            liveGuideNowNextByChannelKey.clear()
            liveGuideNowNextFetchedAtMsByKey.clear()
            liveGuideNowNextLoadingByKey.clear()
            liveGuideSearchChannelsByCategoryId.clear()
            liveGuideSearchChannelsRequested.clear()
            liveGuideSearchChannelsLoading = false
            liveGuideSearchFocused = false
            liveGuideSearchEditing = false
            liveGuideSearchQuery = ""
            liveGuideSearchEditRequestNonce = 0
            liveGuideSearchResultIndex = 0
            liveGuideSearchReturnIndex = 0
            hideLiveGuideSearchKeyboard()
            return@LaunchedEffect
        }
        val activeKey = activePlaybackItem?.let(::liveGuideChannelCacheKey)
        val keysToKeep = buildSet {
            activeKey?.let(::add)
            liveGuideChannels.forEach { channel -> add(liveGuideChannelCacheKey(channel)) }
        }
        liveGuideNowNextByChannelKey.keys.retainAll(keysToKeep)
        liveGuideNowNextFetchedAtMsByKey.keys.retainAll(keysToKeep)
        liveGuideNowNextLoadingByKey.keys.retainAll(keysToKeep)
    }

    LaunchedEffect(liveGuideLevel) {
        if (liveGuideLevel != LiveGuideLevel.CATEGORIES) {
            liveGuideSearchFocused = false
            liveGuideSearchEditing = false
            hideLiveGuideSearchKeyboard()
        } else {
            liveGuideSearchResultIndex = liveGuideSearchResultIndex.coerceAtLeast(0)
            liveGuideSearchReturnIndex = liveGuideSearchReturnIndex.coerceAtLeast(0)
        }
    }

    LaunchedEffect(liveGuideSearchRows.size, liveGuideCategoryRowCount) {
        val maxIndex = (liveGuideCategoryRowCount - 1).coerceAtLeast(0)
        liveGuideSearchResultIndex = liveGuideSearchResultIndex.coerceIn(0, maxIndex)
        liveGuideSearchReturnIndex = liveGuideSearchReturnIndex.coerceIn(0, maxIndex)
    }

    LaunchedEffect(liveGuideLevel, normalizedLiveGuideSearchQuery, liveGuideCategories, showLiveGuide) {
        if (!showLiveGuide || liveGuideLevel != LiveGuideLevel.CATEGORIES || normalizedLiveGuideSearchQuery.isBlank()) {
            liveGuideSearchChannelsLoading = false
            return@LaunchedEffect
        }
        // Debounce short bursts of typing so we don't spin up the category fetch loop on
        // every intermediate query state.
        delay(180)
        if (liveGuideSearchChannelsLoading) return@LaunchedEffect
        liveGuideSearchChannelsLoading = true
        try {
            for (category in liveGuideCategories) {
                if (!isActive || liveGuideLevel != LiveGuideLevel.CATEGORIES || !showLiveGuide) break
                val categoryId = normalizeCategoryId(category.id) ?: continue
                if (liveGuideSearchChannelsRequested[categoryId] == true) continue
                liveGuideSearchChannelsRequested[categoryId] = true
                val result = runCatching { loadLiveCategoryChannels(category) }.getOrElse { Result.failure(it) }
                result
                    .onSuccess { channels ->
                        val liveChannels = channels.filter { it.contentType == ContentType.LIVE }
                        val byCategory =
                            liveChannels.filter {
                                normalizeCategoryId(it.categoryId) == categoryId
                            }
                        liveGuideSearchChannelsByCategoryId[categoryId] =
                            if (byCategory.isNotEmpty()) byCategory else liveChannels
                    }
                    .onFailure {
                        // Allow retry later if fetching this category failed.
                        liveGuideSearchChannelsRequested.remove(categoryId)
                    }
            }
        } finally {
            liveGuideSearchChannelsLoading = false
        }
    }

    LaunchedEffect(showLiveGuide, liveGuideLevel, selectedLiveGuideChannelKey) {
        if (!showLiveGuide || liveGuideLevel != LiveGuideLevel.CHANNELS) return@LaunchedEffect
        while (isActive) {
            val channel = selectedLiveGuideChannel ?: return@LaunchedEffect
            val cacheKey = selectedLiveGuideChannelKey ?: return@LaunchedEffect
            val nowMs = System.currentTimeMillis()
            val lastFetchedAtMs = liveGuideNowNextFetchedAtMsByKey[cacheKey]
            val cacheAgeMs = if (lastFetchedAtMs == null) Long.MAX_VALUE else nowMs - lastFetchedAtMs
            val cacheIsFresh = cacheAgeMs < LIVE_GUIDE_NOW_NEXT_CACHE_TTL_MS

            if (!cacheIsFresh && liveGuideNowNextLoadingByKey[cacheKey] != true) {
                liveGuideNowNextLoadingByKey[cacheKey] = true
                val result = runCatching { loadLiveNowNext(channel) }.getOrElse { Result.failure(it) }
                result
                    .onSuccess { epg ->
                        val hasProgram =
                            epg?.now?.title?.isNotBlank() == true || epg?.next?.title?.isNotBlank() == true
                        liveGuideNowNextByChannelKey[cacheKey] = if (hasProgram) epg else null
                        liveGuideNowNextFetchedAtMsByKey[cacheKey] = System.currentTimeMillis()
                    }
                    .onFailure {
                        val hasCachedValue = liveGuideNowNextByChannelKey.containsKey(cacheKey)
                        val retryDelayMs =
                            if (hasCachedValue) LIVE_GUIDE_NOW_NEXT_CACHE_TTL_MS else LIVE_GUIDE_NOW_NEXT_ERROR_RETRY_MS
                        liveGuideNowNextFetchedAtMsByKey[cacheKey] =
                            System.currentTimeMillis() - (LIVE_GUIDE_NOW_NEXT_CACHE_TTL_MS - retryDelayMs)
                    }
                liveGuideNowNextLoadingByKey.remove(cacheKey)
            }

            val refreshedAtMs = liveGuideNowNextFetchedAtMsByKey[cacheKey]
            val elapsedSinceRefreshMs =
                if (refreshedAtMs == null) LIVE_GUIDE_NOW_NEXT_CACHE_TTL_MS else {
                    (System.currentTimeMillis() - refreshedAtMs).coerceAtLeast(0L)
                }
            val waitMs =
                (LIVE_GUIDE_NOW_NEXT_CACHE_TTL_MS - elapsedSinceRefreshMs)
                    .coerceIn(1_000L, LIVE_GUIDE_NOW_NEXT_CACHE_TTL_MS)
            delay(waitMs)
        }
    }

    LaunchedEffect(currentContentType, activePlaybackItem?.streamId) {
        val generation = liveEpgGeneration + 1
        liveEpgGeneration = generation
        if (currentContentType != ContentType.LIVE) {
            liveNowNextEpg = null
            return@LaunchedEffect
        }
        val liveItem = activePlaybackItem ?: run {
            // During live channel transitions, clear stale EPG until the next item resolves.
            liveNowNextEpg = null
            return@LaunchedEffect
        }
        val streamId = liveItem.streamId.takeIf { it.isNotBlank() } ?: run {
            liveNowNextEpg = null
            return@LaunchedEffect
        }
        delay(LIVE_EPG_CHANNEL_CHANGE_DEBOUNCE_MS)
        while (true) {
            val result =
                runCatching { loadLiveNowNext(liveItem) }
                    .getOrElse { error -> Result.failure(error) }
            if (generation != liveEpgGeneration) {
                return@LaunchedEffect
            }
            result
                .onSuccess { epg ->
                    val hasProgram =
                        epg?.now?.title?.isNotBlank() == true || epg?.next?.title?.isNotBlank() == true
                    val activeChannelCacheKey = liveGuideChannelCacheKey(liveItem)
                    if (hasProgram) {
                        liveNowNextEpg = epg
                        epg?.let { lastGoodLiveEpgByStream[streamId] = it }
                        liveGuideNowNextByChannelKey[activeChannelCacheKey] = epg
                    } else {
                        liveNowNextEpg = null
                        liveGuideNowNextByChannelKey[activeChannelCacheKey] = null
                    }
                    liveGuideNowNextFetchedAtMsByKey[activeChannelCacheKey] = System.currentTimeMillis()
                    liveGuideNowNextLoadingByKey.remove(activeChannelCacheKey)
                }
                .onFailure {
                    liveNowNextEpg = lastGoodLiveEpgByStream[streamId]
                }
            delay(LIVE_EPG_REFRESH_INTERVAL_MS)
        }
    }

    // User-configured point where the app should leave the current episode.
    val episodeSkipOffsetMs = nextEpisodeThresholdSeconds * 1000L
    val nextEpisodeCountdownMs = NEXT_EPISODE_COUNTDOWN_SECONDS * 1000L

    val dismissNextEpisodePrompt: () -> Unit = {
        nextEpisodePromptDismissed = true
        shouldAutoPlayNext = false
        showNextEpisodeOverlay = false
    }

    LaunchedEffect(mediaId, activePlaybackItem?.id, nextEpisodeTitle, currentContentType) {
        showNextEpisodeOverlay = false
        shouldAutoPlayNext = false
        nextEpisodePromptDismissed = false
        nextEpisodeAdvanceTriggered = false
        countdownRemaining = NEXT_EPISODE_COUNTDOWN_SECONDS
    }

    LaunchedEffect(mediaId, activePlaybackItem?.id, currentContentType) {
        if (currentContentType == ContentType.LIVE) {
            hasStartedCurrentVodPlayback = false
            showVodStartupIndicator = false
        } else {
            hasStartedCurrentVodPlayback = false
            showVodStartupIndicator =
                player.playbackState == Player.STATE_IDLE || player.playbackState == Player.STATE_BUFFERING
        }
    }

    LaunchedEffect(player, currentContentType, mediaId) {
        liveRewind = null
        liveRewindPresses = 0
        while (isActive && currentContentType == ContentType.LIVE) {
            liveRewind = playbackEngine.liveRewindState()
            delay(500L)
        }
    }

    // The rewind indicator shows briefly after each press.
    LaunchedEffect(liveRewindPresses) {
        showLiveRewindHud = liveRewindPresses > 0
        delay(3_500L)
        showLiveRewindHud = false
    }

    // Detect when an episode is approaching the configured skip point.
    // The fixed countdown ends at the skip point, not at the file's true end.
    LaunchedEffect(
        player,
        autoPlayNextEnabled,
        currentContentType,
        hasNextEpisode,
        nextEpisodeThresholdSeconds,
        nextEpisodePromptDismissed,
        nextEpisodeAdvanceTriggered
    ) {
        if (currentContentType != ContentType.SERIES || !hasNextEpisode) {
            showNextEpisodeOverlay = false
            shouldAutoPlayNext = false
            return@LaunchedEffect
        }

        while (true) {
            val duration = player.duration
            val position = player.currentPosition

            if (duration > 0 && position >= 0) {
                val remainingMs = (duration - position).coerceAtLeast(0L)
                val overlayEnabled = nextEpisodeCountdownMs > 0L
                val promptStartRemainingMs = episodeSkipOffsetMs + nextEpisodeCountdownMs
                val withinPromptWindow =
                    overlayEnabled && remainingMs > episodeSkipOffsetMs && remainingMs <= promptStartRemainingMs
                val displayedRemainingSeconds = (remainingMs / 1000L).toInt().coerceAtLeast(0)
                val displayedSkipOffsetSeconds = nextEpisodeThresholdSeconds.coerceAtLeast(0)
                val remainingSeconds =
                    (displayedRemainingSeconds - displayedSkipOffsetSeconds)
                        .toInt()
                        .coerceIn(0, NEXT_EPISODE_COUNTDOWN_SECONDS)

                if (withinPromptWindow && !nextEpisodePromptDismissed) {
                    showNextEpisodeOverlay = true
                    countdownRemaining = remainingSeconds
                    if (autoPlayNextEnabled) {
                        shouldAutoPlayNext = true
                    }
                } else {
                    showNextEpisodeOverlay = false
                    countdownRemaining = remainingSeconds
                    if (nextEpisodePromptDismissed || remainingMs > promptStartRemainingMs || !autoPlayNextEnabled) {
                        shouldAutoPlayNext = false
                    }
                }

                if (
                    autoPlayNextEnabled &&
                    shouldAutoPlayNext &&
                    !nextEpisodePromptDismissed &&
                    !nextEpisodeAdvanceTriggered &&
                    player.playWhenReady &&
                    remainingMs <= episodeSkipOffsetMs
                ) {
                    nextEpisodeAdvanceTriggered = true
                    showNextEpisodeOverlay = false
                    shouldAutoPlayNext = false
                    onPlayNextEpisode()
                }
            } else {
                showNextEpisodeOverlay = false
                shouldAutoPlayNext = false
            }

            delay(500) // Check every 500ms for responsiveness
        }
    }

    DisposableEffect(player, currentContentType) {
        val listener =
                object : Player.Listener {
                    override fun onTrackSelectionParametersChanged(
                            parameters: TrackSelectionParameters
                    ) {
                        subtitlesEnabled = isTextTrackEnabled(parameters)
                    }

                    override fun onTracksChanged(tracks: Tracks) {
                        hasEmbeddedSubtitles = hasEmbeddedTextTracks(player)
                        playbackEngine.applyAccessibilityAudioPreference()
                    }

                    override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                        showVodStartupIndicator = false
                    }

                    override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                        if (currentContentType != ContentType.LIVE) {
                            val view = playerView ?: return
                            val keepVisible =
                                player.playbackState == Player.STATE_READY && !playWhenReady
                            view.setControllerShowTimeoutMs(
                                if (keepVisible) 0 else view.defaultControllerTimeoutMs
                            )
                            if (keepVisible) {
                                view.showController()
                                view.focusPlayPause()
                            }
                        }
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (currentContentType != ContentType.LIVE) {
                            when (playbackState) {
                                Player.STATE_READY -> {
                                    hasStartedCurrentVodPlayback = true
                                    showVodStartupIndicator = false
                                }

                                Player.STATE_BUFFERING,
                                Player.STATE_IDLE -> {
                                    if (!hasStartedCurrentVodPlayback) {
                                        showVodStartupIndicator = true
                                    }
                                }

                                Player.STATE_ENDED -> {
                                    showVodStartupIndicator = false
                                }
                            }
                        }
                        if (currentContentType != ContentType.LIVE) {
                            val view = playerView
                            val keepVisible =
                                playbackState == Player.STATE_READY && !player.playWhenReady
                            if (view != null) {
                                view.setControllerShowTimeoutMs(
                                    if (keepVisible) 0 else view.defaultControllerTimeoutMs
                                )
                                if (keepVisible) {
                                    view.showController()
                                    view.focusPlayPause()
                                }
                            }
                        }
                        // Fallback for streams that reach ended before the polling loop catches the
                        // final skip point.
                        val canAutoPlay =
                            autoPlayNextEnabled &&
                                currentContentType == ContentType.SERIES &&
                                hasNextEpisode &&
                                !nextEpisodePromptDismissed &&
                                !nextEpisodeAdvanceTriggered
                        if (playbackState == Player.STATE_ENDED && canAutoPlay) {
                            nextEpisodeAdvanceTriggered = true
                            shouldAutoPlayNext = false
                            showNextEpisodeOverlay = false
                            onPlayNextEpisode()
                        }
                    }
                }
        player.addListener(listener)
        hasEmbeddedSubtitles = hasEmbeddedTextTracks(player)
        onDispose { player.removeListener(listener) }
    }

    suspend fun loadSubtitleContent(uri: Uri): ByteArray? = withContext(Dispatchers.IO) {
        val path = uri.path ?: return@withContext null
        val file = java.io.File(path)
        if (!file.exists()) return@withContext null
        file.readBytes()
    }

    fun sanitizeSubtitlePathComponent(raw: String, fallback: String): String {
        val normalized =
            raw
                .replace(Regex("""[\\/:*?"<>|]"""), "_")
                .replace(Regex("""\.\.+"""), "_")
                .replace(Regex("""[^A-Za-z0-9._-]"""), "_")
                .trim('_', '.', ' ')
        return normalized.takeIf { it.isNotBlank() } ?: fallback
    }

    suspend fun writeOffsetSubtitleContent(
        subtitle: ActiveSubtitle,
        adjustedContent: ByteArray,
        offsetMs: Long
    ): Uri? = withContext(Dispatchers.IO) {
        val fileName = subtitle.fileName ?: return@withContext null
        val extension = fileName.substringAfterLast('.', "").ifBlank { "srt" }
        val baseName = fileName.substringBeforeLast('.', fileName)
        val safeMediaKey = sanitizeSubtitlePathComponent(mediaId, "media")
        val safeBaseName = sanitizeSubtitlePathComponent(baseName, "subtitle")
        val dir = java.io.File(context.cacheDir, "subtitles/offset").also { it.mkdirs() }
        val offsetToken = if (offsetMs >= 0L) "p$offsetMs" else "n${abs(offsetMs)}"
        val target = java.io.File(
            dir,
            "${safeMediaKey}_${safeBaseName}_offset_$offsetToken.$extension"
        )
        target.writeBytes(adjustedContent)
        Uri.fromFile(target)
    }

    suspend fun applyOffsetToSubtitle(subtitle: ActiveSubtitle, offsetMs: Long) {
        val format = subtitleFormat(subtitle.fileName)
        if (format == SubtitleFormat.UNKNOWN) return
        val original = subtitle.originalContent ?: return
        val adjustedContent = applySubtitleOffset(original, offsetMs, format)
        val subtitleUri =
            if (offsetMs == 0L) {
                subtitle.uri
            } else {
                writeOffsetSubtitleContent(subtitle, adjustedContent, offsetMs) ?: subtitle.uri
            }
        playbackEngine.addSubtitle(
            subtitleUri = subtitleUri,
            language = subtitle.language,
            label = subtitle.label,
            mimeType = subtitleMimeType(subtitle.fileName)
        )
        activeSubtitle = subtitle
        lastAppliedOffsetMs = offsetMs
        publishSubtitleState(subtitle, offsetMs)
    }

    fun scheduleOffsetApply(newOffset: Long) {
        val subtitle = activeSubtitle ?: return
        if (subtitle.originalContent == null || !isOffsetSupported(subtitle.fileName)) return
        if (newOffset == lastAppliedOffsetMs) return
        offsetApplyJob?.cancel()
        offsetApplyJob = null
        offsetApplyJob = subtitleCoroutineScope.launch {
            delay(SUBTITLE_OFFSET_PREVIEW_DEBOUNCE_MS)
            applyOffsetToSubtitle(subtitle, newOffset)
        }
    }

    fun applyOffsetNow(newOffset: Long) {
        val subtitle = activeSubtitle ?: return
        if (subtitle.originalContent == null || !isOffsetSupported(subtitle.fileName)) return
        offsetApplyJob?.cancel()
        offsetApplyJob = null
        offsetApplyJob = subtitleCoroutineScope.launch {
            applyOffsetToSubtitle(subtitle, newOffset)
        }
    }

    LaunchedEffect(mediaId, persistedSubtitleState?.fileName) {
        if (mediaId.isBlank()) {
            activeSubtitle = null
            subtitleOffsetMs = 0L
            lastAppliedOffsetMs = 0L
            hasCachedSubtitle = false
            onSubtitleStateChanged(null)
            return@LaunchedEffect
        }

        val cachedSubtitles = withContext(Dispatchers.IO) {
            subtitleRepository.getCachedSubtitlesForMedia(mediaId)
        }
        hasCachedSubtitle = cachedSubtitles.isNotEmpty()
        val preferredSubtitle =
            persistedSubtitleState?.fileName?.let { preferredFileName ->
                cachedSubtitles.firstOrNull { it.fileName == preferredFileName }
            }
        val selectedSubtitle = preferredSubtitle ?: cachedSubtitles.firstOrNull()
        val restoredOffsetMs = if (preferredSubtitle != null) {
            persistedSubtitleState?.offsetMs ?: 0L
        } else {
            0L
        }

        activeSubtitle = selectedSubtitle?.let { cached ->
            val originalContent = loadSubtitleContent(cached.uri)
            ActiveSubtitle(
                uri = cached.uri,
                language = if (preferredSubtitle != null) {
                    persistedSubtitleState?.language?.takeUnless { it.isBlank() } ?: cached.language
                } else {
                    cached.language
                },
                label = if (preferredSubtitle != null) {
                    persistedSubtitleState?.label?.takeUnless { it.isBlank() }
                        ?: "Cached ${cached.language.uppercase()}"
                } else {
                    "Cached ${cached.language.uppercase()}"
                },
                fileName = cached.fileName,
                originalContent = originalContent
            )
        }
        subtitleOffsetMs = restoredOffsetMs
        lastAppliedOffsetMs = 0L

        val subtitleToRestore = activeSubtitle
        if (preferredSubtitle != null && subtitleToRestore != null) {
            playbackEngine.setSubtitlesEnabled(true)
            if (
                restoredOffsetMs != 0L &&
                    subtitleToRestore.originalContent != null &&
                    isOffsetSupported(subtitleToRestore.fileName)
            ) {
                applyOffsetToSubtitle(subtitleToRestore, restoredOffsetMs)
            } else {
                playbackEngine.addSubtitle(
                    subtitleUri = subtitleToRestore.uri,
                    language = subtitleToRestore.language,
                    label = subtitleToRestore.label,
                    mimeType = subtitleMimeType(subtitleToRestore.fileName)
                )
                publishSubtitleState(subtitleToRestore, restoredOffsetMs)
            }
        }
    }

    LaunchedEffect(showSubtitleOptionsDialog, mediaId) {
        if (showSubtitleOptionsDialog && activeSubtitle == null && mediaId.isNotBlank()) {
            withContext(Dispatchers.IO) {
                subtitleRepository.getCachedSubtitlesForMedia(mediaId)
            }.firstOrNull()?.let { cached ->
                val originalContent = loadSubtitleContent(cached.uri)
                activeSubtitle =
                    ActiveSubtitle(
                        uri = cached.uri,
                        language = cached.language,
                        label = "Cached ${cached.language.uppercase()}",
                        fileName = cached.fileName,
                        originalContent = originalContent
                    )
            }
            hasCachedSubtitle =
                    withContext(Dispatchers.IO) {
                        subtitleRepository.getCachedSubtitlesForMedia(mediaId).isNotEmpty()
                    }
        }
    }

    val latestMediaId by rememberUpdatedState(mediaId)
    val toggleSubtitles: () -> Unit = {
        subtitleCoroutineScope.launch {
            if (subtitlesEnabled) {
                // Keep loaded subtitle tracks in the MediaItem; only disable rendering.
                playbackEngine.setSubtitlesEnabled(false)
                return@launch
            }

            if (hasExternalSubtitles(player)) {
                playbackEngine.setSubtitlesEnabled(true)
                return@launch
            }

            if (hasEmbeddedTextTracks(player)) {
                playbackEngine.setSubtitlesEnabled(true)
                return@launch
            }

            val requestedMediaId = mediaId
            val requestedPlayerMediaId = player.currentMediaItem?.mediaId
            val fallbackSubtitle =
                    if (requestedMediaId.isBlank()) {
                        null
                    } else {
                        withContext(Dispatchers.IO) {
                            subtitleRepository
                                    .getCachedSubtitlesForMedia(requestedMediaId)
                                    .firstOrNull()
                                    ?.let { cached ->
                                        val originalContent = loadSubtitleContent(cached.uri)
                                        ActiveSubtitle(
                                                uri = cached.uri,
                                                language = cached.language,
                                                label = "Cached ${cached.language.uppercase()}",
                                                fileName = cached.fileName,
                                                originalContent = originalContent
                                        )
                                    }
                        }
                    }

            if (
                requestedMediaId != latestMediaId ||
                        requestedPlayerMediaId != player.currentMediaItem?.mediaId
            ) {
                return@launch
            }

            val subtitleToApply = activeSubtitle ?: fallbackSubtitle
            if (subtitleToApply == null) {
                Toast.makeText(
                                context,
                                "No cached subtitles for this title",
                                Toast.LENGTH_SHORT
                        )
                        .show()
            } else {
                activeSubtitle = subtitleToApply
                playbackEngine.setSubtitlesEnabled(true)
                if (
                    subtitleOffsetMs != 0L &&
                        subtitleToApply.originalContent != null &&
                        isOffsetSupported(subtitleToApply.fileName)
                ) {
                    applyOffsetToSubtitle(subtitleToApply, subtitleOffsetMs)
                } else {
                    playbackEngine.addSubtitle(
                            subtitleUri = subtitleToApply.uri,
                            language = subtitleToApply.language,
                            label = subtitleToApply.label,
                            mimeType = subtitleMimeType(subtitleToApply.fileName)
                    )
                    publishSubtitleState(subtitleToApply, subtitleOffsetMs)
                }
            }
        }
    }

    DisposableEffect(Unit) {
        val activity = context.findActivity()
        if (activity != null) {
            val window = activity.window
            WindowCompat.setDecorFitsSystemWindows(window, false)
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.statusBars())
            onDispose {
                controller.show(WindowInsetsCompat.Type.statusBars())
                WindowCompat.setDecorFitsSystemWindows(window, true)
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        } else {
            onDispose {}
        }
    }

    LaunchedEffect(playerView, currentContentType, mediaId, title) {
        val view = playerView ?: return@LaunchedEffect
        view.post {
            view.setControllerShowTimeoutMs(view.defaultControllerTimeoutMs)
            view.showController()
            if (currentContentType != ContentType.LIVE) {
                view.focusPlayPause()
            }
        }
    }

    LaunchedEffect(controlsVisible) {
        if (!controlsVisible) {
            playerView?.resetControllerFocus()
            playerView?.requestFocus()
        }
    }

    LaunchedEffect(showAudioBoostDialog) {
        if (showAudioBoostDialog) {
            audioBoostDb = playbackEngine.getAudioBoostDb()
        }
    }

    DisposableEffect(player, showNerdStats) {
        val exoPlayer = player as? ExoPlayer
        if (!showNerdStats || exoPlayer == null) {
            onDispose {}
        } else {
            droppedVideoFrames = 0
            val listener =
                object : AnalyticsListener {
                    override fun onDroppedVideoFrames(
                        eventTime: AnalyticsListener.EventTime,
                        droppedFrameCount: Int,
                        elapsedMs: Long
                    ) {
                        droppedVideoFrames += droppedFrameCount
                    }
                }
            exoPlayer.addAnalyticsListener(listener)
            onDispose {
                exoPlayer.removeAnalyticsListener(listener)
            }
        }
    }

    LaunchedEffect(showNerdStats, matchFrameRateEnabled, droppedVideoFrames, player, context) {
        if (!showNerdStats) {
            nerdStats = null
            return@LaunchedEffect
        }
        while (showNerdStats) {
            nerdStats = collectPlayerNerdStats(context, player, matchFrameRateEnabled, droppedVideoFrames)
            delay(NERD_STATS_REFRESH_INTERVAL_MS)
        }
    }

    fun exitDualScreen() {
        isDualScreenActive = false
        dualScreenFullscreenTile = null
        dualScreenLeftClosed = false
        dualLivePickerTarget = null
        dualActionMenuTile = null
        dualScreenRightChannel = null
        dualScreenRightChannels = emptyList()
        rightTileState = DualTilePlayerState.Idle
        secondaryExoPlayer?.release()
        secondaryExoPlayer = null
        player.volume = 1f
        player.playWhenReady = true
    }

    fun exitDualScreenToFocusedChannel() {
        val rightChannel = dualScreenRightChannel
        val shouldPromoteRight =
                rightChannel != null &&
                        (dualScreenFocusedTile == DualTile.RIGHT || dualScreenLeftClosed)
        if (shouldPromoteRight) {
            val channels =
                    dualScreenRightChannels
                            .takeIf { it.any { channel -> liveGuideChannelCacheKey(channel) == liveGuideChannelCacheKey(rightChannel) } }
                            ?: activePlaybackItems
                                    .filter { it.contentType == ContentType.LIVE }
                                    .takeIf { it.any { channel -> liveGuideChannelCacheKey(channel) == liveGuideChannelCacheKey(rightChannel) } }
                            ?: listOf(rightChannel)
            onLiveGuideChannelSelect(rightChannel, channels)
        }
        exitDualScreen()
    }

    fun closeDualScreenTile(tile: DualTile) {
        if (tile == DualTile.RIGHT) {
            dualScreenRightChannel = null
            dualScreenRightChannels = emptyList()
            secondaryExoPlayer?.release()
            secondaryExoPlayer = null
            rightTileState = DualTilePlayerState.Idle
            dualScreenFocusedTile = DualTile.RIGHT
        } else {
            dualScreenLeftClosed = true
            player.volume = 0f
            player.pause()
            dualScreenFocusedTile = DualTile.LEFT
        }
    }

    BackHandler(enabled = true) {
        when {
            showNextEpisodeOverlay -> dismissNextEpisodePrompt()
            // Action menu must be dismissed before anything else in dual-screen mode.
            // Keeping this state in the parent prevents a race where the action menu's
            // own BackHandler hasn't been composed yet but Back is already dispatched.
            dualActionMenuTile != null -> dualActionMenuTile = null
            showLiveGuide -> { dualLivePickerTarget = null; closeLiveGuide() }
            showSubtitleTimingDialog -> showSubtitleTimingDialog = false
            showSubtitleTrackDialog -> showSubtitleTrackDialog = false
            showPlaybackSettingsDialog -> showPlaybackSettingsDialog = false
            showPlaybackSpeedDialog -> showPlaybackSpeedDialog = false
            showResolutionDialog -> showResolutionDialog = false
            dualScreenFullscreenTile != null -> {
                if (playerView?.isControllerFullyVisible == true) {
                    playerView?.hideController()
                } else {
                    dualScreenFullscreenTile = null
                }
            }
            isDualScreenActive -> exitDualScreenToFocusedChannel()
            else -> {
                if (playerView?.isControllerFullyVisible == true) {
                    playerView?.hideController()
                    return@BackHandler
                }
                val dismissed = playerView?.dismissSettingsWindowIfShowing() == true
                if (!dismissed) {
                    onExit()
                }
            }
        }
    }

    val openSubtitleTimingDialog: () -> Unit = {
        subtitleCoroutineScope.launch {
            if (activeSubtitle == null && hasEmbeddedTextTracks(player)) {
                Toast.makeText(
                    context,
                    "Embedded subtitle timing offset is not supported yet",
                    Toast.LENGTH_SHORT
                ).show()
                return@launch
            }
            val subtitle =
                activeSubtitle ?: withContext(Dispatchers.IO) {
                    subtitleRepository.getCachedSubtitlesForMedia(mediaId)
                }.firstOrNull()?.let { cached ->
                    ActiveSubtitle(
                        uri = cached.uri,
                        language = cached.language,
                        label = "Cached ${cached.language.uppercase()}",
                        fileName = cached.fileName,
                        originalContent = null
                    )
                }

            if (subtitle == null) {
                Toast.makeText(
                    context,
                    "No subtitle available for timing adjustment",
                    Toast.LENGTH_SHORT
                ).show()
                return@launch
            }
            if (!isOffsetSupported(subtitle.fileName)) {
                Toast.makeText(
                    context,
                    "Subtitle format not supported for timing adjustment",
                    Toast.LENGTH_SHORT
                ).show()
                return@launch
            }

            val withContent =
                if (subtitle.originalContent != null) {
                    subtitle
                } else {
                    val loaded = loadSubtitleContent(subtitle.uri)
                    if (loaded == null) {
                        Toast.makeText(
                            context,
                            "Subtitle file not available for timing adjustment",
                            Toast.LENGTH_SHORT
                        ).show()
                        return@launch
                    }
                    subtitle.copy(originalContent = loaded)
                }
            activeSubtitle = withContent
            subtitleTimingSessionStartOffsetMs = subtitleOffsetMs
            showSubtitleDialog = false
            showSubtitleOptionsDialog = false
            showSubtitleTimingDialog = true
        }
    }

    val playerAccentColor = AppTheme.colors.accent.toArgb()
    // Use the active playback mode as the single source of truth to avoid transient
    // live-only UI leaking into VOD when item metadata lags during transitions.
    val isLivePlayback = currentContentType == ContentType.LIVE

    val effectivePlayer: Player = if (dualScreenFullscreenTile == DualTile.RIGHT && secondaryExoPlayer != null) secondaryExoPlayer!! else player

    DisposableEffect(Unit) {
        onDispose {
            secondaryExoPlayer?.release()
            secondaryExoPlayer = null
        }
    }

    DisposableEffect(isDualScreenActive, currentContentType) {
        if (isDualScreenActive || currentContentType == ContentType.LIVE) {
            player.repeatMode = Player.REPEAT_MODE_ONE
        } else {
            player.repeatMode = Player.REPEAT_MODE_OFF
        }
        onDispose {
            player.repeatMode = Player.REPEAT_MODE_OFF
        }
    }

    // Pause the secondary player when the app goes to background. Unlike the primary player,
    // the secondary has no media session or audio focus so it must be explicitly lifecycle-managed.
    val dualLifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(dualLifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> secondaryExoPlayer?.pause()
                Lifecycle.Event.ON_START -> {
                    if (isDualScreenActive) secondaryExoPlayer?.playWhenReady = true
                }
                else -> Unit
            }
        }
        dualLifecycleOwner.lifecycle.addObserver(observer)
        onDispose { dualLifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(secondaryExoPlayer) {
        val secPlayer = secondaryExoPlayer
        if (secPlayer == null) return@DisposableEffect onDispose {}
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_BUFFERING -> rightTileState = DualTilePlayerState.Loading
                    Player.STATE_READY -> {
                        dualRightRetryCount = 0  // stream recovered — reset so next drop gets fresh attempts
                        rightTileState = DualTilePlayerState.Ready
                    }
                    // STATE_ENDED means provider dropped the stream — go to Reconnecting so
                    // the LaunchedEffect below silently restarts without showing "Stream failed".
                    Player.STATE_ENDED -> rightTileState = if (dualScreenRightChannel != null) DualTilePlayerState.Reconnecting else DualTilePlayerState.Idle
                    else -> rightTileState = DualTilePlayerState.Idle
                }
            }
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                // Also use Reconnecting for errors — the LaunchedEffect will surface Error
                // only if the URL lookup fails, so transient failures stay silent.
                if (dualScreenRightChannel != null) {
                    rightTileState = DualTilePlayerState.Reconnecting
                } else {
                    rightTileState = DualTilePlayerState.Error(error.message)
                }
            }
        }
        secPlayer.addListener(listener)
        onDispose { secPlayer.removeListener(listener) }
    }

    LaunchedEffect(dualScreenRightChannel) {
        dualRightRetryCount = 0
        val channel = dualScreenRightChannel
        if (channel == null) {
            rightTileState = DualTilePlayerState.Idle
            secondaryExoPlayer?.release()
            secondaryExoPlayer = null
            return@LaunchedEffect
        }
        rightTileState = DualTilePlayerState.Loading
        val uri = loadLiveStreamUri(channel)
        if (uri == null) {
            rightTileState = DualTilePlayerState.Error("Failed to build stream URL")
            return@LaunchedEffect
        }
        var secPlayer = secondaryExoPlayer
        if (secPlayer == null) {
            secPlayer = playbackEngine.createSecondaryLivePlayer()
            secondaryExoPlayer = secPlayer
        }
        secPlayer.setMediaItem(androidx.media3.common.MediaItem.fromUri(uri))
        secPlayer.prepare()
        secPlayer.playWhenReady = true
        if (dualScreenFocusedTile == DualTile.RIGHT) {
            player.volume = 0f
            secPlayer.volume = 1f
        } else {
            player.volume = 1f
            secPlayer.volume = 0f
        }
    }

    // Silent auto-reconnect for the right (secondary) tile.
    // Triggered by Reconnecting state — set by the player listener on STATE_ENDED or error.
    // Uses exponential backoff and gives up after DUAL_MAX_RECONNECT_ATTEMPTS, at which point
    // the tile shows an error the user can dismiss. Only surfaces Error if URL lookup fails or
    // all retries are exhausted; transient failures stay silent.
    LaunchedEffect(rightTileState, dualScreenRightChannel, isDualScreenActive) {
        val channel = dualScreenRightChannel ?: return@LaunchedEffect
        if (!isDualScreenActive) return@LaunchedEffect
        if (rightTileState !is DualTilePlayerState.Reconnecting) return@LaunchedEffect

        val attempt = dualRightRetryCount
        if (attempt >= DUAL_MAX_RECONNECT_ATTEMPTS) {
            rightTileState = DualTilePlayerState.Error("Stream unavailable after $DUAL_MAX_RECONNECT_ATTEMPTS retries")
            return@LaunchedEffect
        }
        dualRightRetryCount = attempt + 1

        delay(dualReconnectDelayMs(attempt))

        if (rightTileState !is DualTilePlayerState.Reconnecting) return@LaunchedEffect
        if (dualScreenRightChannel != channel) return@LaunchedEffect

        val uri = loadLiveStreamUri(channel)
        if (uri == null) {
            rightTileState = DualTilePlayerState.Error("Failed to build stream URL")
            return@LaunchedEffect
        }
        var secPlayer = secondaryExoPlayer
        if (secPlayer == null) {
            secPlayer = playbackEngine.createSecondaryLivePlayer()
            secondaryExoPlayer = secPlayer
        }
        secPlayer.setMediaItem(androidx.media3.common.MediaItem.fromUri(uri))
        secPlayer.prepare()
        secPlayer.playWhenReady = true
        // Restore volume based on current focus (may have changed while reconnecting).
        if (dualScreenFocusedTile == DualTile.RIGHT) {
            player.volume = 0f
            secPlayer.volume = 1f
        } else {
            secPlayer.volume = 0f
        }
    }

    // Silent auto-reconnect for the left (primary) tile in dual-screen mode.
    // Uses Handler-based backoff (same schedule as right tile) so a bad URL doesn't spin
    // at full speed. After DUAL_MAX_RECONNECT_ATTEMPTS the tile goes silent — the user can
    // restart manually via the tile action menu.
    DisposableEffect(isDualScreenActive, activePlaybackItem?.id) {
        dualLeftRetries.count = 0
        leftTileState = DualTilePlayerState.Ready
        if (!isDualScreenActive) return@DisposableEffect onDispose {}
        if (activePlaybackItem == null) return@DisposableEffect onDispose {}
        val reconnectHandler = android.os.Handler(android.os.Looper.getMainLooper())
        val listener = object : Player.Listener {
            private fun scheduleReconnect() {
                val attempt = dualLeftRetries.count
                if (attempt >= DUAL_MAX_RECONNECT_ATTEMPTS) {
                    leftTileState = DualTilePlayerState.Error("Stream unavailable after $DUAL_MAX_RECONNECT_ATTEMPTS retries")
                    return
                }
                dualLeftRetries.count = attempt + 1
                reconnectHandler.postDelayed({
                    if (!isDualScreenActive || currentContentType != ContentType.LIVE) return@postDelayed
                    player.prepare()
                    player.playWhenReady = true
                }, dualReconnectDelayMs(attempt))
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_READY -> {
                        dualLeftRetries.count = 0  // stream recovered — reset so next drop gets fresh attempts
                        leftTileState = DualTilePlayerState.Ready
                    }
                    Player.STATE_ENDED -> {
                        if (!isDualScreenActive) return
                        if (currentContentType != ContentType.LIVE) return
                        scheduleReconnect()
                    }
                    else -> {}
                }
            }
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                if (!isDualScreenActive) return
                if (currentContentType != ContentType.LIVE) return
                scheduleReconnect()
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            reconnectHandler.removeCallbacksAndMessages(null)
        }
    }

    LaunchedEffect(
        isDualScreenActive,
        dualScreenFocusedTile,
        dualScreenFullscreenTile,
        dualScreenLeftClosed,
        dualScreenRightChannel,
        secondaryExoPlayer
    ) {
        if (!isDualScreenActive) {
            player.volume = 1f
            return@LaunchedEffect
        }
        val fullscreenTile = dualScreenFullscreenTile
        if (fullscreenTile != null) {
            if (fullscreenTile == DualTile.LEFT) {
                player.volume = 1f
                secondaryExoPlayer?.volume = 0f
                player.playWhenReady = true
            } else {
                player.volume = 0f
                secondaryExoPlayer?.volume = 1f
                secondaryExoPlayer?.playWhenReady = true
            }
            return@LaunchedEffect
        }
        delay(300)
        val leftPlayable = !dualScreenLeftClosed
        val rightPlayable = dualScreenRightChannel != null && secondaryExoPlayer != null
        val audibleTile =
                when {
                    dualScreenFocusedTile == DualTile.LEFT && leftPlayable -> DualTile.LEFT
                    dualScreenFocusedTile == DualTile.RIGHT && rightPlayable -> DualTile.RIGHT
                    leftPlayable -> DualTile.LEFT
                    rightPlayable -> DualTile.RIGHT
                    else -> DualTile.LEFT
                }
        if (audibleTile == DualTile.LEFT) {
            player.volume = 1f
            secondaryExoPlayer?.volume = 0f
            player.playWhenReady = true
        } else {
            player.volume = 0f
            secondaryExoPlayer?.volume = 1f
            secondaryExoPlayer?.playWhenReady = true
        }
    }

    val bindMutablePlayerCallbacks: (XtreamPlayerView) -> Unit = { view ->
        view.resizeMode = resizeMode.resizeMode
        view.forcedAspectRatio = resizeMode.forcedAspectRatio
        view.setResizeModeLabel(resizeMode.label)
        view.focusAccentColor = playerAccentColor
        view.titleText = title
        view.nowPlayingInfoText = nowPlayingInfoLabel
        view.onResizeModeClick = { resizeMode = nextResizeMode(resizeMode) }
        view.onBackClick = onExit
        view.onSubtitleDownloadClick = { showSubtitleDialog = true }
        view.onSubtitleToggleClick = { showSubtitleOptionsDialog = true }
        view.onSubtitleTimingClick = openSubtitleTimingDialog
        view.subtitleAppearanceSettings = subtitleAppearanceSettings
        view.onAudioTrackClick = { showAudioTrackDialog = true }
        view.onAudioBoostClick = { showAudioBoostDialog = true }
        view.onSettingsClick = { showPlaybackSettingsDialog = true }
        view.liveRewindEnabled = playbackEngine.liveRewindEnabled
        view.isLiveContent = isLivePlayback
        view.isDualLiveEnabled = dualLiveEnabled
        view.onDualScreenClick = if (isLivePlayback && !isPlayerModalOpen && !showLiveGuide) {
            {
                // Rewind is off in dual screen, so leave the main tile at live.
                if ((liveRewind?.behindMs ?: 0L) >= Media3PlaybackEngine.LIVE_BEHIND_THRESHOLD_MS) {
                    playbackEngine.returnToLive()
                }
                isDualScreenActive = true
                dualScreenLeftClosed = false
                dualScreenFocusedTile = DualTile.LEFT
            }
        } else {
            null
        }
        view.fastSeekEnabled = !isLivePlayback
        view.defaultControllerTimeoutMs = 3000
        val rewind = liveRewind.takeIf { isLivePlayback && !isDualScreenActive }
        view.setLiveRewind(rewind != null, rewind?.behindMs ?: 0L)
        view.onLiveSeek = seek@{ deltaMs ->
            if (!isLivePlayback || isDualScreenActive || isPlayerModalOpen || showLiveGuide) return@seek
            if (playbackEngine.seekLive(deltaMs)) {
                liveRewind = playbackEngine.liveRewindState()
                liveRewindPresses++
            } else if (deltaMs < 0) {
                Toast.makeText(context, playbackEngine.liveRewindRefusal(), Toast.LENGTH_SHORT).show()
            }
        }
        view.onReturnToLive = {
            playbackEngine.returnToLive()
            liveRewind = playbackEngine.liveRewindState()
            showLiveRewindHud = false
        }
        view.onToggleControls = {
            if (showLiveGuide || isPlayerModalOpen) {
                false
            } else {
                if (view.isControllerFullyVisible()) {
                    view.hideController()
                } else {
                    view.showController()
                }
                true
            }
        }
        view.onChannelUp = {
            // Disable channel switching when fullscreen-from-right is active — the right tile
            // uses a separate player/queue and onLiveChannelSwitch operates on the left queue.
            if (!isPlayerModalOpen && isLivePlayback && !(isDualScreenActive && dualScreenFullscreenTile == DualTile.RIGHT)) {
                onLiveChannelSwitch(1)
            } else {
                false
            }
        }
        view.onChannelDown = {
            if (!isPlayerModalOpen && isLivePlayback && !(isDualScreenActive && dualScreenFullscreenTile == DualTile.RIGHT)) {
                onLiveChannelSwitch(-1)
            } else {
                false
            }
        }
        view.onOpenLiveGuide = {
            if (isDualScreenActive && dualScreenFullscreenTile != null && !isPlayerModalOpen && isLivePlayback) {
                dualLivePickerTarget = dualScreenFullscreenTile
                showLiveGuidePanel()
                true
            } else if (!isDualScreenActive && !isPlayerModalOpen && isLivePlayback) {
                showLiveGuidePanel()
                true
            } else {
                false
            }
        }
        view.isLiveGuideOpen = showLiveGuide
        view.onLiveGuideMove = {
            moveLiveGuideSelection(it)
            true
        }
        view.onLiveGuideSelect = {
            activateLiveGuideSelection()
            true
        }
        view.onLiveGuideBack = {
            handleLiveGuideLeft()
        }
        view.onLiveGuideSearchKey = { event -> handleLiveGuideSearchKey(event) }
        view.onLiveGuideDismiss = {
            dualLivePickerTarget = null
            closeLiveGuide()
            true
        }
    }

    LaunchedEffect(isDualScreenActive, dualScreenFullscreenTile, showLiveGuide) {
        val returningFromDualScreen = wasDualScreenActive && !isDualScreenActive
        val shouldRestoreFullscreenControls =
                !showLiveGuide &&
                    (
                        (isDualScreenActive && dualScreenFullscreenTile != null) ||
                            returningFromDualScreen
                    )
        wasDualScreenActive = isDualScreenActive
        if (shouldRestoreFullscreenControls) {
            playerView?.post {
                val view = playerView ?: return@post
                val timeoutMs = view.defaultControllerTimeoutMs
                view.isFocusable = true
                view.isFocusableInTouchMode = true
                view.useController = true
                view.hideController()
                view.setControllerShowTimeoutMs(timeoutMs)
                view.requestFocus()
                view.postDelayed({
                    view.setControllerShowTimeoutMs(timeoutMs)
                    view.showController()
                }, 80L)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    XtreamPlayerView(context).apply {
                        this.player = player
                        useController = !showLiveGuide
                        controllerAutoShow = false
                        setControllerShowTimeoutMs(3000)
                        defaultControllerTimeoutMs = 3000
                        setShutterBackgroundColor(AndroidColor.BLACK)
                        setBackgroundColor(AndroidColor.BLACK)
                        bindMutablePlayerCallbacks(this)
                        isFocusable = true
                        isFocusableInTouchMode = true
                        requestFocus()
                        setControllerVisibilityListener(
                                PlayerView.ControllerVisibilityListener { visibility ->
                                    val visible = visibility == View.VISIBLE
                                    controlsVisible = visible
                                    if (visible) {
                                        focusPlayPause()
                                    } else {
                                        resetControllerFocus()
                                    }
                                }
                        )
                        setOnKeyListener { _, _, event ->
                            if (event.action != KeyEvent.ACTION_DOWN) {
                                return@setOnKeyListener false
                            }
                            // Live channel switching is handled inside XtreamPlayerView based on controller visibility.
                            if (event.keyCode == KeyEvent.KEYCODE_BACK ||
                                            event.keyCode == KeyEvent.KEYCODE_ESCAPE
                            ) {
                                if (showNextEpisodeOverlay) {
                                    dismissNextEpisodePrompt()
                                    return@setOnKeyListener true
                                }
                                if (showLiveGuide) {
                                    dualLivePickerTarget = null
                                    closeLiveGuide()
                                    return@setOnKeyListener true
                                }
                                if (isControllerFullyVisible()) {
                                    hideController()
                                    return@setOnKeyListener true
                                }
                                val dismissed = dismissSettingsWindowIfShowing()
                                if (!dismissed) {
                                    // Fullscreen-from-split: Back returns to split, not exit.
                                    if (dualScreenFullscreenTile != null) {
                                        dualScreenFullscreenTile = null
                                    } else {
                                        onExit()
                                    }
                                }
                                return@setOnKeyListener true
                            }
                            if (showLiveGuide) {
                                return@setOnKeyListener true
                            }
                            false
                        }
                        playerView = this
                    }
                },
                update = { view ->
                    val dualSplitActive = isDualScreenActive && dualScreenFullscreenTile == null
                    view.player = if (dualSplitActive) null else effectivePlayer
                    view.useController = !showLiveGuide && !dualSplitActive
                    view.isFocusable = !dualSplitActive
                    view.isFocusableInTouchMode = !dualSplitActive
                    if (showLiveGuide || dualSplitActive) {
                        view.hideController()
                    }
                    bindMutablePlayerCallbacks(view)
                    if (playerView != view) {
                        playerView = view
                    }
                }
        )
        PlayerBoxOverlays(
            showNextEpisodeOverlay = showNextEpisodeOverlay,
            nextEpisodeTitle = nextEpisodeTitle,
            countdownRemaining = countdownRemaining,
            controlsVisible = controlsVisible,
            currentContentType = currentContentType,
            showVodStartupIndicator = showVodStartupIndicator,
            liveRewindHudMs = liveRewind?.behindMs?.takeIf { showLiveRewindHud && !controlsVisible },
            showNerdStats = showNerdStats,
            nerdStats = nerdStats,
            showSubtitleTimingDialog = showSubtitleTimingDialog,
            activeSubtitle = activeSubtitle,
            subtitleOffsetMs = subtitleOffsetMs,
            subtitleTimingSessionStartOffsetMs = subtitleTimingSessionStartOffsetMs,
            lastAppliedOffsetMs = lastAppliedOffsetMs,
            isDualScreenActive = isDualScreenActive,
            dualScreenFullscreenTile = dualScreenFullscreenTile,
            primaryPlayer = player,
            secondaryPlayer = secondaryExoPlayer,
            primaryChannel = activePlaybackItem.takeUnless { dualScreenLeftClosed },
            rightChannel = dualScreenRightChannel,
            focusedTile = dualScreenFocusedTile,
            leftTileState = leftTileState,
            rightTileState = rightTileState,
            actionMenuTile = dualActionMenuTile,
            isGuideOpen = showLiveGuide,
            activeChannelId = if (isDualScreenActive && (dualLivePickerTarget ?: dualScreenFocusedTile) == DualTile.RIGHT) {
                dualScreenRightChannel?.id
            } else {
                activePlaybackItem?.id
            },
            liveGuideLevel = liveGuideLevel,
            liveGuideCategories = liveGuideCategories,
            liveGuideChannels = liveGuideChannels,
            liveGuideCategoryIndex = liveGuideCategoryIndex,
            liveGuideChannelIndex = liveGuideChannelIndex,
            liveGuideLoading = liveGuideLoading,
            liveGuideErrorMessage = liveGuideErrorMessage,
            liveGuideSelectedCategoryName = liveGuideSelectedCategory?.name,
            liveGuideSearchQuery = liveGuideSearchQuery,
            liveGuideSearchFocused = liveGuideSearchFocused,
            liveGuideSearchEditing = liveGuideSearchEditing,
            liveGuideSearchEditRequestNonce = liveGuideSearchEditRequestNonce,
            liveGuideSearchChannelsLoading = liveGuideSearchChannelsLoading,
            liveGuideSearchActive = liveGuideSearchActive,
            liveGuideSearchRows = liveGuideSearchRows,
            liveGuideSearchResultIndex = liveGuideSearchResultIndex,
            selectedLiveGuideTickerText = selectedLiveGuideTickerText,
            selectedLiveGuideTickerLoading = selectedLiveGuideTickerLoading,
            liveGuideReturnCategoryAtTop = liveGuideReturnCategoryAtTop,
            onDismissNextEpisodePrompt = dismissNextEpisodePrompt,
            onSubtitleTimingOffsetChange = { newOffset ->
                subtitleOffsetMs = newOffset
                scheduleOffsetApply(newOffset)
            },
            onSubtitleTimingCancel = {
                offsetApplyJob?.cancel()
                offsetApplyJob = null
                val restoreOffset = subtitleTimingSessionStartOffsetMs
                subtitleOffsetMs = restoreOffset
                showSubtitleTimingDialog = false
                if (restoreOffset != lastAppliedOffsetMs) {
                    applyOffsetNow(restoreOffset)
                }
            },
            onSubtitleTimingDismiss = {
                offsetApplyJob?.cancel()
                offsetApplyJob = null
                showSubtitleTimingDialog = false
                if (subtitleOffsetMs != lastAppliedOffsetMs) {
                    applyOffsetNow(subtitleOffsetMs)
                }
            },
            onOpenActionMenu = { tile -> dualActionMenuTile = tile },
            onCloseActionMenu = { dualActionMenuTile = null },
            onFocusChange = { tile -> dualScreenFocusedTile = tile },
            onEnterFullscreen = { tile ->
                if ((tile == DualTile.LEFT && !dualScreenLeftClosed) ||
                    (tile == DualTile.RIGHT && secondaryExoPlayer != null)
                ) {
                    dualScreenFullscreenTile = tile
                    if (tile == DualTile.LEFT) {
                        player.volume = 1f
                        secondaryExoPlayer?.volume = 0f
                        player.playWhenReady = true
                    } else {
                        player.volume = 0f
                        secondaryExoPlayer?.volume = 1f
                        secondaryExoPlayer?.playWhenReady = true
                    }
                }
            },
            onOpenChannelPicker = { tile ->
                dualScreenFocusedTile = tile
                dualLivePickerTarget = tile
                showLiveGuidePanel()
            },
            onCloseTile = { tile -> closeDualScreenTile(tile) },
            onRestartStream = { tile ->
                if (tile == DualTile.LEFT) {
                    dualLeftRetries.count = 0
                    leftTileState = DualTilePlayerState.Ready
                    val p = player as? ExoPlayer
                    if (p != null) {
                        p.seekToDefaultPosition()
                        p.prepare()
                        p.playWhenReady = true
                    }
                } else {
                    dualRightRetryCount = 0
                    val secPlayer = secondaryExoPlayer
                    val channel = dualScreenRightChannel
                    if (secPlayer != null && channel != null) {
                        subtitleCoroutineScope.launch {
                            rightTileState = DualTilePlayerState.Loading
                            val uri = loadLiveStreamUri(channel)
                            if (uri != null) {
                                secPlayer.setMediaItem(androidx.media3.common.MediaItem.fromUri(uri))
                                secPlayer.prepare()
                                secPlayer.playWhenReady = true
                            } else {
                                rightTileState = DualTilePlayerState.Error("Failed to build stream URL")
                            }
                        }
                    }
                }
            },
            onRetryError = { tile ->
                if (tile == DualTile.LEFT) {
                    dualLeftRetries.count = 0
                    leftTileState = DualTilePlayerState.Ready
                    player.prepare()
                    player.playWhenReady = true
                } else {
                    val secPlayer = secondaryExoPlayer
                    val channel = dualScreenRightChannel
                    if (secPlayer != null && channel != null) {
                        subtitleCoroutineScope.launch {
                            dualRightRetryCount = 0
                            rightTileState = DualTilePlayerState.Loading
                            val uri = loadLiveStreamUri(channel)
                            if (uri != null) {
                                secPlayer.setMediaItem(androidx.media3.common.MediaItem.fromUri(uri))
                                secPlayer.prepare()
                                secPlayer.playWhenReady = true
                            } else {
                                rightTileState = DualTilePlayerState.Error("Failed to build stream URL")
                            }
                        }
                    }
                }
            },
            onExitDualScreen = { exitDualScreen() },
            onGuideMove = { delta -> moveLiveGuideSelection(delta) },
            onGuideSelect = { activateLiveGuideSelection() },
            onGuideBack = { handleLiveGuideLeft() },
            onGuideDismiss = {
                dualLivePickerTarget = null
                closeLiveGuide()
            },
            onGuideSearchKey = { event -> handleLiveGuideSearchKey(event) },
            onSearchQueryChange = { query -> updateLiveGuideSearchQuery(query) },
            onSearchMoveUp = {
                moveLiveGuideSelection(-1)
                playerView?.requestFocus()
            },
            onSearchMoveDown = {
                moveLiveGuideSelection(1)
                playerView?.requestFocus()
            },
            onSearchStopEditing = {
                liveGuideSearchEditing = false
                hideLiveGuideSearchKeyboard()
                playerView?.requestFocus()
            },
            onCategorySelectionAligned = { liveGuideReturnCategoryAtTop = false },
            categoryThumbnailProvider = { category ->
                liveGuideCategoryThumbnails[liveGuideCategoryUiKey(category)]
            },
            onCategoryThumbnailNeeded = { category ->
                ensureLiveGuideCategoryThumbnail(category)
            },
        )
    }


    PlayerDialogsSection(
        showSubtitleDialog = showSubtitleDialog,
        showSubtitleOptionsDialog = showSubtitleOptionsDialog,
        showSubtitleTrackDialog = showSubtitleTrackDialog,
        showAudioTrackDialog = showAudioTrackDialog,
        showAudioBoostDialog = showAudioBoostDialog,
        showPlaybackSettingsDialog = showPlaybackSettingsDialog,
        showPlaybackSpeedDialog = showPlaybackSpeedDialog,
        showResolutionDialog = showResolutionDialog,
        title = title,
        subtitleDialogState = subtitleDialogState,
        subtitlesEnabled = subtitlesEnabled,
        hasEmbeddedSubtitles = hasEmbeddedSubtitles,
        openSubtitlesApiKey = openSubtitlesApiKey,
        openSubtitlesUserAgent = openSubtitlesUserAgent,
        audioBoostDb = audioBoostDb,
        currentContentType = currentContentType,
        matchFrameRateEnabled = matchFrameRateEnabled,
        showNerdStats = showNerdStats,
        player = player,
        playbackEngine = playbackEngine,
        subtitleRepository = subtitleRepository,
        subtitleCoroutineScope = subtitleCoroutineScope,
        mediaId = mediaId,
        onRequestOpenSubtitlesApiKey = onRequestOpenSubtitlesApiKey,
        publishSubtitleState = ::publishSubtitleState,
        toggleSubtitles = toggleSubtitles,
        onMatchFrameRateChange = onMatchFrameRateChange,
        onShowSubtitleDialogChange = { showSubtitleDialog = it },
        onSubtitleDialogStateChange = { subtitleDialogState = it },
        onSubtitlesEnabledChange = { subtitlesEnabled = it },
        onActiveSubtitleChange = { activeSubtitle = it },
        onSubtitleOffsetMsReset = { subtitleOffsetMs = 0L },
        onLastAppliedOffsetMsReset = { lastAppliedOffsetMs = 0L },
        onShowSubtitleTrackDialogChange = { showSubtitleTrackDialog = it },
        onShowSubtitleOptionsDialogChange = { showSubtitleOptionsDialog = it },
        onShowAudioTrackDialogChange = { showAudioTrackDialog = it },
        onAudioBoostChange = { audioBoostDb = it },
        onShowAudioBoostDialogChange = { showAudioBoostDialog = it },
        onShowPlaybackSettingsDialogChange = { showPlaybackSettingsDialog = it },
        onShowNerdStatsChange = { showNerdStats = it },
        onShowPlaybackSpeedDialogChange = { showPlaybackSpeedDialog = it },
        onShowResolutionDialogChange = { showResolutionDialog = it },
    )
}

@Composable
private fun BoxScope.PlayerBoxOverlays(
    showNextEpisodeOverlay: Boolean,
    nextEpisodeTitle: String?,
    countdownRemaining: Int,
    controlsVisible: Boolean,
    currentContentType: ContentType?,
    showVodStartupIndicator: Boolean,
    liveRewindHudMs: Long?,
    showNerdStats: Boolean,
    nerdStats: PlayerNerdStats?,
    showSubtitleTimingDialog: Boolean,
    activeSubtitle: ActiveSubtitle?,
    subtitleOffsetMs: Long,
    subtitleTimingSessionStartOffsetMs: Long,
    lastAppliedOffsetMs: Long,
    isDualScreenActive: Boolean,
    dualScreenFullscreenTile: DualTile?,
    primaryPlayer: Player,
    secondaryPlayer: ExoPlayer?,
    primaryChannel: ContentItem?,
    rightChannel: ContentItem?,
    focusedTile: DualTile,
    leftTileState: DualTilePlayerState,
    rightTileState: DualTilePlayerState,
    actionMenuTile: DualTile?,
    isGuideOpen: Boolean,
    activeChannelId: String?,
    liveGuideLevel: LiveGuideLevel,
    liveGuideCategories: List<CategoryItem>,
    liveGuideChannels: List<ContentItem>,
    liveGuideCategoryIndex: Int,
    liveGuideChannelIndex: Int,
    liveGuideLoading: Boolean,
    liveGuideErrorMessage: String?,
    liveGuideSelectedCategoryName: String?,
    liveGuideSearchQuery: String,
    liveGuideSearchFocused: Boolean,
    liveGuideSearchEditing: Boolean,
    liveGuideSearchEditRequestNonce: Int,
    liveGuideSearchChannelsLoading: Boolean,
    liveGuideSearchActive: Boolean,
    liveGuideSearchRows: List<LiveGuideSearchRow>,
    liveGuideSearchResultIndex: Int,
    selectedLiveGuideTickerText: String?,
    selectedLiveGuideTickerLoading: Boolean,
    liveGuideReturnCategoryAtTop: Boolean,
    onDismissNextEpisodePrompt: () -> Unit,
    onSubtitleTimingOffsetChange: (Long) -> Unit,
    onSubtitleTimingCancel: () -> Unit,
    onSubtitleTimingDismiss: () -> Unit,
    onOpenActionMenu: (DualTile) -> Unit,
    onCloseActionMenu: () -> Unit,
    onFocusChange: (DualTile) -> Unit,
    onEnterFullscreen: (DualTile) -> Unit,
    onOpenChannelPicker: (DualTile) -> Unit,
    onCloseTile: (DualTile) -> Unit,
    onRestartStream: (DualTile) -> Unit,
    onRetryError: (DualTile) -> Unit,
    onExitDualScreen: () -> Unit,
    onGuideMove: (Int) -> Unit,
    onGuideSelect: () -> Unit,
    onGuideBack: () -> Unit,
    onGuideDismiss: () -> Unit,
    onGuideSearchKey: (KeyEvent) -> Boolean,
    onSearchQueryChange: (String) -> Unit,
    onSearchMoveUp: () -> Unit,
    onSearchMoveDown: () -> Unit,
    onSearchStopEditing: () -> Unit,
    onCategorySelectionAligned: () -> Unit,
    categoryThumbnailProvider: (CategoryItem) -> String?,
    onCategoryThumbnailNeeded: (CategoryItem) -> Unit,
) {
    if (showNextEpisodeOverlay && nextEpisodeTitle != null) {
        NextEpisodeOverlay(
            nextEpisodeTitle = nextEpisodeTitle,
            countdownSeconds = NEXT_EPISODE_COUNTDOWN_SECONDS,
            remainingSeconds = countdownRemaining,
            controlsVisible = controlsVisible,
            modifier = Modifier.align(Alignment.BottomEnd)
        )
    }

    if (currentContentType != ContentType.LIVE && showVodStartupIndicator) {
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.Black.copy(alpha = 0.55f))
                .border(1.dp, AppTheme.colors.borderStrong, RoundedCornerShape(14.dp))
                .padding(horizontal = 20.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.width(28.dp).height(28.dp),
                    color = AppTheme.colors.accent,
                    strokeWidth = 3.dp
                )
                Text(
                    text = "Loading video...",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontFamily = AppTheme.fontFamily,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }

    if (liveRewindHudMs != null) {
        val seconds = liveRewindHudMs / 1_000L
        Text(
            text = stringResource(R.string.live_behind, seconds / 60, seconds % 60),
            color = Color.White,
            fontSize = 16.sp,
            fontFamily = AppTheme.fontFamily,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black.copy(alpha = 0.76f))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        )
    }

    if (showNerdStats) {
        PlayerNerdStatsPanel(
            stats = nerdStats,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 12.dp, top = 64.dp)
        )
    }

    if (showSubtitleTimingDialog && activeSubtitle != null && isOffsetSupported(activeSubtitle.fileName)) {
        SubtitleOffsetDialog(
            offsetMs = subtitleOffsetMs,
            onOffsetChange = { newOffset ->
                if (newOffset == subtitleOffsetMs) return@SubtitleOffsetDialog
                onSubtitleTimingOffsetChange(newOffset)
            },
            onCancel = onSubtitleTimingCancel,
            onDismiss = onSubtitleTimingDismiss
        )
    }

    if (isDualScreenActive && dualScreenFullscreenTile == null) {
        DualLiveScreen(
            primaryPlayer = primaryPlayer,
            secondaryPlayer = secondaryPlayer,
            primaryChannel = primaryChannel,
            rightChannel = rightChannel,
            focusedTile = focusedTile,
            leftTileState = leftTileState,
            rightTileState = rightTileState,
            actionMenuTile = actionMenuTile,
            onOpenActionMenu = onOpenActionMenu,
            onCloseActionMenu = onCloseActionMenu,
            onFocusChange = onFocusChange,
            onEnterFullscreen = onEnterFullscreen,
            onOpenChannelPicker = onOpenChannelPicker,
            onCloseTile = onCloseTile,
            onRestartStream = onRestartStream,
            onRetryError = onRetryError,
            onExitDualScreen = onExitDualScreen,
            isGuideOpen = isGuideOpen,
            onGuideMove = onGuideMove,
            onGuideSelect = onGuideSelect,
            onGuideBack = onGuideBack,
            onGuideDismiss = onGuideDismiss,
            onGuideSearchKey = onGuideSearchKey,
            modifier = Modifier.fillMaxSize()
        )
    }

    if (isGuideOpen && currentContentType == ContentType.LIVE) {
        LiveGuidePanel(
            level = liveGuideLevel,
            categories = liveGuideCategories,
            channels = liveGuideChannels,
            selectedCategoryIndex = liveGuideCategoryIndex,
            selectedChannelIndex = liveGuideChannelIndex,
            activeChannelId = activeChannelId,
            isLoading = liveGuideLoading,
            errorMessage = liveGuideErrorMessage,
            selectedCategoryName = liveGuideSelectedCategoryName,
            searchQuery = liveGuideSearchQuery,
            searchFocused = liveGuideSearchFocused,
            searchEditing = liveGuideSearchEditing,
            searchEditRequestNonce = liveGuideSearchEditRequestNonce,
            searchLoading = liveGuideSearchChannelsLoading,
            searchActive = liveGuideSearchActive,
            searchRows = liveGuideSearchRows,
            selectedSearchIndex = liveGuideSearchResultIndex,
            onSearchQueryChange = onSearchQueryChange,
            onSearchMoveUp = onSearchMoveUp,
            onSearchMoveDown = onSearchMoveDown,
            onSearchStopEditing = onSearchStopEditing,
            selectedChannelTickerText = selectedLiveGuideTickerText,
            selectedChannelTickerLoading = selectedLiveGuideTickerLoading,
            alignCategorySelectionToTop = liveGuideReturnCategoryAtTop,
            onCategorySelectionAligned = onCategorySelectionAligned,
            categoryThumbnailProvider = categoryThumbnailProvider,
            onCategoryThumbnailNeeded = onCategoryThumbnailNeeded
        )
    }
}

@Composable
private fun PlayerDialogsSection(
    showSubtitleDialog: Boolean,
    showSubtitleOptionsDialog: Boolean,
    showSubtitleTrackDialog: Boolean,
    showAudioTrackDialog: Boolean,
    showAudioBoostDialog: Boolean,
    showPlaybackSettingsDialog: Boolean,
    showPlaybackSpeedDialog: Boolean,
    showResolutionDialog: Boolean,
    title: String,
    subtitleDialogState: SubtitleDialogState,
    subtitlesEnabled: Boolean,
    hasEmbeddedSubtitles: Boolean,
    openSubtitlesApiKey: String,
    openSubtitlesUserAgent: String,
    audioBoostDb: Float,
    currentContentType: ContentType?,
    matchFrameRateEnabled: Boolean,
    showNerdStats: Boolean,
    player: Player,
    playbackEngine: Media3PlaybackEngine,
    subtitleRepository: SubtitleRepository,
    subtitleCoroutineScope: CoroutineScope,
    mediaId: String,
    onRequestOpenSubtitlesApiKey: () -> Unit,
    publishSubtitleState: (ActiveSubtitle?, Long) -> Unit,
    toggleSubtitles: () -> Unit,
    onMatchFrameRateChange: (Boolean) -> Unit,
    onShowSubtitleDialogChange: (Boolean) -> Unit,
    onSubtitleDialogStateChange: (SubtitleDialogState) -> Unit,
    onSubtitlesEnabledChange: (Boolean) -> Unit,
    onActiveSubtitleChange: (ActiveSubtitle?) -> Unit,
    onSubtitleOffsetMsReset: () -> Unit,
    onLastAppliedOffsetMsReset: () -> Unit,
    onShowSubtitleTrackDialogChange: (Boolean) -> Unit,
    onShowSubtitleOptionsDialogChange: (Boolean) -> Unit,
    onShowAudioTrackDialogChange: (Boolean) -> Unit,
    onAudioBoostChange: (Float) -> Unit,
    onShowAudioBoostDialogChange: (Boolean) -> Unit,
    onShowPlaybackSettingsDialogChange: (Boolean) -> Unit,
    onShowNerdStatsChange: (Boolean) -> Unit,
    onShowPlaybackSpeedDialogChange: (Boolean) -> Unit,
    onShowResolutionDialogChange: (Boolean) -> Unit,
) {
    if (showSubtitleDialog) {
        val subtitleQuery = remember(title) { sanitizeSubtitleQuery(title) }
        SubtitleSearchDialog(
            initialQuery = subtitleQuery,
            state = subtitleDialogState,
            subtitlesEnabled = subtitlesEnabled,
            embeddedSubtitlesAvailable = hasEmbeddedSubtitles,
            onSearch = { query ->
                if (openSubtitlesApiKey.isBlank()) {
                    onShowSubtitleDialogChange(false)
                    onSubtitleDialogStateChange(SubtitleDialogState.Idle)
                    onRequestOpenSubtitlesApiKey()
                    return@SubtitleSearchDialog
                }
                onSubtitleDialogStateChange(SubtitleDialogState.Searching)
                subtitleCoroutineScope.launch {
                    val result =
                        subtitleRepository.searchSubtitles(
                            apiKey = openSubtitlesApiKey,
                            userAgent = openSubtitlesUserAgent,
                            title = query
                        )
                    onSubtitleDialogStateChange(
                        result.fold(
                            onSuccess = { subtitles ->
                                if (subtitles.isEmpty()) SubtitleDialogState.Results(emptyList())
                                else SubtitleDialogState.Results(subtitles)
                            },
                            onFailure = { error ->
                                SubtitleDialogState.Error(error.message ?: "Search failed")
                            }
                        )
                    )
                }
            },
            onSelect = { subtitle ->
                onSubtitleDialogStateChange(SubtitleDialogState.Downloading(subtitle))
                subtitleCoroutineScope.launch {
                    val result =
                        subtitleRepository.downloadAndCacheSubtitle(
                            apiKey = openSubtitlesApiKey,
                            userAgent = openSubtitlesUserAgent,
                            subtitle = subtitle,
                            mediaId = mediaId
                        )
                    if (result.isSuccess) {
                        val cachedSubtitle = result.getOrThrow()
                        val originalContent =
                            withContext(Dispatchers.IO) {
                                try {
                                    java.io.File(cachedSubtitle.uri.path ?: "").readBytes()
                                } catch (e: Exception) {
                                    null
                                }
                            }
                        val newSubtitle = ActiveSubtitle(
                            uri = cachedSubtitle.uri,
                            language = cachedSubtitle.language,
                            label = subtitle.release,
                            fileName = cachedSubtitle.fileName,
                            originalContent = originalContent
                        )
                        onActiveSubtitleChange(newSubtitle)
                        onSubtitleOffsetMsReset()
                        onLastAppliedOffsetMsReset()
                        val mimeType = subtitleMimeType(cachedSubtitle.fileName)
                        playbackEngine.addSubtitle(
                            subtitleUri = cachedSubtitle.uri,
                            language = cachedSubtitle.language,
                            label = subtitle.release,
                            mimeType = mimeType
                        )
                        publishSubtitleState(newSubtitle, 0L)
                        onSubtitlesEnabledChange(true)
                        onShowSubtitleDialogChange(false)
                        onSubtitleDialogStateChange(SubtitleDialogState.Idle)
                    } else {
                        val error = result.exceptionOrNull()
                        onSubtitleDialogStateChange(
                            SubtitleDialogState.Error(error?.message ?: "Download failed")
                        )
                    }
                }
            },
            onToggleSubtitles = { toggleSubtitles() },
            onSelectSubtitleTrack = {
                onShowSubtitleDialogChange(false)
                onShowSubtitleTrackDialogChange(true)
            },
            onDismiss = {
                onShowSubtitleDialogChange(false)
                onSubtitleDialogStateChange(SubtitleDialogState.Idle)
            }
        )
    }

    if (showSubtitleOptionsDialog) {
        val availableSubtitleTracks = playbackEngine.getAvailableSubtitleTracks()
        val canSelectSubtitleTrack = availableSubtitleTracks.count { it.isSupported } > 1
        SubtitleOptionsDialog(
            subtitlesEnabled = subtitlesEnabled,
            showSubtitleTrackOption = canSelectSubtitleTrack,
            onToggleSubtitles = {
                toggleSubtitles()
                onShowSubtitleOptionsDialogChange(false)
            },
            onSelectSubtitleTrack = {
                onShowSubtitleOptionsDialogChange(false)
                onShowSubtitleTrackDialogChange(true)
            },
            onDownloadSubtitles = {
                onShowSubtitleOptionsDialogChange(false)
                onShowSubtitleDialogChange(true)
            },
            onDismiss = { onShowSubtitleOptionsDialogChange(false) }
        )
    }

    if (showSubtitleTrackDialog) {
        SubtitleTrackDialog(
            availableTracks = playbackEngine.getAvailableSubtitleTracks(),
            onTrackSelected = { groupIndex, trackIndex ->
                playbackEngine.selectSubtitleTrack(groupIndex, trackIndex)
            },
            onDismiss = { onShowSubtitleTrackDialogChange(false) }
        )
    }

    if (showAudioTrackDialog) {
        AudioTrackDialog(
            availableTracks = playbackEngine.getAvailableAudioTracks(),
            onTrackSelected = { groupIndex, trackIndex ->
                playbackEngine.selectAudioTrack(groupIndex, trackIndex)
            },
            onDismiss = { onShowAudioTrackDialogChange(false) }
        )
    }

    if (showAudioBoostDialog) {
        AudioBoostDialog(
            boostDb = audioBoostDb,
            onBoostChange = { newBoost ->
                onAudioBoostChange(newBoost)
                playbackEngine.setAudioBoostDb(newBoost)
            },
            onDismiss = { onShowAudioBoostDialogChange(false) }
        )
    }

    if (showPlaybackSettingsDialog) {
        val videoTracks = playbackEngine.getAvailableVideoTracks()
        val selectedResolution =
            videoTracks.firstOrNull { it.isSelected }?.label
                ?: if (videoTracks.isEmpty()) "Unknown" else videoTracks.first().label
        val speedLabel = "${player.playbackParameters.speed}x"
        val resolutionMode = if (playbackEngine.isVideoOverrideActive()) "Manual" else "Auto"
        val resolutionLabel = "$resolutionMode • $selectedResolution"
        val showSpeedOption = currentContentType != ContentType.LIVE
        val matchFrameRateLabel = if (matchFrameRateEnabled) "On" else "Off"
        val nerdStatsLabel = if (showNerdStats) "On" else "Off"

        PlaybackSettingsDialog(
            speedLabel = speedLabel,
            resolutionLabel = resolutionLabel,
            matchFrameRateLabel = matchFrameRateLabel,
            nerdStatsLabel = nerdStatsLabel,
            showSpeedOption = showSpeedOption,
            onSpeed = {
                onShowPlaybackSettingsDialogChange(false)
                onShowPlaybackSpeedDialogChange(true)
            },
            onResolution = {
                onShowPlaybackSettingsDialogChange(false)
                onShowResolutionDialogChange(true)
            },
            onToggleMatchFrameRate = { onMatchFrameRateChange(!matchFrameRateEnabled) },
            onToggleNerdStats = { onShowNerdStatsChange(!showNerdStats) },
            onDismiss = { onShowPlaybackSettingsDialogChange(false) }
        )
    }

    if (showPlaybackSpeedDialog) {
        if (currentContentType == ContentType.LIVE) {
            onShowPlaybackSpeedDialogChange(false)
        } else {
            PlaybackSpeedDialog(
                currentSpeed = player.playbackParameters.speed,
                onSpeedSelected = { speed ->
                    player.setPlaybackParameters(
                        androidx.media3.common.PlaybackParameters(speed)
                    )
                },
                onDismiss = { onShowPlaybackSpeedDialogChange(false) }
            )
        }
    }

    if (showResolutionDialog) {
        VideoResolutionDialog(
            availableTracks = playbackEngine.getAvailableVideoTracks(),
            onTrackSelected = { groupIndex, trackIndex ->
                playbackEngine.selectVideoTrack(groupIndex, trackIndex)
            },
            onDismiss = { onShowResolutionDialogChange(false) }
        )
    }
}

@Composable
private fun LiveGuidePanel(
        level: LiveGuideLevel,
        categories: List<CategoryItem>,
        channels: List<ContentItem>,
        selectedCategoryIndex: Int,
        selectedChannelIndex: Int,
        activeChannelId: String?,
        isLoading: Boolean,
        errorMessage: String?,
        selectedCategoryName: String?,
        searchQuery: String,
        searchFocused: Boolean,
        searchEditing: Boolean,
        searchEditRequestNonce: Int,
        searchLoading: Boolean,
        searchActive: Boolean,
        searchRows: List<LiveGuideSearchRow>,
        selectedSearchIndex: Int,
        onSearchQueryChange: (String) -> Unit,
        onSearchMoveUp: () -> Unit,
        onSearchMoveDown: () -> Unit,
        onSearchStopEditing: () -> Unit,
        selectedChannelTickerText: String?,
        selectedChannelTickerLoading: Boolean,
        alignCategorySelectionToTop: Boolean,
        onCategorySelectionAligned: () -> Unit,
        categoryThumbnailProvider: (CategoryItem) -> String?,
        onCategoryThumbnailNeeded: (CategoryItem) -> Unit
) {
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val showingCategorySearchResults = level == LiveGuideLevel.CATEGORIES && searchActive
    val displayedCategories = if (showingCategorySearchResults) emptyList() else categories
    val displayedChannels =
            if (showingCategorySearchResults) {
                searchRows.mapNotNull { row ->
                    when (row) {
                        is LiveGuideSearchRow.ChannelRow -> row.channel
                        else -> null
                    }
                }
            } else {
                channels
            }
    val hasRows =
            if (level == LiveGuideLevel.CATEGORIES) {
                if (showingCategorySearchResults) searchRows.isNotEmpty() else displayedCategories.isNotEmpty()
            } else {
                displayedChannels.isNotEmpty()
            }
    val selectedIndex =
            when {
                level == LiveGuideLevel.CATEGORIES && showingCategorySearchResults -> selectedSearchIndex
                level == LiveGuideLevel.CATEGORIES -> selectedCategoryIndex
                else -> selectedChannelIndex
            }
    val selectedBoundedIndex = if (hasRows) selectedIndex.coerceAtLeast(0) else 0
    val visibleWindow by remember(listState, selectedBoundedIndex) {
        derivedStateOf {
            val visibleItems = listState.layoutInfo.visibleItemsInfo
            val viewportStart = listState.layoutInfo.viewportStartOffset
            val viewportEnd = listState.layoutInfo.viewportEndOffset
            val fullyVisibleItems =
                    visibleItems.filter { visible ->
                        visible.offset >= viewportStart && visible.offset + visible.size <= viewportEnd
                    }
            val effectiveVisibleItems =
                    if (fullyVisibleItems.isNotEmpty()) fullyVisibleItems else visibleItems
            val firstVisibleIndex = effectiveVisibleItems.firstOrNull()?.index ?: selectedBoundedIndex
            val lastVisibleIndex = effectiveVisibleItems.lastOrNull()?.index ?: selectedBoundedIndex
            val selectedDisplayIndex = selectedBoundedIndex.coerceIn(firstVisibleIndex, lastVisibleIndex)
            Triple(firstVisibleIndex, lastVisibleIndex, selectedDisplayIndex)
        }
    }
    val firstVisibleIndex = visibleWindow.first
    val lastVisibleIndex = visibleWindow.second
    val selectedDisplayIndex = visibleWindow.third
    val listRowSelectionEnabled = !(level == LiveGuideLevel.CATEGORIES && searchFocused)
    val rowHeight = 62.dp
    val rowSpacing = 4.dp
    val headerHeight = 26.dp
    val searchBarHeight = 40.dp
    val searchBarVisible = level == LiveGuideLevel.CATEGORIES

    LaunchedEffect(
            level,
            selectedBoundedIndex,
            categories.size,
            channels.size,
            searchRows.size,
            showingCategorySearchResults,
            alignCategorySelectionToTop
    ) {
        val rowCount =
                if (level == LiveGuideLevel.CATEGORIES) {
                    if (showingCategorySearchResults) searchRows.size else displayedCategories.size
                } else {
                    displayedChannels.size
                }
        if (rowCount > 0) {
            val targetIndex = selectedBoundedIndex.coerceAtMost(rowCount - 1)
            if (level == LiveGuideLevel.CATEGORIES && alignCategorySelectionToTop) {
                listState.scrollToItem(targetIndex)
                onCategorySelectionAligned()
                return@LaunchedEffect
            }
            val visibleItems = listState.layoutInfo.visibleItemsInfo
            if (visibleItems.isEmpty()) {
                listState.scrollToItem(targetIndex)
                return@LaunchedEffect
            }
            val viewportStart = listState.layoutInfo.viewportStartOffset
            val viewportEnd = listState.layoutInfo.viewportEndOffset
            val fullyVisibleItems =
                    visibleItems.filter { visible ->
                        visible.offset >= viewportStart && visible.offset + visible.size <= viewportEnd
                    }
            val effectiveVisibleItems = if (fullyVisibleItems.isNotEmpty()) fullyVisibleItems else visibleItems
            val firstVisible = effectiveVisibleItems.first().index
            val lastVisible = effectiveVisibleItems.last().index
            when {
                targetIndex < firstVisible -> {
                    listState.scrollToItem(targetIndex)
                }
                targetIndex > lastVisible -> {
                    val visibleCount = effectiveVisibleItems.size.coerceAtLeast(1)
                    val newFirst = (targetIndex - visibleCount + 1).coerceAtLeast(0)
                    listState.scrollToItem(newFirst)
                }
            }
        }
    }

    BoxWithConstraints(
            modifier = Modifier.fillMaxSize().padding(vertical = 20.dp, horizontal = 20.dp),
            contentAlignment = Alignment.CenterEnd
    ) {
        val layoutMetrics =
                remember(
                        maxHeight,
                        rowHeight,
                        rowSpacing,
                        headerHeight,
                        searchBarVisible,
                        searchBarHeight,
                        density.density,
                        density.fontScale
                ) {
                    with(density) {
                        val rowPx = rowHeight.roundToPx()
                        val spacingPx = rowSpacing.roundToPx()
                        val searchPx = if (searchBarVisible) (searchBarHeight + 8.dp).roundToPx() else 0
                        val chromePx = (headerHeight + 24.dp).roundToPx() + searchPx
                        val availablePx = (maxHeight.roundToPx() - chromePx).coerceAtLeast(rowPx)
                        val rowsVisible =
                                ((availablePx + spacingPx) / (rowPx + spacingPx))
                                        .coerceIn(LIVE_GUIDE_MIN_ROWS_VISIBLE, LIVE_GUIDE_MAX_ROWS_VISIBLE)
                        val listPx = rowPx * rowsVisible + spacingPx * (rowsVisible - 1)
                        Pair(listPx.toDp(), (listPx + chromePx).toDp())
                    }
                }
        val listHeight = layoutMetrics.first
        val panelHeight = layoutMetrics.second
        Column(
                modifier =
                        Modifier.width(360.dp)
                                .height(panelHeight)
                                .clip(RoundedCornerShape(14.dp))
                                .background(AppTheme.colors.overlayStrong.copy(alpha = 0.82f))
                                .border(
                                        width = 1.dp,
                                        color = AppTheme.colors.borderStrong.copy(alpha = 0.75f),
                                        shape = RoundedCornerShape(14.dp)
                                )
                                .padding(12.dp)
        ) {
            Row(
                    modifier = Modifier.fillMaxWidth().height(headerHeight),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                        text =
                                when (level) {
                                    LiveGuideLevel.CATEGORIES -> "Categories"
                                    LiveGuideLevel.CHANNELS ->
                                            selectedCategoryName ?: "Current channel list"
                                },
                        color = AppTheme.colors.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = AppTheme.fontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                )
                Text(
                        text = "LIVE GUIDE",
                        color = AppTheme.colors.textSecondary,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp,
                        fontFamily = AppTheme.fontFamily,
                        modifier = Modifier.padding(start = 8.dp)
                )
            }
            if (searchBarVisible) {
                LiveGuideSearchBar(
                        query = searchQuery,
                        focused = searchFocused,
                        editing = searchEditing,
                        editRequestNonce = searchEditRequestNonce,
                        loading = searchLoading && searchActive,
                        onQueryChange = onSearchQueryChange,
                        onMoveUp = onSearchMoveUp,
                        onMoveDown = onSearchMoveDown,
                        onStopEditing = onSearchStopEditing
                )
            }
            when {
                isLoading -> {
                    Box(modifier = Modifier.fillMaxWidth().height(listHeight), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = AppTheme.colors.focus)
                    }
                }
                !errorMessage.isNullOrBlank() -> {
                    Column(
                            modifier = Modifier.fillMaxWidth().height(listHeight),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                                text = errorMessage,
                                color = AppTheme.colors.error,
                                fontSize = 13.sp,
                                fontFamily = AppTheme.fontFamily
                        )
                        Text(
                                text = "Press OK to retry",
                                color = AppTheme.colors.textSecondary,
                                fontSize = 12.sp,
                                fontFamily = AppTheme.fontFamily
                        )
                    }
                }
                !hasRows -> {
                    Box(modifier = Modifier.fillMaxWidth().height(listHeight), contentAlignment = Alignment.Center) {
                        Text(
                                text =
                                        if (level == LiveGuideLevel.CATEGORIES && searchActive) {
                                            "No matching categories or channels"
                                        } else {
                                            "No channels available"
                                        },
                                color = AppTheme.colors.textSecondary,
                                fontSize = 13.sp,
                                fontFamily = AppTheme.fontFamily
                        )
                    }
                }
                else -> {
                    LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxWidth().height(listHeight),
                            verticalArrangement = Arrangement.spacedBy(rowSpacing)
                    ) {
                        if (level == LiveGuideLevel.CATEGORIES) {
                            if (showingCategorySearchResults) {
                                itemsIndexed(
                                        items = searchRows,
                                        key = { _, row -> row.stableKey }
                                ) { index, row ->
                                    when (row) {
                                        is LiveGuideSearchRow.CategoryRow -> {
                                            LiveGuideCategoryRow(
                                                    category = row.category,
                                                    rowIndex = index,
                                                    selected = listRowSelectionEnabled && index == selectedDisplayIndex,
                                                    thumbnailUrl = categoryThumbnailProvider(row.category),
                                                    onThumbnailNeeded = onCategoryThumbnailNeeded
                                            )
                                        }

                                        is LiveGuideSearchRow.ChannelRow -> {
                                            val isSelectedRow = index == selectedDisplayIndex
                                            LiveGuideChannelRow(
                                                    channel = row.channel,
                                                    selected = listRowSelectionEnabled && isSelectedRow,
                                                    active = row.channel.id == activeChannelId,
                                                    tickerText = null,
                                                    tickerLoading = false
                                            )
                                        }
                                    }
                                }
                            } else {
                                itemsIndexed(
                                        items = displayedCategories,
                                        key = { _, category -> liveGuideCategoryUiKey(category) }
                                ) { index, category ->
                                    LiveGuideCategoryRow(
                                            category = category,
                                            rowIndex = index,
                                            selected = listRowSelectionEnabled && index == selectedDisplayIndex,
                                            thumbnailUrl = categoryThumbnailProvider(category),
                                            onThumbnailNeeded = onCategoryThumbnailNeeded
                                    )
                                }
                            }
                        } else {
                            itemsIndexed(
                                    items = displayedChannels,
                                    key = { _, channel -> channel.id }
                            ) { index, channel ->
                                val isSelectedRow = index == selectedDisplayIndex
                                LiveGuideChannelRow(
                                        channel = channel,
                                        selected = listRowSelectionEnabled && isSelectedRow,
                                        active = channel.id == activeChannelId,
                                        tickerText = if (isSelectedRow) selectedChannelTickerText else null,
                                        tickerLoading = isSelectedRow && selectedChannelTickerLoading
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveGuideSearchBar(
        query: String,
        focused: Boolean,
        editing: Boolean,
        editRequestNonce: Int,
        loading: Boolean,
        onQueryChange: (String) -> Unit,
        onMoveUp: () -> Unit,
        onMoveDown: () -> Unit,
        onStopEditing: () -> Unit
) {
    val shape = RoundedCornerShape(9.dp)
    val borderColor =
            if (focused) AppTheme.colors.focus
            else AppTheme.colors.borderStrong.copy(alpha = 0.28f)
    val background =
            if (focused) AppTheme.colors.focus.copy(alpha = 0.16f)
            else AppTheme.colors.surfaceAlt.copy(alpha = 0.52f)
    val displayText =
            if (query.isNotBlank()) {
                query
            } else {
                "Type to search categories"
            }
    val keyboardController = LocalSoftwareKeyboardController.current
    val textFieldFocusRequester = remember { FocusRequester() }
    LaunchedEffect(editing, editRequestNonce) {
        if (editing) {
            textFieldFocusRequester.requestFocus()
            keyboardController?.show()
        } else {
            keyboardController?.hide()
        }
    }
    Row(
            modifier =
                    Modifier.fillMaxWidth()
                            .padding(top = 8.dp, bottom = 8.dp)
                            .height(40.dp)
                            .clip(shape)
                            .background(background)
                            .border(1.dp, borderColor, shape)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                    text = "Search: ",
                    color = AppTheme.colors.textSecondary,
                    fontSize = 11.sp,
                    letterSpacing = 0.4.sp,
                    fontFamily = AppTheme.fontFamily,
                    fontWeight = FontWeight.SemiBold
            )
            BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    enabled = editing,
                    readOnly = !editing,
                    singleLine = true,
                    textStyle =
                            TextStyle(
                                    color = AppTheme.colors.textPrimary.copy(alpha = 0.97f),
                                    fontSize = 12.sp,
                                    lineHeight = 20.sp,
                                    fontFamily = AppTheme.fontFamily,
                                    fontWeight = FontWeight.SemiBold
                            ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onStopEditing() }),
                    cursorBrush = SolidColor(if (editing) AppTheme.colors.focus else Color.Transparent),
                    modifier =
                            Modifier.weight(1f)
                                    .height(22.dp)
                                    .focusRequester(textFieldFocusRequester)
                                    .onPreviewKeyEvent { event: androidx.compose.ui.input.key.KeyEvent ->
                                        if (event.type != KeyEventType.KeyDown) {
                                            false
                                        } else {
                                            when (event.key) {
                                                Key.DirectionUp -> {
                                                    onMoveUp()
                                                    true
                                                }

                                                Key.DirectionDown -> {
                                                    onMoveDown()
                                                    true
                                                }

                                                Key.Back, Key.Escape -> {
                                                    onStopEditing()
                                                    true
                                                }

                                                else -> false
                                            }
                                        }
                                    },
                    decorationBox = { innerTextField ->
                        Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.CenterStart
                        ) {
                            if (query.isBlank()) {
                                Text(
                                        text = displayText,
                                        color = AppTheme.colors.textSecondary.copy(alpha = 0.9f),
                                        fontSize = 12.sp,
                                        lineHeight = 20.sp,
                                        fontFamily = AppTheme.fontFamily,
                                        fontWeight = FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                )
                            }
                            innerTextField()
                        }
                    }
            )
        }
        if (loading) {
            Text(
                    text = "Loading",
                    color = AppTheme.colors.textSecondary.copy(alpha = 0.9f),
                    fontSize = 10.sp,
                    fontFamily = AppTheme.fontFamily,
                    maxLines = 1
            )
        } else if (focused && !editing) {
            Text(
                    text = "OK to type",
                    color = AppTheme.colors.textSecondary.copy(alpha = 0.9f),
                    fontSize = 10.sp,
                    fontFamily = AppTheme.fontFamily,
                    maxLines = 1
            )
        }
    }
}

@Composable
private fun LiveGuideCategoryRow(
        category: CategoryItem,
        rowIndex: Int,
        selected: Boolean,
        thumbnailUrl: String?,
        onThumbnailNeeded: (CategoryItem) -> Unit
) {
    val localContext = LocalContext.current
    val visual = remember(category.id, category.name) { parseLiveGuideCategoryVisual(category.name) }
    val categoryKey = remember(category.id, category.name) { liveGuideCategoryUiKey(category) }
    LaunchedEffect(categoryKey, thumbnailUrl) {
        if (thumbnailUrl.isNullOrBlank()) {
            onThumbnailNeeded(category)
        }
    }
    val shape = RoundedCornerShape(9.dp)
    val borderColor = if (selected) AppTheme.colors.focus else AppTheme.colors.borderStrong.copy(alpha = 0.22f)
    val rowTintAlpha = if (rowIndex % 2 == 0) 0.07f else 0.13f
    val background =
            if (selected) AppTheme.colors.focus.copy(alpha = 0.2f)
            else AppTheme.colors.surfaceAlt.copy(alpha = rowTintAlpha)
    Box(
            modifier = Modifier.fillMaxWidth()
                    .height(62.dp)
                    .clip(shape)
                    .background(background)
                    .border(1.dp, borderColor, shape)
                    .padding(horizontal = 9.dp, vertical = 6.dp)
    ) {
        if (selected) {
            Box(
                    modifier = Modifier.align(Alignment.CenterEnd)
                            .padding(end = 4.dp)
                            .width(3.dp)
                            .height(38.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(AppTheme.colors.focus.copy(alpha = 0.95f))
            )
        }
        Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val badgeShape = RoundedCornerShape(6.dp)
            val badgeBackground =
                    if (selected) AppTheme.colors.focus.copy(alpha = 0.24f)
                    else AppTheme.colors.surfaceAlt.copy(alpha = 0.72f)
            val badgeBorder =
                    if (selected) AppTheme.colors.focus.copy(alpha = 0.7f)
                    else AppTheme.colors.borderStrong.copy(alpha = 0.6f)
            Box(
                    modifier = Modifier.width(LIVE_GUIDE_CATEGORY_BADGE_SIZE_DP.dp)
                            .height(LIVE_GUIDE_CATEGORY_BADGE_SIZE_DP.dp)
                            .clip(badgeShape)
                            .background(badgeBackground)
                            .border(1.dp, badgeBorder, badgeShape),
                    contentAlignment = Alignment.Center
            ) {
                if (thumbnailUrl.isNullOrBlank()) {
                    val badgeText = "TV"
                    Text(
                            text = badgeText,
                            color = AppTheme.colors.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = AppTheme.fontFamily,
                            maxLines = 1
                    )
                } else {
                    val imageRequest =
                            remember(thumbnailUrl) {
                                ImageRequest.Builder(localContext)
                                        .data(thumbnailUrl)
                                        .size(120)
                                        .crossfade(true)
                                        .build()
                            }
                    AsyncImage(
                            model = imageRequest,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                    )
                }
            }
            Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                        text = category.name,
                        color = AppTheme.colors.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = AppTheme.fontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    val typeLabel =
                            when (category.type) {
                                ContentType.LIVE -> "Live"
                                ContentType.MOVIES -> "Movies"
                                ContentType.SERIES -> "Series"
                            }
                    LiveGuideMetaChip(text = typeLabel, selected = selected)
                    visual.groupCode?.takeIf { it.isNotBlank() }?.let {
                        LiveGuideMetaChip(text = it, selected = selected)
                    }
                    visual.detailCode?.takeIf { it.isNotBlank() }?.let {
                        LiveGuideMetaChip(text = it, selected = selected)
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveGuideMetaChip(
        text: String,
        selected: Boolean
) {
    val chipShape = RoundedCornerShape(5.dp)
    val chipBackground =
            if (selected) AppTheme.colors.focus.copy(alpha = 0.18f)
            else AppTheme.colors.surfaceAlt.copy(alpha = 0.55f)
    val chipBorder =
            if (selected) AppTheme.colors.focus.copy(alpha = 0.5f)
            else AppTheme.colors.borderStrong.copy(alpha = 0.4f)
    Box(
            modifier = Modifier.clip(chipShape)
                    .background(chipBackground)
                    .border(1.dp, chipBorder, chipShape)
                    .padding(horizontal = 6.dp, vertical = 1.dp)
    ) {
        Text(
                text = text,
                color = AppTheme.colors.textSecondary,
                fontSize = 9.sp,
                fontFamily = AppTheme.fontFamily,
                maxLines = 1
        )
    }
}

@Composable
private fun LiveGuideChannelRow(
        channel: ContentItem,
        selected: Boolean,
        active: Boolean,
        tickerText: String?,
        tickerLoading: Boolean
) {
    val localContext = LocalContext.current
    val shape = RoundedCornerShape(9.dp)
    val borderColor =
            when {
                selected -> AppTheme.colors.focus
                active -> AppTheme.colors.borderStrong
                else -> Color.Transparent
            }
    val background =
            when {
                selected -> AppTheme.colors.focus.copy(alpha = 0.22f)
                active -> AppTheme.colors.surfaceAlt.copy(alpha = 0.78f)
                else -> Color.Transparent
            }
    Row(
            modifier = Modifier.fillMaxWidth()
                    .height(62.dp)
                    .clip(shape)
                    .background(background)
                    .border(1.dp, borderColor, shape)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val logoModifier =
                Modifier.width(LIVE_GUIDE_ROW_LOGO_SIZE_DP.dp)
                        .height(LIVE_GUIDE_ROW_LOGO_SIZE_DP.dp)
                        .clip(RoundedCornerShape(6.dp))
        if (channel.imageUrl.isNullOrBlank()) {
            Box(
                    modifier = logoModifier.background(AppTheme.colors.surfaceAlt.copy(alpha = 0.8f)),
                    contentAlignment = Alignment.Center
            ) {
                Text(
                        text = "#",
                        color = AppTheme.colors.textSecondary,
                        fontSize = 12.sp,
                        fontFamily = AppTheme.fontFamily
                )
            }
        } else {
            val imageRequest =
                    remember(channel.imageUrl) {
                        ImageRequest.Builder(localContext)
                                .data(channel.imageUrl)
                                .size(120)
                                .crossfade(true)
                                .build()
                    }
            AsyncImage(
                    model = imageRequest,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = logoModifier.background(AppTheme.colors.surfaceAlt.copy(alpha = 0.35f))
            )
        }
        Column(
                modifier = Modifier.weight(1f),
                verticalArrangement =
                        if (selected) Arrangement.spacedBy(1.dp) else Arrangement.Center
        ) {
            if (selected) {
                val tickerLabel =
                        when {
                            tickerLoading -> "Loading program info..."
                            !tickerText.isNullOrBlank() -> tickerText
                            else -> "Program info unavailable"
                        }
                LiveGuideTickerText(tickerLabel)
            }
            Text(
                    text = channel.title,
                    color = AppTheme.colors.textPrimary,
                    fontSize = 13.sp,
                    fontFamily = AppTheme.fontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
            )
        }
        if (active) {
            Box(
                    modifier =
                            Modifier.clip(RoundedCornerShape(6.dp))
                                    .background(AppTheme.colors.overlay.copy(alpha = 0.48f))
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                        text = "Playing",
                        color = AppTheme.colors.textPrimary,
                        fontSize = 10.sp,
                        fontFamily = AppTheme.fontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LiveGuideTickerText(text: String) {
    val textStyle =
            TextStyle(
                    color = AppTheme.colors.textPrimary.copy(alpha = 0.95f),
                    fontSize = 11.sp,
                    fontFamily = AppTheme.fontFamily,
                    fontWeight = FontWeight.SemiBold
            )
    var textWidthPx by remember(text) { mutableIntStateOf(0) }
    val loopGap = 56.dp
    val scrollSpeed = 36.dp
    val offsetX = remember(text) { Animatable(0f) }

    BoxWithConstraints(
            modifier =
                    Modifier.fillMaxWidth()
                            .clipToBounds()
    ) {
        val density = LocalDensity.current
        val containerWidthPx = with(density) { maxWidth.roundToPx() }
        val gapPx = with(density) { loopGap.roundToPx().toFloat() }
        val textWidth = textWidthPx.toFloat()
        val shouldAnimate = textWidth > containerWidthPx && containerWidthPx > 0
        val cycleDistancePx = textWidth + gapPx
        val pixelsPerSecond = with(density) { scrollSpeed.toPx() }
        val durationMs =
                if (shouldAnimate && cycleDistancePx > 0f && pixelsPerSecond > 0f) {
                    ((cycleDistancePx / pixelsPerSecond) * 1000f).roundToInt().coerceAtLeast(4000)
                } else {
                    0
                }

        LaunchedEffect(text, shouldAnimate, cycleDistancePx, durationMs) {
            offsetX.snapTo(0f)
            if (!shouldAnimate || durationMs <= 0) return@LaunchedEffect
            while (isActive) {
                offsetX.animateTo(
                        targetValue = -cycleDistancePx,
                        animationSpec = tween(durationMillis = durationMs, easing = LinearEasing)
                )
                // Reset at exactly one cycle distance so the second copy becomes the first seamlessly.
                offsetX.snapTo(0f)
            }
        }

        LiveGuideTickerLabel(
                text = text,
                style = textStyle,
                modifier =
                        Modifier.alpha(0f)
                                .wrapContentWidth(unbounded = true)
                                .onSizeChanged { size ->
                                    textWidthPx = size.width
                                }
        )

        if (!shouldAnimate) {
            LiveGuideTickerLabel(
                    text = text,
                    style = textStyle,
                    modifier = Modifier.fillMaxWidth(),
                    overflow = TextOverflow.Ellipsis
            )
        } else {
            Row(
                    modifier = Modifier.offset { IntOffset(offsetX.value.roundToInt(), 0) },
                    horizontalArrangement = Arrangement.spacedBy(loopGap)
            ) {
                LiveGuideTickerLabel(text = text, style = textStyle)
                LiveGuideTickerLabel(text = text, style = textStyle)
            }
        }
    }
}

@Composable
private fun LiveGuideTickerLabel(
        text: String,
        style: TextStyle,
        modifier: Modifier = Modifier,
        overflow: TextOverflow = TextOverflow.Clip
) {
    Text(
            text = text,
            style = style,
            maxLines = 1,
            softWrap = false,
            overflow = overflow,
            modifier = modifier
    )
}

private fun buildLiveGuideTickerLabel(liveNowNextEpg: LiveNowNextEpg?): String? {
    val now = liveNowNextEpg?.now?.takeIf { it.title.isNotBlank() }
    val next = liveNowNextEpg?.next?.takeIf { it.title.isNotBlank() }
    if (now == null && next == null) return null
    val parts = mutableListOf<String>()
    now?.let { parts += "Now: ${formatProgramLabel(it)}" }
    next?.let { parts += "Next: ${formatProgramLabel(it)}" }
    return parts.joinToString(" • ").takeIf { it.isNotBlank() }
}

private fun buildNowPlayingInfoText(
    title: String,
    activeItem: ContentItem?,
    contentType: ContentType?,
    liveNowNextEpg: LiveNowNextEpg? = null
): String {
    val resolvedTitle = activeItem?.title?.takeIf { it.isNotBlank() } ?: title
    return when (contentType) {
        ContentType.LIVE -> {
            val liveEpgLabel = buildLiveNowNextLabel(resolvedTitle, liveNowNextEpg)
            if (!liveEpgLabel.isNullOrBlank()) {
                liveEpgLabel
            } else {
                val program = activeItem?.subtitle?.takeIf { it.isNotBlank() }
                    ?: activeItem?.description?.takeIf { it.isNotBlank() }
                when {
                    !program.isNullOrBlank() && resolvedTitle.isNotBlank() -> "$resolvedTitle • $program"
                    !program.isNullOrBlank() -> program
                    resolvedTitle.isNotBlank() -> "Live: $resolvedTitle"
                    else -> "Live"
                }
            }
        }
        ContentType.MOVIES -> {
            val parts = mutableListOf<String>()
            if (resolvedTitle.isNotBlank()) {
                parts += resolvedTitle
            }
            activeItem?.duration?.takeIf { it.isNotBlank() }?.let { parts += it }
            activeItem?.rating?.takeIf { it.isNotBlank() }?.let { parts += "Rating $it" }
            activeItem?.subtitle
                ?.takeIf { it.isNotBlank() && !it.equals(resolvedTitle, ignoreCase = true) }
                ?.let { parts += it }
            parts.joinToString(" • ")
        }
        ContentType.SERIES -> {
            val parts = mutableListOf<String>()
            if (resolvedTitle.isNotBlank()) {
                parts += resolvedTitle
            }
            val season = activeItem?.seasonLabel?.takeIf { it.isNotBlank() }
            val episode = activeItem?.episodeNumber?.takeIf { it.isNotBlank() }
            val seasonEpisode = when {
                !season.isNullOrBlank() && !episode.isNullOrBlank() -> "$season • Episode $episode"
                !season.isNullOrBlank() -> season
                !episode.isNullOrBlank() -> "Episode $episode"
                else -> null
            }
            seasonEpisode?.let { parts += it }
            activeItem?.subtitle
                ?.takeIf { it.isNotBlank() && !it.equals(resolvedTitle, ignoreCase = true) }
                ?.let { parts += it }
            parts.joinToString(" • ")
        }
        else -> resolvedTitle
    }.trim()
}

private fun buildLiveNowNextLabel(
    channelName: String,
    liveNowNextEpg: LiveNowNextEpg?
): String? {
    val now = liveNowNextEpg?.now?.takeIf { it.title.isNotBlank() }
    val next = liveNowNextEpg?.next?.takeIf { it.title.isNotBlank() }
    if (now == null && next == null) return null
    val parts = mutableListOf<String>()
    if (channelName.isNotBlank()) {
        parts += channelName
    }
    now?.let {
        parts += "Now: ${formatProgramLabel(it)}"
    }
    next?.let {
        parts += "Next: ${formatProgramLabel(it)}"
    }
    return parts.joinToString(" • ").takeIf { it.isNotBlank() }
}

private fun formatProgramLabel(program: LiveProgramInfo): String {
    val range = formatProgramTimeRange(program.startTimeMs, program.endTimeMs)
    return if (range == null) {
        program.title
    } else {
        "${program.title} ($range)"
    }
}

private fun formatProgramTimeRange(startMs: Long?, endMs: Long?): String? {
    if (startMs == null || endMs == null) return null
    val formatter = LIVE_PROGRAM_TIME_FORMATTER.get() ?: SimpleDateFormat("HH:mm", Locale.getDefault())
    val start = formatter.format(Date(startMs))
    val end = formatter.format(Date(endMs))
    return "$start-$end"
}

@Composable
private fun PlayerNerdStatsPanel(
    stats: PlayerNerdStats?,
    modifier: Modifier = Modifier
) {
    val lines =
        if (stats == null) {
            listOf("Collecting player stats..." to Color.White)
        } else {
            val fpsText =
                stats.sourceFrameRate?.let { String.format(Locale.US, "%.2f fps", it) } ?: "Unknown"
            val hzText =
                stats.displayRefreshRate?.let { String.format(Locale.US, "%.2f Hz", it) } ?: "Unknown"
            val (compatibilityLabel, compatibilityReason) =
                formatRefreshCompatibility(
                    sourceFrameRate = stats.sourceFrameRate,
                    displayRefreshRate = stats.displayRefreshRate,
                    matchFrameRateEnabled = stats.matchFrameRateEnabled,
                    frameRateMatched = stats.frameRateMatched
                )
            val compatibilityColor =
                when (compatibilityLabel) {
                    "Good" -> Color(0xFF22C55E)
                    "Poor" -> Color(0xFFEF4444)
                    "Disabled" -> Color(0xFF9CA3AF)
                    else -> Color(0xFFF59E0B)
                }
            val videoCodecText = listOfNotNull(stats.videoCodec, stats.videoMimeType).joinToString(" / ")
                .ifBlank { "Unknown" }
            val audioCodecText = listOfNotNull(stats.audioCodec, stats.audioMimeType).joinToString(" / ")
                .ifBlank { "Unknown" }
            val sourceResolutionText = stats.sourceResolution ?: "Unknown"
            val outputResolutionText = stats.outputResolution ?: "Unknown"
            val videoBitrateText = stats.videoBitrateKbps?.let { String.format(Locale.US, "%.1f kbps", it) } ?: "Unknown"
            val audioBitrateText = stats.audioBitrateKbps?.let { String.format(Locale.US, "%.1f kbps", it) } ?: "Unknown"
            val audioDetails = buildString {
                append(stats.audioLanguage ?: "Unknown")
                stats.audioChannels?.let { append(" / ").append(it).append("ch") }
                stats.audioSampleRateHz?.let { append(" / ").append(it).append("Hz") }
            }
            listOf(
                "Match Frame Rate Request: ${if (stats.matchFrameRateEnabled) "On" else "Off"}" to Color.White,
                "Source FPS: $fpsText" to Color.White,
                "Display Refresh: $hzText" to Color.White,
                "Refresh Compatibility: $compatibilityLabel" to compatibilityColor,
                "Compatibility Detail: $compatibilityReason" to Color.White,
                "Source Resolution: $sourceResolutionText" to Color.White,
                "Output Resolution: $outputResolutionText" to Color.White,
                "Video Codec: $videoCodecText" to Color.White,
                "Video Bitrate: $videoBitrateText" to Color.White,
                "Audio Codec: $audioCodecText" to Color.White,
                "Audio Bitrate: $audioBitrateText" to Color.White,
                "Audio: $audioDetails" to Color.White,
                "Dropped Frames: ${stats.droppedFrames}" to Color.White,
                "Buffered: ${stats.bufferedPercent}%" to Color.White,
                "Speed: ${String.format(Locale.US, "%.2fx", stats.playbackSpeed)}" to Color.White
            )
        }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(AppTheme.colors.overlayStrong.copy(alpha = 0.88f))
            .border(1.dp, AppTheme.colors.borderStrong, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .width(360.dp)
    ) {
        Text(
            text = "Stats for nerds",
            color = Color.White,
            fontSize = 14.sp,
            fontFamily = AppTheme.fontFamily,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        lines.forEach { (line, lineColor) ->
            Text(
                text = line,
                color = lineColor,
                fontSize = 12.sp,
                fontFamily = AppTheme.fontFamily
            )
        }
    }
}

@OptIn(UnstableApi::class)
private fun collectPlayerNerdStats(
    context: Context,
    player: Player,
    matchFrameRateEnabled: Boolean,
    droppedFrames: Int
): PlayerNerdStats {
    val videoFormat = selectedTrackFormat(player, C.TRACK_TYPE_VIDEO)
    val audioFormat = selectedTrackFormat(player, C.TRACK_TYPE_AUDIO)
    val sourceFrameRate = videoFormat?.frameRate?.takeIf { it.isFinite() && it > 0f }
    val displayRefreshRate = currentDisplayRefreshRateHz(context)
    val frameRateMatched = computeFrameRateMatch(sourceFrameRate, displayRefreshRate, matchFrameRateEnabled)
    val sourceResolution = formatResolution(videoFormat?.width ?: 0, videoFormat?.height ?: 0)
    val outputResolution = formatResolution(player.videoSize.width, player.videoSize.height)

    return PlayerNerdStats(
        matchFrameRateEnabled = matchFrameRateEnabled,
        sourceFrameRate = sourceFrameRate,
        displayRefreshRate = displayRefreshRate,
        frameRateMatched = frameRateMatched,
        videoCodec = videoFormat?.codecs,
        videoMimeType = videoFormat?.sampleMimeType,
        videoBitrateKbps = videoFormat?.bitrate?.takeIf { it > 0 }?.div(1000f),
        sourceResolution = sourceResolution,
        outputResolution = outputResolution,
        audioCodec = audioFormat?.codecs,
        audioMimeType = audioFormat?.sampleMimeType,
        audioBitrateKbps = audioFormat?.bitrate?.takeIf { it > 0 }?.div(1000f),
        audioLanguage = audioFormat?.language,
        audioChannels = audioFormat?.channelCount?.takeIf { it > 0 },
        audioSampleRateHz = audioFormat?.sampleRate?.takeIf { it > 0 },
        droppedFrames = droppedFrames,
        bufferedPercent = player.bufferedPercentage.coerceAtLeast(0),
        playbackSpeed = player.playbackParameters.speed
    )
}

@OptIn(UnstableApi::class)
private fun selectedTrackFormat(player: Player, trackType: Int): Format? {
    val tracks = player.currentTracks.groups
    tracks.forEach { group ->
        if (group.type != trackType) return@forEach
        for (trackIndex in 0 until group.length) {
            if (group.isTrackSelected(trackIndex)) {
                return group.getTrackFormat(trackIndex)
            }
        }
    }
    tracks.forEach { group ->
        if (group.type != trackType) return@forEach
        for (trackIndex in 0 until group.length) {
            if (group.isTrackSupported(trackIndex)) {
                return group.getTrackFormat(trackIndex)
            }
        }
    }
    return null
}

private fun currentDisplayRefreshRateHz(context: Context): Float? {
    val activityDisplayRate =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            context.findActivity()?.display?.refreshRate
        } else {
            null
        }
    if (activityDisplayRate != null && activityDisplayRate > 0f) {
        return activityDisplayRate
    }
    val manager = context.getSystemService(DisplayManager::class.java) ?: return null
    val display = manager.getDisplay(android.view.Display.DEFAULT_DISPLAY) ?: return null
    return display.refreshRate.takeIf { it > 0f }
}

private fun computeFrameRateMatch(
    sourceFrameRate: Float?,
    displayRefreshRate: Float?,
    matchFrameRateEnabled: Boolean
): Boolean? {
    if (sourceFrameRate == null || displayRefreshRate == null) return null
    if (!matchFrameRateEnabled) return false
    val toleranceHz = 0.5f
    if (abs(displayRefreshRate - sourceFrameRate) <= toleranceHz) return true
    val multiple = (displayRefreshRate / sourceFrameRate).roundToInt().coerceAtLeast(1)
    return abs(displayRefreshRate - (sourceFrameRate * multiple)) <= toleranceHz
}

private fun formatRefreshCompatibility(
    sourceFrameRate: Float?,
    displayRefreshRate: Float?,
    matchFrameRateEnabled: Boolean,
    frameRateMatched: Boolean?
): Pair<String, String> {
    if (!matchFrameRateEnabled) {
        return "Disabled" to "Match frame rate is off."
    }
    if (sourceFrameRate == null || displayRefreshRate == null) {
        return "Unknown" to "Missing source FPS or display refresh data."
    }

    val ratio = displayRefreshRate / sourceFrameRate
    val sourceText = String.format(Locale.US, "%.2f", sourceFrameRate)
    val displayText = String.format(Locale.US, "%.2f", displayRefreshRate)
    val ratioText = String.format(Locale.US, "%.2f", ratio)
    if (frameRateMatched == true) {
        return "Good" to "$sourceText fps on $displayText Hz (${ratioText}x) is a clean cadence."
    }

    val ratioTimesTwo = ratio * 2f
    val nearHalfStep = abs(ratioTimesTwo - ratioTimesTwo.roundToInt()) <= 0.03f
    val oddHalfStep = ratioTimesTwo.roundToInt() % 2 != 0
    if (nearHalfStep && oddHalfStep) {
        return "Poor" to "$sourceText fps on $displayText Hz (${ratioText}x) likely uses uneven cadence (e.g. 3:2)."
    }

    return "Poor" to "$sourceText fps on $displayText Hz (${ratioText}x) is not a clean multiple; judder is possible."
}

private fun formatResolution(width: Int, height: Int): String? {
    if (width <= 0 || height <= 0) return null
    return "${width}x${height}"
}

private fun isTextTrackEnabled(parameters: TrackSelectionParameters): Boolean {
    return !parameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT)
}

private fun hasExternalSubtitles(player: Player): Boolean {
    return player.currentMediaItem?.localConfiguration?.subtitleConfigurations?.isNotEmpty() == true
}

private fun hasEmbeddedTextTracks(player: Player): Boolean {
    val hasTextTracks = player.currentTracks.groups.any { it.type == C.TRACK_TYPE_TEXT }
    return hasTextTracks && !hasExternalSubtitles(player)
}

@OptIn(UnstableApi::class)
private enum class PlayerResizeMode(
        val label: String,
        val resizeMode: Int,
        val forcedAspectRatio: Float?
) {
    FIT("Fit", AspectRatioFrameLayout.RESIZE_MODE_FIT, null),
    STRETCH("Stretch", AspectRatioFrameLayout.RESIZE_MODE_FILL, null),
    ZOOM("Zoom", AspectRatioFrameLayout.RESIZE_MODE_ZOOM, null),
    ONE_TO_ONE("1:1", AspectRatioFrameLayout.RESIZE_MODE_FIT, 1f)
}

private fun nextResizeMode(current: PlayerResizeMode): PlayerResizeMode {
    val values = PlayerResizeMode.entries
    return values[(current.ordinal + 1) % values.size]
}

private fun Context.findActivity(): Activity? {
    return when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
