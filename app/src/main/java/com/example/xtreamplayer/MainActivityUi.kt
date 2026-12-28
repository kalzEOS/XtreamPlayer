@file:OptIn(androidx.media3.common.util.UnstableApi::class)

package com.example.xtreamplayer

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.common.util.UnstableApi
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import coil.compose.AsyncImage
import com.example.xtreamplayer.auth.AuthConfig
import com.example.xtreamplayer.auth.AuthViewModel
import com.example.xtreamplayer.content.CategoryItem
import com.example.xtreamplayer.content.ContentItem
import com.example.xtreamplayer.content.ContentRepository
import com.example.xtreamplayer.content.ContentType
import com.example.xtreamplayer.content.ContinueWatchingEntry
import com.example.xtreamplayer.content.ContinueWatchingRepository
import com.example.xtreamplayer.content.FavoriteContentEntry
import com.example.xtreamplayer.content.FavoritesRepository
import com.example.xtreamplayer.content.HistoryEntry
import com.example.xtreamplayer.content.HistoryRepository
import com.example.xtreamplayer.content.LocalPlaybackResumeRepository
import com.example.xtreamplayer.content.MovieInfo
import com.example.xtreamplayer.content.resolveContinueWatchingMinWatchMs
import com.example.xtreamplayer.content.SeriesInfo
import com.example.xtreamplayer.content.SearchNormalizer
import com.example.xtreamplayer.content.SubtitleRepository
import com.example.xtreamplayer.content.VodPlaybackStateRepository
import com.example.xtreamplayer.content.shouldStoreContinueWatchingEntry
import com.example.xtreamplayer.observability.AppDiagnostics
import com.example.xtreamplayer.player.Media3PlaybackEngine
import com.example.xtreamplayer.player.BufferProfile
import com.example.xtreamplayer.settings.LiveBufferMode
import com.example.xtreamplayer.settings.PlaybackSettingsController
import com.example.xtreamplayer.settings.ClockFormatOption
import com.example.xtreamplayer.settings.SettingsState
import com.example.xtreamplayer.settings.SettingsViewModel
import com.example.xtreamplayer.settings.SubtitleAppearanceSettings
import com.example.xtreamplayer.update.UpdateRelease
import com.example.xtreamplayer.update.compareVersions
import com.example.xtreamplayer.update.downloadUpdateApk
import com.example.xtreamplayer.update.fetchLatestRelease
import com.example.xtreamplayer.update.parseVersionParts
import com.example.xtreamplayer.ui.ApiKeyInputDialog
import com.example.xtreamplayer.ui.AppDialog
import com.example.xtreamplayer.ui.AppScale
import com.example.xtreamplayer.ui.LocalAppBaseDensity
import com.example.xtreamplayer.ui.LocalAppScale
import com.example.xtreamplayer.ui.AudioBoostDialog
import com.example.xtreamplayer.ui.AudioTrackDialog
import com.example.xtreamplayer.ui.FocusableButton
import com.example.xtreamplayer.ui.NextEpisodeOverlay
import com.example.xtreamplayer.ui.NextEpisodeThresholdDialog
import com.example.xtreamplayer.ui.PlaybackSettingsDialog
import com.example.xtreamplayer.ui.PlaybackSpeedDialog
import com.example.xtreamplayer.ui.SubtitleCacheAutoClearDialog
import com.example.xtreamplayer.ui.AutoSyncInfoDialog
import com.example.xtreamplayer.ui.SyncScheduleDialog
import com.example.xtreamplayer.ui.SubtitleAppearanceDialog
import com.example.xtreamplayer.ui.SubtitleDialogState
import com.example.xtreamplayer.ui.SubtitleOptionsDialog
import com.example.xtreamplayer.ui.SubtitleSearchDialog
import com.example.xtreamplayer.ui.FontSelectionDialog
import com.example.xtreamplayer.ui.FontScaleDialog
import com.example.xtreamplayer.ui.LiveBufferDialog
import com.example.xtreamplayer.ui.ThemeSelectionDialog
import com.example.xtreamplayer.ui.UiScaleDialog
import com.example.xtreamplayer.ui.VideoResolutionDialog
import com.example.xtreamplayer.ui.VodBufferDialog
import com.example.xtreamplayer.ui.buildTvImageRequest
import com.example.xtreamplayer.ui.rememberDebouncedSearchState
import com.example.xtreamplayer.ui.components.AppBackground
import com.example.xtreamplayer.ui.components.MenuButton
import com.example.xtreamplayer.ui.components.NAV_WIDTH
import com.example.xtreamplayer.ui.components.SideNav
import com.example.xtreamplayer.ui.components.TopBar
import com.example.xtreamplayer.ui.components.TopBarButton
import com.example.xtreamplayer.ui.components.bestContrastText
import com.example.xtreamplayer.ui.theme.AppTheme
import com.example.xtreamplayer.ui.theme.AppColors
import com.example.xtreamplayer.ui.theme.XtreamPlayerTheme
import com.example.xtreamplayer.viewmodel.BrowseViewModel
import com.example.xtreamplayer.viewmodel.PlayerViewModel
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import java.util.Locale
import java.io.File
import android.provider.Settings
import okhttp3.OkHttpClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import timber.log.Timber
import kotlin.LazyThreadSafetyMode
import kotlin.math.max
import kotlin.math.min

private enum class HomeDestination {
    HOME,
    LIVE,
    MOVIES,
    SERIES,
    SETTINGS
}

private enum class UpdateCheckSource {
    MANUAL,
    STARTUP
}

private data class UpdateUiState(
    val showDialog: Boolean = false,
    val inProgress: Boolean = false,
    val pendingRelease: UpdateRelease? = null
)

private data class SectionSyncState(
    val progress: Float = 0f,
    val itemsIndexed: Int = 0,
    val isActive: Boolean = false
)

private data class LibrarySyncRequest(
    val config: AuthConfig,
    val reason: String,
    val force: Boolean,
    val sectionsToSync: List<Section>?
)

private const val LOCAL_MEDIA_ID_PREFIX = "local:"
private const val RESUME_MIN_WATCH_MS = 30_000L
private const val CONTINUE_WATCHING_MAX_PROGRESS_PERCENT = 98L
private const val LOCAL_RESUME_MAX_PROGRESS_PERCENT = 95L
private const val SUBTITLE_AUTO_CLEAR_CHECK_INTERVAL_MS = 60L * 60L * 1000L
private const val DOUBLE_BACK_EXIT_WINDOW_MS = 2_000L
private const val PLAYBACK_PROGRESS_SAVE_INTERVAL_MS = 30_000L
private const val STARTUP_DEFER_NON_CRITICAL_MS = 1_000L

@Composable
fun RootScreen(
        playbackSettingsController: PlaybackSettingsController,
        playbackEngine: Media3PlaybackEngine,
        contentRepository: ContentRepository,
        favoritesRepository: FavoritesRepository,
        historyRepository: HistoryRepository,
        continueWatchingRepository: ContinueWatchingRepository,
        subtitleRepository: SubtitleRepository,
        updateHttpClient: OkHttpClient
) {
    val context = LocalContext.current
    val appRecoveryManager =
        remember(context.applicationContext, contentRepository, updateHttpClient) {
            AppRecoveryManager(
                appContext = context.applicationContext,
                contentRepository = contentRepository,
                okHttpClient = updateHttpClient
            )
        }
    val playbackRecoveryTracker = remember { PlaybackRecoveryTracker() }
    val appVersionName = remember {
        runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            info.versionName ?: ""
        }.getOrDefault("")
    }
    val settingsViewModel: SettingsViewModel = hiltViewModel()
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()
    val authViewModel: AuthViewModel = hiltViewModel()
    val browseViewModel: BrowseViewModel = hiltViewModel()
    val playerViewModel: PlayerViewModel = hiltViewModel()
    val authState by authViewModel.uiState.collectAsStateWithLifecycle()
    val savedConfigState by authViewModel.savedConfigState.collectAsStateWithLifecycle()
    val savedConfig = savedConfigState.config
    val savedConfigLoaded = savedConfigState.loaded
    val localPlaybackResumeRepository = remember { LocalPlaybackResumeRepository(context) }
    val vodPlaybackStateRepository = remember { VodPlaybackStateRepository(context) }
    val localPlaybackResumeEntries by
        localPlaybackResumeRepository.entries.collectAsStateWithLifecycle(initialValue = emptyList())
    val localResumeByMediaId =
        remember(localPlaybackResumeEntries) {
            localPlaybackResumeEntries.associateBy { it.mediaId }
        }
    var pendingPlayerReset by playerViewModel.pendingPlayerReset
    var playerResetNonce by playerViewModel.playerResetNonce

    var selectedSection by browseViewModel.selectedSection
    var navExpanded by browseViewModel.navExpanded
    val showManageListsState = remember { mutableStateOf(false) }
    var showManageLists by showManageListsState
    val showAppearanceState = remember { mutableStateOf(false) }
    var showAppearance by showAppearanceState
    var focusAppearanceOnSettingsReturn by remember { mutableStateOf(false) }
    var focusManageListsOnSettingsReturn by remember { mutableStateOf(false) }
    var wasShowingAppearance by remember { mutableStateOf(false) }
    var wasShowingManageLists by remember { mutableStateOf(false) }
    var updateUiState by remember { mutableStateOf(UpdateUiState()) }
    var updateCheckJob by remember { mutableStateOf<Job?>(null) }
    var startupUpdateCheckEnabled by remember { mutableStateOf<Boolean?>(null) }
    var startupUpdateCheckHandled by remember { mutableStateOf(false) }
    var startupRefreshHandled by remember { mutableStateOf(false) }
    val showApiKeyDialogState = remember { mutableStateOf(false) }
    var showApiKeyDialog by showApiKeyDialogState
    val showLiveBufferDialogState = remember { mutableStateOf(false) }
    var showLiveBufferDialog by showLiveBufferDialogState
    val showThemeDialogState = remember { mutableStateOf(false) }
    var showThemeDialog by showThemeDialogState
    val showFontDialogState = remember { mutableStateOf(false) }
    var showFontDialog by showFontDialogState
    val showUiScaleDialogState = remember { mutableStateOf(false) }
    var showUiScaleDialog by showUiScaleDialogState
    val showFontScaleDialogState = remember { mutableStateOf(false) }
    var showFontScaleDialog by showFontScaleDialogState
    val showNextEpisodeThresholdDialogState = remember { mutableStateOf(false) }
    var showNextEpisodeThresholdDialog by showNextEpisodeThresholdDialogState
    val showVodBufferDialogState = remember { mutableStateOf(false) }
    var showVodBufferDialog by showVodBufferDialogState
    val showSubtitleAppearanceDialogState = remember { mutableStateOf(false) }
    var showSubtitleAppearanceDialog by showSubtitleAppearanceDialogState
    var subtitleAppearancePreview by remember { mutableStateOf<SubtitleAppearanceSettings?>(null) }
    val showSubtitleCacheAutoClearDialogState = remember { mutableStateOf(false) }
    var showSubtitleCacheAutoClearDialog by showSubtitleCacheAutoClearDialogState
    val showSyncScheduleDialogState = remember { mutableStateOf(false) }
    var showSyncScheduleDialog by showSyncScheduleDialogState
    var showPlaybackRecoveryDialog by remember { mutableStateOf(false) }
    var showLocalFilesGuest by remember { mutableStateOf(false) }
    val cacheClearNonceState = remember { mutableIntStateOf(0) }
    var cacheClearNonce by cacheClearNonceState
    var activePlaybackQueue by playerViewModel.activePlaybackQueue
    var activePlaybackTitle by playerViewModel.activePlaybackTitle
    var activePlaybackItem by playerViewModel.activePlaybackItem
    var activePlaybackItems by playerViewModel.activePlaybackItems
    var activePlaybackSeriesParent by playerViewModel.activePlaybackSeriesParent
    var movieInfoItem by remember { mutableStateOf<ContentItem?>(null) }
    var movieInfoQueue by remember { mutableStateOf<List<ContentItem>>(emptyList()) }
    var movieInfoInfo by remember { mutableStateOf<MovieInfo?>(null) }
    var movieInfoFromContinueWatching by remember { mutableStateOf(false) }
    var movieInfoResumePositionMs by remember { mutableStateOf<Long?>(null) }
    var movieInfoLoadJob by remember { mutableStateOf<Job?>(null) }
    var playbackFallbackAttempts by playerViewModel.playbackFallbackAttempts
    var playbackPrimaryRetries by playerViewModel.playbackPrimaryRetries
    var playbackRecoveryJob by remember { mutableStateOf<Job?>(null) }
    var liveReconnectAttempts by playerViewModel.liveReconnectAttempts
    var liveReconnectJob by playerViewModel.liveReconnectJob
    var pendingResume by playerViewModel.pendingResume
    var syncPausedForPlayback by remember { mutableStateOf(false) }
    var resumePositionMs by playerViewModel.resumePositionMs
    var resumeFocusId by playerViewModel.resumeFocusId
    var activePlaybackSubtitleState by remember { mutableStateOf<PlaybackSubtitleState?>(null) }
    var leavingSubtitleState by remember { mutableStateOf<PlaybackSubtitleState?>(null) }
    var activeLiveTargetOffsetMs by remember { mutableStateOf<Long?>(null) }
    var lastExitBackPressElapsedMs by remember { mutableLongStateOf(0L) }
    val resumeFocusRequester = remember { FocusRequester() }

    var startupDeferredReady by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        withFrameNanos {}
        delay(STARTUP_DEFER_NON_CRITICAL_MS)
        startupDeferredReady = true
    }

    // Progressive sync coordinator
    val settingsRepository by remember {
        lazy(LazyThreadSafetyMode.NONE) {
            com.example.xtreamplayer.settings.SettingsRepository(context)
        }
    }
    LaunchedEffect(settings.subtitleCacheAutoClearIntervalMs, startupDeferredReady) {
        if (!startupDeferredReady) {
            return@LaunchedEffect
        }
        val intervalMs = settings.subtitleCacheAutoClearIntervalMs
        if (intervalMs <= 0L) {
            return@LaunchedEffect
        }

        while (true) {
            if (activePlaybackQueue != null) {
                delay(SUBTITLE_AUTO_CLEAR_CHECK_INTERVAL_MS)
                continue
            }
            val nowMs = System.currentTimeMillis()
            val lastRunMs = settingsRepository.subtitleCacheAutoClearLastRunMs()
            if (lastRunMs <= 0L) {
                settingsRepository.setSubtitleCacheAutoClearLastRunMs(nowMs)
            } else if (nowMs - lastRunMs >= intervalMs) {
                val removed = withContext(Dispatchers.IO) {
                    subtitleRepository.clearCacheAndCount()
                }
                settingsRepository.setSubtitleCacheAutoClearLastRunMs(nowMs)
                if (removed > 0) {
                    Timber.d("Auto-cleared subtitle cache files: $removed")
                }
            }
            delay(SUBTITLE_AUTO_CLEAR_CHECK_INTERVAL_MS)
        }
    }
    var progressiveSyncCoordinator by
            remember { mutableStateOf<com.example.xtreamplayer.content.ProgressiveSyncCoordinator?>(null) }
    val emptySyncStateFlow =
            remember { kotlinx.coroutines.flow.MutableStateFlow(com.example.xtreamplayer.content.ProgressiveSyncState()) }
    val syncCoordinatorAccountKey =
            authState.activeConfig?.let { config ->
                "${config.baseUrl}|${config.username}|${config.listName}|${config.password}"
            }
    LaunchedEffect(syncCoordinatorAccountKey, startupDeferredReady) {
        if (!startupDeferredReady) {
            return@LaunchedEffect
        }
        val previousCoordinator = progressiveSyncCoordinator
        if (previousCoordinator != null) {
            withContext(NonCancellable) {
                previousCoordinator.dispose()
            }
            progressiveSyncCoordinator = null
        }
        progressiveSyncCoordinator =
                authState.activeConfig?.let { config ->
                    com.example.xtreamplayer.content.ProgressiveSyncCoordinator(
                            contentRepository = contentRepository,
                            settingsRepository = settingsRepository,
                            authConfig = config
                    )
                }
    }
    val syncState by
            (progressiveSyncCoordinator?.syncState ?: emptySyncStateFlow)
                    .collectAsStateWithLifecycle()
    val latestProgressiveSyncCoordinator by rememberUpdatedState(progressiveSyncCoordinator)

    DisposableEffect(Unit) {
        onDispose {
            latestProgressiveSyncCoordinator?.disposeAsync()
        }
    }

    // Auto-start fast start sync on first login
    LaunchedEffect(authState.activeConfig, progressiveSyncCoordinator, startupDeferredReady) {
        if (!startupDeferredReady) {
            return@LaunchedEffect
        }
        val coordinator = progressiveSyncCoordinator ?: return@LaunchedEffect
        if (authState.activeConfig != null) {
            val config = authState.activeConfig ?: return@LaunchedEffect
            val syncAccountKey = "${config.baseUrl}|${config.username}|${config.listName}"
            val savedState = settingsRepository.loadSyncState(syncAccountKey)
            val hasFullIndex = contentRepository.hasFullIndex(config)
            val hasSearchIndex = contentRepository.hasSearchIndex(config)
            val hasAnySearchIndex = contentRepository.hasAnySearchIndex(config)

            val completeState = com.example.xtreamplayer.content.ProgressiveSyncState(
                phase = com.example.xtreamplayer.content.SyncPhase.COMPLETE,
                fastStartReady = true,
                fullIndexComplete = true,
                lastSyncTimestamp = System.currentTimeMillis()
            )
            // Trust the cache checkpoints over saved coordinator state when the cache says done.
            // WorkManager completes a full reindex but doesn't write fullIndexComplete to
            // SettingsRepository — hasFullIndex() catches that gap and prevents a redundant
            // background sync on the next launch.
            val effectiveState = when {
                savedState != null && savedState.fullIndexComplete -> savedState
                hasFullIndex -> completeState
                savedState != null -> savedState
                else -> null
            }

            if (effectiveState != null) {
                coordinator.restoreState(effectiveState)
            }

            if (!hasFullIndex && (!hasAnySearchIndex || savedState == null || !savedState.fastStartReady)) {
                coordinator.startFastStartSync()
            } else if (savedState?.phase == com.example.xtreamplayer.content.SyncPhase.BACKGROUND_FULL &&
                            savedState.isPaused.not() &&
                            savedState.fullIndexComplete.not()
            ) {
                coordinator.resumeBackgroundSync()
            }
        }
    }

    // Auto-start background sync after fast start completes
    LaunchedEffect(syncState.fastStartReady, startupDeferredReady) {
        if (!startupDeferredReady) {
            return@LaunchedEffect
        }
        val coordinator = progressiveSyncCoordinator ?: return@LaunchedEffect
        if (syncState.fastStartReady && !syncState.fullIndexComplete) {
            kotlinx.coroutines.delay(2000) // 2 second grace period
            coordinator.startBackgroundFullSync()
        }
    }

    val focusToContentTriggerState = remember { mutableIntStateOf(0) }
    var focusToContentTrigger by focusToContentTriggerState
    val moveFocusToNavState = remember { mutableStateOf(false) }
    var moveFocusToNav by moveFocusToNavState

    val allNavItemFocusRequester = remember { FocusRequester() }
    val continueWatchingNavItemFocusRequester = remember { FocusRequester() }
    val favoritesNavItemFocusRequester = remember { FocusRequester() }
    val moviesNavItemFocusRequester = remember { FocusRequester() }
    val seriesNavItemFocusRequester = remember { FocusRequester() }
    val liveNavItemFocusRequester = remember { FocusRequester() }
    val categoriesNavItemFocusRequester = remember { FocusRequester() }
    val localFilesNavItemFocusRequester = remember { FocusRequester() }
    val settingsNavItemFocusRequester = remember { FocusRequester() }
    val contentItemFocusRequester = remember { FocusRequester() }
    val localFiles = remember { mutableStateListOf<LocalFileItem>() }
    val focusManager = LocalFocusManager.current

    fun scanLocalMedia(
            replaceExisting: Boolean,
            emptyMessage: String,
            successMessage: (videoCount: Int, audioCount: Int) -> String
    ) {
        coroutineScope.launch {
            val scanned = withContext(Dispatchers.IO) { scanMediaStoreMedia(context) }
            if (replaceExisting) {
                localFiles.clear()
                localFiles.addAll(scanned)
            } else {
                scanned.forEach { item ->
                    if (localFiles.none { it.uri == item.uri }) {
                        localFiles.add(item)
                    }
                }
            }
            if (scanned.isEmpty()) {
                Toast.makeText(context, emptyMessage, Toast.LENGTH_SHORT).show()
            } else {
                val videoCount = scanned.count { it.mediaType == LocalMediaType.VIDEO }
                val audioCount = scanned.count { it.mediaType == LocalMediaType.AUDIO }
                Toast.makeText(
                        context,
                        successMessage(videoCount, audioCount),
                        Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val storagePermissionLauncher =
            rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestMultiplePermissions()
            ) { permissions ->
                val allGranted = permissions.values.all { it }
                if (allGranted) {
                    scanLocalMedia(
                            replaceExisting = false,
                            emptyMessage = "No media files found on device",
                            successMessage = { videoCount, audioCount ->
                                "Found $videoCount video(s), $audioCount audio file(s)"
                            }
                    )
                } else {
                    Toast.makeText(context, "Storage permission denied", Toast.LENGTH_SHORT).show()
                }
            }

    suspend fun requestFocusWithFrames(
            requester: FocusRequester,
            label: String,
            frameRetries: Int = 3
    ): Boolean {
        fun tryRequest(attempt: Int): Boolean {
            return runCatching { requester.requestFocus() }.getOrElse { error ->
                Timber.w(error, "FocusDebug: $label focus request failed (attempt $attempt)")
                false
            }
        }
        // Fast path to avoid visible lag when requester is already attached.
        if (tryRequest(0)) return true
        repeat(frameRetries) { attempt ->
            withFrameNanos {}
            if (tryRequest(attempt + 1)) return true
        }
        return false
    }

    LaunchedEffect(focusToContentTrigger) {
        if (focusToContentTrigger > 0) {
            Timber.d("FocusDebug: Requesting content focus for trigger=$focusToContentTrigger")
            val useDeterministicContentEntry =
                    selectedSection == Section.SETTINGS || selectedSection == Section.CATEGORIES
            if (useDeterministicContentEntry &&
                            requestFocusWithFrames(
                                    requester = contentItemFocusRequester,
                                    label = "content-deterministic",
                                    frameRetries = 1
                            )
            ) {
                return@LaunchedEffect
            }
            // Fast directional handoff with a single-frame fallback.
            if (focusManager.moveFocus(FocusDirection.Right)) {
                return@LaunchedEffect
            }
            withFrameNanos {}
            if (focusManager.moveFocus(FocusDirection.Right)) {
                return@LaunchedEffect
            }
            val requesters = listOf(contentItemFocusRequester)
            requesters.forEach { requester ->
                if (requestFocusWithFrames(requester, "content", frameRetries = 1)) {
                    return@LaunchedEffect
                }
            }
        }
    }

    LaunchedEffect(moveFocusToNav) {
        if (moveFocusToNav) {
            val requester =
                    when (selectedSection) {
                        Section.ALL -> allNavItemFocusRequester
                        Section.CONTINUE_WATCHING -> continueWatchingNavItemFocusRequester
                        Section.FAVORITES -> favoritesNavItemFocusRequester
                        Section.MOVIES -> moviesNavItemFocusRequester
                        Section.SERIES -> seriesNavItemFocusRequester
                        Section.LIVE -> liveNavItemFocusRequester
                        Section.CATEGORIES -> categoriesNavItemFocusRequester
                        Section.LOCAL_FILES -> localFilesNavItemFocusRequester
                        Section.SETTINGS -> settingsNavItemFocusRequester
                    }
            requestFocusWithFrames(requester, "nav")
            moveFocusToNav = false
        }
    }

    LaunchedEffect(showAppearance, selectedSection) {
        if (wasShowingAppearance && !showAppearance && selectedSection == Section.SETTINGS) {
            focusAppearanceOnSettingsReturn = true
            requestFocusWithFrames(contentItemFocusRequester, "settings-back")
            focusAppearanceOnSettingsReturn = false
        }
        wasShowingAppearance = showAppearance
    }

    LaunchedEffect(showManageLists, selectedSection) {
        if (wasShowingManageLists && !showManageLists && selectedSection == Section.SETTINGS) {
            focusManageListsOnSettingsReturn = true
            requestFocusWithFrames(contentItemFocusRequester, "settings-manage-lists-back")
            focusManageListsOnSettingsReturn = false
        }
        wasShowingManageLists = showManageLists
    }

    LaunchedEffect(settings.autoSignIn, settings.rememberLogin, savedConfig) {
        authViewModel.tryAutoSignIn(settings)
    }

    LaunchedEffect(startupDeferredReady) {
        if (!startupDeferredReady) {
            return@LaunchedEffect
        }
        startupUpdateCheckEnabled = settingsRepository.isStartupUpdateCheckEnabled()
    }

    LaunchedEffect(authState.activeConfig) {
        if (authState.activeConfig != null) {
            showLocalFilesGuest = false
        }
    }

    LaunchedEffect(
            authState.activeConfig?.username,
            authState.activeConfig?.baseUrl,
            authState.activeConfig?.listName
    ) { contentRepository.clearCache() }

    val activeConfig = authState.activeConfig
    val accountKey = activeConfig?.let { "${it.baseUrl}|${it.username}|${it.listName}" }
    var lastRefreshedAccountKey by remember { mutableStateOf<String?>(null) }
    var isRefreshing by remember { mutableStateOf(false) }
    var refreshJob by remember { mutableStateOf<Job?>(null) }
    var refreshToken by remember { mutableIntStateOf(0) }
    var hasCacheForAccount by remember { mutableStateOf<Boolean?>(null) }
    var hasSearchIndex by remember { mutableStateOf<Boolean?>(null) }
    val sectionSyncStates = remember {
        mutableStateMapOf<Section, SectionSyncState>()
    }
    var librarySyncJob by remember { mutableStateOf<Job?>(null) }
    var librarySyncToken by remember { mutableIntStateOf(0) }
    var pendingLibrarySync by remember { mutableStateOf<LibrarySyncRequest?>(null) }
    var lastLibrarySyncRequest by remember { mutableStateOf<LibrarySyncRequest?>(null) }

    // Track which sections have been synced
    var syncedSections by remember { mutableStateOf(setOf<Section>()) }

    val isLibrarySyncing = sectionSyncStates.values.any { it.isActive }

    fun triggerLibrarySync(config: AuthConfig, reason: String, force: Boolean, sectionsToSync: List<Section>? = null) {
        if (isLibrarySyncing) return
        val request = LibrarySyncRequest(
            config = config,
            reason = reason,
            force = force,
            sectionsToSync = sectionsToSync
        )
        lastLibrarySyncRequest = request
        if (activePlaybackQueue != null) {
            pendingLibrarySync = request
            return
        }

        val sections = sectionsToSync ?: listOf(Section.SERIES, Section.MOVIES, Section.LIVE)
        // Mark sections as syncing
        sections.forEach { section ->
            sectionSyncStates[section] = SectionSyncState(isActive = true)
        }

        Toast.makeText(context, reason, Toast.LENGTH_SHORT).show()
        val token = librarySyncToken
        val configKey = "${config.baseUrl}|${config.username}|${config.listName}"
        librarySyncJob = coroutineScope.launch {
            val result = runCatching {
                contentRepository.syncSearchIndex(config, force, sectionsToSync) { progress ->
                    // Update progress for specific section
                    sectionSyncStates[progress.section] = SectionSyncState(
                        progress = progress.progress,
                        itemsIndexed = progress.itemsIndexed,
                        isActive = true
                    )
                }
            }
            if (token != librarySyncToken || accountKey != configKey) {
                // Clear syncing state
                sections.forEach { section ->
                    sectionSyncStates.remove(section)
                }
                return@launch
            }
            val message =
                    if (result.isSuccess) {
                        // Mark sections as synced and clear syncing state
                        sections.forEach { section ->
                            sectionSyncStates.remove(section)
                        }
                        syncedSections = syncedSections + sections
                        hasSearchIndex = contentRepository.hasSearchIndex(config)
                        "Search library ready"
                    } else {
                        // Clear syncing state on error
                        sections.forEach { section ->
                            sectionSyncStates.remove(section)
                        }
                        val detail = result.exceptionOrNull()?.message ?: "Unknown error"
                        "Search library failed: $detail"
                    }
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }

    fun triggerSectionSync(section: Section, config: AuthConfig) {
        // Skip if already synced
        if (syncedSections.contains(section)) return

        // Use progressive sync coordinator for on-demand boost
        coroutineScope.launch {
            val checkpoint = contentRepository.getSectionSyncCheckpoint(section, config)
            if (checkpoint?.isComplete == true) {
                syncedSections = syncedSections + section
                return@launch
            }

            // Trigger on-demand boost
            progressiveSyncCoordinator?.boostSection(section)
        }
    }
    fun triggerRefresh(config: AuthConfig, reason: String) {
        if (isRefreshing) return
        isRefreshing = true
        Toast.makeText(context, reason, Toast.LENGTH_SHORT).show()
        val token = refreshToken
        val configKey = "${config.baseUrl}|${config.username}|${config.listName}"
        refreshJob = coroutineScope.launch {
            val result = runCatching { contentRepository.refreshContent(config) }
            if (token != refreshToken || accountKey != configKey) {
                isRefreshing = false
                return@launch
            }
            val message =
                    if (result.isSuccess) {
                        hasCacheForAccount = true
                        "Refresh complete. Content updates as you browse."
                    } else {
                        val detail = result.exceptionOrNull()?.message ?: "Unknown error"
                        "Refresh failed: $detail"
                    }
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            isRefreshing = false
        }
    }

    fun launchApkInstall(apkUri: Uri) {
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(apkUri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun openAppSettings() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            "package:${context.packageName}".toUri()
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun ensureInstallPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
        if (context.packageManager.canRequestPackageInstalls()) return true
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            "package:${context.packageName}".toUri()
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        Toast.makeText(
            context,
            "Allow installs from this app to continue",
            Toast.LENGTH_LONG
        ).show()
        return false
    }

    fun checkForUpdates(source: UpdateCheckSource = UpdateCheckSource.MANUAL) {
        if (updateCheckJob?.isActive == true) return
        updateCheckJob = coroutineScope.launch {
            val result = runCatching { fetchLatestRelease(updateHttpClient) }
            val latest = result.getOrNull()
            if (latest == null) {
                if (source == UpdateCheckSource.MANUAL) {
                    Toast.makeText(context, "Update check failed", Toast.LENGTH_SHORT).show()
                }
                return@launch
            }
            val localParts = parseVersionParts(appVersionName)
            if (localParts.isEmpty() || latest.versionParts.isEmpty()) {
                if (source == UpdateCheckSource.MANUAL) {
                    Toast.makeText(context, "Update info unavailable", Toast.LENGTH_SHORT).show()
                }
                return@launch
            }
            if (compareVersions(localParts, latest.versionParts) >= 0) {
                if (source == UpdateCheckSource.MANUAL) {
                    Toast.makeText(context, "Already up to date", Toast.LENGTH_SHORT).show()
                }
                return@launch
            }
            updateUiState = updateUiState.copy(
                pendingRelease = latest,
                showDialog = true
            )
        }
    }

    LaunchedEffect(startupUpdateCheckEnabled, authState.isSignedIn) {
        if (startupUpdateCheckHandled) return@LaunchedEffect
        val enabled = startupUpdateCheckEnabled ?: return@LaunchedEffect
        if (!enabled) {
            startupUpdateCheckHandled = true
            return@LaunchedEffect
        }
        if (!authState.isSignedIn) return@LaunchedEffect
        startupUpdateCheckHandled = true
        checkForUpdates(UpdateCheckSource.STARTUP)
    }

    LaunchedEffect(authState.isSignedIn, progressiveSyncCoordinator) {
        if (startupRefreshHandled) return@LaunchedEffect
        if (!authState.isSignedIn) return@LaunchedEffect
        val coordinator = progressiveSyncCoordinator ?: return@LaunchedEffect
        startupRefreshHandled = true
        if (settings.refreshOnStartup) {
            coordinator.resetAndResync()
        }
    }

    fun startUpdateDownload(release: UpdateRelease) {
        if (updateUiState.inProgress) return
        updateUiState = updateUiState.copy(inProgress = true)
        coroutineScope.launch {
            val apkUri = runCatching {
                downloadUpdateApk(context, release, updateHttpClient)
            }.getOrNull()
            updateUiState = updateUiState.copy(inProgress = false)
            if (apkUri == null) {
                Toast.makeText(context, "Update download failed", Toast.LENGTH_SHORT).show()
                return@launch
            }
            if (!ensureInstallPermission()) {
                return@launch
            }
            updateUiState = updateUiState.copy(showDialog = false)
            launchApkInstall(apkUri)
        }
    }
    LaunchedEffect(accountKey) {
        if (activeConfig == null) {
            hasCacheForAccount = null
            hasSearchIndex = null
        } else {
            hasCacheForAccount = contentRepository.hasCacheFor(activeConfig)
            hasSearchIndex = contentRepository.hasSearchIndex(activeConfig)
        }
    }
    LaunchedEffect(authState.isSignedIn, accountKey, hasCacheForAccount) {
        if (authState.isSignedIn &&
                        activeConfig != null &&
                        accountKey != lastRefreshedAccountKey &&
                        hasCacheForAccount == false
        ) {
            triggerRefresh(activeConfig, "Refreshing content...")
            lastRefreshedAccountKey = accountKey
        }
    }
    // Legacy search indexing is handled by progressive sync

    LaunchedEffect(authState.isSignedIn) {
        if (authState.isSignedIn) {
            navExpanded = true
            moveFocusToNav = true
            selectedSection = Section.ALL
            showManageLists = false
        } else {
            refreshToken++
            librarySyncToken++
            refreshJob?.cancel()
            librarySyncJob?.cancel()
            refreshJob = null
            librarySyncJob = null
            isRefreshing = false
            sectionSyncStates.clear()
            syncedSections = emptySet()
            lastRefreshedAccountKey = null
            hasCacheForAccount = null
            hasSearchIndex = null
        }
    }

    LaunchedEffect(selectedSection) {
        if (selectedSection != Section.SETTINGS) {
            showManageLists = false
        }
    }

    LaunchedEffect(showManageLists) {
        if (showManageLists) {
            focusToContentTrigger++
        }
    }

    LaunchedEffect(showAppearance) {
        if (showAppearance) {
            focusToContentTrigger++
        }
    }

    LaunchedEffect(activePlaybackQueue) {
        val queue = activePlaybackQueue
        playbackFallbackAttempts = queue?.fallbackUris?.mapValues { 0 } ?: emptyMap()
        playbackPrimaryRetries = queue?.fallbackUris?.mapValues { 0 } ?: emptyMap()
        val player: ExoPlayer? = playbackEngine.player
        if (queue != null) {
            if (player == null) return@LaunchedEffect
            playbackEngine.setQueue(queue.items, queue.startIndex, activeLiveTargetOffsetMs)
            val seekPosition = resumePositionMs
            if (seekPosition != null && seekPosition > 0) {
                player.seekTo(seekPosition)
                resumePositionMs = null
            }
            player.playWhenReady = true
        } else {
            player?.stop()
            player?.clearMediaItems()
            if (resumeFocusId != null) {
                withFrameNanos {}
                val resumeFocused =
                        requestFocusWithFrames(
                                requester = resumeFocusRequester,
                                label = "resume-content",
                                frameRetries = 6
                        )
                if (!resumeFocused) {
                    focusToContentTrigger++
                }
            } else {
                focusToContentTrigger++
            }
        }
    }

    BackHandler(enabled = showManageLists) { showManageLists = false }
    BackHandler(enabled = showAppearance) { showAppearance = false }
    val shouldHandleRootBackForExit =
            activePlaybackQueue == null &&
                    !showManageLists &&
                    !showAppearance &&
                    !showLocalFilesGuest &&
                    movieInfoItem == null &&
                    !showThemeDialog &&
                    !showFontDialog &&
                    !showUiScaleDialog &&
                    !showFontScaleDialog &&
                    !showNextEpisodeThresholdDialog &&
                    !showVodBufferDialog &&
                    !showSubtitleAppearanceDialog &&
                    !showSubtitleCacheAutoClearDialog &&
                    !showSyncScheduleDialog &&
                    !showApiKeyDialog &&
                    !showLiveBufferDialog &&
                    !updateUiState.showDialog
    BackHandler(enabled = shouldHandleRootBackForExit) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastExitBackPressElapsedMs < DOUBLE_BACK_EXIT_WINDOW_MS) {
            (context as? ComponentActivity)?.finish()
        } else {
            lastExitBackPressElapsedMs = now
            Toast.makeText(context, "Press back again to exit", Toast.LENGTH_SHORT).show()
        }
    }

    val handleItemFocused: (ContentItem) -> Unit = { item ->
        if (activePlaybackQueue == null) {
            resumeFocusId = item.id
        }
    }
    val resolveResumeFocusTarget: (ContentItem) -> String = { item ->
        val parent = activePlaybackSeriesParent
        if (item.contentType == ContentType.SERIES && parent != null) {
            parent.id
        } else {
            item.id
        }
    }
    val openMovieInfo: (ContentItem, List<ContentItem>) -> Unit = { item, items ->
        val config = authState.activeConfig
        if (config != null) {
            movieInfoLoadJob?.cancel()
            movieInfoItem = null
            movieInfoInfo = null
            movieInfoFromContinueWatching = false
            movieInfoResumePositionMs = null
            movieInfoQueue = if (items.isEmpty()) listOf(item) else items
            movieInfoLoadJob =
                    coroutineScope.launch {
                        val infoResult = runCatching { contentRepository.loadMovieInfo(item, config) }
                        val info = infoResult.getOrNull()
                        if (info == null) {
                            val message =
                                    if (infoResult.exceptionOrNull() != null) {
                                        "Failed to load content info"
                                    } else {
                                        "No details available"
                                    }
                            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                        }
                        movieInfoInfo = info
                        movieInfoItem = item
                    }
        }
    }

    val openMovieInfoFromContinueWatching: (ContentItem, List<ContentItem>) -> Unit = { item, items ->
        val config = authState.activeConfig
        if (config != null) {
            movieInfoLoadJob?.cancel()
            movieInfoItem = null
            movieInfoInfo = null
            movieInfoFromContinueWatching = true
            movieInfoResumePositionMs = null
            movieInfoQueue = if (items.isEmpty()) listOf(item) else items
            movieInfoLoadJob =
                    coroutineScope.launch {
                        movieInfoResumePositionMs =
                            continueWatchingRepository.findContinueWatchingEntry(config, item)
                                ?.positionMs
                                ?.takeIf { it > 0 }
                        val infoResult = runCatching { contentRepository.loadMovieInfo(item, config) }
                        val info = infoResult.getOrNull()
                        if (info == null) {
                            val message =
                                    if (infoResult.exceptionOrNull() != null) {
                                        "Failed to load content info"
                                    } else {
                                        "No details available"
                                    }
                            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                        }
                        movieInfoInfo = info
                        movieInfoItem = item
                    }
        }
    }

    fun resolveActivePlaybackItem(player: ExoPlayer?, mediaItem: MediaItem? = null): ContentItem? {
        val transitionedMediaId = mediaItem?.mediaId?.takeUnless { it.isBlank() }
        if (transitionedMediaId != null) {
            activePlaybackItems.firstOrNull { queueMediaIdFor(it) == transitionedMediaId }?.let {
                return it
            }
        }
        if (player == null) return activePlaybackItem
        val currentMediaId = player.currentMediaItem?.mediaId?.takeUnless { it.isBlank() }
        if (currentMediaId != null) {
            activePlaybackItems.firstOrNull { queueMediaIdFor(it) == currentMediaId }?.let {
                return it
            }
        }
        val currentIndex = player.currentMediaItemIndex
        if (currentIndex in activePlaybackItems.indices) {
            return activePlaybackItems[currentIndex]
        }
        return activePlaybackItem
    }

    fun syncPlaybackStateFromPlayer(mediaItem: MediaItem? = playbackEngine.player.currentMediaItem) {
        val player = playbackEngine.player
        val resolvedItem = resolveActivePlaybackItem(player, mediaItem)
        if (resolvedItem != null && resolvedItem != activePlaybackItem) {
            activePlaybackItem = resolvedItem
        }
        val resolvedTitle =
                mediaItem?.mediaMetadata?.title?.toString()?.takeUnless { it.isBlank() }
                    ?: resolvedItem?.title
        if (!resolvedTitle.isNullOrBlank() && resolvedTitle != activePlaybackTitle) {
            activePlaybackTitle = resolvedTitle
        }
    }

    fun syncPlaybackStateToQueueIndex(index: Int): Boolean {
        val queue = activePlaybackQueue ?: return false
        if (index !in queue.items.indices) return false
        activePlaybackItems.getOrNull(index)?.let { activePlaybackItem = it }
        activePlaybackTitle = queue.items[index].title
        activePlaybackSubtitleState = null
        resumePositionMs = null
        return true
    }

    fun startPlayback(
            item: ContentItem,
            items: List<ContentItem>,
            config: AuthConfig,
            parentItem: ContentItem? = null,
            playbackResumePositionMs: Long? = null
    ) {
        val playableItems = playableContentItemsForQueue(items, item)
        val queue = buildPlaybackQueue(playableItems, item, config)
        val startItem = playableItems.getOrNull(queue.startIndex) ?: item
        activePlaybackItems = playableItems
        activePlaybackItem = startItem
        activePlaybackSeriesParent =
                if (item.contentType == ContentType.SERIES) {
                    parentItem
                } else {
                    null
                }
        resumePositionMs = playbackResumePositionMs?.takeIf { it > 0 }
        val profile = when {
            item.contentType != ContentType.LIVE -> BufferProfile.VOD
            else -> when (settings.liveBufferMode) {
                LiveBufferMode.NORMAL -> BufferProfile.LIVE
                LiveBufferMode.HIGH -> BufferProfile.LIVE_HIGH
                LiveBufferMode.VERY_HIGH -> BufferProfile.LIVE_VERY_HIGH
            }
        }
        activeLiveTargetOffsetMs = when {
            item.contentType != ContentType.LIVE -> null
            else -> when (settings.liveBufferMode) {
                LiveBufferMode.NORMAL -> null
                LiveBufferMode.HIGH -> 15_000L
                LiveBufferMode.VERY_HIGH -> 30_000L
            }
        }
        playbackEngine.setBufferProfile(profile)
        val prevQueue = activePlaybackQueue
        activePlaybackQueue = queue
        activePlaybackTitle = queue.items.getOrNull(queue.startIndex)?.title ?: startItem.title
        // If the queue is structurally identical to the current one, Compose won't re-fire
        // LaunchedEffect(activePlaybackQueue). This happens when switching back to the original
        // channel after ExoPlayer has silently auto-advanced to a different queue position.
        if (queue == prevQueue) {
            playbackFallbackAttempts = queue.fallbackUris.mapValues { 0 }
            playbackPrimaryRetries = queue.fallbackUris.mapValues { 0 }
            playbackEngine.setQueue(queue.items, queue.startIndex, activeLiveTargetOffsetMs)
            val seekPosition = resumePositionMs
            if (seekPosition != null && seekPosition > 0) {
                playbackEngine.player.seekTo(seekPosition)
                resumePositionMs = null
            }
            playbackEngine.player.playWhenReady = true
        }
    }

    val handlePlayItem: (ContentItem, List<ContentItem>) -> Unit = { item, items ->
        val config = authState.activeConfig
        if (config != null) {
            resumeFocusId = resolveResumeFocusTarget(item)
            val shouldResolveSeriesQueue =
                    item.contentType == ContentType.SERIES &&
                            !item.containerExtension.isNullOrBlank()
            if (shouldResolveSeriesQueue) {
                coroutineScope.launch {
                    val resolved =
                            resolveCanonicalSeriesPlaybackItems(
                                contentRepository = contentRepository,
                                authConfig = config,
                                item = item,
                                fallbackItems = items,
                                parentHint = activePlaybackSeriesParent
                            )
                    startPlayback(item = item, items = resolved.items, config = config, parentItem = resolved.parentItem)
                    historyRepository.addToHistory(config, item)
                }
            } else {
                startPlayback(
                    item = item,
                    items = items,
                    config = config,
                    parentItem = activePlaybackSeriesParent
                )
                coroutineScope.launch { historyRepository.addToHistory(config, item) }
            }
        }
    }

    val switchLiveChannel: (Int) -> Boolean = switchLiveChannel@{ delta ->
        val config = authState.activeConfig ?: return@switchLiveChannel false
        val current = activePlaybackItem ?: return@switchLiveChannel false
        if (current.contentType != ContentType.LIVE) return@switchLiveChannel false
        val liveItems = activePlaybackItems.filter { it.contentType == ContentType.LIVE }
        if (liveItems.isEmpty()) return@switchLiveChannel false
        val currentIndex = liveItems.indexOfFirst { isSameContentIdentity(it, current) }.takeIf { it >= 0 }
            ?: return@switchLiveChannel false
        val nextIndex = ((currentIndex + delta) % liveItems.size + liveItems.size) % liveItems.size
        val nextItem = liveItems[nextIndex]

        resumePositionMs = null
        activePlaybackItems = liveItems
        activePlaybackItem = nextItem
        activePlaybackTitle = nextItem.title
        activePlaybackSeriesParent = null
        val queue = buildPlaybackQueue(liveItems, nextItem, config)
        activePlaybackQueue = queue
        true
    }

    val handlePlayLocalFile: (Int) -> Unit = { index ->
        if (index in localFiles.indices) {
            val selectedFile = localFiles[index]
            val mediaId = localMediaIdForUri(selectedFile.uri)
            resumeFocusId = selectedFile.uri.toString()
            activePlaybackItems = emptyList()
            activePlaybackItem = null
            activePlaybackSeriesParent = null
            playbackEngine.setBufferProfile(BufferProfile.VOD)
            resumePositionMs = localResumeByMediaId[mediaId]?.positionMs?.takeIf { it > 0 }
            activePlaybackQueue = buildLocalPlaybackQueue(localFiles, index)
            activePlaybackTitle = selectedFile.displayName
        }
    }

    val handlePlayItemWithPosition: (ContentItem, Long) -> Unit = { item, positionMs ->
        val config = authState.activeConfig
        if (config != null) {
            resumeFocusId = resolveResumeFocusTarget(item)
            val items = listOf(item)
            val shouldResolveSeriesQueue =
                    item.contentType == ContentType.SERIES &&
                            !item.containerExtension.isNullOrBlank()
            if (shouldResolveSeriesQueue) {
                coroutineScope.launch {
                    val resolved =
                            resolveCanonicalSeriesPlaybackItems(
                                contentRepository = contentRepository,
                                authConfig = config,
                                item = item,
                                fallbackItems = items,
                                parentHint = activePlaybackSeriesParent
                            )
                    startPlayback(
                        item = item,
                        items = resolved.items,
                        config = config,
                        parentItem = resolved.parentItem,
                        playbackResumePositionMs = positionMs
                    )
                    historyRepository.addToHistory(config, item)
                }
            } else {
                startPlayback(
                    item = item,
                    items = items,
                    config = config,
                    parentItem = activePlaybackSeriesParent,
                    playbackResumePositionMs = positionMs
                )
                coroutineScope.launch { historyRepository.addToHistory(config, item) }
            }
        }
    }

    val handlePlayItemWithPositionAndQueue: (ContentItem, List<ContentItem>, Long?) -> Unit =
            { item, items, positionMs ->
                val config = authState.activeConfig
                if (config != null) {
                    resumeFocusId = resolveResumeFocusTarget(item)
                    val shouldResolveSeriesQueue =
                            item.contentType == ContentType.SERIES &&
                                    !item.containerExtension.isNullOrBlank()
                    if (shouldResolveSeriesQueue) {
                        coroutineScope.launch {
                            val resolved =
                                    resolveCanonicalSeriesPlaybackItems(
                                        contentRepository = contentRepository,
                                        authConfig = config,
                                        item = item,
                                        fallbackItems = items,
                                        parentHint = activePlaybackSeriesParent
                                    )
                            startPlayback(
                                item = item,
                                items = resolved.items,
                                config = config,
                                parentItem = resolved.parentItem,
                                playbackResumePositionMs = positionMs
                            )
                            coroutineScope.launch { historyRepository.addToHistory(config, item) }
                        }
                    } else {
                        startPlayback(
                            item = item,
                            items = items,
                            config = config,
                            parentItem = activePlaybackSeriesParent,
                            playbackResumePositionMs = positionMs
                        )
                        coroutineScope.launch { historyRepository.addToHistory(config, item) }
                    }
                }
            }

    val handleToggleFavorite: (ContentItem) -> Unit =
            handleToggleFavorite@{ item ->
                val config = authState.activeConfig ?: return@handleToggleFavorite
                coroutineScope.launch {
                    val added = favoritesRepository.toggleContentFavorite(config, item)
                    val message = if (added) "Added to favorites" else "Removed from favorites"
                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                }
            }

    val handleToggleCategoryFavorite: (CategoryItem) -> Unit =
            handleToggleCategoryFavorite@{ category ->
                val config = authState.activeConfig ?: return@handleToggleCategoryFavorite
                coroutineScope.launch {
                    val added = favoritesRepository.toggleCategoryFavorite(config, category)
                    val message = if (added) "Added to favorites" else "Removed from favorites"
                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                }
            }

    val activeVodPlaybackStateEntryFlow =
        remember(
            activeConfig,
            activePlaybackItem?.id,
            activePlaybackItem?.streamId,
            activePlaybackItem?.contentType
        ) {
            val config = activeConfig
            val item = activePlaybackItem
            if (config == null || item == null) {
                flowOf(null)
            } else {
                vodPlaybackStateRepository.entryForMediaId(config, queueMediaIdFor(item))
            }
        }
    val activeVodPlaybackStateEntry by
        activeVodPlaybackStateEntryFlow.collectAsStateWithLifecycle(initialValue = null)
    LaunchedEffect(
        activePlaybackItem?.id,
        activePlaybackItem?.contentType,
        activeVodPlaybackStateEntry?.subtitleFileName,
        activeVodPlaybackStateEntry?.subtitleLanguage,
        activeVodPlaybackStateEntry?.subtitleLabel,
        activeVodPlaybackStateEntry?.subtitleOffsetMs
    ) {
        activePlaybackSubtitleState = activeVodPlaybackStateEntry?.toPlaybackSubtitleStateOrNull()
    }

    fun savePlaybackProgress() {
        val player: ExoPlayer? = playbackEngine.player
        val safePlayer = player ?: return
        syncPlaybackStateFromPlayer(safePlayer.currentMediaItem)
        val config = authState.activeConfig
        val item = resolveActivePlaybackItem(safePlayer)
        if (config != null &&
                        item != null &&
                        (item.contentType == ContentType.MOVIES ||
                                item.contentType == ContentType.SERIES)
        ) {
            val position = safePlayer.currentPosition
            val duration = safePlayer.duration
            val minWatchMs =
                resolveContinueWatchingMinWatchMs(
                    durationMs = duration,
                    baseMinWatchMs = RESUME_MIN_WATCH_MS
                )
            if (position >= minWatchMs) {
                val shouldStore =
                    shouldStoreContinueWatchingEntry(
                        positionMs = position,
                        durationMs = duration,
                        baseMinWatchMs = RESUME_MIN_WATCH_MS,
                        completionThresholdPercent = CONTINUE_WATCHING_MAX_PROGRESS_PERCENT
                    )
                val subtitleState = activePlaybackSubtitleState
                val hasFollowingSeriesEpisode =
                        item.contentType == ContentType.SERIES &&
                                activePlaybackQueue?.items
                                        ?.drop(safePlayer.currentMediaItemIndex + 1)
                                        ?.any { it.type == ContentType.SERIES } == true
                coroutineScope.launch {
                    if (!shouldStore) {
                        if (!hasFollowingSeriesEpisode) {
                            continueWatchingRepository.removeEntry(config, item)
                        }
                        vodPlaybackStateRepository.removeEntry(config, queueMediaIdFor(item))
                    } else {
                        val parentItem =
                                if (item.contentType == ContentType.SERIES) {
                                    activePlaybackSeriesParent
                                } else {
                                    null
                                }
                        continueWatchingRepository.updateProgress(
                                config,
                                item,
                                position,
                                duration,
                                parentItem = parentItem,
                                subtitleFileName = subtitleState?.fileName,
                                subtitleLanguage = subtitleState?.language,
                                subtitleLabel = subtitleState?.label,
                                subtitleOffsetMs = subtitleState?.offsetMs ?: 0L
                        )
                        vodPlaybackStateRepository.updateProgress(
                                config = config,
                                mediaId = queueMediaIdFor(item),
                                title = item.title,
                                positionMs = position,
                                durationMs = duration,
                                subtitleFileName = subtitleState?.fileName,
                                subtitleLanguage = subtitleState?.language,
                                subtitleLabel = subtitleState?.label,
                                subtitleOffsetMs = subtitleState?.offsetMs ?: 0L
                        )
                    }
                }
            } else if (
                activePlaybackSubtitleState == null &&
                    activeVodPlaybackStateEntry?.subtitleFileName == null
            ) {
                // Too short to count as watched, but a saved subtitle choice must survive it.
                coroutineScope.launch {
                    vodPlaybackStateRepository.removeEntry(config, queueMediaIdFor(item))
                }
            }
        }

        val queue = activePlaybackQueue
        val currentIndex = safePlayer.currentMediaItemIndex
        val resolvedIndex = if (queue != null && currentIndex in queue.items.indices) {
            currentIndex
        } else {
            queue?.startIndex ?: -1
        }
        val localQueueItem =
            queue?.items?.getOrNull(resolvedIndex)?.takeIf { isLocalMediaId(it.mediaId) }
        if (localQueueItem != null) {
            val position = safePlayer.currentPosition
            val duration = safePlayer.duration
            if (position >= RESUME_MIN_WATCH_MS) {
                val progressPercent = if (duration > 0) (position * 100) / duration else 0
                coroutineScope.launch {
                    if (duration > 0 && progressPercent >= LOCAL_RESUME_MAX_PROGRESS_PERCENT) {
                        localPlaybackResumeRepository.removeEntry(localQueueItem.mediaId)
                    } else {
                        localPlaybackResumeRepository.updateProgress(
                            mediaId = localQueueItem.mediaId,
                            title = localQueueItem.title,
                            positionMs = position,
                            durationMs = duration
                        )
                    }
                }
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    val latestPlaybackQueue by rememberUpdatedState(activePlaybackQueue)

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            val player: ExoPlayer? = playbackEngine.player
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    syncPlaybackStateFromPlayer(player?.currentMediaItem)
                    val item = resolveActivePlaybackItem(player)
                    if (item != null &&
                                    (item.contentType == ContentType.MOVIES ||
                                            item.contentType == ContentType.SERIES)
                    ) {
                        if (player == null) return@LifecycleEventObserver
                        val position = player.currentPosition
                        val duration = player.duration
                        if (duration > 0 && position > 0) {
                            pendingResume =
                                    PendingResume(
                                            mediaId = item.id,
                                            positionMs = position,
                                            shouldPlay = player.isPlaying
                                    )
                        }
                        savePlaybackProgress()
                        player.playWhenReady = false
                    } else if (latestPlaybackQueue != null) {
                        savePlaybackProgress()
                    }
                }
                Lifecycle.Event.ON_START -> {
                    syncPlaybackStateFromPlayer(player?.currentMediaItem)
                    val item = resolveActivePlaybackItem(player)
                    val resume = pendingResume
                    if (item != null &&
                                    resume != null &&
                                    resume.mediaId == item.id &&
                                    (item.contentType == ContentType.MOVIES ||
                                            item.contentType == ContentType.SERIES)
                    ) {
                        if (player == null) return@LifecycleEventObserver
                        player.seekTo(resume.positionMs)
                        player.playWhenReady = resume.shouldPlay
                        pendingResume = null
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Periodic playback tracking
    LaunchedEffect(activePlaybackQueue, activePlaybackItem) {
        while (activePlaybackQueue != null) {
            delay(PLAYBACK_PROGRESS_SAVE_INTERVAL_MS)
            savePlaybackProgress()
        }
    }

    LaunchedEffect(activePlaybackQueue, pendingPlayerReset) {
        if (activePlaybackQueue == null && pendingPlayerReset) {
            playbackEngine.reset()
            playerResetNonce++
            pendingPlayerReset = false
        }
    }

    PlaybackSyncEffects(
        activePlaybackQueue = activePlaybackQueue,
        syncState = syncState,
        progressiveSyncCoordinator = progressiveSyncCoordinator,
        syncPausedForPlayback = syncPausedForPlayback,
        setSyncPausedForPlayback = { syncPausedForPlayback = it },
        librarySyncJob = librarySyncJob,
        setLibrarySyncJob = { librarySyncJob = it },
        pendingLibrarySync = pendingLibrarySync,
        setPendingLibrarySync = { pendingLibrarySync = it },
        lastLibrarySyncRequest = lastLibrarySyncRequest,
        sectionSyncStates = sectionSyncStates,
        activeConfig = authState.activeConfig,
        triggerLibrarySync = ::triggerLibrarySync
    )

    fun attemptLiveReconnect(): Boolean {
        val item = activePlaybackItem
        if (item?.contentType != ContentType.LIVE) return false
        if (liveReconnectAttempts >= LIVE_RECONNECT_MAX_ATTEMPTS) return false
        if (liveReconnectJob?.isActive == true) return true
        liveReconnectAttempts += 1
        Toast.makeText(context, "Reconnecting...", Toast.LENGTH_SHORT).show()
        liveReconnectJob =
                coroutineScope.launch {
                    delay(LIVE_RECONNECT_DELAY_MS)
                    val player: ExoPlayer? = playbackEngine.player
                    player?.prepare()
                    player?.playWhenReady = true
                }
        return true
    }

    suspend fun recoverPlaybackIfAppStateWentStale(mediaId: String?): Boolean {
        val nowMs = SystemClock.elapsedRealtime()
        return when (playbackRecoveryTracker.recordFailure(mediaId, nowMs)) {
            PlaybackRecoveryAction.NONE -> false
            PlaybackRecoveryAction.SOFT_RECOVERY -> {
                val playerBeforeRecovery = playbackEngine.player
                val previousPlayWhenReady = playerBeforeRecovery.playWhenReady
                val previousPositionMs = playerBeforeRecovery.currentPosition.coerceAtLeast(0L)
                val previousIndex = playerBeforeRecovery.currentMediaItemIndex
                playbackRecoveryTracker.markSoftRecoveryPerformed(nowMs)
                Toast.makeText(
                    context,
                    "Playback got stuck. Recovering app state...",
                    Toast.LENGTH_LONG
                ).show()
                appRecoveryManager.performSoftRecovery("repeated_transient_playback_failures")
                playbackEngine.reset()
                playerResetNonce++
                pendingPlayerReset = false
                val queue = activePlaybackQueue
                if (queue != null && queue.items.isNotEmpty()) {
                    val currentIndex =
                        queue.items.indexOfFirst { it.mediaId == mediaId }
                            .takeIf { it >= 0 }
                            ?: previousIndex.takeIf { it >= 0 }
                            ?: queue.startIndex
                    val safeIndex = currentIndex.coerceIn(0, queue.items.lastIndex)
                    playbackEngine.setQueue(queue.items, safeIndex, activeLiveTargetOffsetMs)
                    val recoveredItemType =
                        queue.items.getOrNull(safeIndex)?.type ?: activePlaybackItem?.contentType
                    if (recoveredItemType != ContentType.LIVE && previousPositionMs > 0L) {
                        playbackEngine.player.seekTo(safeIndex, previousPositionMs)
                    }
                    playbackEngine.player.playWhenReady = previousPlayWhenReady
                }
                true
            }
            PlaybackRecoveryAction.PROCESS_RESTART -> {
                AppDiagnostics.recordWarning(
                    event = "app_recovery_dialog_shown",
                    fields = mapOf("reason" to "stale_playback_state_persisted_after_soft_recovery")
                )
                showPlaybackRecoveryDialog = true
                true
            }
        }
    }

    val latestPlaybackSettingsController by rememberUpdatedState(playbackSettingsController)

    DisposableEffect(playbackEngine, playerResetNonce) {
        var pendingEpisodeResume: Job? = null
        val listener =
                object : Player.Listener {
                    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                        syncPlaybackStateFromPlayer(mediaItem)
                    }

                    override fun onPositionDiscontinuity(
                            oldPosition: Player.PositionInfo,
                            newPosition: Player.PositionInfo,
                            reason: Int
                    ) {
                        // Read what belongs to the old episode before syncing to the new one.
                        val left =
                                activePlaybackItems.firstOrNull {
                                    queueMediaIdFor(it) == oldPosition.mediaItem?.mediaId
                                }
                        val leftSubtitle = leavingSubtitleState ?: activePlaybackSubtitleState
                        leavingSubtitleState = null
                        // A seek of the viewer's own beats a resume still being looked up.
                        if (reason == Player.DISCONTINUITY_REASON_SEEK) {
                            pendingEpisodeResume?.cancel()
                        }
                        syncPlaybackStateFromPlayer(newPosition.mediaItem)
                        val config = authState.activeConfig
                        if (config != null &&
                                        left?.contentType == ContentType.SERIES &&
                                        isEpisodeChange(oldPosition, newPosition, reason)
                        ) {
                            pendingEpisodeResume = coroutineScope.resumeAcrossEpisodes(
                                    player = playbackEngine.player,
                                    repository = vodPlaybackStateRepository,
                                    config = config,
                                    oldPosition = oldPosition,
                                    newPosition = newPosition,
                                    oldTitle = left.title,
                                    oldSubtitle = leftSubtitle
                            )
                        }
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        syncPlaybackStateFromPlayer()
                        if (playbackState == Player.STATE_READY) {
                            playbackRecoveryTracker.markPlaybackHealthy()
                        }
                        if (playbackState == Player.STATE_READY && !playbackEngine.player.isPlaying
                        ) {
                            syncPlaybackStateFromPlayer()
                            savePlaybackProgress()
                        }
                        if (playbackState == Player.STATE_READY &&
                                        activePlaybackItem?.contentType == ContentType.LIVE
                        ) {
                            liveReconnectAttempts = 0
                            liveReconnectJob?.cancel()
                            liveReconnectJob = null
                        }
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        AppDiagnostics.recordError(
                            event = "playback_error",
                            throwable = error,
                            fields = mapOf(
                                "mediaId" to (playbackEngine.player.currentMediaItem?.mediaId ?: "unknown"),
                                "errorCode" to error.errorCode.toString()
                            )
                        )
                        if (attemptLiveReconnect()) {
                            return
                        }
                        pendingPlayerReset = true
                        val currentFormat =
                                playbackEngine.player.videoFormat
                        val isHevc =
                                currentFormat?.sampleMimeType?.equals(
                                        MimeTypes.VIDEO_H265,
                                        ignoreCase = true
                                ) == true ||
                                        currentFormat?.codecs?.contains("hvc1", ignoreCase = true) == true ||
                                        currentFormat?.codecs?.contains("hev1", ignoreCase = true) == true ||
                                        errorIndicatesHevc(error)
                        if (isHevc && !isHevcDecodeSupported()) {
                            Toast.makeText(
                                            context,
                                            "HEVC not supported. Use Next/Previous to continue.",
                                            Toast.LENGTH_LONG
                            )
                                    .show()
                            Timber.e(error, "Playback failed: HEVC not supported on this device")
                            // Don't return - allow Next/Previous navigation even for HEVC errors
                        }
                        val mediaId = playbackEngine.player.currentMediaItem?.mediaId
                        if (mediaId != null) {
                            val transientRetryCount = playbackPrimaryRetries[mediaId] ?: 0
                            if (
                                isTransientPlaybackError(error) &&
                                    transientRetryCount < PLAYBACK_PRIMARY_RETRY_MAX
                            ) {
                                val nextRetryCount = transientRetryCount + 1
                                playbackPrimaryRetries =
                                    playbackPrimaryRetries + (mediaId to nextRetryCount)
                                AppDiagnostics.recordWarning(
                                    event = "playback_primary_retry",
                                    fields = mapOf(
                                        "mediaId" to mediaId,
                                        "retry" to nextRetryCount.toString()
                                    )
                                )
                                Toast.makeText(
                                    context,
                                    "Connection hiccup, retrying source ($nextRetryCount/$PLAYBACK_PRIMARY_RETRY_MAX)",
                                    Toast.LENGTH_SHORT
                                ).show()
                                coroutineScope.launch {
                                    delay(PLAYBACK_PRIMARY_RETRY_DELAY_MS)
                                    if (playbackEngine.player.currentMediaItem?.mediaId != mediaId) {
                                        return@launch
                                    }
                                    playbackEngine.player.prepare()
                                    playbackEngine.player.playWhenReady = true
                                }
                                return
                            }
                            val candidates = activePlaybackQueue?.fallbackUris?.get(mediaId).orEmpty()
                            val attempt = playbackFallbackAttempts[mediaId] ?: 0
                            val nextAttempt = attempt + 1
                            if (nextAttempt < candidates.size) {
                                playbackFallbackAttempts = playbackFallbackAttempts + (mediaId to nextAttempt)
                                playbackPrimaryRetries = playbackPrimaryRetries + (mediaId to 0)
                                val nextUri = candidates[nextAttempt]
                                AppDiagnostics.recordWarning(
                                    event = "playback_fallback_switch",
                                    fields = mapOf(
                                        "mediaId" to mediaId,
                                        "fallbackAttempt" to nextAttempt.toString(),
                                        "fallbackCount" to candidates.size.toString()
                                    )
                                )
                                Timber.w(
                                        error,
                                        "Playback failed for $mediaId, retrying with fallback ${nextAttempt + 1}/${candidates.size}: $nextUri"
                                )
                                Toast.makeText(
                                    context,
                                    "Source unstable, switching to backup stream...",
                                    Toast.LENGTH_SHORT
                                ).show()
                                val currentItem = playbackEngine.player.currentMediaItem
                                if (currentItem != null) {
                                    playbackEngine.player.setMediaItem(
                                            currentItem.buildUpon()
                                                    .setUri(nextUri)
                                                    .setMimeType(guessMimeTypeForUri(nextUri))
                                                    .build()
                                    )
                                    playbackEngine.player.prepare()
                                    playbackEngine.player.playWhenReady = true
                                } else {
                                    Timber.w("Current item is null during fallback retry")
                                }
                            } else {
                                if (isTransientPlaybackError(error)) {
                                    if (playbackRecoveryJob?.isActive != true) {
                                        playbackRecoveryJob =
                                            coroutineScope.launch {
                                                val recovered =
                                                    recoverPlaybackIfAppStateWentStale(mediaId)
                                                if (recovered) return@launch
                                                AppDiagnostics.recordError(
                                                    event = "playback_fallback_exhausted",
                                                    throwable = error,
                                                    fields = mapOf("mediaId" to mediaId)
                                                )
                                                Timber.e(
                                                    error,
                                                    "Playback failed for $mediaId; no more fallbacks"
                                                )
                                                Toast.makeText(
                                                    context,
                                                    "Stream is unstable right now. Use Next/Previous to continue.",
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            }
                                    }
                                } else {
                                    AppDiagnostics.recordError(
                                        event = "playback_fallback_exhausted",
                                        throwable = error,
                                        fields = mapOf("mediaId" to mediaId)
                                    )
                                    Timber.e(error, "Playback failed for $mediaId; no more fallbacks")
                                    Toast.makeText(
                                        context,
                                        "Stream is unstable right now. Use Next/Previous to continue.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        } else {
                            Timber.w(error, "Playback error with null mediaId")
                            Toast.makeText(
                                            context,
                                            "Playback failed. Use Next/Previous to continue.",
                                            Toast.LENGTH_LONG
                            )
                                    .show()
                        }
                        // Player is now in error state but Next/Previous navigation will still work
                    }
                }
        playbackEngine.player.addListener(listener)
        latestPlaybackSettingsController.bind(playbackEngine)
        onDispose {
            playbackEngine.player.removeListener(listener)
            latestPlaybackSettingsController.unbind(playbackEngine)
            // NOTE: Don't release player here - it's released in Activity.onDestroy()
        }
    }

    LaunchedEffect(settings) { playbackSettingsController.apply(settings) }

    XtreamPlayerTheme(appTheme = settings.appTheme, fontFamily = settings.appFont.fontFamily) {
        val baseDensity = LocalDensity.current
        val uiScale = settings.uiScale.coerceIn(0.7f, 1.3f)
        val fontScale = settings.fontScale.coerceIn(0.7f, 1.4f)
        val appScale = remember(uiScale, fontScale) { AppScale(uiScale, fontScale) }
        val scaledDensity = Density(
            density = baseDensity.density * uiScale,
            fontScale = baseDensity.fontScale * uiScale * fontScale
        )

        CompositionLocalProvider(
            LocalAppBaseDensity provides baseDensity,
            LocalAppScale provides appScale,
            LocalDensity provides scaledDensity
        ) {
            AppBackground {
        val shouldAutoSignIn =
                settings.autoSignIn && settings.rememberLogin && savedConfig != null
        val isWaitingForSavedConfig =
                !savedConfigLoaded && settings.autoSignIn && settings.rememberLogin
        val showAuthLoading =
                !authState.isSignedIn &&
                        !authState.isEditingList &&
                        authState.errorMessage == null &&
                        (authState.isLoading ||
                                (!authState.autoSignInSuppressed &&
                                        (shouldAutoSignIn || isWaitingForSavedConfig)))

        if (showAuthLoading) {
            AuthLoadingScreen()
        } else if (authState.isSignedIn) {
            val colors = AppTheme.colors
            val context = LocalContext.current
            val versionLabel = remember(context) { "v${appVersionName(context)}" }
            val quickSearchReady by produceState(
                    initialValue = false,
                    key1 = authState.activeConfig,
                    key2 = syncState.fastStartReady,
                    key3 = cacheClearNonce
            ) {
                val config = authState.activeConfig
                value = if (config == null) {
                    false
                } else {
                    contentRepository.hasAnySearchIndex(config)
                }
            }
            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                        modifier =
                                Modifier.fillMaxWidth()
                                        .height(72.dp)
                                        .padding(start = 20.dp, end = 20.dp, top = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().align(Alignment.Center),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MenuButton(
                                expanded = navExpanded,
                                onToggle = {
                                    navExpanded = !navExpanded
                                    // Focus stays on menu button - user navigates manually
                                },
                                onMoveRight = { focusToContentTrigger++ }
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                                text = versionLabel,
                                color = colors.textSecondary,
                                fontSize = 12.sp,
                                fontFamily = settings.appFont.fontFamily,
                                modifier = Modifier
                                        .padding(end = 12.dp, bottom = 2.dp)
                        )
                    }
                    TopCenterClock(
                        clockFormat = settings.clockFormat,
                        fontFamily = settings.appFont.fontFamily,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                val isPlaybackActiveLocal = activePlaybackQueue != null
                val isProgressiveSyncActive =
                    syncState.phase == com.example.xtreamplayer.content.SyncPhase.FAST_START ||
                        syncState.phase == com.example.xtreamplayer.content.SyncPhase.BACKGROUND_FULL ||
                        syncState.phase == com.example.xtreamplayer.content.SyncPhase.ON_DEMAND_BOOST ||
                        syncState.phase == com.example.xtreamplayer.content.SyncPhase.PAUSED
                val isLegacySyncActive = sectionSyncStates.values.any { it.isActive }
                val isWorkerSyncActive by remember {
                    androidx.work.WorkManager.getInstance(context)
                        .getWorkInfosForUniqueWorkFlow("library_sync_periodic")
                        .map { infos -> infos.any { it.state == androidx.work.WorkInfo.State.RUNNING } }
                }.collectAsStateWithLifecycle(initialValue = false)
                val shouldShowSyncUi =
                    !isPlaybackActiveLocal && (isProgressiveSyncActive || isLegacySyncActive || isWorkerSyncActive)

                val sectionHeaderTitle =
                    if (showLocalFilesGuest) {
                        "PLAY LOCAL FILES"
                    } else {
                        when (selectedSection) {
                            Section.ALL -> "ALL CONTENT"
                            Section.CONTINUE_WATCHING -> "CONTINUE WATCHING"
                            Section.FAVORITES -> "FAVORITES"
                            Section.MOVIES -> "MOVIES CONTENT"
                            Section.SERIES -> "SERIES CONTENT"
                            Section.LIVE -> "LIVE CONTENT"
                            Section.CATEGORIES -> "CATEGORIES CONTENT"
                            Section.LOCAL_FILES -> "PLAY LOCAL FILES"
                            Section.SETTINGS -> "SETTINGS"
                        }
                    }

                // Keep the section heading outside the content panel beside sync status.
                Box(
                        modifier =
                            Modifier.fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 8.dp)
                    ) {
                    Text(
                        text = if (isPlaybackActiveLocal) "" else sectionHeaderTitle,
                        color = colors.textPrimary,
                        fontSize = 20.sp,
                        fontFamily = settings.appFont.fontFamily,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = if (navExpanded) NAV_WIDTH + 12.dp else 12.dp)
                            .widthIn(max = 420.dp)
                    )

                    if (shouldShowSyncUi) {
                        Row(
                            modifier = Modifier.align(Alignment.CenterEnd),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Fast Search Ready indicator (only while sync is active)
                            if (quickSearchReady) {
                                Row(
                                    modifier =
                                        Modifier.background(
                                                colors.success,
                                                RoundedCornerShape(4.dp)
                                            )
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = colors.textOnAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "Quick Search Ready",
                                        fontSize = 12.sp,
                                        color = colors.textOnAccent,
                                        fontFamily = AppTheme.fontFamily
                                    )
                                }
                            }

                            // Background/boost syncing indicator
                            if (isProgressiveSyncActive) {
                                Row(
                                    modifier =
                                        Modifier.background(
                                                colors.surfaceAlt,
                                                RoundedCornerShape(4.dp)
                                            )
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    androidx.compose.material3.CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = colors.textPrimary
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    val currentSection = syncState.currentSection
                                    val progress =
                                        currentSection?.let { syncState.sectionProgress[it] }
                                    val text =
                                        if (syncState.isPaused) {
                                            "Sync paused"
                                        } else if (currentSection != null && progress != null) {
                                            "Syncing ${currentSection.name.lowercase()}... (${progress.itemsIndexed} items)"
                                        } else {
                                            "Syncing library..."
                                        }
                                    Text(
                                        text,
                                        fontSize = 11.sp,
                                        color = colors.textPrimary,
                                        fontFamily = AppTheme.fontFamily
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    val pauseInteraction = remember { MutableInteractionSource() }
                                    val pauseFocused by pauseInteraction.collectIsFocusedAsState()
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(if (pauseFocused) colors.accent else androidx.compose.ui.graphics.Color.Transparent)
                                            .focusable(interactionSource = pauseInteraction)
                                            .clickable(
                                                interactionSource = pauseInteraction,
                                                indication = null
                                            ) {
                                                coroutineScope.launch {
                                                    if (syncState.isPaused) {
                                                        progressiveSyncCoordinator?.resumeBackgroundSync()
                                                    } else {
                                                        progressiveSyncCoordinator?.pauseBackgroundSync()
                                                    }
                                                }
                                            }
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = if (syncState.isPaused) "Resume" else "Pause",
                                            fontSize = 11.sp,
                                            color = if (pauseFocused) colors.textOnAccent else colors.accent,
                                            fontFamily = AppTheme.fontFamily
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    val stopInteraction = remember { MutableInteractionSource() }
                                    val stopFocused by stopInteraction.collectIsFocusedAsState()
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(if (stopFocused) colors.error else androidx.compose.ui.graphics.Color.Transparent)
                                            .focusable(interactionSource = stopInteraction)
                                            .clickable(
                                                interactionSource = stopInteraction,
                                                indication = null
                                            ) {
                                                coroutineScope.launch {
                                                    progressiveSyncCoordinator?.cancelAllSyncs()
                                                    Toast.makeText(
                                                        context,
                                                        "Sync stopped — content may be incomplete. Sync will resume next time you open the app.",
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                }
                                            }
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "Stop",
                                            fontSize = 11.sp,
                                            color = if (stopFocused) colors.textOnAccent else colors.error,
                                            fontFamily = AppTheme.fontFamily
                                        )
                                    }
                                }
                            }

                            // WorkManager background sync indicator (no pause control)
                            if (isWorkerSyncActive && !isProgressiveSyncActive) {
                                Row(
                                    modifier = Modifier
                                        .background(colors.surfaceAlt, RoundedCornerShape(4.dp))
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    androidx.compose.material3.CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = colors.textPrimary
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        "Background sync running...",
                                        fontSize = 11.sp,
                                        color = colors.textPrimary,
                                        fontFamily = AppTheme.fontFamily
                                    )
                                }
                            }
                        }
                    }
                }

                // Removed extra long sync banner; top-right pill is the only sync indicator.

                BrowseScreen(
                        context = context,
                        coroutineScope = coroutineScope,
                        authState = authState,
                        savedConfig = savedConfig,
                        activeConfig = activeConfig,
                        settings = settings,
                        settingsViewModel = settingsViewModel,
                        appVersionName = appVersionName,
                        selectedSectionState = browseViewModel.selectedSection,
                        navExpandedState = browseViewModel.navExpanded,
                        moveFocusToNavState = moveFocusToNavState,
                        focusToContentTriggerState = focusToContentTriggerState,
                        showManageListsState = showManageListsState,
                        showAppearanceState = showAppearanceState,
                        focusAppearanceOnSettingsReturn = focusAppearanceOnSettingsReturn,
                        focusManageListsOnSettingsReturn = focusManageListsOnSettingsReturn,
                        showThemeDialogState = showThemeDialogState,
                        showFontDialogState = showFontDialogState,
                        showUiScaleDialogState = showUiScaleDialogState,
                        showFontScaleDialogState = showFontScaleDialogState,
                        showNextEpisodeThresholdDialogState = showNextEpisodeThresholdDialogState,
                        showVodBufferDialogState = showVodBufferDialogState,
                        showSubtitleAppearanceDialogState = showSubtitleAppearanceDialogState,
                        showSubtitleCacheAutoClearDialogState = showSubtitleCacheAutoClearDialogState,
                        showSyncScheduleDialogState = showSyncScheduleDialogState,
                        showApiKeyDialogState = showApiKeyDialogState,
                        showLiveBufferDialogState = showLiveBufferDialogState,
                        cacheClearNonceState = cacheClearNonceState,
                        contentRepository = contentRepository,
                        favoritesRepository = favoritesRepository,
                        continueWatchingRepository = continueWatchingRepository,
                        subtitleRepository = subtitleRepository,
                        playbackEngine = playbackEngine,
                        progressiveSyncCoordinator = progressiveSyncCoordinator,
                        syncState = syncState,
                        storagePermissionLauncher = storagePermissionLauncher,
                        localFiles = localFiles,
                        allNavItemFocusRequester = allNavItemFocusRequester,
                        continueWatchingNavItemFocusRequester = continueWatchingNavItemFocusRequester,
                        favoritesNavItemFocusRequester = favoritesNavItemFocusRequester,
                        moviesNavItemFocusRequester = moviesNavItemFocusRequester,
                        seriesNavItemFocusRequester = seriesNavItemFocusRequester,
                        liveNavItemFocusRequester = liveNavItemFocusRequester,
                        categoriesNavItemFocusRequester = categoriesNavItemFocusRequester,
                        localFilesNavItemFocusRequester = localFilesNavItemFocusRequester,
                        settingsNavItemFocusRequester = settingsNavItemFocusRequester,
                        contentItemFocusRequester = contentItemFocusRequester,
                        resumeFocusId = resumeFocusId,
                        resumeFocusRequester = resumeFocusRequester,
                        isPlaybackActive = activePlaybackQueue != null,
                        onItemFocused = handleItemFocused,
                        onPlay = handlePlayItem,
                        onPlayWithPosition = handlePlayItemWithPosition,
                        onPlayContinueWatching = { item, position, parent ->
                            activePlaybackSeriesParent = parent
                            handlePlayItemWithPosition(item, position)
                        },
                        onPlayWithPositionAndQueue = handlePlayItemWithPositionAndQueue,
                        onMovieInfo = openMovieInfo,
                        onMovieInfoContinueWatching = openMovieInfoFromContinueWatching,
                        onPlayLocalFile = handlePlayLocalFile,
                        localResumePositionMsForUri = { uri ->
                            localResumeByMediaId[localMediaIdForUri(uri)]?.positionMs?.takeIf { it > 0 }
                        },
                        onToggleFavorite = handleToggleFavorite,
                        onToggleCategoryFavorite = handleToggleCategoryFavorite,
                        onSeriesPlaybackStart = { activePlaybackSeriesParent = it },
                        onTriggerSectionSync = { section, config ->
                            triggerSectionSync(section, config)
                        },
                        onEditList = {
                            coroutineScope.launch {
                                contentRepository.clearCache()
                                contentRepository.clearDiskCache()
                            }
                            authViewModel.enterEditMode()
                        },
                        onSignOutKeepSaved = {
                            coroutineScope.launch {
                                contentRepository.clearCache()
                                contentRepository.clearDiskCache()
                            }
                            authViewModel.signOut(keepSaved = true)
                        },
                        onSignOutForget = {
                            coroutineScope.launch {
                                contentRepository.clearCache()
                                contentRepository.clearDiskCache()
                            }
                            authViewModel.signOut(keepSaved = false)
                        },
                        onToggleCheckUpdatesOnStartup = settingsViewModel::toggleCheckUpdatesOnStartup,
                        onCheckForUpdates = { checkForUpdates(UpdateCheckSource.MANUAL) },
                        hasStoragePermission = ::hasStoragePermission,
                        scanMediaStoreMedia = ::scanMediaStoreMedia,
                        getRequiredMediaPermissions = ::getRequiredMediaPermissions
                )

                if (showLiveBufferDialog) {
                    LiveBufferDialog(
                        current = settings.liveBufferMode,
                        onModeSelected = { settingsViewModel.setLiveBufferMode(it) },
                        onDismiss = { showLiveBufferDialog = false }
                    )
                }

                if (showThemeDialog) {
                    ThemeSelectionDialog(
                        themes = com.example.xtreamplayer.settings.AppThemeOption.entries.toList(),
                        currentTheme = settings.appTheme,
                        onThemeSelected = { settingsViewModel.setAppTheme(it) },
                        onDismiss = { showThemeDialog = false }
                    )
                }

                if (showFontDialog) {
                    FontSelectionDialog(
                        fonts = com.example.xtreamplayer.ui.theme.AppFont.entries.toList(),
                        currentFont = settings.appFont,
                        onFontSelected = { settingsViewModel.setAppFont(it) },
                        onDismiss = { showFontDialog = false }
                    )
                }

                if (showNextEpisodeThresholdDialog) {
                    NextEpisodeThresholdDialog(
                        currentSeconds = settings.nextEpisodeThresholdSeconds,
                        onSecondsChange = { settingsViewModel.setNextEpisodeThreshold(it) },
                        onDismiss = { showNextEpisodeThresholdDialog = false }
                    )
                }
                if (showVodBufferDialog) {
                    VodBufferDialog(
                        currentSeconds = settings.vodBufferSeconds,
                        onSecondsChange = { settingsViewModel.setVodBufferSeconds(it) },
                        onDismiss = { showVodBufferDialog = false }
                    )
                }
                if (showSubtitleCacheAutoClearDialog) {
                    SubtitleCacheAutoClearDialog(
                        currentIntervalMs = settings.subtitleCacheAutoClearIntervalMs,
                        onIntervalChange = { settingsViewModel.setSubtitleCacheAutoClearInterval(it) },
                        onDismiss = { showSubtitleCacheAutoClearDialog = false }
                    )
                }
                if (showSyncScheduleDialog) {
                    var showAutoSyncInfoFromSchedule by remember { mutableStateOf(false) }
                    if (showAutoSyncInfoFromSchedule) {
                        AutoSyncInfoDialog(onDismiss = { showAutoSyncInfoFromSchedule = false })
                    } else {
                        SyncScheduleDialog(
                            current = settings.syncScheduleInterval,
                            onIntervalChange = { settingsViewModel.setSyncScheduleInterval(it) },
                            onDismiss = { showSyncScheduleDialog = false },
                            onLearnMore = { showAutoSyncInfoFromSchedule = true }
                        )
                    }
                }
                if (showSubtitleAppearanceDialog) {
                    SubtitleAppearanceDialog(
                        initialSettings = settings.subtitleAppearance,
                        onPreview = { updated ->
                            subtitleAppearancePreview = updated
                        },
                        onApply = { updated ->
                            subtitleAppearancePreview = null
                            settingsViewModel.setSubtitleAppearance(updated)
                            settingsViewModel.flushPendingSubtitleAppearance()
                        },
                        onDismiss = {
                            subtitleAppearancePreview = null
                            showSubtitleAppearanceDialog = false
                        }
                    )
                }

                if (showApiKeyDialog) {
                    ApiKeyInputDialog(
                        currentKey = settings.openSubtitlesApiKey,
                        currentUserAgent = settings.openSubtitlesUserAgent,
                        onSave = { apiKey, userAgent ->
                            settingsViewModel.setOpenSubtitlesApiKey(apiKey)
                            settingsViewModel.setOpenSubtitlesUserAgent(userAgent)
                            val message = if (apiKey.isBlank()) "API key cleared" else "OpenSubtitles settings saved"
                            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                            showApiKeyDialog = false
                        },
                        onDismiss = { showApiKeyDialog = false }
                    )
                }

                val pendingRelease = updateUiState.pendingRelease
                if (updateUiState.showDialog && pendingRelease != null) {
                    UpdatePromptDialog(
                        release = pendingRelease,
                        isDownloading = updateUiState.inProgress,
                        onUpdate = { startUpdateDownload(pendingRelease) },
                        onLater = { updateUiState = updateUiState.copy(showDialog = false) }
                    )
                }
                if (showPlaybackRecoveryDialog) {
                    PlaybackRecoveryDialog(
                        onCancel = { showPlaybackRecoveryDialog = false },
                        onRestartApp = {
                            showPlaybackRecoveryDialog = false
                            appRecoveryManager.restartApp(
                                "user_requested_restart_after_stale_playback_dialog"
                            )
                        },
                        onOpenAppSettings = {
                            showPlaybackRecoveryDialog = false
                            openAppSettings()
                        }
                    )
                }
                }

        } else {
            if (showLocalFilesGuest) {
                BackHandler(enabled = true) { showLocalFilesGuest = false }
                LocalFilesScreen(
                        settings = settings,
                        files = localFiles,
                        contentItemFocusRequester = contentItemFocusRequester,
                        resumeFocusId = resumeFocusId,
                        resumeFocusRequester = resumeFocusRequester,
                        onPickFiles = {
                            if (hasStoragePermission(context)) {
                                scanLocalMedia(
                                        replaceExisting = false,
                                        emptyMessage = "No media files found on device",
                                        successMessage = { videoCount, audioCount ->
                                            "Found $videoCount video(s), $audioCount audio file(s)"
                                        }
                                )
                            } else {
                                storagePermissionLauncher.launch(getRequiredMediaPermissions())
                            }
                        },
                        onRefresh = {
                            if (hasStoragePermission(context)) {
                                scanLocalMedia(
                                        replaceExisting = true,
                                        emptyMessage = "No media files found",
                                        successMessage = { videoCount, audioCount ->
                                            "Refreshed: $videoCount video(s), $audioCount audio file(s)"
                                        }
                                )
                            } else {
                                Toast.makeText(
                                                context,
                                                "Scan for media first to grant permissions",
                                                Toast.LENGTH_SHORT
                                )
                                        .show()
                            }
                        },
                        onPlayFile = handlePlayLocalFile,
                        localResumePositionMsForUri = { uri ->
                            localResumeByMediaId[localMediaIdForUri(uri)]?.positionMs?.takeIf { it > 0 }
                        },
                        onMoveLeft = { showLocalFilesGuest = false },
                        showBackButton = true,
                        onBack = { showLocalFilesGuest = false }
                )
            } else {
                LoginScreen(
                        authState = authState,
                        initialConfig = authState.activeConfig ?: authState.lastAttemptedConfig ?: savedConfig,
                        onSignIn = { listName, baseUrl, username, password ->
                            authViewModel.signIn(
                                    listName = listName,
                                    baseUrl = baseUrl,
                                    username = username,
                                    password = password,
                                    rememberLogin = settings.rememberLogin
                            )
                        },
                        onOpenLocalFiles = {
                            showLocalFilesGuest = true
                            focusToContentTrigger++
                        }
                )
            }
        }

        if (showUiScaleDialog) {
            UiScaleDialog(
                currentScale = settings.uiScale,
                onScaleChange = { settingsViewModel.setUiScale(it) },
                onDismiss = { showUiScaleDialog = false }
            )
        }

        if (showFontScaleDialog) {
            FontScaleDialog(
                currentScale = settings.fontScale,
                onScaleChange = { settingsViewModel.setFontScale(it) },
                onDismiss = { showFontScaleDialog = false }
            )
        }

        val effectivePlaybackSettings =
            subtitleAppearancePreview?.let { preview ->
                settings.copy(subtitleAppearance = preview)
            } ?: settings
        PlayerScreen(
                activePlaybackQueue = activePlaybackQueue,
                activePlaybackTitle = activePlaybackTitle,
                activePlaybackItem = activePlaybackItem,
                activePlaybackItems = activePlaybackItems,
                playbackEngine = playbackEngine,
                subtitleRepository = subtitleRepository,
                settings = effectivePlaybackSettings,
                accountKey = authState.activeConfig?.let { "${it.baseUrl}|${it.username}" }.orEmpty(),
                onRequestOpenSubtitlesApiKey = { showApiKeyDialog = true },
                onExitPlayback = {
                    savePlaybackProgress()
                    activePlaybackQueue = null
                    activePlaybackTitle = null
                    activePlaybackItem = null
                    activePlaybackSeriesParent = null
                    activePlaybackSubtitleState = null
                    resumePositionMs = null
                },
                onPlayNextEpisode = {
                    val player = playbackEngine.player
                    savePlaybackProgress()
                    val nextIndex = player.currentMediaItemIndex + 1
                    val outgoingSubtitle = activePlaybackSubtitleState
                    if (syncPlaybackStateToQueueIndex(nextIndex)) {
                        // Syncing just cleared it, and the episode change still needs it.
                        leavingSubtitleState = outgoingSubtitle
                        player.seekTo(nextIndex, 0L)
                    } else {
                        player.seekToNextMediaItem()
                    }
                    player.playWhenReady = true
                },
                onMatchFrameRateChange = { enabled ->
                    playbackEngine.applySettings(settings.copy(matchFrameRateEnabled = enabled))
                    settingsViewModel.setMatchFrameRateEnabled(enabled)
                },
                onLiveChannelSwitch = switchLiveChannel,
                onLiveGuideChannelSelect = { item, channels ->
                    handlePlayItem(item, channels)
                },
                continueWatchingSubtitleState = activePlaybackSubtitleState,
                onSubtitleStateChanged = { state ->
                    activePlaybackSubtitleState = state
                },
                dualLiveEnabled = settings.dualLiveEnabled,
                loadLiveStreamUri = loadLiveStreamUri@{ item ->
                    val config = authState.activeConfig ?: return@loadLiveStreamUri null
                    Uri.parse(
                        StreamUrlBuilder.buildUrl(
                            config = config,
                            type = item.contentType,
                            streamId = item.streamId,
                            extension = item.containerExtension
                        )
                    )
                },
                loadLiveNowNext = loadLiveNowNext@{ item ->
                    val config = authState.activeConfig ?: return@loadLiveNowNext Result.success(null)
                    if (item.contentType != ContentType.LIVE) {
                        return@loadLiveNowNext Result.success(null)
                    }
                    contentRepository.loadLiveNowNext(
                        streamId = item.streamId,
                        authConfig = config
                    )
                },
                loadLiveCategories = loadLiveCategories@{
                    val config = authState.activeConfig
                            ?: return@loadLiveCategories Result.success(emptyList())
                    runCatching { contentRepository.loadCategories(ContentType.LIVE, config) }
                },
                loadLiveCategoryChannels = loadLiveCategoryChannels@{ category ->
                    val config = authState.activeConfig
                            ?: return@loadLiveCategoryChannels Result.success(emptyList())
                    runCatching {
                        val items = mutableListOf<ContentItem>()
                        var page = 0
                        val limit = 200
                        var retryFirstPageWithRefresh = false
                        while (true) {
                            val pageData =
                                    contentRepository.loadCategoryPage(
                                            type = ContentType.LIVE,
                                            categoryId = category.id,
                                            page = page,
                                            limit = limit,
                                            authConfig = config,
                                            forceRefresh = retryFirstPageWithRefresh
                                    )
                            if (page == 0 && pageData.items.isEmpty() && !retryFirstPageWithRefresh) {
                                // Keep search/navigation responsive by reading cache first, then do
                                // one forced refresh only if page 0 is empty.
                                retryFirstPageWithRefresh = true
                                continue
                            }
                            retryFirstPageWithRefresh = false
                            if (pageData.items.isEmpty()) break
                            items += pageData.items.filter { it.contentType == ContentType.LIVE }
                            if (pageData.endReached) break
                            page += 1
                            if (page >= 100) break
                        }
                        items.distinctBy { it.id }
                    }
                },
                loadLiveCategoryThumbnail = loadLiveCategoryThumbnail@{ category ->
                    val config = authState.activeConfig
                            ?: return@loadLiveCategoryThumbnail Result.success(null)
                    runCatching {
                        contentRepository.categoryThumbnail(
                                type = ContentType.LIVE,
                                categoryId = category.id,
                                authConfig = config
                        )
                    }
                }
        )

        if (movieInfoItem != null) {
            val item = movieInfoItem!!
            val movieInfoFavoriteFlow =
                remember(
                    authState.activeConfig,
                    item.id,
                    item.streamId,
                    item.contentType
                ) {
                    val config = authState.activeConfig
                    if (config == null) {
                        flowOf(false)
                    } else {
                        favoritesRepository.isContentFavoriteFlow(config, item)
                    }
                }
            val isMovieFavorite by
                movieInfoFavoriteFlow.collectAsStateWithLifecycle(initialValue = false)
            val movieInfoContinueWatchingEntryFlow =
                remember(
                    authState.activeConfig,
                    item.id,
                    item.streamId,
                    item.contentType
                ) {
                    val config = authState.activeConfig
                    if (config == null) {
                        flowOf(null)
                    } else {
                        continueWatchingRepository.continueWatchingEntryForContent(config, item)
                    }
                }
            val movieInfoContinueWatchingEntry by
                movieInfoContinueWatchingEntryFlow.collectAsStateWithLifecycle(initialValue = null)
            val activeMovieMatches =
                    activePlaybackItem?.let {
                        it.contentType == ContentType.MOVIES &&
                                (it.id == item.id || it.streamId == item.streamId)
                    } == true
            val playbackVideoTrackLabel =
                    if (activeMovieMatches) {
                        val videoTracks = playbackEngine.getAvailableVideoTracks()
                        videoTracks.firstOrNull { it.isSelected }?.label
                                ?: videoTracks.firstOrNull()?.label
                    } else {
                        null
                    }
            val playbackAudioTrackLabel =
                    if (activeMovieMatches) {
                        val audioTracks = playbackEngine.getAvailableAudioTracks()
                        audioTracks.firstOrNull { it.isSelected }?.label
                                ?: audioTracks.firstOrNull()?.label
                    } else {
                        null
                    }
            val isInContinueWatching = movieInfoContinueWatchingEntry != null
            MovieInfoDialog(
                    item = item,
                    info = movieInfoInfo,
                    playbackVideoTrackLabel = playbackVideoTrackLabel,
                    playbackAudioTrackLabel = playbackAudioTrackLabel,
                    queueItems = movieInfoQueue,
                    isFavorite = isMovieFavorite,
                    onToggleFavorite = { handleToggleFavorite(it) },
                    onPlay = { selected, queue ->
                        movieInfoItem = null
                        movieInfoInfo = null
                        movieInfoFromContinueWatching = false
                        movieInfoResumePositionMs = null
                        handlePlayItem(selected, queue)
                    },
                    onPlayWithPosition = { selected, queue, position ->
                        movieInfoItem = null
                        movieInfoInfo = null
                        movieInfoFromContinueWatching = false
                        movieInfoResumePositionMs = null
                        handlePlayItemWithPositionAndQueue(selected, queue, position)
                    },
                    resumePositionMs = movieInfoResumePositionMs,
                    showClearContinueWatching = movieInfoFromContinueWatching && isInContinueWatching,
                    onClearContinueWatching =
                            if (isInContinueWatching) {
                                {
                                    val config = authState.activeConfig
                                    if (config != null) {
                                        coroutineScope.launch {
                                            continueWatchingRepository.removeEntry(config, item)
                                            Toast.makeText(
                                                            context,
                                                            "Removed from Continue Watching",
                                                            Toast.LENGTH_SHORT
                                            )
                                                    .show()
                                        }
                                    }
                                }
                            } else {
                                null
                    },
                    onDismiss = {
                        movieInfoItem = null
                        movieInfoInfo = null
                        movieInfoFromContinueWatching = false
                        movieInfoResumePositionMs = null
                    }
            )
        }
    }
    }
    }
}

private data class CanonicalPlaybackResolution(
        val items: List<ContentItem>,
        val parentItem: ContentItem? = null
)

private fun isSeriesEpisodeLaunch(item: ContentItem): Boolean {
    return item.contentType == ContentType.SERIES && !item.containerExtension.isNullOrBlank()
}

private fun canonicalSeriesParentId(item: ContentItem, parentHint: ContentItem?): String? {
    return parentHint?.streamId?.takeUnless { it.isBlank() }
            ?: parentHint?.id?.takeUnless { it.isBlank() }
            ?: item.parentSeriesId?.takeUnless { it.isBlank() }
}

private fun extractEpisodeSeasonLabel(item: ContentItem): String? {
    item.seasonLabel?.takeUnless { it.isBlank() }?.let { return it }
    val subtitle = item.subtitle
    if (subtitle.isBlank()) return null
    val match = Regex("S(\\d+)", RegexOption.IGNORE_CASE).find(subtitle)
    return match?.groupValues?.getOrNull(1)
}

private fun stripEpisodeSuffixes(title: String): String {
    var result = title.trim()
    if (result.isBlank()) return result

    val suffixPatterns =
            listOf(
                    Regex("""(?:\s*[-–—:|]\s*)?S\d{1,2}E\d{1,3}(?:\s*[-–—:|].*)?$""", RegexOption.IGNORE_CASE),
                    Regex("""(?:\s*[-–—:|]\s*)?Season\s*\d+(?:\s*[-–—:|].*)?$""", RegexOption.IGNORE_CASE),
                    Regex("""(?:\s*[-–—:|]\s*)?(?:Episode|Ep\.?)\s*\d+(?:\s*[-–—:|].*)?$""", RegexOption.IGNORE_CASE)
            )
    suffixPatterns.forEach { pattern ->
        result = result.replace(pattern, "").trim()
    }
    return result
}

private fun normalizeSeriesTitleForMatch(title: String): String {
    val stripped = stripEpisodeSuffixes(title)
    if (stripped.isBlank()) return ""
    val decomposed =
            java.text.Normalizer.normalize(stripped, java.text.Normalizer.Form.NFKD)
    return decomposed
            .replace(Regex("\\p{Mn}+"), "")
            .replace('ى', 'ي')
            .replace('ة', 'ه')
            .replace(Regex("\\s+"), " ")
            .trim()
            .lowercase(java.util.Locale.ROOT)
}

private suspend fun resolveSeriesParentByTitle(
        contentRepository: ContentRepository,
        authConfig: AuthConfig,
        item: ContentItem
): ContentItem? {
    val searchTitle = stripEpisodeSuffixes(item.title)
    val normalizedQuery = normalizeSeriesTitleForMatch(searchTitle)
    if (normalizedQuery.isBlank()) return null

    val candidates =
            runCatching {
                contentRepository.searchPage(
                        section = Section.SERIES,
                        query = searchTitle,
                        page = 0,
                        limit = 20,
                        authConfig = authConfig
                )
            }.getOrNull()?.items.orEmpty()

    val exactMatches =
            candidates
                    .asSequence()
                    .filter { it.contentType == ContentType.SERIES }
                    .filter { normalizeSeriesTitleForMatch(it.title) == normalizedQuery }
                    .distinctBy { it.streamId?.takeUnless { streamId -> streamId.isBlank() } ?: it.id }
                    .toList()
    return exactMatches.singleOrNull()
}

private suspend fun resolveCanonicalSeriesPlaybackItems(
        contentRepository: ContentRepository,
        authConfig: AuthConfig,
        item: ContentItem,
        fallbackItems: List<ContentItem>,
        parentHint: ContentItem?
): CanonicalPlaybackResolution {
    if (!isSeriesEpisodeLaunch(item)) {
        return CanonicalPlaybackResolution(items = fallbackItems, parentItem = parentHint)
    }

    val stableParentId = canonicalSeriesParentId(item, parentHint)
    if (stableParentId.isNullOrBlank()) {
        val parentItem = resolveSeriesParentByTitle(contentRepository, authConfig, item)
        if (parentItem == null) {
            return CanonicalPlaybackResolution(items = fallbackItems)
        }

        val allEpisodes =
                runCatching {
                    contentRepository.loadSeriesEpisodes(parentItem.streamId, authConfig)
                }.getOrNull().orEmpty()
        if (allEpisodes.isEmpty()) {
            return CanonicalPlaybackResolution(items = fallbackItems, parentItem = parentItem)
        }

        val seasonLabel = extractEpisodeSeasonLabel(item)
        val resolvedItems =
                if (!seasonLabel.isNullOrBlank()) {
                    allEpisodes.filter { episode ->
                        val episodeSeasonLabel =
                                episode.seasonLabel?.takeUnless { it.isBlank() }
                                        ?: extractEpisodeSeasonLabel(episode)
                        episodeSeasonLabel == seasonLabel
                    }
                } else {
                    allEpisodes
                }
        return CanonicalPlaybackResolution(
                items = if (resolvedItems.isEmpty()) allEpisodes else resolvedItems,
                parentItem = parentItem
        )
    }

    val allEpisodes =
            runCatching {
                contentRepository.loadSeriesEpisodes(stableParentId, authConfig)
            }.getOrNull().orEmpty()
    if (allEpisodes.isEmpty()) {
        return CanonicalPlaybackResolution(items = fallbackItems, parentItem = parentHint)
    }

    val seasonLabel = extractEpisodeSeasonLabel(item)
    val resolvedItems =
            if (!seasonLabel.isNullOrBlank()) {
                allEpisodes.filter { episode ->
                    val episodeSeasonLabel =
                            episode.seasonLabel?.takeUnless { it.isBlank() }
                                ?: extractEpisodeSeasonLabel(episode)
                    episodeSeasonLabel == seasonLabel
                }
            } else {
                allEpisodes
            }
    return CanonicalPlaybackResolution(
            items = if (resolvedItems.isEmpty()) allEpisodes else resolvedItems,
            parentItem = parentHint
    )
}

@Composable
private fun PlaybackSyncEffects(
        activePlaybackQueue: PlaybackQueue?,
        syncState: com.example.xtreamplayer.content.ProgressiveSyncState,
        progressiveSyncCoordinator: com.example.xtreamplayer.content.ProgressiveSyncCoordinator?,
        syncPausedForPlayback: Boolean,
        setSyncPausedForPlayback: (Boolean) -> Unit,
        librarySyncJob: Job?,
        setLibrarySyncJob: (Job?) -> Unit,
        pendingLibrarySync: LibrarySyncRequest?,
        setPendingLibrarySync: (LibrarySyncRequest?) -> Unit,
        lastLibrarySyncRequest: LibrarySyncRequest?,
        sectionSyncStates: MutableMap<Section, SectionSyncState>,
        activeConfig: AuthConfig?,
        triggerLibrarySync: (AuthConfig, String, Boolean, List<Section>?) -> Unit
) {
    LaunchedEffect(activePlaybackQueue, syncState.phase, pendingLibrarySync, activeConfig, syncPausedForPlayback) {
        if (activePlaybackQueue != null) {
            val shouldPause =
                    syncState.phase == com.example.xtreamplayer.content.SyncPhase.FAST_START ||
                            syncState.phase == com.example.xtreamplayer.content.SyncPhase.BACKGROUND_FULL ||
                            syncState.phase == com.example.xtreamplayer.content.SyncPhase.ON_DEMAND_BOOST
            if (!syncPausedForPlayback && shouldPause) {
                progressiveSyncCoordinator?.pauseAllForPlayback()
                setSyncPausedForPlayback(true)
            }
            val job = librarySyncJob
            if (job?.isActive == true) {
                val fallbackRequest =
                        activeConfig?.let {
                            LibrarySyncRequest(
                                    config = it,
                                    reason = "Syncing library",
                                    force = false,
                                    sectionsToSync = null
                            )
                        }
                val request = lastLibrarySyncRequest ?: fallbackRequest
                if (request != null) {
                    setPendingLibrarySync(request)
                }
                job.cancel()
                setLibrarySyncJob(null)
                sectionSyncStates.clear()
            }
        } else {
            if (syncPausedForPlayback) {
                setSyncPausedForPlayback(false)
                progressiveSyncCoordinator?.resumeAfterPlayback()
            }
            val request = pendingLibrarySync
            if (request != null) {
                setPendingLibrarySync(null)
                triggerLibrarySync(
                        request.config,
                        "Resuming library sync",
                        request.force,
                        request.sectionsToSync
                )
            }
        }
    }
}

@Composable
private fun AuthLoadingScreen() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
                text = "XTREAM PLAYER",
                color = AppTheme.colors.textPrimary,
                fontSize = 26.sp,
                fontFamily = AppTheme.fontFamily,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
        )
    }
}

private fun isPlayableContent(item: ContentItem): Boolean {
    return item.contentType != ContentType.SERIES || !item.containerExtension.isNullOrBlank()
}

private fun playableContentItemsForQueue(
        items: List<ContentItem>,
        current: ContentItem
): List<ContentItem> {
    val playableItems = items.filter(::isPlayableContent).toMutableList()
    if (playableItems.none { isSameContentIdentity(it, current) }) {
        playableItems.add(current)
    }
    return playableItems
}

private fun isSameContentIdentity(first: ContentItem, second: ContentItem): Boolean {
    if (first.contentType != second.contentType) return false
    val firstStreamId = first.streamId?.takeUnless { it.isBlank() }
    val secondStreamId = second.streamId?.takeUnless { it.isBlank() }
    return if (firstStreamId != null && secondStreamId != null) {
        firstStreamId == secondStreamId
    } else {
        first.id == second.id
    }
}

private fun queueMediaIdFor(item: ContentItem): String {
    val stableId = item.streamId?.takeUnless { it.isBlank() } ?: item.id
    return "${item.contentType.name}:$stableId"
}

private fun buildPlaybackQueue(
        items: List<ContentItem>,
        current: ContentItem,
        authConfig: AuthConfig
): PlaybackQueue {
    val playableItems = playableContentItemsForQueue(items, current)
    val startIndex =
            playableItems.indexOfFirst { isSameContentIdentity(it, current) }.let { index ->
                if (index >= 0) index else 0
            }
    val fallbackUris = LinkedHashMap<String, List<Uri>>()
    val queueItems =
            playableItems.map { item ->
                val candidates =
                        StreamUrlBuilder.buildCandidates(
                                config = authConfig,
                                type = item.contentType,
                                streamId = item.streamId,
                                extension = item.containerExtension
                        )
                val uris = candidates.map(Uri::parse)
                PlaybackQueueItem(
                        mediaId = queueMediaIdFor(item),
                        title = item.title,
                        type = item.contentType,
                        uri = uris.first()
                )
                    .also { queueItem -> fallbackUris[queueItem.mediaId] = uris }
            }
    return PlaybackQueue(queueItems, startIndex, fallbackUris)
}

private fun buildLocalPlaybackQueue(items: List<LocalFileItem>, startIndex: Int): PlaybackQueue {
    if (items.isEmpty()) {
        return PlaybackQueue(emptyList(), 0)
    }
    val safeIndex = startIndex.coerceIn(0, items.lastIndex)
    val queueItems =
            items.map { item ->
                PlaybackQueueItem(
                        mediaId = localMediaIdForUri(item.uri),
                        title = item.displayName,
                        type = ContentType.MOVIES,
                        uri = item.uri
                )
            }
    return PlaybackQueue(queueItems, safeIndex)
}

private fun localMediaIdForUri(uri: Uri): String = "$LOCAL_MEDIA_ID_PREFIX$uri"

private fun isLocalMediaId(mediaId: String): Boolean = mediaId.startsWith(LOCAL_MEDIA_ID_PREFIX)

private fun collectUrisFromResult(data: Intent?): List<Uri> {
    if (data == null) return emptyList()
    val uris = mutableListOf<Uri>()
    data.data?.let { uris.add(it) }
    val clip = data.clipData
    if (clip != null) {
        for (i in 0 until clip.itemCount) {
            uris.add(clip.getItemAt(i).uri)
        }
    }
    return uris.distinct()
}

private fun resolveLocalFileName(context: Context, uri: Uri): String {
    val projection = arrayOf(OpenableColumns.DISPLAY_NAME)
    context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
        val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (nameIndex != -1 && cursor.moveToFirst()) {
            val name = cursor.getString(nameIndex)
            if (!name.isNullOrBlank()) {
                return name
            }
        }
    }
    return uri.lastPathSegment ?: "Local file"
}

private fun getVolumeDisplayName(context: Context, volumeName: String): String {
    val storageManager =
            context.getSystemService(Context.STORAGE_SERVICE) as?
                    android.os.storage.StorageManager
    storageManager?.storageVolumes?.forEach { volume ->
        val uuid = volume.uuid
        // Match by UUID or check if it's primary
        if (volumeName == "external_primary" && volume.isPrimary) {
            return volume.getDescription(context) ?: "Internal Storage"
        }
        if (uuid != null && volumeName.contains(uuid, ignoreCase = true)) {
            return volume.getDescription(context) ?: "External Storage"
        }
    }
    // Fallback display names
    return when {
        volumeName == "external" || volumeName == "external_primary" -> "Internal Storage"
        else -> "USB Storage"
    }
}

private fun scanMediaStoreMedia(context: Context): List<LocalFileItem> {
    val mediaFiles = mutableListOf<LocalFileItem>()
    val seenVideoIds = mutableSetOf<Long>()
    val seenAudioIds = mutableSetOf<Long>()

    // Get all volume names (includes USB drives on API 29+)
    val volumeNames =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.getExternalVolumeNames(context)
            } else {
                setOf("external")
            }

    // Query each volume for videos and audio
    for (volumeName in volumeNames) {
        val displayVolumeName = getVolumeDisplayName(context, volumeName)

        // Scan videos
        val videoCollection =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    MediaStore.Video.Media.getContentUri(volumeName)
                } else {
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                }
        val videoProjection =
                arrayOf(MediaStore.Video.Media._ID, MediaStore.Video.Media.DISPLAY_NAME)
        val videoSortOrder = "${MediaStore.Video.Media.DISPLAY_NAME} ASC"

        runCatching {
            context.contentResolver.query(
                            videoCollection,
                            videoProjection,
                            null,
                            null,
                            videoSortOrder
                    )
                    ?.use { cursor ->
                        val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                        val nameColumn =
                                cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                        while (cursor.moveToNext()) {
                            val id = cursor.getLong(idColumn)
                            if (id in seenVideoIds) continue
                            seenVideoIds.add(id)
                            val name = cursor.getString(nameColumn) ?: "Video"
                            val contentUri =
                                    android.content.ContentUris.withAppendedId(videoCollection, id)
                            mediaFiles.add(
                                    LocalFileItem(
                                            uri = contentUri,
                                            displayName = name,
                                            volumeName = displayVolumeName,
                                            mediaType = LocalMediaType.VIDEO
                                    )
                            )
                        }
                    }
        }.onFailure { error ->
            Timber.w(error, "Failed to query local video media for volume: $volumeName")
        }

        // Scan audio
        val audioCollection =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    MediaStore.Audio.Media.getContentUri(volumeName)
                } else {
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                }
        val audioProjection =
                arrayOf(MediaStore.Audio.Media._ID, MediaStore.Audio.Media.DISPLAY_NAME)
        val audioSortOrder = "${MediaStore.Audio.Media.DISPLAY_NAME} ASC"

        runCatching {
            context.contentResolver.query(
                            audioCollection,
                            audioProjection,
                            null,
                            null,
                            audioSortOrder
                    )
                    ?.use { cursor ->
                        val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                        val nameColumn =
                                cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                        while (cursor.moveToNext()) {
                            val id = cursor.getLong(idColumn)
                            if (id in seenAudioIds) continue
                            seenAudioIds.add(id)
                            val name = cursor.getString(nameColumn) ?: "Audio"
                            val contentUri =
                                    android.content.ContentUris.withAppendedId(audioCollection, id)
                            mediaFiles.add(
                                    LocalFileItem(
                                            uri = contentUri,
                                            displayName = name,
                                            volumeName = displayVolumeName,
                                            mediaType = LocalMediaType.AUDIO
                                    )
                            )
                        }
                    }
        }.onFailure { error ->
            Timber.w(error, "Failed to query local audio media for volume: $volumeName")
        }
    }

    // Sort by volume name first, then by display name
    return mediaFiles.sortedWith(compareBy({ it.volumeName }, { it.displayName }))
}

private fun hasStoragePermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        val hasVideo =
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) ==
                PackageManager.PERMISSION_GRANTED
        val hasAudio =
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        val hasSelectedMedia =
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            ) == PackageManager.PERMISSION_GRANTED
        hasVideo || hasAudio || hasSelectedMedia
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val hasVideo =
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) ==
                PackageManager.PERMISSION_GRANTED
        val hasAudio =
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        hasVideo || hasAudio
    } else {
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) ==
                PackageManager.PERMISSION_GRANTED
    }
}

private fun getRequiredMediaPermissions(): Array<String> {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        arrayOf(
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_AUDIO,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
        )
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(Manifest.permission.READ_MEDIA_VIDEO, Manifest.permission.READ_MEDIA_AUDIO)
    } else {
        arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }
}

private fun isLightTheme(colors: AppColors): Boolean {
    return colors.background.luminance() > 0.5f
}

private fun cardTitleColor(colors: AppColors): Color {
    return if (isLightTheme(colors)) Color.White else colors.textPrimary
}

private fun cardSubtitleColor(colors: AppColors): Color {
    return if (isLightTheme(colors)) Color.White.copy(alpha = 0.72f) else colors.textSecondary
}

private fun cardTextStripColor(colors: AppColors, textColor: Color): Color {
    val lightText = textColor.luminance() > 0.6f
    return if (lightText) {
        Color.Black.copy(alpha = if (isLightTheme(colors)) 0.28f else 0.22f)
    } else {
        Color.White.copy(alpha = if (isLightTheme(colors)) 0.35f else 0.16f)
    }
}

private fun guessMimeTypeForUri(uri: Uri): String? {
    val candidate = uri.toString().lowercase()
    return if (candidate.contains(".m3u8")) {
        MimeTypes.APPLICATION_M3U8
    } else {
        null
    }
}

private fun appVersionName(context: Context): String {
    return runCatching {
        val packageManager = context.packageManager
        val packageName = context.packageName
        val versionName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getPackageInfo(
                packageName,
                PackageManager.PackageInfoFlags.of(0)
            ).versionName
        } else {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(packageName, 0).versionName
        }
        versionName ?: "?"
    }.getOrDefault("?")
}

private fun isHevcDecodeSupported(): Boolean {
    return runCatching {
                val mediaCodecList =
                        android.media.MediaCodecList(
                                android.media.MediaCodecList.REGULAR_CODECS
                        )
                mediaCodecList.codecInfos.any { codecInfo ->
                    !codecInfo.isEncoder && codecInfo.supportedTypes.any { type ->
                        type.equals("video/hevc", ignoreCase = true) ||
                                type.equals("video/h265", ignoreCase = true)
                    }
                }
            }
            .getOrDefault(false)
}

private fun errorIndicatesHevc(error: PlaybackException): Boolean {
    val message = error.message?.lowercase().orEmpty()
    if (message.contains("video/hevc") || message.contains("hvc1") || message.contains("hev1")) {
        return true
    }
    var cause = error.cause
    while (cause != null) {
        val causeMessage = cause.message?.lowercase().orEmpty()
        if (causeMessage.contains("video/hevc") || causeMessage.contains("hvc1") || causeMessage.contains("hev1")) {
            return true
        }
        val className = cause::class.java.name
        if (className.contains("MediaCodecVideoDecoderException")) {
            return true
        }
        cause = cause.cause
    }
    return false
}

private fun isTransientPlaybackError(error: PlaybackException): Boolean {
    when (error.errorCode) {
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
        PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
        PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
        PlaybackException.ERROR_CODE_TIMEOUT -> return true
    }
    val message = error.message?.lowercase().orEmpty()
    if (
        message.contains("timed out") ||
            message.contains("connection reset") ||
            message.contains("network")
    ) {
        return true
    }
    var cause = error.cause
    while (cause != null) {
        if (cause is java.io.IOException) {
            return true
        }
        val className = cause::class.java.name
        if (className.contains("HttpDataSourceException")) {
            return true
        }
        cause = cause.cause
    }
    return false
}

private fun scaleTextSize(size: TextUnit, scale: Float): TextUnit {
    return if (scale == 1f) size else (size.value * scale).sp
}

private fun stableContentIdentity(item: ContentItem): String {
    return item.streamId.ifBlank { item.id }.ifBlank { item.id }
}

private fun stableContentKey(item: ContentItem): String {
    return "${item.contentType.name}:${stableContentIdentity(item)}"
}

private fun stableCategoryKey(item: CategoryItem): String {
    return "${item.type.name}:${item.id}"
}

private suspend fun requestFocusWithFrameRetries(
    requester: FocusRequester,
    frameRetries: Int = 2
): Boolean {
    val immediate = runCatching { requester.requestFocus() }.getOrDefault(false)
    if (immediate) return true
    repeat(frameRetries) {
        withFrameNanos {}
        if (runCatching { requester.requestFocus() }.getOrDefault(false)) {
            return true
        }
    }
    return false
}

private const val POSTER_ASPECT_RATIO = 2f / 3f
private const val LANDSCAPE_ASPECT_RATIO = 16f / 9f
private const val NAV_ANIM_DURATION_MS = 180
private const val LIVE_RECONNECT_MAX_ATTEMPTS = 3
private const val LIVE_RECONNECT_DELAY_MS = 1_000L
private const val PLAYBACK_PRIMARY_RETRY_MAX = 1
private const val PLAYBACK_PRIMARY_RETRY_DELAY_MS = 650L
private val seriesCardMetaLoadLimiter = Semaphore(permits = 2)
private val CONTENT_HORIZONTAL_PADDING = 104.dp
private val DETAIL_ROW_SPACING = 6.dp
private val DETAIL_SECTION_SPACING = 10.dp

@Composable
private fun rememberReflowColumns(
        baseColumns: Int,
        navLayoutExpanded: Boolean,
        spacing: Dp = 16.dp,
        horizontalPadding: Dp = CONTENT_HORIZONTAL_PADDING
): Int {
    if (baseColumns <= 1) return baseColumns
    val density = LocalDensity.current
    val spacingPx = with(density) { spacing.toPx() }
    val paddingPx = with(density) { horizontalPadding.toPx() }
    val fullWidthPx =
            LocalWindowInfo.current.containerSize.width.toFloat().minus(paddingPx).coerceAtLeast(1f)
    val navWidthPx = with(density) { NAV_WIDTH.toPx() }
    val baseWidthPx = (fullWidthPx - navWidthPx).coerceAtLeast(1f)
    val contentWidthPx = if (navLayoutExpanded) baseWidthPx else fullWidthPx
    val minCardWidthPx =
            (baseWidthPx - spacingPx * (baseColumns - 1)) / baseColumns.toFloat()
    if (minCardWidthPx <= 0f) return baseColumns
    val columns =
            kotlin.math.floor((contentWidthPx + spacingPx) / (minCardWidthPx + spacingPx))
                    .toInt()
    return columns.coerceAtLeast(baseColumns)
}


@Composable
private fun FavoriteIndicator(modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(10.dp)
    val colors = AppTheme.colors
    val context = LocalContext.current
    Box(
            modifier =
                    modifier.size(22.dp)
                            .background(colors.overlayStrong, shape)
                            .border(1.dp, Color(0xFFEF5350), shape)
    ) {
        Icon(
                painter = painterResource(R.drawable.ic_favorite),
                contentDescription = "Favorite",
                tint = Color(0xFFEF5350),
                modifier = Modifier.align(Alignment.Center).size(14.dp)
        )
    }
}

@Composable
private fun LibrarySyncBanner(progress: Float, itemsIndexed: Int, section: Section) {
    val sectionName = when (section) {
        Section.MOVIES -> "Movies"
        Section.SERIES -> "Series"
        Section.LIVE -> "Live"
        else -> "Content"
    }

    Column(
            modifier =
                    Modifier.fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 8.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(AppTheme.colors.surfaceMuted)
                            .border(1.dp, AppTheme.colors.panelBorder, RoundedCornerShape(14.dp))
                            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Text(
                text = if (itemsIndexed > 0) "Syncing $sectionName library · $itemsIndexed items" else "Syncing $sectionName library...",
                color = AppTheme.colors.textPrimary,
                fontSize = 13.sp,
                fontFamily = AppTheme.fontFamily,
                letterSpacing = 0.3.sp
        )
        Spacer(modifier = Modifier.height(8.dp))
        LinearProgressIndicator(
                progress = { progress.coerceIn(0.03f, 1f) },
                color = AppTheme.colors.accentAlt,
                trackColor = AppTheme.colors.surfaceAlt,
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50))
        )
    }
}

private fun formatPlaybackTime(timeMs: Long): String {
    val totalSeconds = (timeMs / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)
    }
}

@Composable
private fun HomeHubScreen(onSelect: (HomeDestination) -> Unit, onOpenSettings: () -> Unit) {
    val focusRequesters = remember { listOf(FocusRequester(), FocusRequester(), FocusRequester()) }
    // Focus is managed by user navigation - no auto-focus on screen load
    Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 32.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.Center
    ) {
        Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            HomeCard(
                    label = "LIVE",
                    description = "Channels, now playing",
                    iconRes = R.drawable.ic_category_live,
                    brush =
                            Brush.linearGradient(
                                    colors = listOf(Color(0xFF1DD3B0), Color(0xFF0D6871))
                            ),
                    focusRequester = focusRequesters[0],
                    onActivate = { onSelect(HomeDestination.LIVE) }
            )
            HomeCard(
                    label = "MOVIES",
                    description = "Film library",
                    iconRes = R.drawable.ic_category_movies,
                    brush =
                            Brush.linearGradient(
                                    colors = listOf(Color(0xFFFFB347), Color(0xFF8A2B2B))
                            ),
                    focusRequester = focusRequesters[1],
                    onActivate = { onSelect(HomeDestination.MOVIES) }
            )
            HomeCard(
                    label = "SERIES",
                    description = "Box sets and episodes",
                    iconRes = R.drawable.ic_category_series,
                    brush =
                            Brush.linearGradient(
                                    colors = listOf(Color(0xFF8C7BFF), Color(0xFF2D296D))
                            ),
                    focusRequester = focusRequesters[2],
                    onActivate = { onSelect(HomeDestination.SERIES) }
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TopBarButton(label = "SETTINGS", onActivate = onOpenSettings)
        }
    }
}

@Composable
private fun RowScope.HomeCard(
        label: String,
        description: String,
        iconRes: Int,
        brush: Brush,
        focusRequester: FocusRequester,
        onActivate: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val shape = RoundedCornerShape(20.dp)
    val borderColor = if (isFocused) AppTheme.colors.focus else AppTheme.colors.borderStrong
    val backgroundBrush =
            if (isFocused) {
                brush
            } else {
                Brush.linearGradient(colors = listOf(AppTheme.colors.surfaceMuted, AppTheme.colors.surfaceMuted))
            }
    Box(
            modifier =
                    Modifier.weight(1f)
                            .height(220.dp)
                            .focusRequester(focusRequester)
                            .focusable(interactionSource = interactionSource)
                            .onKeyEvent {
                                if (it.type != KeyEventType.KeyDown) {
                                    false
                                } else if (it.key == Key.Enter ||
                                                it.key == Key.NumPadEnter ||
                                                it.key == Key.DirectionCenter
                                ) {
                                    onActivate()
                                    true
                                } else {
                                    false
                                }
                            }
                            .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    onClick = onActivate
                            )
                            .clip(shape)
                            .background(backgroundBrush)
                            .border(1.dp, borderColor, shape)
                            .padding(22.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                    modifier =
                            Modifier.size(56.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                            if (isFocused) AppTheme.colors.textPrimary.copy(alpha = 0.13f) else AppTheme.colors.surfaceAlt
                                    )
            ) {
                Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        tint =
                                if (isFocused) AppTheme.colors.textOnAccent
                                else AppTheme.colors.textPrimary,
                        modifier = Modifier.align(Alignment.Center).size(28.dp)
                )
            }
            Text(
                    text = label,
                    color =
                            if (isFocused) AppTheme.colors.textOnAccent
                            else AppTheme.colors.textPrimary,
                    fontSize = 22.sp,
                    fontFamily = AppTheme.fontFamily,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp
            )
            Text(
                    text = description,
                    color = AppTheme.colors.textSecondary,
                    fontSize = 13.sp,
                    fontFamily = AppTheme.fontFamily,
                    letterSpacing = 0.4.sp
            )
        }
    }
}

private enum class BrowserPrimaryTab {
    ALL,
    FAVORITES,
    HISTORY,
    CATEGORY
}

@Composable
private fun ContentBrowserScreen(
        contentType: ContentType,
        contentRepository: ContentRepository,
        favoritesRepository: FavoritesRepository,
        historyEntries: List<HistoryEntry>,
        favoriteContentEntries: List<FavoriteContentEntry>,
        favoriteContentKeys: Set<String>,
        authConfig: AuthConfig,
        resumeFocusId: String?,
        resumeFocusRequester: FocusRequester,
        onItemFocused: (ContentItem) -> Unit,
        onPlay: (ContentItem, List<ContentItem>) -> Unit,
        onToggleFavorite: (ContentItem) -> Unit
) {
    var primaryTab by remember { mutableStateOf(BrowserPrimaryTab.ALL) }
    var selectedCategory by remember { mutableStateOf<CategoryItem?>(null) }
    var selectedSeries by remember { mutableStateOf<ContentItem?>(null) }
    val searchState = rememberDebouncedSearchState(key = contentType to authConfig)
    var categories by remember { mutableStateOf<List<CategoryItem>>(emptyList()) }
    var isLoadingCategories by remember { mutableStateOf(true) }
    var categoriesError by remember { mutableStateOf<String?>(null) }
    val searchFocusRequester = remember { FocusRequester() }
    val primaryFocusRequester = remember { FocusRequester() }
    val secondaryFocusRequester = remember { FocusRequester() }
    val previewFocusRequester = remember { FocusRequester() }

    LaunchedEffect(contentType, authConfig) {
        primaryTab = BrowserPrimaryTab.ALL
        selectedCategory = null
        selectedSeries = null
    }

    LaunchedEffect(contentType, authConfig) {
        isLoadingCategories = true
        categoriesError = null
        runCatching { contentRepository.loadCategories(contentType, authConfig) }
                .onSuccess { categories = it }
                .onFailure { categoriesError = it.message ?: "Failed to load categories" }
        isLoadingCategories = false
    }

    LaunchedEffect(primaryTab) {
        if (primaryTab != BrowserPrimaryTab.CATEGORY) {
            selectedCategory = null
            selectedSeries = null
        }
    }

    val section =
            when (contentType) {
                ContentType.LIVE -> Section.LIVE
                ContentType.MOVIES -> Section.MOVIES
                ContentType.SERIES -> Section.SERIES
            }

    val isFavorite: (ContentItem) -> Boolean = { item ->
        favoritesRepository.isContentFavorite(favoriteContentKeys, authConfig, item)
    }

    val favoriteItems =
            remember(favoriteContentEntries, authConfig, contentType) {
                favoriteContentEntries
                        .filter { favoritesRepository.isKeyForConfig(it.key, authConfig) }
                        .map { it.item }
                        .filter { it.contentType == contentType }
                        .distinctBy { "${it.contentType.name}:${it.id}" }
            }

    val historyItems =
            remember(historyEntries, authConfig, contentType) {
                historyEntries
                        .filter { favoritesRepository.isKeyForConfig(it.key, authConfig) }
                        .map { it.item }
                        .filter { it.contentType == contentType }
            }

    val normalizedQuery = searchState.debouncedQuery
    val showSearch = normalizedQuery.isNotBlank()

    val allPagerFlow =
            remember(section, authConfig, normalizedQuery) {
                if (showSearch) {
                    contentRepository.searchPager(section, normalizedQuery, authConfig).flow
                } else {
                    contentRepository.pager(section, authConfig).flow
                }
            }
    val categoryPagerFlow =
            remember(selectedCategory?.id, contentType, authConfig, normalizedQuery) {
                val category = selectedCategory
                if (category == null) {
                    null
                } else if (showSearch) {
                    contentRepository.categorySearchPager(
                                    contentType,
                                    category.id,
                                    normalizedQuery,
                                    authConfig
                            )
                            .flow
                } else {
                    contentRepository.categoryPager(contentType, category.id, authConfig).flow
                }
            }
    val seriesPagerFlow =
            remember(selectedSeries?.streamId, authConfig) {
                val series = selectedSeries
                if (series == null) null
                else contentRepository.seriesPager(series.streamId, authConfig).flow
            }

    val allLazyItems =
            if (primaryTab == BrowserPrimaryTab.ALL && selectedSeries == null) {
                allPagerFlow.collectAsLazyPagingItems()
            } else {
                null
            }
    val categoryLazyItems =
            if (primaryTab == BrowserPrimaryTab.CATEGORY &&
                            selectedCategory != null &&
                            selectedSeries == null
            ) {
                categoryPagerFlow?.collectAsLazyPagingItems()
            } else {
                null
            }
    val seriesLazyItems =
            if (selectedSeries != null) {
                seriesPagerFlow?.collectAsLazyPagingItems()
            } else {
                null
            }

    val filteredFavoritesState = remember { mutableStateOf<List<ContentItem>>(emptyList()) }
    LaunchedEffect(favoriteItems, normalizedQuery) {
        filteredFavoritesState.value =
                if (normalizedQuery.isBlank()) {
                    favoriteItems
                } else {
                    withContext(Dispatchers.Default) {
                        favoriteItems.filter {
                            SearchNormalizer.matchesTitle(it.title, normalizedQuery)
                        }
                    }
                }
    }
    val filteredFavorites = filteredFavoritesState.value

    val filteredHistoryState = remember { mutableStateOf<List<ContentItem>>(emptyList()) }
    LaunchedEffect(historyItems, normalizedQuery) {
        filteredHistoryState.value =
                if (normalizedQuery.isBlank()) {
                    historyItems
                } else {
                    withContext(Dispatchers.Default) {
                        historyItems.filter {
                            SearchNormalizer.matchesTitle(it.title, normalizedQuery)
                        }
                    }
                }
    }
    val filteredHistory = filteredHistoryState.value

    val currentPreviewItem = remember { mutableStateOf<ContentItem?>(null) }
    val previewQueueItems =
            when {
                selectedSeries != null -> seriesLazyItems?.itemSnapshotList?.items.orEmpty()
                primaryTab == BrowserPrimaryTab.FAVORITES -> filteredFavorites
                primaryTab == BrowserPrimaryTab.HISTORY -> filteredHistory
                primaryTab == BrowserPrimaryTab.CATEGORY ->
                        categoryLazyItems?.itemSnapshotList?.items.orEmpty()
                else -> allLazyItems?.itemSnapshotList?.items.orEmpty()
            }

    Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PrimarySidebar(
                contentType = contentType,
                searchQuery = searchState.query,
                onSearchChange = { searchState.query = it },
                onSearch = { searchState.performSearch() },
                searchFocusRequester = searchFocusRequester,
                primaryFocusRequester = primaryFocusRequester,
                onMoveDownFromSearch = { primaryFocusRequester.requestFocus() },
                primaryTab = primaryTab,
                onPrimarySelected = { selected ->
                    primaryTab = selected
                    selectedSeries = null
                    selectedCategory = null
                    // Focus stays on tab - user navigates right to content manually
                },
                categories = categories,
                isLoadingCategories = isLoadingCategories,
                categoriesError = categoriesError,
                selectedCategory = selectedCategory,
                onCategorySelected = { category ->
                    primaryTab = BrowserPrimaryTab.CATEGORY
                    selectedSeries = null
                    selectedCategory = category
                    // Focus stays on category tab - user navigates right to content manually
                }
        )

        SecondarySidebar(
                contentType = contentType,
                primaryTab = primaryTab,
                selectedCategory = selectedCategory,
                selectedSeries = selectedSeries,
                onSeriesSelected = { selectedSeries = it },
                favorites = filteredFavorites,
                history = filteredHistory,
                allItems = allLazyItems,
                categoryItems = categoryLazyItems,
                seriesItems = seriesLazyItems,
                onPlay = onPlay,
                onToggleFavorite = onToggleFavorite,
                onItemFocused = { item ->
                    currentPreviewItem.value = item
                    onItemFocused(item)
                },
                isFavorite = isFavorite,
                focusRequester = secondaryFocusRequester,
                resumeFocusId = resumeFocusId,
                resumeFocusRequester = resumeFocusRequester,
                onMoveLeft = { primaryFocusRequester.requestFocus() },
                onMoveRight = { previewFocusRequester.requestFocus() }
        )

        PreviewPanel(
                contentType = contentType,
                selectedSeries = selectedSeries,
                item = currentPreviewItem.value,
                queueItems = previewQueueItems,
                focusRequester = previewFocusRequester,
                onPlay = onPlay,
                onMoveLeft = { secondaryFocusRequester.requestFocus() }
        )
    }
}

@Composable
private fun PrimarySidebar(
        contentType: ContentType,
        searchQuery: String,
        onSearchChange: (String) -> Unit,
        onSearch: () -> Unit,
        searchFocusRequester: FocusRequester,
        primaryFocusRequester: FocusRequester,
        onMoveDownFromSearch: () -> Unit,
        primaryTab: BrowserPrimaryTab,
        onPrimarySelected: (BrowserPrimaryTab) -> Unit,
        categories: List<CategoryItem>,
        isLoadingCategories: Boolean,
        categoriesError: String?,
        selectedCategory: CategoryItem?,
        onCategorySelected: (CategoryItem) -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
            modifier =
                    Modifier.width(260.dp)
                            .fillMaxHeight()
                            .clip(shape)
                            .background(AppTheme.colors.panelBackground)
                            .border(1.dp, AppTheme.colors.panelBorder, shape)
                            .padding(16.dp)
    ) {
        SearchInput(
                query = searchQuery,
                onQueryChange = onSearchChange,
                placeholder = "Search ${contentType.label.lowercase()}...",
                focusRequester = searchFocusRequester,
                modifier = Modifier.fillMaxWidth(),
                onMoveDown = onMoveDownFromSearch,
                onSearch = onSearch
        )
        Spacer(modifier = Modifier.height(16.dp))
        SidebarLabel(text = "BROWSE")
        Spacer(modifier = Modifier.height(8.dp))
        SidebarItem(
                label = "All",
                selected = primaryTab == BrowserPrimaryTab.ALL,
                focusRequester = primaryFocusRequester,
                onActivate = { onPrimarySelected(BrowserPrimaryTab.ALL) }
        )
        SidebarItem(
                label = "Favorites",
                selected = primaryTab == BrowserPrimaryTab.FAVORITES,
                focusRequester = null,
                onActivate = { onPrimarySelected(BrowserPrimaryTab.FAVORITES) }
        )
        SidebarItem(
                label = "Channels History",
                selected = primaryTab == BrowserPrimaryTab.HISTORY,
                focusRequester = null,
                onActivate = { onPrimarySelected(BrowserPrimaryTab.HISTORY) }
        )
        Spacer(modifier = Modifier.height(16.dp))
        SidebarLabel(text = "CATEGORIES")
        Spacer(modifier = Modifier.height(8.dp))
        if (isLoadingCategories) {
            Text(
                    text = "Loading categories...",
                    color = AppTheme.colors.textSecondary,
                    fontSize = 12.sp,
                    fontFamily = AppTheme.fontFamily
            )
        } else if (categoriesError != null) {
            Text(
                    text = categoriesError,
                    color = AppTheme.colors.error,
                    fontSize = 12.sp,
                    fontFamily = AppTheme.fontFamily
            )
        } else {
            val scrollState = rememberScrollState()
            Column(
                    modifier = Modifier.fillMaxHeight().verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { category ->
                    SidebarItem(
                            label = category.name,
                            selected = selectedCategory?.id == category.id,
                            focusRequester = null,
                            onActivate = { onCategorySelected(category) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SecondarySidebar(
        contentType: ContentType,
        primaryTab: BrowserPrimaryTab,
        selectedCategory: CategoryItem?,
        selectedSeries: ContentItem?,
        onSeriesSelected: (ContentItem) -> Unit,
        favorites: List<ContentItem>,
        history: List<ContentItem>,
        allItems: androidx.paging.compose.LazyPagingItems<ContentItem>?,
        categoryItems: androidx.paging.compose.LazyPagingItems<ContentItem>?,
        seriesItems: androidx.paging.compose.LazyPagingItems<ContentItem>?,
        onPlay: (ContentItem, List<ContentItem>) -> Unit,
        onToggleFavorite: (ContentItem) -> Unit,
        onItemFocused: (ContentItem) -> Unit,
        isFavorite: (ContentItem) -> Boolean,
        focusRequester: FocusRequester,
        resumeFocusId: String?,
        resumeFocusRequester: FocusRequester,
        onMoveLeft: () -> Unit,
        onMoveRight: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    val listTitle =
            when {
                selectedSeries != null -> "Episodes"
                primaryTab == BrowserPrimaryTab.FAVORITES -> "Favorites"
                primaryTab == BrowserPrimaryTab.HISTORY -> "Recently Played"
                primaryTab == BrowserPrimaryTab.CATEGORY -> selectedCategory?.name ?: "Category"
                else -> "All ${contentType.label}"
            }
    Column(
            modifier =
                    Modifier.width(320.dp)
                            .fillMaxHeight()
                            .clip(shape)
                            .background(AppTheme.colors.surfaceMuted)
                            .border(1.dp, AppTheme.colors.panelBorder, shape)
                            .padding(16.dp)
    ) {
        Text(
                text = listTitle,
                color = AppTheme.colors.textPrimary,
                fontSize = 16.sp,
                fontFamily = AppTheme.fontFamily,
                fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(12.dp))
        when {
            selectedSeries != null && seriesItems != null -> {
                PagedContentList(
                        lazyItems = seriesItems,
                        focusRequester = focusRequester,
                        resumeFocusId = resumeFocusId,
                        resumeFocusRequester = resumeFocusRequester,
                        isFavorite = isFavorite,
                        onItemFocused = onItemFocused,
                        onActivate = { item -> onPlay(item, seriesItems.itemSnapshotList.items) },
                        onToggleFavorite = onToggleFavorite,
                        onMoveLeft = onMoveLeft,
                        onMoveRight = onMoveRight,
                        emptyLabel = "No episodes yet"
                )
            }
            primaryTab == BrowserPrimaryTab.FAVORITES -> {
                StaticContentList(
                        items = favorites,
                        focusRequester = focusRequester,
                        resumeFocusId = resumeFocusId,
                        resumeFocusRequester = resumeFocusRequester,
                        isFavorite = isFavorite,
                        onItemFocused = onItemFocused,
                        onActivate = { item ->
                            if (contentType == ContentType.SERIES &&
                                            item.containerExtension.isNullOrBlank()
                            ) {
                                onSeriesSelected(item)
                            } else {
                                onPlay(item, favorites)
                            }
                        },
                        onToggleFavorite = onToggleFavorite,
                        onMoveLeft = onMoveLeft,
                        onMoveRight = onMoveRight,
                        emptyLabel = "No favorites yet"
                )
            }
            primaryTab == BrowserPrimaryTab.HISTORY -> {
                StaticContentList(
                        items = history,
                        focusRequester = focusRequester,
                        resumeFocusId = resumeFocusId,
                        resumeFocusRequester = resumeFocusRequester,
                        isFavorite = isFavorite,
                        onItemFocused = onItemFocused,
                        onActivate = { item ->
                            if (contentType == ContentType.SERIES &&
                                            item.containerExtension.isNullOrBlank()
                            ) {
                                onSeriesSelected(item)
                            } else {
                                onPlay(item, history)
                            }
                        },
                        onToggleFavorite = onToggleFavorite,
                        onMoveLeft = onMoveLeft,
                        onMoveRight = onMoveRight,
                        emptyLabel = "No recent activity"
                )
            }
            primaryTab == BrowserPrimaryTab.CATEGORY && categoryItems != null -> {
                PagedContentList(
                        lazyItems = categoryItems,
                        focusRequester = focusRequester,
                        resumeFocusId = resumeFocusId,
                        resumeFocusRequester = resumeFocusRequester,
                        isFavorite = isFavorite,
                        onItemFocused = onItemFocused,
                        onActivate = { item ->
                            if (contentType == ContentType.SERIES &&
                                            item.containerExtension.isNullOrBlank()
                            ) {
                                onSeriesSelected(item)
                            } else {
                                onPlay(item, categoryItems.itemSnapshotList.items)
                            }
                        },
                        onToggleFavorite = onToggleFavorite,
                        onMoveLeft = onMoveLeft,
                        onMoveRight = onMoveRight,
                        emptyLabel = "No content yet"
                )
            }
            primaryTab == BrowserPrimaryTab.CATEGORY && categoryItems == null -> {
                Text(
                        text = "Select a category",
                        color = AppTheme.colors.textSecondary,
                        fontSize = 13.sp,
                        fontFamily = AppTheme.fontFamily
                )
            }
            else -> {
                if (allItems == null) {
                    Text(
                            text = "Select a tab to browse",
                            color = AppTheme.colors.textSecondary,
                            fontSize = 13.sp,
                            fontFamily = AppTheme.fontFamily
                    )
                } else {
                    PagedContentList(
                            lazyItems = allItems,
                            focusRequester = focusRequester,
                            resumeFocusId = resumeFocusId,
                            resumeFocusRequester = resumeFocusRequester,
                            isFavorite = isFavorite,
                            onItemFocused = onItemFocused,
                            onActivate = { item ->
                                if (contentType == ContentType.SERIES &&
                                                item.containerExtension.isNullOrBlank()
                                ) {
                                    onSeriesSelected(item)
                                } else {
                                    onPlay(item, allItems.itemSnapshotList.items)
                                }
                            },
                            onToggleFavorite = onToggleFavorite,
                            onMoveLeft = onMoveLeft,
                            onMoveRight = onMoveRight,
                            emptyLabel = "No content yet"
                    )
                }
            }
        }
    }
}

@Composable
private fun RowScope.PreviewPanel(
        contentType: ContentType,
        selectedSeries: ContentItem?,
        item: ContentItem?,
        queueItems: List<ContentItem>,
        focusRequester: FocusRequester,
        onPlay: (ContentItem, List<ContentItem>) -> Unit,
        onMoveLeft: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    val previewItem = item ?: selectedSeries
    Box(
            modifier =
                    Modifier.fillMaxHeight()
                            .weight(1f)
                            .clip(shape)
                            .background(AppTheme.colors.surfaceMuted)
                            .border(1.dp, AppTheme.colors.panelBorder, shape)
                            .padding(20.dp)
                            .focusRequester(focusRequester)
                            .focusable()
                            .onKeyEvent {
                                if (it.type == KeyEventType.KeyDown && it.key == Key.DirectionLeft
                                ) {
                                    onMoveLeft()
                                    true
                                } else {
                                    false
                                }
                            }
    ) {
        if (previewItem == null) {
            Text(
                    text = "Select a ${contentType.label.lowercase()} to preview",
                    color = AppTheme.colors.textSecondary,
                    fontSize = 14.sp,
                    fontFamily = AppTheme.fontFamily
            )
        } else {
            Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val context = LocalContext.current
                val imageRequest =
                        remember(previewItem.imageUrl) {
                            buildTvImageRequest(
                                context = context,
                                imageUrl = previewItem.imageUrl,
                                targetSizePx = 600
                            )
                        }
                if (imageRequest != null) {
                    AsyncImage(
                            model = imageRequest,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            filterQuality = FilterQuality.Low,
                            modifier =
                                    Modifier.fillMaxWidth()
                                            .height(220.dp)
                                            .clip(RoundedCornerShape(14.dp))
                    )
                } else {
                    Box(
                            modifier =
                                    Modifier.fillMaxWidth()
                                            .height(220.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(AppTheme.colors.surfaceAlt)
                    )
                }
                Text(
                        text = previewItem.title,
                        color = AppTheme.colors.textPrimary,
                        fontSize = 20.sp,
                        fontFamily = AppTheme.fontFamily,
                        fontWeight = FontWeight.SemiBold
                )
                Text(
                        text = previewItem.subtitle,
                        color = AppTheme.colors.textSecondary,
                        fontSize = 13.sp,
                        fontFamily = AppTheme.fontFamily
                )
                Spacer(modifier = Modifier.height(8.dp))
                val canPlay =
                        previewItem.contentType != ContentType.SERIES ||
                                !previewItem.containerExtension.isNullOrBlank()
                if (canPlay) {
                    val playbackItems =
                            if (queueItems.isEmpty()) {
                                listOf(previewItem)
                            } else {
                                queueItems
                            }
                    TopBarButton(
                            label = "PLAY",
                            onActivate = { onPlay(previewItem, playbackItems) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FullscreenSeriesDetailsDialog(
        onDismissRequest: () -> Unit,
        content: @Composable () -> Unit
) {
    AppDialog(
            onDismissRequest = onDismissRequest,
            properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
                modifier = Modifier.fillMaxSize().background(AppTheme.colors.surface)
        ) {
            content()
        }
    }
}

@Composable
private fun MovieInfoDialog(
        item: ContentItem,
        info: MovieInfo?,
        playbackVideoTrackLabel: String?,
        playbackAudioTrackLabel: String?,
        queueItems: List<ContentItem>,
        isFavorite: Boolean,
        onToggleFavorite: (ContentItem) -> Unit,
        onPlay: (ContentItem, List<ContentItem>) -> Unit,
        onPlayWithPosition: (ContentItem, List<ContentItem>, Long?) -> Unit,
        resumePositionMs: Long?,
        showClearContinueWatching: Boolean,
        onClearContinueWatching: (() -> Unit)?,
        onDismiss: () -> Unit
) {
    BackHandler(enabled = true) { onDismiss() }
    AppDialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val colors = AppTheme.colors
        val releaseLabel = formatReleaseYear(info?.releaseDate, info?.year)
        val playFocusRequester = remember { FocusRequester() }
        val clearFocusRequester = remember { FocusRequester() }
        val appScale = LocalAppScale.current
        val baseDensity = LocalAppBaseDensity.current ?: LocalDensity.current
        val movieDetailsScale = remember(appScale.uiScale) {
            (1.05f * (1f + (appScale.uiScale - 1f) * 0.5f)).coerceIn(0.9f, 1.25f)
        }
        val movieDetailsDensity = remember(movieDetailsScale, baseDensity, appScale.fontScale) {
            Density(
                density = baseDensity.density * movieDetailsScale,
                fontScale = baseDensity.fontScale * movieDetailsScale * appScale.fontScale
            )
        }
        var showPlotDialog by remember { mutableStateOf(false) }
        var plotOverflow by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { playFocusRequester.requestFocus() }
        Box(
                modifier =
                        Modifier.fillMaxSize()
                                .background(colors.surface)
                                .padding(28.dp)
        ) {
            Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                            text = item.title,
                            color = colors.textPrimary,
                            fontSize = 22.sp,
                            fontFamily = AppTheme.fontFamily,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                    )
                    TopBarButton(label = "CLOSE", onActivate = onDismiss)
                }

                Row(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    val context = LocalContext.current
                    val imageRequest =
                            remember(item.imageUrl) {
                                buildTvImageRequest(
                                    context = context,
                                    imageUrl = item.imageUrl,
                                    targetSizePx = 600
                                )
                            }
                    if (imageRequest != null) {
                        AsyncImage(
                                model = imageRequest,
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                filterQuality = FilterQuality.Low,
                                modifier =
                                        Modifier.width(220.dp)
                                                .aspectRatio(2f / 3f)
                                                .clip(RoundedCornerShape(14.dp))
                        )
                    } else {
                        Box(
                                modifier =
                                        Modifier.width(220.dp)
                                                .aspectRatio(2f / 3f)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(colors.surfaceAlt)
                        )
                    }

                    CompositionLocalProvider(LocalDensity provides movieDetailsDensity) {
                        Column(
                                modifier = Modifier.fillMaxHeight().weight(1f)
                        ) {
                            val description =
                                    info?.description?.takeIf { it.isNotBlank() }
                                            ?: "No description available."
                            val showReadMore = plotOverflow
                            val readMoreInteraction = remember { MutableInteractionSource() }
                            val isReadMoreFocused by readMoreInteraction.collectIsFocusedAsState()
                            val readMoreFocusRequester = remember { FocusRequester() }

                            Column(verticalArrangement = Arrangement.spacedBy(DETAIL_ROW_SPACING)) {
                                MovieInfoRow(label = "Directed By:", value = info?.director)
                                MovieInfoRow(label = "Release Date:", value = releaseLabel)
                                MovieInfoRow(
                                        label = "Duration:",
                                        value = formatDuration(info?.duration)
                                )
                                MovieInfoRow(label = "Genre:", value = info?.genre)
                                MovieInfoRow(label = "Cast:", value = info?.cast, valueMaxLines = 2)
                                val ratingValue = ratingToStars(info?.rating)
                                if (ratingValue != null) {
                                    RatingStarsRow(label = "Rating:", rating = ratingValue)
                                } else {
                                    MovieInfoRow(label = "Rating:", value = null)
                                }
                                Spacer(modifier = Modifier.height(DETAIL_SECTION_SPACING))

                                if (showReadMore) {
                                    Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.Bottom,
                                            modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                                text = description,
                                                color = colors.textPrimary,
                                                fontSize = 13.sp,
                                                fontFamily = AppTheme.fontFamily,
                                                lineHeight = 18.sp,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis,
                                                onTextLayout = { plotOverflow = it.hasVisualOverflow },
                                                modifier = Modifier.weight(1f)
                                        )
                                        Box(
                                                modifier =
                                                        Modifier.focusRequester(readMoreFocusRequester)
                                                                .focusable(interactionSource = readMoreInteraction)
                                                                .onKeyEvent {
                                                                    if (it.type != KeyEventType.KeyDown) {
                                                                        false
                                                                    } else if (it.key == Key.Enter ||
                                                                                    it.key == Key.NumPadEnter ||
                                                                                    it.key == Key.DirectionCenter
                                                                    ) {
                                                                        showPlotDialog = true
                                                                        true
                                                                    } else {
                                                                        false
                                                                    }
                                                                }
                                                                .clip(RoundedCornerShape(6.dp))
                                                                .then(
                                                                        if (isReadMoreFocused) {
                                                                            Modifier.border(1.dp, colors.focus, RoundedCornerShape(6.dp))
                                                                        } else {
                                                                            Modifier
                                                                        }
                                                                )
                                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                                                .clickable(
                                                                        interactionSource = readMoreInteraction,
                                                                        indication = null
                                                                ) { showPlotDialog = true }
                                        ) {
                                            Text(
                                                    text = "Read more",
                                                    color = colors.accent,
                                                    fontSize = 12.sp,
                                                    fontFamily = AppTheme.fontFamily,
                                                    fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                } else {
                                    Text(
                                            text = description,
                                            color = colors.textPrimary,
                                            fontSize = 13.sp,
                                            fontFamily = AppTheme.fontFamily,
                                            lineHeight = 18.sp,
                                            maxLines = 4,
                                            overflow = TextOverflow.Ellipsis,
                                            onTextLayout = { plotOverflow = it.hasVisualOverflow }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(DETAIL_SECTION_SPACING))

                            Column(verticalArrangement = Arrangement.spacedBy(DETAIL_ROW_SPACING)) {
                                Row(
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val isResume = resumePositionMs != null && resumePositionMs > 0
                                    FocusableButton(
                                            onClick = {
                                                if (isResume) {
                                                    onPlayWithPosition(item, queueItems, resumePositionMs)
                                                } else {
                                                    onPlay(item, queueItems)
                                                }
                                            },
                                            modifier = Modifier.width(180.dp).focusRequester(playFocusRequester),
                                            colors =
                                                    ButtonDefaults.buttonColors(
                                                            containerColor = colors.accent,
                                                            contentColor = colors.textOnAccent
                                                    )
                                    ) {
                                        Text(
                                                text = if (isResume) "Resume Playing" else "Play",
                                                fontSize = 14.sp,
                                                fontFamily = AppTheme.fontFamily,
                                                fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    FocusableButton(
                                            onClick = { onToggleFavorite(item) },
                                            modifier = Modifier.size(48.dp),
                                            contentPadding = PaddingValues(0.dp),
                                            colors =
                                                    ButtonDefaults.buttonColors(
                                                            containerColor = colors.surfaceAlt,
                                                            contentColor = colors.textPrimary
                                                    )
                                    ) {
                                        Icon(
                                                imageVector =
                                                        if (isFavorite) {
                                                            Icons.Filled.Favorite
                                                        } else {
                                                            Icons.Outlined.FavoriteBorder
                                                        },
                                                contentDescription = "Favorite",
                                                tint = if (isFavorite) Color(0xFFEF5350) else colors.textPrimary,
                                                modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    if (showClearContinueWatching && onClearContinueWatching != null) {
                                        FocusableButton(
                                                onClick = onClearContinueWatching,
                                                modifier = Modifier.height(48.dp).focusRequester(clearFocusRequester),
                                                colors =
                                                        ButtonDefaults.buttonColors(
                                                                containerColor = colors.surfaceAlt,
                                                                contentColor = colors.textPrimary
                                                        )
                                        ) {
                                            Text(
                                                    text = "Clear from list",
                                                    fontSize = 11.sp,
                                                    fontFamily = AppTheme.fontFamily,
                                                    fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                            text =
                                                    "Video: ${
                                                        formatVideoSummary(
                                                            info = info,
                                                            title = item.title,
                                                            playbackVideoTrackLabel = playbackVideoTrackLabel
                                                        )
                                                    }",
                                            color = colors.textSecondary,
                                            fontSize = 9.sp,
                                            fontFamily = AppTheme.fontFamily,
                                            lineHeight = 13.sp
                                    )
                                    Text(
                                            text =
                                                    "Audio: ${
                                                        formatAudioSummary(
                                                            info = info,
                                                            playbackAudioTrackLabel = playbackAudioTrackLabel
                                                        )
                                                    }",
                                            color = colors.textSecondary,
                                            fontSize = 9.sp,
                                            fontFamily = AppTheme.fontFamily,
                                            lineHeight = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showPlotDialog) {
            val description =
                    info?.description?.takeIf { it.isNotBlank() }
                            ?: "No description available."
            PlotDialog(
                    title = item.title,
                    plot = description,
                    onDismiss = { showPlotDialog = false }
            )
        }
    }
}

@Composable
private fun MovieInfoRow(
        label: String,
        value: String?,
        valueMaxLines: Int = Int.MAX_VALUE
) {
    val displayValue = value?.takeIf { it.isNotBlank() } ?: "N/A"
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
                text = label,
                color = AppTheme.colors.textSecondary,
                fontSize = 13.sp,
                fontFamily = AppTheme.fontFamily
        )
        Text(
                text = displayValue,
                color = AppTheme.colors.textPrimary,
                fontSize = 13.sp,
                fontFamily = AppTheme.fontFamily,
                fontWeight = FontWeight.Medium,
                maxLines = valueMaxLines,
                overflow = if (valueMaxLines == Int.MAX_VALUE) TextOverflow.Clip else TextOverflow.Ellipsis
        )
    }
}

private val RESOLUTION_TOKEN_REGEX = Regex("(?i)\\b(8k|4k|2160p|1440p|1080p|720p|[0-9]{3,4}p)\\b")
private val CHANNELS_TOKEN_REGEX = Regex("\\b([1-9]\\.[0-9])\\b")

private fun normalizeResolutionToken(token: String): String {
    val normalized = token.trim()
    return when (normalized.lowercase()) {
        "4k" -> "4K"
        "8k" -> "8K"
        else -> normalized.uppercase()
    }
}

private fun extractResolutionFromTrackLabel(label: String?): String? {
    val source = label?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val primary = source.substringBefore("\u2022").trim()
    val token = RESOLUTION_TOKEN_REGEX.find(primary)?.value ?: RESOLUTION_TOKEN_REGEX.find(source)?.value
    return token?.let(::normalizeResolutionToken)
}

private fun extractResolutionFromTitle(title: String?): String? {
    val source = title?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val token = RESOLUTION_TOKEN_REGEX.find(source)?.value ?: return null
    return normalizeResolutionToken(token)
}

private fun extractChannelsFromTrackLabel(label: String?): String? {
    val source = label?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return CHANNELS_TOKEN_REGEX.find(source)?.groupValues?.getOrNull(1)
}

private fun formatVideoSummary(
        info: MovieInfo?,
        title: String?,
        playbackVideoTrackLabel: String?
): String {
    val resolution =
            extractResolutionFromTrackLabel(playbackVideoTrackLabel)
                    ?: info?.videoResolution?.takeIf { it.isNotBlank() }
                    ?: extractResolutionFromTitle(title)
                    ?: "N/A"
    val range = info?.videoHdr?.takeIf { it.isNotBlank() } ?: "SDR"
    return "Resolution: $resolution \u2022 Dynamic Range: $range"
}

private fun formatAudioSummary(
        info: MovieInfo?,
        playbackAudioTrackLabel: String?
): String {
    val channels =
            extractChannelsFromTrackLabel(playbackAudioTrackLabel)
                    ?: info?.audioChannels?.takeIf { it.isNotBlank() }
                    ?: "N/A"
    return "Channels: $channels"
}

@Composable
private fun RatingStarsRow(
        label: String,
        rating: Float
) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
                text = label,
                color = AppTheme.colors.textSecondary,
                fontSize = 13.sp,
                fontFamily = AppTheme.fontFamily
        )
        RatingStars(
                rating = rating,
                starSize = 16.dp,
                spacing = 3.dp
        )
    }
}

@Composable
private fun RatingStars(
        rating: Float,
        starSize: Dp,
        spacing: Dp
) {
    val clamped = rating.coerceIn(0f, 5f)
    Row(horizontalArrangement = Arrangement.spacedBy(spacing)) {
        repeat(5) { index ->
            val fill = (clamped - index).coerceIn(0f, 1f)
            Box(modifier = Modifier.size(starSize)) {
                Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = AppTheme.colors.textSecondary.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxSize()
                )
                if (fill > 0f) {
                    Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = Color(0xFFFFD54F),
                            modifier =
                                    Modifier.fillMaxSize()
                                            .drawWithContent {
                                                clipRect(right = size.width * fill) {
                                                    this@drawWithContent.drawContent()
                                                }
                                            }
                    )
                }
            }
        }
    }
}

private fun ratingToStars(rawRating: String?): Float? {
    val raw = rawRating?.trim().orEmpty()
    if (raw.isBlank()) return null
    val match = Regex("(\\d+(?:\\.\\d+)?)").find(raw) ?: return null
    val value = match.value.toFloatOrNull() ?: return null
    if (value <= 0f) return null
    return when {
        value <= 5f -> value
        value <= 10f -> value / 2f
        value <= 100f -> value / 20f
        else -> null
    }
}

private fun formatDuration(raw: String?): String? {
    val text = raw?.trim().orEmpty()
    if (text.isBlank()) return null
    val parts = text.split(":").map { it.trim() }
    if (parts.size >= 2 && parts.all { it.matches(Regex("\\d+")) }) {
        val numbers = parts.map { it.toInt() }
        val hours: Int
        val minutes: Int
        if (parts.size >= 3) {
            hours = numbers[0]
            minutes = numbers[1]
        } else {
            val first = numbers[0]
            val second = numbers[1]
            if (first >= 60) {
                hours = first / 60
                minutes = first % 60
            } else {
                hours = first
                minutes = second
            }
        }
        if (hours <= 0 && minutes <= 0) return null
        return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
    }
    val numeric = Regex("(\\d+)").find(text)?.value?.toIntOrNull()
    if (numeric != null) {
        if (numeric <= 0) return null
        val hours = numeric / 60
        val minutes = numeric % 60
        return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
    }
    return text
}

private fun formatReleaseYear(releaseDate: String?, year: String?): String? {
    val yearText = year?.trim().orEmpty()
    if (yearText.isNotBlank()) return yearText
    val raw = releaseDate?.trim().orEmpty()
    if (raw.isBlank()) return null
    val match = Regex("(\\d{4})").find(raw)
    return match?.value ?: raw
}

internal fun cacheDirSizeBytes(dir: File): Long {
    if (!dir.exists()) return 0L
    if (dir.isFile) return dir.length()
    return dir.listFiles()?.sumOf { file -> cacheDirSizeBytes(file) } ?: 0L
}

internal fun clearCacheDir(dir: File) {
    dir.listFiles()?.forEach { file ->
        runCatching { file.deleteRecursively() }
    }
}

@Composable
private fun SidebarLabel(text: String) {
    Text(
            text = text,
            color = AppTheme.colors.textTertiary,
            fontSize = 11.sp,
            fontFamily = AppTheme.fontFamily,
            letterSpacing = 1.sp
    )
}

@Composable
private fun SidebarItem(
        label: String,
        selected: Boolean,
        focusRequester: FocusRequester?,
        onActivate: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val shape = RoundedCornerShape(10.dp)
    val background =
            when {
                isFocused ->
                        Brush.horizontalGradient(
                                colors = listOf(AppTheme.colors.accent, AppTheme.colors.accentAlt)
                        )
                selected ->
                        Brush.horizontalGradient(
                                colors = listOf(AppTheme.colors.accentSelected, AppTheme.colors.accentSelectedAlt)
                        )
                else ->
                        Brush.horizontalGradient(
                                colors = listOf(AppTheme.colors.accentMutedAlt, AppTheme.colors.surfaceAlt)
                        )
            }
    val textColor = if (isFocused) AppTheme.colors.textOnAccent else AppTheme.colors.textPrimary
    Box(
            modifier =
                    Modifier.fillMaxWidth()
                            .height(44.dp)
                            .then(
                                    if (focusRequester != null)
                                            Modifier.focusRequester(focusRequester)
                                    else Modifier
                            )
                            .focusable(interactionSource = interactionSource)
                            .onKeyEvent {
                                if (it.type != KeyEventType.KeyDown) {
                                    false
                                } else if (it.key == Key.Enter ||
                                                it.key == Key.NumPadEnter ||
                                                it.key == Key.DirectionCenter
                                ) {
                                    onActivate()
                                    true
                                } else {
                                    false
                                }
                            }
                            .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    onClick = onActivate
                            )
                            .clip(shape)
                            .background(background)
                            .border(
                                    1.dp,
                                    if (isFocused) AppTheme.colors.focus else AppTheme.colors.border,
                                    shape
                            ),
            contentAlignment = Alignment.CenterStart
    ) {
        Text(
                text = label,
                color = textColor,
                fontSize = 14.sp,
                fontFamily = AppTheme.fontFamily,
                modifier = Modifier.padding(start = 12.dp)
        )
    }
}

@Composable
private fun StaticContentList(
        items: List<ContentItem>,
        focusRequester: FocusRequester,
        resumeFocusId: String?,
        resumeFocusRequester: FocusRequester,
        isFavorite: (ContentItem) -> Boolean,
        onItemFocused: (ContentItem) -> Unit,
        onActivate: (ContentItem) -> Unit,
        onToggleFavorite: (ContentItem) -> Unit,
        onMoveLeft: () -> Unit,
        onMoveRight: () -> Unit,
        emptyLabel: String
) {
    if (items.isEmpty()) {
        Text(
                text = emptyLabel,
                color = AppTheme.colors.textSecondary,
                fontSize = 13.sp,
                fontFamily = AppTheme.fontFamily
        )
        return
    }
    LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(
                count = items.size,
                key = { index -> "${stableContentKey(items[index])}#$index" }
        ) { index ->
            val item = items[index]
            val requester =
                    when {
                        item.id == resumeFocusId -> resumeFocusRequester
                        index == 0 -> focusRequester
                        else -> null
                    }
            ContentListItem(
                    item = item,
                    focusRequester = requester,
                    isFavorite = isFavorite(item),
                    onActivate = { onActivate(item) },
                    onFocused = { onItemFocused(item) },
                    onMoveLeft = onMoveLeft,
                    onMoveRight = onMoveRight,
                    onLongClick = { onToggleFavorite(item) }
            )
        }
    }
}

@Composable
private fun PagedContentList(
        lazyItems: androidx.paging.compose.LazyPagingItems<ContentItem>,
        focusRequester: FocusRequester,
        resumeFocusId: String?,
        resumeFocusRequester: FocusRequester,
        isFavorite: (ContentItem) -> Boolean,
        onItemFocused: (ContentItem) -> Unit,
        onActivate: (ContentItem) -> Unit,
        onToggleFavorite: (ContentItem) -> Unit,
        onMoveLeft: () -> Unit,
        onMoveRight: () -> Unit,
        emptyLabel: String
) {
    if (lazyItems.itemCount == 0 && lazyItems.loadState.refresh is LoadState.Loading) {
        Text(
                text = "Loading...",
                color = AppTheme.colors.textSecondary,
                fontSize = 13.sp,
                fontFamily = AppTheme.fontFamily
        )
        return
    }
    if (lazyItems.itemCount == 0 && lazyItems.loadState.refresh is LoadState.Error) {
        Text(
                text = "Content failed to load",
                color = AppTheme.colors.error,
                fontSize = 13.sp,
                fontFamily = AppTheme.fontFamily
        )
        return
    }
    if (lazyItems.itemCount == 0) {
        Text(
                text = emptyLabel,
                color = AppTheme.colors.textSecondary,
                fontSize = 13.sp,
                fontFamily = AppTheme.fontFamily
        )
        return
    }
    LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(
                count = lazyItems.itemCount,
                key = { index ->
                    lazyItems[index]?.let { "${stableContentKey(it)}#$index" } ?: "item-placeholder-$index"
                }
        ) { index ->
            val item = lazyItems[index]
            if (item != null) {
                val requester =
                        when {
                            item.id == resumeFocusId -> resumeFocusRequester
                            index == 0 -> focusRequester
                            else -> null
                        }
                ContentListItem(
                        item = item,
                        focusRequester = requester,
                        isFavorite = isFavorite(item),
                        onActivate = { onActivate(item) },
                        onFocused = { onItemFocused(item) },
                        onMoveLeft = onMoveLeft,
                        onMoveRight = onMoveRight,
                        onLongClick = { onToggleFavorite(item) }
                )
            }
        }
    }
}

@Composable
private fun ContentListItem(
        item: ContentItem,
        focusRequester: FocusRequester?,
        additionalFocusRequesters: List<FocusRequester> = emptyList(),
        isFavorite: Boolean,
        trailingLabel: String? = null,
        onActivate: () -> Unit,
        onFocused: () -> Unit,
        onMoveLeft: () -> Unit,
        onMoveRight: () -> Unit,
        onMoveUp: (() -> Unit)? = null,
        onMenuAction: (() -> Unit)? = null,
        onLongClick: (() -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val shape = RoundedCornerShape(12.dp)
    val borderColor = if (isFocused) AppTheme.colors.focus else AppTheme.colors.borderStrong
    val background = if (isFocused) AppTheme.colors.surfaceFocused else AppTheme.colors.surfaceMuted
    var longPressTriggered by remember { mutableStateOf(false) }
    var keyDownArmed by remember { mutableStateOf(false) }
    var keyClickHandled by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val density = LocalDensity.current
    val listThumbnailPx = remember(density) { with(density) { 52.dp.roundToPx() } }
    val imageRequest =
            remember(item.imageUrl, listThumbnailPx) {
                buildTvImageRequest(
                    context = context,
                    imageUrl = item.imageUrl,
                    targetSizePx = listThumbnailPx
                )
            }
    LaunchedEffect(isFocused) {
        if (!isFocused) {
            longPressTriggered = false
            keyDownArmed = false
            keyClickHandled = false
        }
    }
    LaunchedEffect(isFocused) {
        if (isFocused) {
            onFocused()
        }
    }
    Box(
            modifier =
                    Modifier.fillMaxWidth()
                            .height(72.dp)
                            .then(
                                    (listOfNotNull(focusRequester) + additionalFocusRequesters)
                                            .fold<FocusRequester, Modifier>(Modifier) { modifier, requester ->
                                                modifier.focusRequester(requester)
                                            }
                            )
                            .focusable(interactionSource = interactionSource)
                            .onKeyEvent {
                                val isSelectKey =
                                        it.key == Key.Enter ||
                                                it.key == Key.NumPadEnter ||
                                                it.key == Key.DirectionCenter
                                when (it.type) {
                                    KeyEventType.KeyDown -> {
                                        when {
                                            it.key == Key.DirectionLeft -> {
                                                onMoveLeft()
                                                true
                                            }
                                            it.key == Key.DirectionRight -> {
                                                onMoveRight()
                                                true
                                            }
                                            it.key == Key.DirectionUp && onMoveUp != null -> {
                                                onMoveUp()
                                                true
                                            }
                                            it.key == Key.Menu && onMenuAction != null -> {
                                                onMenuAction()
                                                true
                                            }
                                            isSelectKey -> {
                                                if (onLongClick != null &&
                                                                (it.nativeKeyEvent.isLongPress ||
                                                                        it.nativeKeyEvent
                                                                                .repeatCount > 0)
                                                ) {
                                                    if (!longPressTriggered) {
                                                        onLongClick()
                                                        longPressTriggered = true
                                                    }
                                                    true
                                                } else {
                                                    keyDownArmed = true
                                                    true
                                                }
                                            }
                                            else -> false
                                        }
                                    }
                                    KeyEventType.KeyUp -> {
                                        if (isSelectKey) {
                                            if (longPressTriggered) {
                                                longPressTriggered = false
                                                keyDownArmed = false
                                                true
                                            } else if (keyDownArmed) {
                                                keyDownArmed = false
                                                keyClickHandled = true
                                                onActivate()
                                                true
                                            } else {
                                                false
                                            }
                                        } else {
                                            false
                                        }
                                    }
                                    else -> false
                                }
                            }
                            .combinedClickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    onClick = {
                                        if (keyClickHandled) {
                                            keyClickHandled = false
                                        } else {
                                            onActivate()
                                        }
                                    },
                                    onLongClick = { onLongClick?.invoke() }
                            )
                            .clip(shape)
                            .background(background)
                            .border(1.dp, borderColor, shape)
                            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (imageRequest != null) {
                AsyncImage(
                        model = imageRequest,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        filterQuality = FilterQuality.Low,
                        modifier = Modifier.size(52.dp).clip(RoundedCornerShape(10.dp))
                )
            } else {
                Box(
                        modifier =
                                Modifier.size(52.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(AppTheme.colors.surfaceAlt)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                        text = item.title,
                        color = AppTheme.colors.textPrimary,
                        fontSize = 14.sp,
                        fontFamily = AppTheme.fontFamily,
                        maxLines = 1
                )
                Text(
                        text = item.subtitle,
                        color = AppTheme.colors.textSecondary,
                        fontSize = 11.sp,
                        fontFamily = AppTheme.fontFamily,
                        maxLines = 1
                )
            }
            if (trailingLabel != null) {
                Text(
                        text = trailingLabel,
                        color = AppTheme.colors.textSecondary,
                        fontSize = 11.sp,
                        fontFamily = AppTheme.fontFamily,
                        maxLines = 1
                )
            }
            if (isFavorite) {
                Icon(
                        painter = painterResource(R.drawable.ic_favorite),
                        contentDescription = "Favorite",
                        tint = AppTheme.colors.warning,
                        modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun ContentViewToggle(
        isListView: Boolean,
        focusRequester: FocusRequester,
        onToggle: () -> Unit,
        onMoveLeft: () -> Unit,
        onMoveRight: () -> Unit,
        onMoveDown: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val shape = RoundedCornerShape(10.dp)
    Box(
            modifier =
                    Modifier.width(100.dp)
                            .height(32.dp)
                            .focusRequester(focusRequester)
                            .focusable(interactionSource = interactionSource)
                            .onPreviewKeyEvent {
                                if (it.type != KeyEventType.KeyDown) {
                                    false
                                } else {
                                    when (it.key) {
                                        Key.DirectionLeft -> {
                                            onMoveLeft()
                                            true
                                        }
                                        Key.DirectionRight -> {
                                            onMoveRight()
                                            true
                                        }
                                        Key.DirectionDown -> {
                                            onMoveDown()
                                            true
                                        }
                                        Key.Enter, Key.NumPadEnter, Key.DirectionCenter -> {
                                            onToggle()
                                            true
                                        }
                                        else -> false
                                    }
                                }
                            }
                            .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    onClick = onToggle
                            )
                            .background(
                                    if (isFocused) AppTheme.colors.accent else AppTheme.colors.surfaceAlt,
                                    shape
                            )
                            .border(
                                    1.dp,
                                    if (isFocused) AppTheme.colors.focus else AppTheme.colors.borderStrong,
                                    shape
                            ),
            contentAlignment = Alignment.Center
    ) {
        Row(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
        ) {
            val iconColor = if (isFocused) AppTheme.colors.textOnAccent else AppTheme.colors.textPrimary
            Canvas(modifier = Modifier.size(14.dp)) {
                val stroke = 1.25.dp.toPx()
                if (isListView) {
                    val cell = 3.5.dp.toPx()
                    val gap = 2.dp.toPx()
                    repeat(2) { row ->
                        repeat(2) { column ->
                            drawRoundRect(
                                    color = iconColor,
                                    topLeft =
                                            Offset(
                                                    2.5.dp.toPx() + column * (cell + gap),
                                                    2.5.dp.toPx() + row * (cell + gap)
                                            ),
                                    size = Size(cell, cell),
                                    cornerRadius = CornerRadius(1.dp.toPx()),
                                    style = Stroke(width = stroke)
                            )
                        }
                    }
                } else {
                    repeat(3) { row ->
                        val y = 3.5.dp.toPx() + row * 3.5.dp.toPx()
                        drawCircle(color = iconColor, radius = 1.dp.toPx(), center = Offset(2.5.dp.toPx(), y))
                        drawLine(
                                color = iconColor,
                                start = Offset(5.dp.toPx(), y),
                                end = Offset(12.5.dp.toPx(), y),
                                strokeWidth = stroke,
                                cap = StrokeCap.Round
                        )
                    }
                }
            }
            Text(
                    text = if (isListView) "Cards" else "List",
                    color = if (isFocused) AppTheme.colors.textOnAccent else AppTheme.colors.textPrimary,
                    fontSize = 13.sp,
                    fontFamily = AppTheme.fontFamily,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.5.sp
            )
        }
    }
}

@Composable
private fun ContentCard(
        item: ContentItem?,
        subtitleOverride: String? = null,
        showComingSoonBadge: Boolean = false,
        focusRequester: FocusRequester?,
        isLeftEdge: Boolean,
        isRightEdge: Boolean = false,
        isFavorite: Boolean,
        onActivate: (() -> Unit)?,
        onFocused: ((ContentItem) -> Unit)?,
        onMoveLeft: () -> Unit,
        onMoveRight: (() -> Unit)? = null,
        onMoveUp: (() -> Unit)? = null,
        onLongClick: ((ContentItem) -> Unit)? = null,
        titleFontSize: TextUnit = 16.sp,
        subtitleFontSize: TextUnit = 12.sp,
        forceDarkText: Boolean = false,
        useContrastText: Boolean = false,
        isPoster: Boolean = false,
        fontScaleFactor: Float = 1f,
        enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    var longPressTriggered by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    val colors = AppTheme.colors
    val borderColor = if (isFocused) AppTheme.colors.focus else AppTheme.colors.borderStrong
    val backgroundColor = if (isFocused) AppTheme.colors.surfaceAlt else AppTheme.colors.surface
    val overlayBaseColor =
            if (useContrastText) {
                bestContrastText(colors.overlay, colors.textPrimary, colors.textOnAccent)
            } else if (forceDarkText) {
                colors.textPrimary
            } else {
                cardTitleColor(colors)
            }
    val titleColor = overlayBaseColor
    val subtitleColor =
            if (useContrastText) overlayBaseColor.copy(alpha = 0.75f)
            else if (forceDarkText) colors.textSecondary
            else cardSubtitleColor(colors)
    val title = item?.title ?: "Loading..."
    val subtitle = subtitleOverride ?: item?.subtitle ?: "Please wait"
    val scaledTitleSize = scaleTextSize(titleFontSize, fontScaleFactor)
    val scaledSubtitleSize = scaleTextSize(subtitleFontSize, fontScaleFactor)
    val imageUrl = item?.imageUrl
    val context = LocalContext.current
    val isSeriesTitle = item?.contentType == ContentType.SERIES && item.containerExtension.isNullOrBlank()
    val isNaturalPoster = item?.contentType == ContentType.MOVIES || isSeriesTitle
    val posterStyle = isNaturalPoster || isPoster
    val isLiveCard = item?.contentType == ContentType.LIVE && !posterStyle
    val showBackdrop = (posterStyle && item != null && !isNaturalPoster) || isLiveCard
    val renderBackdrop = showBackdrop && isFocused
    val cardAspectRatio = if (posterStyle) POSTER_ASPECT_RATIO else LANDSCAPE_ASPECT_RATIO
    val imageContentScale = if (posterStyle || isLiveCard) ContentScale.Fit else ContentScale.Crop
    val contentPadding = 2.dp
    val overlayPadding = if (posterStyle) 10.dp else 12.dp
    val labelStripColor = cardTextStripColor(colors, titleColor)
    val liveBackdropBlur = 18.dp
    val liveBackdropAlpha = 0.65f
    val liveImageAlpha = 1f
    val imageRequest =
            remember(imageUrl) {
                buildTvImageRequest(
                    context = context,
                    imageUrl = imageUrl,
                    targetSizePx = 600
                )
            }
    LaunchedEffect(isFocused, item?.id) {
        if (isFocused && item != null) {
            onFocused?.invoke(item)
        }
    }
    Box(
            modifier =
                    Modifier.fillMaxWidth()
                            .aspectRatio(cardAspectRatio)
                            .then(
                                    if (focusRequester != null) {
                                        Modifier.focusRequester(focusRequester)
                                    } else {
                                        Modifier
                                    }
                            )
                            .focusable(enabled = enabled, interactionSource = interactionSource)
                            .then(
                                    if (enabled) {
                                        Modifier.onPreviewKeyEvent {
                                                    if (it.type != KeyEventType.KeyDown || onMoveUp == null) {
                                                        false
                                                    } else if (it.key == Key.DirectionUp) {
                                                        onMoveUp()
                                                        true
                                                    } else {
                                                        false
                                                    }
                                                }
                                                .onKeyEvent {
                                                    val isSelectKey =
                                                            it.key == Key.Enter ||
                                                                    it.key == Key.NumPadEnter ||
                                                                    it.key == Key.DirectionCenter
                                                    when (it.type) {
                                                        KeyEventType.KeyDown -> {
                                                            when {
                                                                isLeftEdge &&
                                                                        it.key == Key.DirectionLeft -> {
                                                                    onMoveLeft()
                                                                    true
                                                                }
                                                                onMoveUp != null &&
                                                                        it.key == Key.DirectionUp -> {
                                                                    onMoveUp()
                                                                    true
                                                                }
                                                                isRightEdge &&
                                                                        onMoveRight != null &&
                                                                        it.key == Key.DirectionRight -> {
                                                                    onMoveRight()
                                                                    true
                                                                }
                                                                isSelectKey &&
                                                                        (onActivate != null ||
                                                                                onLongClick != null) -> {
                                                                    if (item != null &&
                                                                                    onLongClick != null &&
                                                                                    (it.nativeKeyEvent.isLongPress ||
                                                                                            it.nativeKeyEvent
                                                                                                    .repeatCount > 0)
                                                                    ) {
                                                                        if (!longPressTriggered) {
                                                                            onLongClick(item)
                                                                            longPressTriggered = true
                                                                        }
                                                                        true
                                                                    } else {
                                                                        true
                                                                    }
                                                                }
                                                                else -> false
                                                            }
                                                        }
                                                        KeyEventType.KeyUp -> {
                                                            if (isSelectKey &&
                                                                            (onActivate != null ||
                                                                                    onLongClick != null)
                                                            ) {
                                                                if (longPressTriggered) {
                                                                    longPressTriggered = false
                                                                    true
                                                                } else if (onActivate != null) {
                                                                    onActivate()
                                                                    true
                                                                } else {
                                                                    false
                                                                }
                                                            } else {
                                                                false
                                                            }
                                                        }
                                                        else -> false
                                                    }
                                                }
                                    } else {
                                        Modifier
                                    }
                            )
                            .then(
                                    if (enabled && onActivate != null) {
                                        Modifier.combinedClickable(
                                                interactionSource = interactionSource,
                                                indication = null,
                                                onClick = onActivate,
                                                onLongClick = {
                                                    if (item != null) {
                                                        onLongClick?.invoke(item)
                                                    }
                                                }
                                        )
                                    } else {
                                        Modifier
                                    }
                            )
                            .clip(shape)
                            .background(backgroundColor)
                            .border(1.dp, borderColor, shape)
                            .padding(2.dp),
            contentAlignment = Alignment.BottomStart
    ) {
        if (imageRequest != null) {
            if (renderBackdrop) {
                val backdropBlur = if (isLiveCard) liveBackdropBlur else 18.dp
                val backdropAlpha = if (isLiveCard) liveBackdropAlpha else 0.65f
                AsyncImage(
                        model = imageRequest,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        filterQuality = FilterQuality.Low,
                        modifier = Modifier.fillMaxSize().blur(backdropBlur).alpha(backdropAlpha)
                )
            }
            AsyncImage(
                    model = imageRequest,
                    contentDescription = null,
                    contentScale = imageContentScale,
                    filterQuality = FilterQuality.Low,
                    modifier = Modifier.fillMaxSize().alpha(liveImageAlpha)
            )
        }
        if (showComingSoonBadge) {
            val badgeShape = RoundedCornerShape(6.dp)
            Box(
                modifier =
                    Modifier.align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(badgeShape)
                        .background(colors.overlay.copy(alpha = 0.62f))
                        .border(1.dp, Color.White.copy(alpha = 0.22f), badgeShape)
                        .padding(1.dp)
            ) {
                Box(
                    modifier =
                        Modifier.clip(badgeShape)
                            .background(colors.accent.copy(alpha = 0.30f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "Coming soon",
                        color = Color(0xFFF4F7FF),
                        fontSize = 10.sp,
                        fontFamily = AppTheme.fontFamily,
                        fontWeight = FontWeight.SemiBold,
                        style =
                            TextStyle(
                                shadow =
                                    Shadow(
                                        color = Color.Black.copy(alpha = 0.35f),
                                        offset = Offset(0f, 1f),
                                        blurRadius = 2f
                                    )
                            )
                    )
                }
            }
        }
        if (isFavorite) {
            FavoriteIndicator(
                modifier =
                    Modifier.align(Alignment.TopEnd)
                        .padding(top = if (showComingSoonBadge) 30.dp else 6.dp, end = 6.dp)
            )
        }
        Box(
                modifier =
                        Modifier.fillMaxWidth()
                                .align(Alignment.BottomStart)
                                .background(labelStripColor)
                                .padding(
                                        start = overlayPadding,
                                        end = 10.dp,
                                        top = 10.dp,
                                        bottom = 10.dp
                                )
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                        text = title,
                        color = titleColor,
                        fontSize = scaledTitleSize,
                        fontFamily = AppTheme.fontFamily,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.3.sp
                )
                Text(
                        text = subtitle,
                        color = subtitleColor,
                        fontSize = scaledSubtitleSize,
                        fontFamily = AppTheme.fontFamily,
                        letterSpacing = 0.2.sp
                )
            }
        }
    }
}

@Composable
private fun ContinueWatchingCard(
        entry: ContinueWatchingDisplayEntry,
        focusRequester: FocusRequester?,
        isLeftEdge: Boolean,
        isRightEdge: Boolean = false,
        isFavorite: Boolean,
        progressPercent: Int,
        fontScaleFactor: Float = 1f,
        onActivate: () -> Unit,
        onFocused: () -> Unit,
        onMoveLeft: () -> Unit,
        onMoveRight: (() -> Unit)? = null,
        onLongClick: () -> Unit,
        onRemove: () -> Unit
) {
    val item = entry.displayItem
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    var longPressTriggered by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    val colors = AppTheme.colors
    val borderColor = if (isFocused) AppTheme.colors.focus else AppTheme.colors.borderStrong
    val backgroundColor = if (isFocused) AppTheme.colors.surfaceAlt else AppTheme.colors.surface
    val title = item.title
    val resumeLabel =
            if (item.contentType == ContentType.SERIES) {
                formatEpisodeLabel(item, separator = " - ")?.let { "Resume $it" }
            } else {
                null
            }
    val subtitle = resumeLabel ?: item.subtitle
    val imageUrl = item.imageUrl
    val context = LocalContext.current
    val labelStripColor = cardTextStripColor(colors, cardTitleColor(colors))
    val isSeriesTitle =
            item.contentType == ContentType.SERIES && item.containerExtension.isNullOrBlank()
    val isNaturalPoster = item.contentType == ContentType.MOVIES || isSeriesTitle
    val showBackdrop = !isNaturalPoster
    val renderBackdrop = showBackdrop && isFocused
    val cardAspectRatio = POSTER_ASPECT_RATIO
    val imageContentScale = ContentScale.Fit
    val titleSize = scaleTextSize(16.sp, fontScaleFactor)
    val subtitleSize = scaleTextSize(12.sp, fontScaleFactor)
    val contentPadding = 2.dp
    val imageRequest =
            remember(imageUrl) {
                buildTvImageRequest(
                    context = context,
                    imageUrl = imageUrl,
                    targetSizePx = 600
                )
            }

    LaunchedEffect(isFocused) {
        if (isFocused) {
            onFocused()
        }
    }

    Box(
            modifier =
                    Modifier.fillMaxWidth()
                            .aspectRatio(cardAspectRatio)
                            .then(
                                    if (focusRequester != null) {
                                        Modifier.focusRequester(focusRequester)
                                    } else {
                                        Modifier
                                    }
                            )
                            .focusable(interactionSource = interactionSource)
                            .onKeyEvent {
                                val isSelectKey =
                                        it.key == Key.Enter ||
                                                it.key == Key.NumPadEnter ||
                                                it.key == Key.DirectionCenter
                                when (it.type) {
                                    KeyEventType.KeyDown -> {
                                        when {
                                            isLeftEdge && it.key == Key.DirectionLeft -> {
                                                onMoveLeft()
                                                true
                                            }
                                            isRightEdge &&
                                                    onMoveRight != null &&
                                                    it.key == Key.DirectionRight -> {
                                                onMoveRight()
                                                true
                                            }
                                            it.key == Key.Menu -> {
                                                onRemove()
                                                true
                                            }
                                            isSelectKey -> {
                                                if (it.nativeKeyEvent.isLongPress ||
                                                                it.nativeKeyEvent.repeatCount > 0
                                                ) {
                                                    if (!longPressTriggered) {
                                                        onLongClick()
                                                        longPressTriggered = true
                                                    }
                                                    true
                                                } else {
                                                    true
                                                }
                                            }
                                            else -> false
                                        }
                                    }
                                    KeyEventType.KeyUp -> {
                                        if (isSelectKey) {
                                            if (longPressTriggered) {
                                                longPressTriggered = false
                                                true
                                            } else {
                                                onActivate()
                                                true
                                            }
                                        } else {
                                            false
                                        }
                                    }
                                    else -> false
                                }
                            }
                            .combinedClickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    onClick = onActivate,
                                    onLongClick = onLongClick
                            )
                            .clip(shape)
                            .background(backgroundColor)
                            .border(1.dp, borderColor, shape)
                            .padding(2.dp),
            contentAlignment = Alignment.BottomStart
    ) {
        if (imageRequest != null) {
            if (renderBackdrop) {
                AsyncImage(
                        model = imageRequest,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        filterQuality = FilterQuality.Low,
                        modifier = Modifier.fillMaxSize().blur(18.dp).alpha(0.65f)
                )
            }
            AsyncImage(
                    model = imageRequest,
                    contentDescription = null,
                    contentScale = imageContentScale,
                    filterQuality = FilterQuality.Low,
                    modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                    modifier =
                            Modifier.fillMaxSize()
                                    .background(
                                            Brush.verticalGradient(
                                                    listOf(colors.surfaceAlt, colors.surface)
                                            )
                                    ),
                    contentAlignment = Alignment.Center
            ) {
                val placeholderIcon =
                        if (entry.resumeItem.contentType == ContentType.MOVIES) {
                            R.drawable.ic_category_movies
                        } else {
                            R.drawable.ic_category_series
                        }
                Icon(
                        painter = painterResource(placeholderIcon),
                        contentDescription = null,
                        tint = colors.textSecondary.copy(alpha = 0.35f),
                        modifier = Modifier.size(48.dp)
                )
            }
        }
        if (isFavorite) {
            FavoriteIndicator(modifier = Modifier.align(Alignment.TopEnd).padding(6.dp))
        }
        // Progress bar overlay
        Box(
                modifier =
                        Modifier.fillMaxWidth()
                                .height(4.dp)
                                .align(Alignment.BottomCenter)
                                .background(AppTheme.colors.overlaySoft)
        ) {
            Box(
                    modifier =
                            Modifier.fillMaxWidth(progressPercent / 100f)
                                    .fillMaxHeight()
                                    .background(AppTheme.colors.accent)
            )
        }
        Box(
                modifier =
                        Modifier.fillMaxWidth()
                                .align(Alignment.BottomStart)
                                .background(labelStripColor)
                                .padding(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                        text = title,
                        color = cardTitleColor(colors),
                        fontSize = titleSize,
                        fontFamily = AppTheme.fontFamily,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.3.sp
                )
                Text(
                        text = "$subtitle • $progressPercent% watched",
                        color = cardSubtitleColor(colors),
                        fontSize = subtitleSize,
                        fontFamily = AppTheme.fontFamily,
                        letterSpacing = 0.2.sp
                )
            }
        }
    }
}

@Composable
private fun rememberSeriesCardMeta(
        item: ContentItem?,
        contentRepository: ContentRepository,
        authConfig: AuthConfig
): SeriesCardMeta {
    if (item == null) return SeriesCardMeta(subtitle = null, isComingSoon = false)
    if (item.contentType != ContentType.SERIES || !item.containerExtension.isNullOrBlank()) {
        return SeriesCardMeta(subtitle = null, isComingSoon = false)
    }
    val seasonMeta by
            produceState<SeriesSeasonMeta?>(
                    initialValue = null,
                    key1 = item.streamId,
                    key2 = authConfig
            ) {
                seriesCardMetaLoadLimiter.withPermit {
                    val summaries =
                            runCatching {
                                        contentRepository.loadSeriesSeasons(
                                                item.streamId,
                                                authConfig
                                        )
                                    }
                                    .getOrNull()
                    if (!summaries.isNullOrEmpty()) {
                        value =
                                SeriesSeasonMeta(
                                        seasonCount = summaries.size,
                                        hasEpisodes = summaries.any { it.episodeCount > 0 }
                                )
                    } else {
                        val count =
                                runCatching {
                                            contentRepository.loadSeriesSeasonCount(
                                                    item.streamId,
                                                    authConfig
                                            )
                                        }
                                        .getOrNull()
                        value =
                                SeriesSeasonMeta(
                                        seasonCount = count,
                                        hasEpisodes = if (count == 0) false else null
                                )
                    }
                }
            }
    val count = seasonMeta?.seasonCount
    val subtitle = if (count != null && count > 0) {
        val label = if (count == 1) "Season" else "Seasons"
        "Series \u00b7 $count $label"
    } else {
        "Series"
    }
    return SeriesCardMeta(
        subtitle = subtitle,
        isComingSoon =
                when {
                    seasonMeta?.hasEpisodes == false -> true
                    count != null && count <= 0 -> true
                    else -> false
                }
    )
}

private data class SeriesSeasonMeta(
    val seasonCount: Int?,
    val hasEpisodes: Boolean?
)

private data class SeriesCardMeta(
    val subtitle: String?,
    val isComingSoon: Boolean
)

@Composable
private fun CategoryCard(
        label: String,
        focusRequester: FocusRequester?,
        isLeftEdge: Boolean,
        isRightEdge: Boolean = false,
        isFavorite: Boolean,
        thumbnail: ThumbnailSpec? = null,
        imageUrl: String? = null,
        onActivate: () -> Unit,
        onMoveLeft: () -> Unit,
        onMoveRight: (() -> Unit)? = null,
        onMoveUp: (() -> Unit)? = null,
        onMoveDown: (() -> Unit)? = null,
        onLongClick: (() -> Unit)? = null,
        forceDarkText: Boolean = false,
        useContrastText: Boolean = false,
        isListItem: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    var longPressTriggered by remember { mutableStateOf(false) }
    var keyDownArmed by remember { mutableStateOf(false) }
    var keyClickHandled by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    val colors = AppTheme.colors
    val borderColor = if (isFocused) colors.focus else colors.borderStrong
    val backgroundColor = if (isFocused) colors.surfaceAlt else colors.surface
    val lightTheme = isLightTheme(colors)
    val backdropBlur = if (lightTheme) 11.dp else 11.dp
    val backdropAlpha = if (lightTheme) 0.9f else 0.9f
    val backdropScrimAlpha = if (lightTheme) 0.2f else 0.2f
    val backdropScrimColor = if (lightTheme) Color.White else Color.Black
    val renderBackdrop = isFocused
    val labelColor =
            when {
                useContrastText -> bestContrastText(backgroundColor, colors.textPrimary, colors.textOnAccent)
                forceDarkText -> colors.textPrimary
                else -> cardTitleColor(colors)
            }
    val context = LocalContext.current
    val density = LocalDensity.current
    val categoryThumbnailPx = remember(density) { with(density) { 54.dp.roundToPx() } }
    val imageRequest =
            remember(imageUrl, categoryThumbnailPx) {
                buildTvImageRequest(
                    context = context,
                    imageUrl = imageUrl,
                    targetSizePx = categoryThumbnailPx
                )
            }
    LaunchedEffect(isFocused) {
        if (!isFocused) {
            longPressTriggered = false
            keyDownArmed = false
            keyClickHandled = false
        }
    }
    Box(
            modifier =
                    Modifier.fillMaxWidth()
                            .then(if (isListItem) Modifier.height(72.dp) else Modifier.aspectRatio(16f / 9f))
                            .then(
                                    if (focusRequester != null) {
                                        Modifier.focusRequester(focusRequester)
                                    } else {
                                        Modifier
                                    }
                            )
                            .focusable(interactionSource = interactionSource)
                            .onKeyEvent {
                                val isSelectKey =
                                        it.key == Key.Enter ||
                                                it.key == Key.NumPadEnter ||
                                                it.key == Key.DirectionCenter
                                when (it.type) {
                                    KeyEventType.KeyDown -> {
                                        when {
                                            isLeftEdge && it.key == Key.DirectionLeft -> {
                                                onMoveLeft()
                                                true
                                            }
                                            onMoveUp != null && it.key == Key.DirectionUp -> {
                                                onMoveUp()
                                                true
                                            }
                                            isRightEdge &&
                                                    onMoveRight != null &&
                                                    it.key == Key.DirectionRight -> {
                                                onMoveRight()
                                                true
                                            }
                                            onMoveDown != null && it.key == Key.DirectionDown -> {
                                                onMoveDown()
                                                true
                                            }
                                            isSelectKey -> {
                                                if (onLongClick != null &&
                                                                (it.nativeKeyEvent.isLongPress ||
                                                                        it.nativeKeyEvent
                                                                                .repeatCount > 0)
                                                ) {
                                                    if (!longPressTriggered) {
                                                        onLongClick()
                                                        longPressTriggered = true
                                                    }
                                                    true
                                                } else {
                                                    keyDownArmed = true
                                                    true
                                                }
                                            }
                                            else -> false
                                        }
                                    }
                                    KeyEventType.KeyUp -> {
                                        if (isSelectKey) {
                                            if (longPressTriggered) {
                                                longPressTriggered = false
                                                keyDownArmed = false
                                                true
                                            } else if (keyDownArmed) {
                                                keyDownArmed = false
                                                keyClickHandled = true
                                                onActivate()
                                                true
                                            } else {
                                                false
                                            }
                                        } else {
                                            false
                                        }
                                    }
                                    else -> false
                                }
                            }
                            .combinedClickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    onClick = {
                                        if (keyClickHandled) {
                                            keyClickHandled = false
                                        } else {
                                            onActivate()
                                        }
                                    },
                                    onLongClick = { onLongClick?.invoke() }
                            )
                            .clip(shape)
                            .background(backgroundColor)
                            .border(1.dp, borderColor, shape)
                            .padding(2.dp),
            contentAlignment = if (isListItem) Alignment.CenterStart else Alignment.BottomStart
    ) {
        if (isListItem) {
            Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
            ) {
                if (imageRequest != null) {
                    AsyncImage(
                            model = imageRequest,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            filterQuality = FilterQuality.Low,
                            modifier =
                                    Modifier.size(50.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(1.dp, colors.textPrimary.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                    )
                } else if (thumbnail != null) {
                    Box(
                            modifier =
                                    Modifier.size(50.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(thumbnail.brush)
                                            .border(1.dp, colors.textPrimary.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                    ) {
                        Icon(
                                painter = painterResource(thumbnail.iconRes),
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                        text = label,
                        color = labelColor,
                        fontSize = 16.sp,
                        fontFamily = AppTheme.fontFamily,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.3.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                )
                if (isFavorite) {
                    FavoriteIndicator(modifier = Modifier.padding(start = 12.dp))
                }
            }
        } else {
        if (imageRequest != null && renderBackdrop) {
            AsyncImage(
                    model = imageRequest,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    filterQuality = FilterQuality.Low,
                    modifier =
                            Modifier.matchParentSize()
                                    .blur(backdropBlur)
                                    .alpha(backdropAlpha)
            )
        } else if (thumbnail != null) {
            Box(
                    modifier =
                            Modifier.matchParentSize()
                                    .alpha(backdropAlpha * 1.2f)
                                    .background(thumbnail.brush)
            )
        }
        if (imageRequest != null || thumbnail != null) {
            Box(
                    modifier =
                            Modifier.matchParentSize()
                                    .background(backdropScrimColor.copy(alpha = backdropScrimAlpha))
            )
        }
        if (imageRequest != null) {
            AsyncImage(
                    model = imageRequest,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    filterQuality = FilterQuality.Low,
                    modifier =
                            Modifier.align(Alignment.TopStart)
                                    .offset(x = 6.dp, y = 6.dp)
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(
                                            1.dp,
                                            colors.textPrimary.copy(alpha = 0.4f),
                                            RoundedCornerShape(12.dp)
                                    )
            )
        } else if (thumbnail != null) {
            Box(
                    modifier =
                            Modifier.align(Alignment.TopStart)
                                    .offset(x = 6.dp, y = 6.dp)
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(thumbnail.brush)
                                    .border(
                                            1.dp,
                                            colors.textPrimary.copy(alpha = 0.4f),
                                            RoundedCornerShape(12.dp)
                                    )
            ) {
                Icon(
                        painter = painterResource(thumbnail.iconRes),
                        contentDescription = null,
                        tint = colors.textPrimary,
                        modifier = Modifier.align(Alignment.Center).size(26.dp)
                )
            }
    }
    if (isFavorite && !isListItem) {
        FavoriteIndicator(modifier = Modifier.align(Alignment.TopEnd).padding(6.dp))
    }
    val labelStripColor = cardTextStripColor(colors, labelColor)
    Box(
            modifier =
                    Modifier.fillMaxWidth()
                            .align(Alignment.BottomStart)
                            .background(labelStripColor)
                            .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 8.dp)
    ) {
        Text(
                text = label,
                color = labelColor,
                fontSize = 16.sp,
                fontFamily = AppTheme.fontFamily,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.3.sp
        )
    }
        }
    }
}

private enum class CategoryTypeTabIcon {
    LIVE,
    MOVIES,
    SERIES
}

@Composable
private fun CategoryTypeTab(
        label: String,
        selected: Boolean,
        focusRequester: FocusRequester?,
        icon: CategoryTypeTabIcon? = null,
        onFocused: (() -> Unit)? = null,
        onActivate: () -> Unit,
        onMoveLeft: (() -> Unit)? = null,
        onMoveRight: (() -> Unit)? = null,
        onMoveDown: (() -> Unit)? = null,
        onMoveUp: (() -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val shape = RoundedCornerShape(10.dp)
    val colors = AppTheme.colors
    val selectedTextColor =
            bestContrastText(colors.accentSelected, colors.textPrimary, colors.textOnAccent)
    val selectedOutlineColor = selectedTextColor.copy(alpha = 0.7f)
    val borderColor =
            when {
                isFocused -> colors.focus
                selected -> colors.accentSelected
                else -> colors.border
            }
    val backgroundColor =
            when {
                isFocused -> colors.accent
                selected -> colors.accentSelected
                else -> colors.surfaceAlt
            }
    val textColor =
            when {
                isFocused -> colors.textOnAccent
                selected -> selectedTextColor
                else -> colors.textPrimary
            }
    Box(
            modifier =
                    Modifier.then(
                                    if (focusRequester != null)
                                            Modifier.focusRequester(focusRequester)
                                    else Modifier
                            )
                            .onFocusChanged { state ->
                                if (state.isFocused) {
                                    onFocused?.invoke()
                                }
                            }
                            .focusable(interactionSource = interactionSource)
                            .onKeyEvent {
                                val isSelectKey =
                                        it.key == Key.Enter ||
                                                it.key == Key.NumPadEnter ||
                                                it.key == Key.DirectionCenter
                                when (it.type) {
                                    KeyEventType.KeyUp -> isSelectKey
                                    KeyEventType.KeyDown -> {
                                        when {
                                            onMoveLeft != null && it.key == Key.DirectionLeft -> {
                                                onMoveLeft()
                                                true
                                            }
                                            onMoveRight != null && it.key == Key.DirectionRight -> {
                                                onMoveRight()
                                                true
                                            }
                                    onMoveDown != null && it.key == Key.DirectionDown -> {
                                        onMoveDown()
                                        true
                                    }
                                    onMoveUp != null && it.key == Key.DirectionUp -> {
                                        onMoveUp()
                                        true
                                    }
                                    isSelectKey -> {
                                        onActivate()
                                        true
                                    }
                                            else -> false
                                        }
                                    }
                                    else -> false
                                }
                            }
                            .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    onClick = onActivate
                            )
                            .clip(shape)
                            .background(backgroundColor)
                            .border(1.dp, borderColor, shape)
                            .then(
                                    if (selected) {
                                        Modifier.border(2.dp, selectedOutlineColor, shape)
                                    } else {
                                        Modifier
                                    }
                            )
                            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Canvas(modifier = Modifier.size(14.dp)) {
                    val color = textColor
                    val stroke = 1.25.dp.toPx()
                    when (icon) {
                        CategoryTypeTabIcon.LIVE -> {
                            drawRoundRect(
                                    color = color,
                                    topLeft = Offset(1.5.dp.toPx(), 2.dp.toPx()),
                                    size = Size(11.dp.toPx(), 8.dp.toPx()),
                                    cornerRadius = CornerRadius(1.5.dp.toPx()),
                                    style = Stroke(width = stroke)
                            )
                            drawLine(
                                    color = color,
                                    start = Offset(4.dp.toPx(), 11.5.dp.toPx()),
                                    end = Offset(10.dp.toPx(), 11.5.dp.toPx()),
                                    strokeWidth = stroke,
                                    cap = StrokeCap.Round
                            )
                        }
                        CategoryTypeTabIcon.MOVIES -> {
                            drawRoundRect(
                                    color = color,
                                    topLeft = Offset(1.5.dp.toPx(), 2.dp.toPx()),
                                    size = Size(11.dp.toPx(), 10.dp.toPx()),
                                    cornerRadius = CornerRadius(1.dp.toPx()),
                                    style = Stroke(width = stroke)
                            )
                            drawLine(
                                    color = color,
                                    start = Offset(2.dp.toPx(), 5.dp.toPx()),
                                    end = Offset(12.dp.toPx(), 5.dp.toPx()),
                                    strokeWidth = stroke
                            )
                            drawLine(
                                    color = color,
                                    start = Offset(4.dp.toPx(), 2.5.dp.toPx()),
                                    end = Offset(4.dp.toPx(), 4.5.dp.toPx()),
                                    strokeWidth = stroke
                            )
                            drawLine(
                                    color = color,
                                    start = Offset(9.dp.toPx(), 2.5.dp.toPx()),
                                    end = Offset(9.dp.toPx(), 4.5.dp.toPx()),
                                    strokeWidth = stroke
                            )
                        }
                        CategoryTypeTabIcon.SERIES -> {
                            drawRoundRect(
                                    color = color,
                                    topLeft = Offset(1.dp.toPx(), 1.5.dp.toPx()),
                                    size = Size(9.dp.toPx(), 7.dp.toPx()),
                                    cornerRadius = CornerRadius(1.dp.toPx()),
                                    style = Stroke(width = stroke)
                            )
                            drawRoundRect(
                                    color = color,
                                    topLeft = Offset(4.dp.toPx(), 5.5.dp.toPx()),
                                    size = Size(9.dp.toPx(), 7.dp.toPx()),
                                    cornerRadius = CornerRadius(1.dp.toPx()),
                                    style = Stroke(width = stroke)
                            )
                        }
                    }
                }
            }
            Text(
                    text = label,
                    color = textColor,
                    fontSize = 13.sp,
                    fontFamily = AppTheme.fontFamily,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.6.sp
            )
        }
    }
}

@Composable
private fun SearchInput(
        query: String,
        onQueryChange: (String) -> Unit,
        placeholder: String,
        focusRequester: FocusRequester,
        modifier: Modifier = Modifier,
        onMoveLeft: (() -> Unit)? = null,
        onMoveRight: (() -> Unit)? = null,
        onMoveDown: (() -> Unit)? = null,
        onMoveUp: (() -> Unit)? = null,
        onSearch: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(12.dp)
    val textFieldFocusRequester = remember { FocusRequester() }
    val wrapperInteractionSource = remember { MutableInteractionSource() }
    val isWrapperFocused by wrapperInteractionSource.collectIsFocusedAsState()
    var isTextFieldFocused by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val colors = AppTheme.colors
    val inputMethodManager =
            remember(context) {
                context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            }

    val isAnyFocused = isWrapperFocused || isTextFieldFocused
    val borderColor = if (isAnyFocused) colors.focus else colors.borderStrong
    val backgroundColor = if (isAnyFocused) colors.surfaceAlt else colors.surface
    val triggerSearch = { onSearch?.invoke() }
    val triggerSearchAndDismissKeyboard = {
        triggerSearch()
        if (query.isNotBlank()) {
            keyboardController?.hide()
            focusRequester.requestFocus()
        }
    }
    val showKeyboard = {
        // toggleSoftInput is more reliable on Android TV
        @Suppress("DEPRECATION")
        inputMethodManager.toggleSoftInput(InputMethodManager.SHOW_FORCED, 0)
    }
    val activateTextField = {
        textFieldFocusRequester.requestFocus()
        showKeyboard()
    }

    Row(
            modifier =
                    modifier.clip(shape)
                            .background(backgroundColor)
                            .border(1.dp, borderColor, shape)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Focusable wrapper that receives D-pad focus without showing keyboard
        Box(
                modifier =
                        Modifier.weight(1f)
                                .focusRequester(focusRequester)
                                .focusable(interactionSource = wrapperInteractionSource)
                                .onKeyEvent {
                                    if (it.type != KeyEventType.KeyDown) {
                                        false
                                    } else if (it.key == Key.Enter ||
                                                    it.key == Key.NumPadEnter ||
                                                    it.key == Key.DirectionCenter
                                    ) {
                                        activateTextField()
                                        true
                                    } else if (onMoveLeft != null && it.key == Key.DirectionLeft) {
                                        onMoveLeft()
                                        true
                                    } else if (onMoveRight != null && it.key == Key.DirectionRight) {
                                        onMoveRight()
                                        true
                                    } else if (onMoveUp != null && it.key == Key.DirectionUp) {
                                        onMoveUp()
                                        true
                                    } else if (onMoveDown != null && it.key == Key.DirectionDown) {
                                        onMoveDown()
                                        true
                                    } else {
                                        false
                                    }
                                },
                contentAlignment = Alignment.CenterStart
        ) {
            BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle =
                            TextStyle(
                                    color = colors.textPrimary,
                                    fontSize = 13.sp,
                                    fontFamily = AppTheme.fontFamily,
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = 0.3.sp
                            ),
                    cursorBrush = SolidColor(colors.focus),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { triggerSearchAndDismissKeyboard() }),
                    modifier =
                            Modifier.fillMaxWidth()
                                    .focusRequester(textFieldFocusRequester)
                                    .onKeyEvent {
                                        if (it.type != KeyEventType.KeyDown) {
                                            false
                                        } else if (onMoveLeft != null &&
                                                it.key == Key.DirectionLeft
                                        ) {
                                            onMoveLeft()
                                            true
                                        } else if (onMoveRight != null &&
                                                it.key == Key.DirectionRight
                                        ) {
                                            onMoveRight()
                                            true
                                        } else if (onMoveUp != null && it.key == Key.DirectionUp) {
                                            onMoveUp()
                                            true
                                        } else if (onMoveDown != null &&
                                                it.key == Key.DirectionDown
                                        ) {
                                            onMoveDown()
                                            true
                                        } else {
                                            false
                                        }
                                    }
                                    .onFocusChanged { state ->
                                        isTextFieldFocused = state.isFocused
                                        // Return to wrapper when text field loses focus
                                        if (!state.isFocused && isWrapperFocused.not()) {
                                            // Focus will naturally go elsewhere
                                        }
                                    },
                    decorationBox = { innerTextField ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (query.isBlank()) {
                                Text(
                                        text = placeholder,
                                        color = colors.textSecondary,
                                        fontSize = 13.sp,
                                        fontFamily = AppTheme.fontFamily,
                                        letterSpacing = 0.3.sp
                                )
                            }
                            innerTextField()
                        }
                    }
            )
        }
    }
}

@Composable
fun SectionScreen(
        section: Section,
        contentRepository: ContentRepository,
        authConfig: AuthConfig,
        settings: SettingsState,
        onListViewChanged: (Boolean) -> Unit = {},
        navLayoutExpanded: Boolean,
        isPlaybackActive: Boolean,
        continueWatchingEntries: List<ContinueWatchingEntry>,
        contentItemFocusRequester: FocusRequester,
        resumeFocusId: String?,
        resumeFocusRequester: FocusRequester,
        onItemFocused: (ContentItem) -> Unit,
        onPlay: (ContentItem, List<ContentItem>) -> Unit,
        onPlayWithPosition: (ContentItem, List<ContentItem>, Long?) -> Unit,
        onMovieInfo: (ContentItem, List<ContentItem>) -> Unit,
        onMoveLeft: () -> Unit,
        onToggleFavorite: (ContentItem) -> Unit,
        onRemoveContinueWatching: (ContentItem) -> Unit,
        onSeriesPlaybackStart: (ContentItem) -> Unit,
        isItemFavorite: (ContentItem) -> Boolean
) {
    val shape = RoundedCornerShape(18.dp)
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    // Live uses landscape cards (3 cols at 100%), Movies/Series use poster cards (4 cols at 100%)
    val baseColumns = remember(settings.uiScale, section) {
        if (section == Section.LIVE) {
            kotlin.math.ceil(3.0 / settings.uiScale).toInt().coerceIn(3, 6)
        } else {
            kotlin.math.ceil(4.0 / settings.uiScale).toInt().coerceIn(4, 8)
        }
    }
    val columns = rememberReflowColumns(baseColumns, navLayoutExpanded)
    val posterFontScale = remember(columns, section) {
        if (section == Section.LIVE) 3f / columns.toFloat() else 4f / columns.toFloat()
    }
    val searchState = rememberDebouncedSearchState(key = section)
    var selectedSeries by remember { mutableStateOf<ContentItem?>(null) }
    var pendingSeries by remember { mutableStateOf<ContentItem?>(null) }
    var pendingSeriesInfo by remember { mutableStateOf<SeriesInfo?>(null) }
    var pendingSeriesReturnFocus by remember { mutableStateOf(false) }
    var pendingSeriesPlaybackTransition by remember { mutableStateOf(false) }
    var lastAllFocusedKey by remember(section) { mutableStateOf<String?>(null) }
    val searchFocusRequester = remember { FocusRequester() }
    val searchDownContentFocusRequester = remember { FocusRequester() }
    val viewToggleFocusRequester = remember { FocusRequester() }
    val episodesFocusRequester = remember { FocusRequester() }
    val gridState = rememberLazyGridState()
    val listState = rememberLazyListState()
    var pendingEpisodeFocus by remember { mutableStateOf(false) }
    LaunchedEffect(section) {
        selectedSeries = null
        pendingSeries = null
        pendingSeriesInfo = null
        pendingSeriesReturnFocus = false
        pendingSeriesPlaybackTransition = false
        pendingEpisodeFocus = false
    }

    LaunchedEffect(pendingSeries?.streamId, authConfig) {
        val item = pendingSeries ?: return@LaunchedEffect
        val infoResult = runCatching { contentRepository.loadSeriesInfo(item, authConfig) }
        val info = infoResult.getOrNull()
        if (info == null) {
            val message =
                if (infoResult.exceptionOrNull() != null) {
                    "Failed to load content info"
                } else {
                    "No details available"
                }
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
        pendingSeriesInfo = info
        runCatching { contentRepository.loadSeriesSeasons(item.streamId, authConfig) }
        runCatching { contentRepository.loadSeriesEpisodes(item.streamId, authConfig) }
        if (pendingSeries?.streamId != item.streamId) return@LaunchedEffect
        pendingSeries = null
        selectedSeries = item
    }

    val activeQuery = searchState.debouncedQuery
    val pagerFlow =
            remember(section, authConfig, activeQuery) {
                if (activeQuery.isBlank()) {
                    contentRepository.pager(section, authConfig).flow
                } else {
                    contentRepository.searchPager(section, activeQuery, authConfig).flow
                }
            }
    val lazyItems = pagerFlow.collectAsLazyPagingItems()
    val searchDownTargetIndex =
            if (lazyItems.itemCount == 0) -1
            else if (settings.listViewEnabled) 0
            else (columns - 1).coerceAtMost(lazyItems.itemCount - 1)
    val headerDownFocusRequester =
            if (settings.listViewEnabled) contentItemFocusRequester
            else searchDownContentFocusRequester

    LaunchedEffect(settings.listViewEnabled, columns) {
        if (settings.listViewEnabled) {
            listState.scrollToItem(gridState.firstVisibleItemIndex.coerceAtLeast(0))
        } else {
            gridState.scrollToItem(listState.firstVisibleItemIndex.coerceAtLeast(0))
        }
    }

    // Don't auto-focus content - user must press Right to navigate there

    BackHandler(enabled = selectedSeries != null) {
        selectedSeries?.let(onItemFocused)
        // Request focus immediately before state change to avoid focus flashing to MenuButton
        runCatching { contentItemFocusRequester.requestFocus() }
        pendingSeriesReturnFocus = true
        selectedSeries = null
    }

    LaunchedEffect(pendingSeriesReturnFocus, selectedSeries, lazyItems.itemCount, resumeFocusId) {
        if (pendingSeriesReturnFocus && selectedSeries == null) {
            // Wait for items to be available
            if (lazyItems.itemCount == 0) return@LaunchedEffect
            val shouldResume =
                    resumeFocusId != null &&
                            lazyItems.itemSnapshotList.items.any { it.id == resumeFocusId }
            val requester =
                    if (shouldResume) {
                        resumeFocusRequester
                    } else {
                        contentItemFocusRequester
                    }
            requestFocusWithFrameRetries(requester, frameRetries = 2)
            pendingSeriesReturnFocus = false
        }
    }

    LaunchedEffect(pendingSeriesPlaybackTransition, isPlaybackActive) {
        if (!pendingSeriesPlaybackTransition) return@LaunchedEffect
        if (isPlaybackActive) {
            pendingSeriesPlaybackTransition = false
            return@LaunchedEffect
        }
        delay(1500)
        if (!isPlaybackActive) {
            pendingSeriesPlaybackTransition = false
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
                modifier =
                        Modifier.fillMaxSize()
                                .padding(start = 32.dp, end = 32.dp, top = 4.dp, bottom = 12.dp)
                                .clip(shape)
                                .background(
                                        Brush.verticalGradient(
                                                colors =
                                                        listOf(AppTheme.colors.background, AppTheme.colors.backgroundAlt)
                                        )
                                )
                                .border(1.dp, AppTheme.colors.border, shape)
                                .padding(20.dp)
        ) {
            if (selectedSeries != null) {
                val activeSeries = selectedSeries!!
                val closeSeriesDetails = {
                    pendingSeriesPlaybackTransition = false
                    onItemFocused(activeSeries)
                    runCatching { contentItemFocusRequester.requestFocus() }
                    pendingSeriesReturnFocus = true
                    selectedSeries = null
                    pendingSeriesInfo = null
                    pendingEpisodeFocus = false
                }
                val dismissSeriesDetailsForPlayback = {
                    pendingSeriesPlaybackTransition = true
                    selectedSeries = null
                    pendingSeriesInfo = null
                    pendingEpisodeFocus = false
                    pendingSeriesReturnFocus = false
                }
                FullscreenSeriesDetailsDialog(onDismissRequest = closeSeriesDetails) {
                    SeriesSeasonsScreen(
                            seriesItem = activeSeries,
                            contentRepository = contentRepository,
                            authConfig = authConfig,
                            continueWatchingEntries = continueWatchingEntries,
                            contentItemFocusRequester = contentItemFocusRequester,
                            resumeFocusId = resumeFocusId,
                            resumeFocusRequester = resumeFocusRequester,
                            episodesFocusRequester = episodesFocusRequester,
                            pendingEpisodeFocus = pendingEpisodeFocus,
                            onEpisodeFocusHandled = { pendingEpisodeFocus = false },
                            onItemFocused = onItemFocused,
                            onPlay = { playItem, items ->
                                dismissSeriesDetailsForPlayback()
                                onSeriesPlaybackStart(activeSeries)
                                onPlay(playItem, items)
                            },
                            onPlayWithPosition = { playItem, items, position ->
                                dismissSeriesDetailsForPlayback()
                                onSeriesPlaybackStart(activeSeries)
                                onPlayWithPosition(playItem, items, position)
                            },
                            onMoveLeft = {},
                            onBack = closeSeriesDetails,
                            onToggleFavorite = onToggleFavorite,
                            onRemoveContinueWatching = onRemoveContinueWatching,
                            isItemFavorite = isItemFavorite,
                            prefetchedInfo = pendingSeriesInfo,
                            focusPlayOnOpen = true
                    )
                }
            } else {
                Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                ) {
                    if (lazyItems.loadState.refresh is LoadState.Loading && lazyItems.itemCount == 0) {
                        Text(
                                text =
                                        if (activeQuery.isBlank()) "Loading content..."
                                        else "Searching...",
                                color = AppTheme.colors.textSecondary,
                                fontSize = 14.sp,
                                fontFamily = AppTheme.fontFamily,
                                letterSpacing = 0.6.sp,
                                modifier =
                                        Modifier.focusRequester(contentItemFocusRequester).focusable()
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    ContentViewToggle(
                            isListView = settings.listViewEnabled,
                            focusRequester = viewToggleFocusRequester,
                            onToggle = { onListViewChanged(!settings.listViewEnabled) },
                            onMoveLeft = onMoveLeft,
                            onMoveRight = { searchFocusRequester.requestFocus() },
                            onMoveDown = {
                                if (searchDownTargetIndex >= 0) {
                                    val focused =
                                            runCatching {
                                                headerDownFocusRequester.requestFocus()
                                            }.getOrDefault(false)
                                    if (!focused) {
                                        coroutineScope.launch {
                                            if (settings.listViewEnabled) {
                                                runCatching { listState.scrollToItem(searchDownTargetIndex) }
                                            } else {
                                                runCatching { gridState.scrollToItem(searchDownTargetIndex) }
                                            }
                                            withFrameNanos {}
                                            runCatching {
                                                headerDownFocusRequester.requestFocus()
                                            }
                                        }
                                    }
                                }
                            }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    SearchInput(
                            query = searchState.query,
                            onQueryChange = { searchState.query = it },
                            placeholder = "Search...",
                            focusRequester = searchFocusRequester,
                            modifier = Modifier.width(240.dp),
                            onMoveLeft = { viewToggleFocusRequester.requestFocus() },
                            onMoveDown = {
                                val targetIndex = searchDownTargetIndex
                                val hasSearchDownTarget = targetIndex >= 0
                                val focused =
                                    if (hasSearchDownTarget) {
                                        runCatching {
                                            headerDownFocusRequester.requestFocus()
                                        }.getOrDefault(false)
                                    } else {
                                        false
                                    }
                                if (!focused) {
                                    if (hasSearchDownTarget) {
                                        coroutineScope.launch {
                                                if (settings.listViewEnabled) {
                                                    runCatching { listState.scrollToItem(targetIndex) }
                                                } else {
                                                    runCatching { gridState.scrollToItem(targetIndex) }
                                                }
                                            withFrameNanos {}
                                            val focusedAfterScroll =
                                                    runCatching {
                                                        headerDownFocusRequester.requestFocus()
                                                    }.getOrDefault(false)
                                            if (!focusedAfterScroll) {
                                                runCatching { contentItemFocusRequester.requestFocus() }
                                            }
                                        }
                                    } else {
                                        runCatching { contentItemFocusRequester.requestFocus() }
                                    }
                                }
                            },
                            onSearch = { searchState.performSearch() }
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (lazyItems.loadState.refresh is LoadState.Error) {
                    Text(
                            text =
                                    if (activeQuery.isBlank()) "Content failed to load"
                                    else "Search failed to load",
                            color = AppTheme.colors.error,
                            fontSize = 14.sp,
                            fontFamily = AppTheme.fontFamily,
                            letterSpacing = 0.6.sp,
                            modifier =
                                    Modifier.focusRequester(contentItemFocusRequester).focusable()
                    )
                } else if (
                        lazyItems.itemCount == 0 &&
                                lazyItems.loadState.refresh !is LoadState.Loading
                ) {
                    Text(
                            text =
                                    if (activeQuery.isBlank()) "No content yet"
                                    else "No results found",
                            color = AppTheme.colors.textSecondary,
                            fontSize = 14.sp,
                            fontFamily = AppTheme.fontFamily,
                            letterSpacing = 0.6.sp,
                            modifier =
                                    Modifier.focusRequester(contentItemFocusRequester).focusable()
                    )
                } else {
                    if (settings.listViewEnabled) {
                        LazyColumn(
                                state = listState,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth().weight(1f)
                        ) {
                            items(
                                    count = lazyItems.itemCount,
                                    key = { index ->
                                        lazyItems[index]?.let { "${stableContentKey(it)}#$index" }
                                                ?: "item-placeholder-$index"
                                    }
                            ) { index ->
                                val item = lazyItems[index]
                                if (item == null) {
                                    Box(
                                            modifier = Modifier.fillMaxWidth().height(72.dp),
                                            contentAlignment = Alignment.CenterStart
                                    ) {
                                        Text(
                                                text = "Loading...",
                                                color = AppTheme.colors.textSecondary,
                                                fontSize = 12.sp,
                                                fontFamily = AppTheme.fontFamily
                                        )
                                    }
                                } else {
                                    val itemFocusKey = "${item.contentType.name}:${item.id}"
                                    val requester =
                                            when {
                                                section == Section.ALL && itemFocusKey == lastAllFocusedKey ->
                                                        resumeFocusRequester
                                                item.id == resumeFocusId -> resumeFocusRequester
                                                index == 0 -> contentItemFocusRequester
                                                index == searchDownTargetIndex -> searchDownContentFocusRequester
                                                else -> null
                                            }
                                    ContentListItem(
                                            item = item,
                                            focusRequester = requester,
                                            additionalFocusRequesters =
                                                    buildList {
                                                        if (index == 0 && settings.listViewEnabled) {
                                                            add(headerDownFocusRequester)
                                                        }
                                                        if (item.id == resumeFocusId && requester != resumeFocusRequester) {
                                                            add(resumeFocusRequester)
                                                        }
                                                        if (index == searchDownTargetIndex &&
                                                                !settings.listViewEnabled &&
                                                                requester != searchDownContentFocusRequester
                                                        ) {
                                                            add(searchDownContentFocusRequester)
                                                        }
                                                    },
                                            isFavorite = isItemFavorite(item),
                                            onActivate = {
                                                if (section == Section.ALL) {
                                                    lastAllFocusedKey = itemFocusKey
                                                }
                                                if (item.contentType == ContentType.SERIES &&
                                                                item.containerExtension.isNullOrBlank()
                                                ) {
                                                    pendingSeries = item
                                                } else if (item.contentType == ContentType.MOVIES) {
                                                    pendingSeries = null
                                                    onMovieInfo(item, lazyItems.itemSnapshotList.items)
                                                } else {
                                                    pendingSeries = null
                                                    onPlay(item, lazyItems.itemSnapshotList.items)
                                                }
                                            },
                                            onFocused = {
                                                if (section == Section.ALL) lastAllFocusedKey = itemFocusKey
                                                onItemFocused(item)
                                            },
                                            onMoveLeft = onMoveLeft,
                                            onMoveRight = { searchFocusRequester.requestFocus() },
                                            onMoveUp =
                                                    if (index == 0) {
                                                        { searchFocusRequester.requestFocus() }
                                                    } else {
                                                        null
                                                    },
                                            onLongClick = { onToggleFavorite(item) }
                                    )
                                }
                            }
                        }
                    } else {
                    LazyVerticalGrid(
                            columns = GridCells.Fixed(columns),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            state = gridState
                    ) {
                        items(
                                count = lazyItems.itemCount,
                                key = { index ->
                                    lazyItems[index]?.let { "${stableContentKey(it)}#$index" } ?: "item-placeholder-$index"
                                }
                        ) { index ->
                            val item = lazyItems[index]
                            val itemFocusKey =
                                    item?.let { "${it.contentType.name}:${it.id}" }
                            val requester =
                                    when {
                                        index == searchDownTargetIndex ->
                                                searchDownContentFocusRequester
                                        section == Section.ALL &&
                                                itemFocusKey != null &&
                                                itemFocusKey == lastAllFocusedKey ->
                                                resumeFocusRequester
                                        item?.id != null && item.id == resumeFocusId ->
                                                resumeFocusRequester
                                        index == 0 -> contentItemFocusRequester
                                        else -> null
                                    }
                            val isLeftEdge = index % columns == 0
                            val isRightEdge =
                                    ((index + 1) % columns == 0) ||
                                            index == lazyItems.itemCount - 1
                            val isTopRow = index < columns
                            val seriesCardMeta =
                                    rememberSeriesCardMeta(item, contentRepository, authConfig)
                            val useContrastText =
                                    section == Section.ALL &&
                                            (item?.contentType == ContentType.MOVIES ||
                                                    item?.contentType == ContentType.SERIES)
                            val posterHint =
                                    section == Section.ALL ||
                                            section == Section.MOVIES ||
                                            section == Section.SERIES
                            val forceDarkText =
                                    if (section == Section.ALL) {
                                        item?.contentType == ContentType.LIVE
                                    } else {
                                        section == Section.LIVE
                                    }
                            ContentCard(
                                    item = item,
                                    subtitleOverride = seriesCardMeta.subtitle,
                                    showComingSoonBadge = seriesCardMeta.isComingSoon,
                                    focusRequester = requester,
                                    isLeftEdge = isLeftEdge,
                                    isRightEdge = isRightEdge,
                                    isFavorite = item != null && isItemFavorite(item),
                                    onActivate =
                                            if (item != null) {
                                                {
                                                    if (section == Section.ALL) {
                                                        lastAllFocusedKey =
                                                                "${item.contentType.name}:${item.id}"
                                                    }
                                                    if (item.contentType == ContentType.SERIES &&
                                                                    item.containerExtension
                                                                            .isNullOrBlank()
                                                    ) {
                                                        pendingSeries = item
                                                    } else if (item.contentType == ContentType.MOVIES) {
                                                        pendingSeries = null
                                                        onMovieInfo(
                                                                item,
                                                                lazyItems.itemSnapshotList.items
                                                        )
                                                    } else {
                                                        pendingSeries = null
                                                        onPlay(
                                                                item,
                                                                lazyItems.itemSnapshotList.items
                                                        )
                                                    }
                                                }
                                            } else {
                                                null
                                            },
                                    onFocused = { focusedItem ->
                                        if (section == Section.ALL) {
                                            lastAllFocusedKey =
                                                    "${focusedItem.contentType.name}:${focusedItem.id}"
                                        }
                                        onItemFocused(focusedItem)
                                    },
                                    onMoveLeft = onMoveLeft,
                                    onMoveRight = { searchFocusRequester.requestFocus() },
                                    onMoveUp =
                                            if (isTopRow) {
                                                { searchFocusRequester.requestFocus() }
                                            } else {
                                                null
                                            },
                                    onLongClick =
                                            if (item != null) {
                                                { onToggleFavorite(item) }
                                            } else {
                                                null
                                            },
                                    forceDarkText = forceDarkText,
                                    useContrastText = useContrastText,
                                    isPoster = posterHint,
                                    fontScaleFactor = if (posterHint) posterFontScale else 1f,
                                    enabled = selectedSeries == null
                            )
                        }
                    }
                    }
                }
            }
        }
        if (pendingSeriesPlaybackTransition && selectedSeries == null && !isPlaybackActive) {
            Box(
                    modifier =
                            Modifier.fillMaxSize()
                                    .background(
                                            Brush.verticalGradient(
                                                    colors =
                                                            listOf(
                                                                    AppTheme.colors.background,
                                                                    AppTheme.colors.backgroundAlt
                                                            )
                                            )
                                    )
            )
        }
    }
}

@Composable
internal fun LocalFilesScreen(
        settings: SettingsState,
        files: List<LocalFileItem>,
        contentItemFocusRequester: FocusRequester,
        resumeFocusId: String?,
        resumeFocusRequester: FocusRequester,
        onPickFiles: () -> Unit,
        onRefresh: () -> Unit,
        onPlayFile: (Int) -> Unit,
        localResumePositionMsForUri: (Uri) -> Long? = { null },
        onMoveLeft: () -> Unit,
        showBackButton: Boolean = false,
        onBack: () -> Unit = {}
) {
    val shape = RoundedCornerShape(18.dp)
    val backFocusRequester = remember { FocusRequester() }
    val scanFocusRequester = remember { FocusRequester() }
    val refreshFocusRequester = remember { FocusRequester() }
    val emptyFocusRequester = remember { FocusRequester() }
    val useStackedHeader = settings.uiScale >= 1.2f
    val handleMoveLeft: () -> Unit =
            if (showBackButton) {
                { backFocusRequester.requestFocus() }
            } else {
                onMoveLeft
            }

    // Focus is managed by user navigation - no auto-focus on screen load

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
                modifier =
                        Modifier.fillMaxSize()
                                .padding(start = 32.dp, end = 32.dp, top = 4.dp, bottom = 12.dp)
                                .clip(shape)
                                .background(
                                        Brush.verticalGradient(
                                                colors =
                                                        listOf(AppTheme.colors.background, AppTheme.colors.backgroundAlt)
                                        )
                                )
                                .border(1.dp, AppTheme.colors.border, shape)
                                .padding(20.dp)
        ) {
            val backButton: @Composable () -> Unit = {
                if (showBackButton) {
                    FocusableButton(
                            onClick = onBack,
                            colors =
                                    ButtonDefaults.buttonColors(
                                            containerColor = AppTheme.colors.accentMutedAlt,
                                            contentColor = AppTheme.colors.textPrimary
                                    ),
                            modifier =
                                    Modifier.height(40.dp)
                                            .focusRequester(backFocusRequester)
                                            .onPreviewKeyEvent {
                                                if (it.type != KeyEventType.KeyDown) {
                                                    false
                                                } else if (it.key == Key.DirectionRight ||
                                                        it.key == Key.DirectionDown
                                                ) {
                                                    if (it.key == Key.DirectionDown &&
                                                            files.isEmpty()
                                                    ) {
                                                        emptyFocusRequester.requestFocus()
                                                    } else {
                                                        contentItemFocusRequester.requestFocus()
                                                    }
                                                    true
                                                } else {
                                                    false
                                                }
                                            }
                    ) {
                        Text(
                                text = "Back",
                                fontSize = 13.sp,
                                fontFamily = AppTheme.fontFamily,
                                fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            val scanButton: @Composable () -> Unit = {
                FocusableButton(
                        onClick = onPickFiles,
                        colors =
                                ButtonDefaults.buttonColors(
                                        containerColor = AppTheme.colors.accent,
                                        contentColor = AppTheme.colors.textOnAccent
                                ),
                        modifier =
                                Modifier.height(42.dp)
                                        .focusRequester(contentItemFocusRequester)
                                        .onKeyEvent {
                                            if (it.type != KeyEventType.KeyDown) {
                                                false
                                            } else if (it.key == Key.DirectionLeft) {
                                                handleMoveLeft()
                                                true
                                            } else if (it.key == Key.DirectionRight) {
                                                refreshFocusRequester.requestFocus()
                                                true
                                            } else if (it.key == Key.DirectionDown &&
                                                            files.isNotEmpty()
                                            ) {
                                                scanFocusRequester.requestFocus()
                                                true
                                            } else if (it.key == Key.DirectionDown &&
                                                            files.isEmpty()
                                            ) {
                                                emptyFocusRequester.requestFocus()
                                                true
                                            } else {
                                                false
                                            }
                                        }
                ) {
                    Text(
                            text = "Scan for media",
                            fontSize = 14.sp,
                            fontFamily = AppTheme.fontFamily,
                            fontWeight = FontWeight.SemiBold
                    )
                }
            }
            val refreshButton: @Composable () -> Unit = {
                FocusableButton(
                        onClick = onRefresh,
                        colors =
                                ButtonDefaults.buttonColors(
                                        containerColor = AppTheme.colors.accentMuted,
                                        contentColor = AppTheme.colors.textPrimary
                                ),
                        modifier =
                                Modifier.height(42.dp)
                                        .focusRequester(refreshFocusRequester)
                                        .onKeyEvent {
                                            if (it.type != KeyEventType.KeyDown) {
                                                false
                                            } else if (it.key == Key.DirectionLeft) {
                                                contentItemFocusRequester.requestFocus()
                                                true
                                            } else if (it.key == Key.DirectionDown) {
                                                if (files.isNotEmpty()) {
                                                    scanFocusRequester.requestFocus()
                                                } else {
                                                    emptyFocusRequester.requestFocus()
                                                }
                                                true
                                            } else {
                                                false
                                            }
                                        }
                ) {
                    Text(
                            text = "Refresh",
                            fontSize = 14.sp,
                            fontFamily = AppTheme.fontFamily,
                            fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (useStackedHeader) {
                Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                    ) {
                        backButton()
                    }
                    Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        scanButton()
                        refreshButton()
                    }
                }
            } else {
                Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    backButton()
                    Spacer(modifier = Modifier.weight(1f))
                    scanButton()
                    refreshButton()
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (files.isEmpty()) {
                val emptyInteractionSource = remember { MutableInteractionSource() }
                val isEmptyFocused by emptyInteractionSource.collectIsFocusedAsState()
                val emptyBorderColor =
                        if (isEmptyFocused) AppTheme.colors.focus else AppTheme.colors.borderStrong
                Box(
                        modifier =
                                Modifier.fillMaxWidth()
                                        .border(1.dp, emptyBorderColor, RoundedCornerShape(14.dp))
                                        .padding(horizontal = 16.dp, vertical = 14.dp)
                                        .focusRequester(emptyFocusRequester)
                                        .focusable(interactionSource = emptyInteractionSource)
                                        .onKeyEvent {
                                            if (it.type != KeyEventType.KeyDown) {
                                                false
                                            } else if (it.key == Key.DirectionUp) {
                                                contentItemFocusRequester.requestFocus()
                                                true
                                            } else if (it.key == Key.DirectionLeft) {
                                                handleMoveLeft()
                                                true
                                            } else {
                                                false
                                            }
                                        }
                ) {
                    Text(
                            text = "No media files found. Press the button to scan your device.",
                            color = AppTheme.colors.textSecondary,
                            fontSize = 14.sp,
                            fontFamily = AppTheme.fontFamily,
                            letterSpacing = 0.6.sp
                    )
                }
            } else {
                // Group files by volume name
                val groupedFiles = files.groupBy { it.volumeName }
                var globalIndex = 0

                LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth().weight(1f)
                ) {
                    groupedFiles.forEach { (volumeName, volumeFiles) ->
                        // Volume header
                        item(key = "header_$volumeName") {
                            Row(
                                    modifier =
                                            Modifier.fillMaxWidth()
                                                    .padding(top = 8.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                        modifier =
                                                Modifier.weight(1f)
                                                        .height(1.dp)
                                                        .background(AppTheme.colors.borderStrong)
                                )
                                Text(
                                        text = volumeName,
                                        color = AppTheme.colors.textTertiary,
                                        fontSize = 12.sp,
                                        fontFamily = AppTheme.fontFamily,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp,
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                )
                                Box(
                                        modifier =
                                                Modifier.weight(1f)
                                                        .height(1.dp)
                                                        .background(AppTheme.colors.borderStrong)
                                )
                            }
                        }

                        // Files in this volume
                        val startIndex = globalIndex
                        itemsIndexed(volumeFiles, key = { _, item -> item.uri }) { localIndex, item
                            ->
                            val itemIndex = startIndex + localIndex
                            val actionInteractionSource = remember { MutableInteractionSource() }
                            val isActionFocused by actionInteractionSource.collectIsFocusedAsState()
                            val hasResumePosition =
                                (localResumePositionMsForUri(item.uri) ?: 0L) > 0L
                            val actionLabel = if (hasResumePosition) "Resume play" else "Play"
                            val borderColor =
                                    if (isActionFocused) AppTheme.colors.focus else AppTheme.colors.borderStrong
                            val backgroundColor =
                                    if (isActionFocused) AppTheme.colors.border else AppTheme.colors.surface

                            val actionFocusRequester =
                                    when {
                                        item.uri.toString() == resumeFocusId -> resumeFocusRequester
                                        itemIndex == 0 -> scanFocusRequester
                                        else -> null
                                    }

                            val isFirstItem = itemIndex == 0

                            Row(
                                    modifier =
                                            Modifier.fillMaxWidth()
                                                    .background(
                                                            backgroundColor,
                                                            RoundedCornerShape(12.dp)
                                                    )
                                                    .border(
                                                            1.dp,
                                                            borderColor,
                                                            RoundedCornerShape(12.dp)
                                                    )
                                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Media type indicator
                                val mediaIcon =
                                        if (item.mediaType == LocalMediaType.AUDIO) "\uD83C\uDFB5"
                                        else "\uD83C\uDFAC"
                                Text(
                                        text = mediaIcon,
                                        fontSize = 14.sp,
                                        modifier = Modifier.padding(end = 12.dp)
                                )
                                Text(
                                        text = item.displayName,
                                        color = AppTheme.colors.textPrimary,
                                        fontSize = 15.sp,
                                        fontFamily = AppTheme.fontFamily,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                FocusableButton(
                                        onClick = { onPlayFile(itemIndex) },
                                        interactionSource = actionInteractionSource,
                                        colors =
                                                if (hasResumePosition) {
                                                    ButtonDefaults.buttonColors(
                                                            containerColor = AppTheme.colors.accent,
                                                            contentColor = AppTheme.colors.textOnAccent
                                                    )
                                                } else {
                                                    ButtonDefaults.buttonColors(
                                                            containerColor = AppTheme.colors.accentMuted,
                                                            contentColor = AppTheme.colors.textPrimary
                                                    )
                                                },
                                        modifier =
                                                Modifier.height(38.dp)
                                                        .then(
                                                                if (actionFocusRequester != null) {
                                                                    Modifier.focusRequester(actionFocusRequester)
                                                                } else {
                                                                    Modifier
                                                                }
                                                        )
                                                        .onKeyEvent {
                                                            if (it.type != KeyEventType.KeyDown) {
                                                                false
                                                            } else if (it.key == Key.DirectionLeft) {
                                                                handleMoveLeft()
                                                                true
                                                            } else if (it.key == Key.DirectionUp && isFirstItem) {
                                                                refreshFocusRequester.requestFocus()
                                                                true
                                                            } else {
                                                                false
                                                            }
                                                        }
                                ) {
                                    Text(
                                            text = actionLabel,
                                            fontSize = 12.sp,
                                            fontFamily = AppTheme.fontFamily,
                                            fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                        globalIndex += volumeFiles.size
                    }
                }
            }
        }
    }
}

private enum class FavoritesView {
    MENU,
    ITEMS,
    CATEGORIES
}

private data class ThumbnailSpec(val iconRes: Int, val brush: Brush)

private fun categoryThumbnail(type: ContentType): ThumbnailSpec {
    return when (type) {
        ContentType.LIVE ->
                ThumbnailSpec(
                        iconRes = R.drawable.ic_category_live,
                        brush =
                                Brush.linearGradient(
                                        colors = listOf(Color(0xFF00B3A6), Color(0xFF0E6E76))
                                )
                )
        ContentType.MOVIES ->
                ThumbnailSpec(
                        iconRes = R.drawable.ic_category_movies,
                        brush =
                                Brush.linearGradient(
                                        colors = listOf(Color(0xFFE9892A), Color(0xFF9E2A2B))
                                )
                )
        ContentType.SERIES ->
                ThumbnailSpec(
                        iconRes = R.drawable.ic_category_series,
                        brush =
                                Brush.linearGradient(
                                        colors = listOf(Color(0xFF7C6BFF), Color(0xFF2F2D6E))
                                )
                )
    }
}

@Composable
private fun favoritesMenuThumbnail(isItems: Boolean): ThumbnailSpec {
    return if (isItems) {
        ThumbnailSpec(
                iconRes = R.drawable.ic_favorites_items,
                brush = Brush.linearGradient(colors = listOf(AppTheme.colors.warning, Color(0xFFB86B1B)))
        )
    } else {
        ThumbnailSpec(
                iconRes = R.drawable.ic_favorites_categories,
                brush = Brush.linearGradient(colors = listOf(Color(0xFF70D6FF), Color(0xFF2D5B8A)))
        )
    }
}

@Composable
fun FavoritesScreen(
        contentRepository: ContentRepository,
        authConfig: AuthConfig,
        settings: SettingsState,
        onListViewChanged: (Boolean) -> Unit = {},
        navLayoutExpanded: Boolean,
        isPlaybackActive: Boolean,
        favoriteContentItems: List<ContentItem>,
        favoriteCategoryItems: List<CategoryItem>,
        hasFavoriteContentKeys: Boolean,
        hasFavoriteCategoryKeys: Boolean,
        continueWatchingEntries: List<ContinueWatchingEntry>,
        contentItemFocusRequester: FocusRequester,
        resumeFocusId: String?,
        resumeFocusRequester: FocusRequester,
        onItemFocused: (ContentItem) -> Unit,
        onPlay: (ContentItem, List<ContentItem>) -> Unit,
        onPlayWithPosition: (ContentItem, List<ContentItem>, Long?) -> Unit,
        onMovieInfo: (ContentItem, List<ContentItem>) -> Unit,
        onMoveLeft: () -> Unit,
        onToggleFavorite: (ContentItem) -> Unit,
        onRemoveContinueWatching: (ContentItem) -> Unit,
        onToggleCategoryFavorite: (CategoryItem) -> Unit,
        isItemFavorite: (ContentItem) -> Boolean,
        onSeriesPlaybackStart: (ContentItem) -> Unit,
        isCategoryFavorite: (CategoryItem) -> Boolean
) {
    val shape = RoundedCornerShape(18.dp)
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    // Poster content scales with UI, categories stay fixed
    val basePosterColumns = remember(settings.uiScale) {
        kotlin.math.ceil(4.0 / settings.uiScale).toInt().coerceIn(4, 8)
    }
    val baseLiveColumns = remember(settings.uiScale) {
        kotlin.math.ceil(3.0 / settings.uiScale).toInt().coerceIn(3, 6)
    }
    val posterColumns = rememberReflowColumns(basePosterColumns, navLayoutExpanded)
    val liveColumns = rememberReflowColumns(baseLiveColumns, navLayoutExpanded)
    val posterFontScale = remember(posterColumns) { 4f / posterColumns.toFloat() }
    val categoryColumns = rememberReflowColumns(3, navLayoutExpanded)
    var activeView by remember { mutableStateOf(FavoritesView.MENU) }
    var selectedCategory by remember { mutableStateOf<CategoryItem?>(null) }
    var selectedSeries by remember { mutableStateOf<ContentItem?>(null) }
    var pendingSeries by remember { mutableStateOf<ContentItem?>(null) }
    var pendingSeriesInfo by remember { mutableStateOf<SeriesInfo?>(null) }
    var pendingSeriesReturnFocus by remember { mutableStateOf(false) }
    var pendingSeriesPlaybackTransition by remember { mutableStateOf(false) }
    var pendingViewFocus by remember { mutableStateOf(false) }
    var pendingCategoryEnterFocus by remember { mutableStateOf(false) }
    var pendingCategoryReturnFocus by remember { mutableStateOf(false) }
    var returnFocusItem by remember { mutableStateOf<ContentItem?>(null) }
    var lastSelectedFavoriteCategoryId by remember { mutableStateOf<String?>(null) }
    var lastSelectedFavoriteCategoryIndex by remember { mutableIntStateOf(0) }
    var lastMenuSelection by remember { mutableStateOf(FavoritesView.ITEMS) }
    val menuFocusRequesters = remember { listOf(FocusRequester(), FocusRequester()) }
    val backFocusRequester = remember { FocusRequester() }
    val backDownFocusRequester = remember { FocusRequester() }
    val itemsFirstFocusRequester = remember { FocusRequester() }
    val returnFocusFocusRequester = remember { FocusRequester() }
    val episodesFocusRequester = remember { FocusRequester() }
    var pendingEpisodeFocus by remember { mutableStateOf(false) }
    var selectedCategoryContentCount by remember { mutableIntStateOf(0) }
    val gridState = rememberLazyGridState()
    val categoryContentGridState = rememberLazyGridState()
    val listState = rememberLazyListState()
    val favoriteCategoryListState = rememberLazyListState()
    val categoryContentListState = rememberLazyListState()
    val viewToggleFocusRequester = remember { FocusRequester() }
    val sortedContent =
            remember(favoriteContentItems) {
                favoriteContentItems.sortedBy { it.title.lowercase() }
            }
    val sortedCategories =
            remember(favoriteCategoryItems) {
                favoriteCategoryItems.sortedBy { it.name.lowercase() }
            }

    LaunchedEffect(activeView) {
        if (activeView == FavoritesView.MENU) {
            selectedCategory = null
            selectedSeries = null
            pendingSeries = null
            pendingSeriesInfo = null
            pendingSeriesReturnFocus = false
            pendingSeriesPlaybackTransition = false
            pendingCategoryEnterFocus = false
            pendingCategoryReturnFocus = false
            pendingEpisodeFocus = false
        }
    }

    LaunchedEffect(pendingSeries?.streamId, authConfig) {
        val item = pendingSeries ?: return@LaunchedEffect
        val infoResult = runCatching { contentRepository.loadSeriesInfo(item, authConfig) }
        val info = infoResult.getOrNull()
        if (info == null) {
            val message =
                if (infoResult.exceptionOrNull() != null) {
                    "Failed to load content info"
                } else {
                    "No details available"
                }
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
        pendingSeriesInfo = info
        runCatching { contentRepository.loadSeriesSeasons(item.streamId, authConfig) }
        runCatching { contentRepository.loadSeriesEpisodes(item.streamId, authConfig) }
        if (pendingSeries?.streamId != item.streamId) return@LaunchedEffect
        pendingSeries = null
        selectedSeries = item
    }

    // Focus is managed by user navigation - no auto-focus on screen load

    BackHandler(
            enabled =
                    selectedSeries != null ||
                            selectedCategory != null ||
                            activeView != FavoritesView.MENU
    ) {
        if (selectedSeries != null) {
            pendingSeriesPlaybackTransition = false
            onItemFocused(selectedSeries!!)
            // Request focus immediately before state change to avoid focus flashing to MenuButton
            runCatching { contentItemFocusRequester.requestFocus() }
            pendingSeriesReturnFocus = true
            selectedSeries = null
            pendingEpisodeFocus = false
        } else if (selectedCategory != null) {
            // Request focus immediately before state change
            runCatching { contentItemFocusRequester.requestFocus() }
            selectedCategory = null
            pendingViewFocus = true
            pendingCategoryEnterFocus = false
            pendingCategoryReturnFocus = true
        } else {
            lastMenuSelection = activeView
            activeView = FavoritesView.MENU
            pendingViewFocus = true
            pendingCategoryEnterFocus = false
            pendingCategoryReturnFocus = false
        }
    }

    LaunchedEffect(pendingSeriesReturnFocus, selectedSeries) {
        if (pendingSeriesReturnFocus && selectedSeries == null) {
            val returnId = returnFocusItem?.id
            val requester = when {
                returnId != null && returnId == resumeFocusId -> resumeFocusRequester
                returnId != null -> returnFocusFocusRequester
                resumeFocusId != null -> resumeFocusRequester
                else -> itemsFirstFocusRequester
            }
            requestFocusWithFrameRetries(requester, frameRetries = 5)
            returnFocusItem = null
            pendingSeriesReturnFocus = false
        }
    }

    LaunchedEffect(pendingSeriesPlaybackTransition, isPlaybackActive) {
        if (!pendingSeriesPlaybackTransition) return@LaunchedEffect
        if (isPlaybackActive) {
            pendingSeriesPlaybackTransition = false
            return@LaunchedEffect
        }
        delay(1500)
        if (!isPlaybackActive) {
            pendingSeriesPlaybackTransition = false
        }
    }

    LaunchedEffect(settings.listViewEnabled) {
        if (settings.listViewEnabled) {
            listState.scrollToItem(gridState.firstVisibleItemIndex.coerceAtLeast(0))
            favoriteCategoryListState.scrollToItem(gridState.firstVisibleItemIndex.coerceAtLeast(0))
            categoryContentListState.scrollToItem(
                    categoryContentGridState.firstVisibleItemIndex.coerceAtLeast(0)
            )
        } else {
            val favoritesGridIndex =
                    if (activeView == FavoritesView.CATEGORIES) {
                        favoriteCategoryListState.firstVisibleItemIndex
                    } else {
                        listState.firstVisibleItemIndex
                    }
            gridState.scrollToItem(favoritesGridIndex.coerceAtLeast(0))
            categoryContentGridState.scrollToItem(categoryContentListState.firstVisibleItemIndex.coerceAtLeast(0))
        }
    }

    LaunchedEffect(
            pendingViewFocus,
            activeView,
            selectedCategory,
            selectedSeries,
            sortedContent.size,
            sortedCategories.size,
            resumeFocusId
    ) {
        if (!pendingViewFocus || selectedSeries != null) return@LaunchedEffect
        if (activeView == FavoritesView.CATEGORIES && selectedCategory != null)
                return@LaunchedEffect
        withFrameNanos {}
        when (activeView) {
            FavoritesView.MENU -> {
                val requester =
                        if (lastMenuSelection == FavoritesView.CATEGORIES) {
                            menuFocusRequesters[1]
                        } else {
                            contentItemFocusRequester
                        }
                requestFocusWithFrameRetries(requester, frameRetries = 2)
            }
            FavoritesView.ITEMS -> {
                val requester =
                        if (sortedContent.isEmpty()) {
                            contentItemFocusRequester
                        } else {
                            itemsFirstFocusRequester
                        }
                // Wait for the grid node to attach, then move focus off Back to the first card.
                val focused = requestFocusWithFrameRetries(requester, frameRetries = 3)
                if (focused) {
                    pendingViewFocus = false
                    return@LaunchedEffect
                }
            }
            FavoritesView.CATEGORIES -> {
                val requester =
                        contentItemFocusRequester
                requestFocusWithFrameRetries(requester, frameRetries = 2)
                pendingCategoryReturnFocus = false
            }
        }
        pendingViewFocus = false
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
                modifier =
                        Modifier.fillMaxSize()
                                .padding(start = 32.dp, end = 32.dp, top = 4.dp, bottom = 12.dp)
                                .clip(shape)
                                .background(
                                        Brush.verticalGradient(
                                                colors =
                                                        listOf(AppTheme.colors.background, AppTheme.colors.backgroundAlt)
                                        )
                                )
                                .border(1.dp, AppTheme.colors.border, shape)
                                .padding(20.dp)
        ) {
            Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
            ) {
                if (activeView != FavoritesView.MENU) {
                    ContentViewToggle(
                            isListView = settings.listViewEnabled,
                            focusRequester = viewToggleFocusRequester,
                            onToggle = { onListViewChanged(!settings.listViewEnabled) },
                            onMoveLeft = onMoveLeft,
                            onMoveRight = { backFocusRequester.requestFocus() },
                            onMoveDown = {
                                val target =
                                        when {
                                            selectedCategory != null -> contentItemFocusRequester
                                            activeView == FavoritesView.ITEMS -> itemsFirstFocusRequester
                                            else -> contentItemFocusRequester
                                        }
                                target.requestFocus()
                            }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    val backMoveDown: () -> Unit = {
                        val targetIndex =
                                when {
                                    selectedCategory != null -> {
                                        val contentColumns =
                                                if (selectedCategory?.type == ContentType.LIVE) {
                                                    liveColumns
                                                } else {
                                                    posterColumns
                                                }
                                        (if (settings.listViewEnabled) 0 else contentColumns - 1)
                                                .coerceAtMost(selectedCategoryContentCount - 1)
                                    }
                                    activeView == FavoritesView.ITEMS ->
                                            (if (settings.listViewEnabled) 0 else posterColumns - 1)
                                                    .coerceAtMost(sortedContent.lastIndex)
                                    activeView == FavoritesView.CATEGORIES ->
                                            (if (settings.listViewEnabled) 0 else categoryColumns - 1)
                                                    .coerceAtMost(sortedCategories.lastIndex)
                                    else -> -1
                                }
                        if (targetIndex < 0) {
                            runCatching { contentItemFocusRequester.requestFocus() }
                        } else {
                            val targetFocusRequester =
                                    when {
                                        !settings.listViewEnabled -> backDownFocusRequester
                                        selectedCategory != null -> contentItemFocusRequester
                                        activeView == FavoritesView.ITEMS -> itemsFirstFocusRequester
                                        activeView == FavoritesView.CATEGORIES -> contentItemFocusRequester
                                        else -> backDownFocusRequester
                                    }
                            val focused =
                                    runCatching { targetFocusRequester.requestFocus() }
                                            .getOrDefault(false)
                            if (!focused) {
                                coroutineScope.launch {
                                    when {
                                        selectedCategory != null -> {
                                            if (settings.listViewEnabled) {
                                                runCatching { categoryContentListState.scrollToItem(targetIndex) }
                                            } else {
                                                runCatching { categoryContentGridState.scrollToItem(targetIndex) }
                                            }
                                        }
                                        activeView == FavoritesView.ITEMS -> {
                                            if (settings.listViewEnabled) {
                                                runCatching { listState.scrollToItem(targetIndex) }
                                            } else {
                                                runCatching { gridState.scrollToItem(targetIndex) }
                                            }
                                        }
                                        activeView == FavoritesView.CATEGORIES -> {
                                            if (settings.listViewEnabled) {
                                                runCatching {
                                                    favoriteCategoryListState.scrollToItem(targetIndex)
                                                }
                                            } else {
                                                runCatching { gridState.scrollToItem(targetIndex) }
                                            }
                                        }
                                    }
                                    withFrameNanos {}
                                    val focusedAfterScroll =
                                            runCatching { targetFocusRequester.requestFocus() }
                                                    .getOrDefault(false)
                                    if (!focusedAfterScroll) {
                                        runCatching { contentItemFocusRequester.requestFocus() }
                                    }
                                }
                            }
                        }
                    }
                    CategoryTypeTab(
                            label = "Back",
                            selected = false,
                            focusRequester = backFocusRequester,
                            onActivate = {
                                when {
                                    selectedSeries != null -> {
                                        pendingSeriesPlaybackTransition = false
                                        onItemFocused(selectedSeries!!)
                                        runCatching { contentItemFocusRequester.requestFocus() }
                                        pendingSeriesReturnFocus = true
                                        selectedSeries = null
                                    }
                                    selectedCategory != null -> {
                                        selectedCategory = null
                                        pendingCategoryEnterFocus = false
                                        pendingViewFocus = true
                                        pendingCategoryReturnFocus = true
                                    }
                                    else -> {
                                        lastMenuSelection = activeView
                                        activeView = FavoritesView.MENU
                                        pendingCategoryEnterFocus = false
                                        pendingViewFocus = true
                                        pendingCategoryReturnFocus = false
                                    }
                                }
                            },
                            onMoveLeft = { viewToggleFocusRequester.requestFocus() },
                            onMoveDown = backMoveDown
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (selectedSeries != null) {
                val activeSeries = selectedSeries!!
                val closeSeriesDetails = {
                    pendingSeriesPlaybackTransition = false
                    val itemToFocus = returnFocusItem ?: activeSeries
                    val returnId = itemToFocus.id
                    runCatching {
                        if (returnId == resumeFocusId) resumeFocusRequester.requestFocus()
                        else returnFocusFocusRequester.requestFocus()
                    }
                    onItemFocused(itemToFocus)
                    pendingSeriesReturnFocus = true
                    selectedSeries = null
                    pendingSeriesInfo = null
                    pendingEpisodeFocus = false
                }
                val dismissSeriesDetailsForPlayback = {
                    pendingSeriesPlaybackTransition = true
                    selectedSeries = null
                    pendingSeriesInfo = null
                    pendingEpisodeFocus = false
                    pendingSeriesReturnFocus = false
                }
                FullscreenSeriesDetailsDialog(onDismissRequest = closeSeriesDetails) {
                    SeriesSeasonsScreen(
                            seriesItem = activeSeries,
                            contentRepository = contentRepository,
                            authConfig = authConfig,
                            continueWatchingEntries = continueWatchingEntries,
                            contentItemFocusRequester = contentItemFocusRequester,
                            resumeFocusId = resumeFocusId,
                            resumeFocusRequester = resumeFocusRequester,
                            episodesFocusRequester = episodesFocusRequester,
                            pendingEpisodeFocus = pendingEpisodeFocus,
                            onEpisodeFocusHandled = { pendingEpisodeFocus = false },
                            onItemFocused = onItemFocused,
                            onPlay = { playItem, items ->
                                dismissSeriesDetailsForPlayback()
                                onSeriesPlaybackStart(activeSeries)
                                onPlay(playItem, items)
                            },
                            onPlayWithPosition = { playItem, items, position ->
                                dismissSeriesDetailsForPlayback()
                                onSeriesPlaybackStart(activeSeries)
                                onPlayWithPosition(playItem, items, position)
                            },
                            onMoveLeft = {},
                            onBack = closeSeriesDetails,
                            onToggleFavorite = onToggleFavorite,
                            onRemoveContinueWatching = onRemoveContinueWatching,
                            isItemFavorite = isItemFavorite,
                            prefetchedInfo = pendingSeriesInfo,
                            focusPlayOnOpen = true
                    )
                }
            } else if (activeView == FavoritesView.MENU) {
                LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth().weight(1f)
                ) {
                    item {
                        CategoryCard(
                                label = "Items",
                                focusRequester = contentItemFocusRequester,
                                isLeftEdge = true,
                                isFavorite = false,
                                thumbnail = favoritesMenuThumbnail(isItems = true),
                                imageUrl = null,
                                onActivate = {
                                    lastMenuSelection = FavoritesView.ITEMS
                                    selectedSeries = null
                                    selectedCategory = null
                                    activeView = FavoritesView.ITEMS
                                    pendingViewFocus = true
                                },
                                onMoveLeft = onMoveLeft,
                                onMoveDown = {
                                    lastMenuSelection = FavoritesView.ITEMS
                                    selectedSeries = null
                                    selectedCategory = null
                                    activeView = FavoritesView.ITEMS
                                    pendingViewFocus = true
                                },
                                forceDarkText = isLightTheme(AppTheme.colors)
                        )
                    }
                    item {
                        CategoryCard(
                                label = "Categories",
                                focusRequester = menuFocusRequesters[1],
                                isLeftEdge = false,
                                isFavorite = false,
                                thumbnail = favoritesMenuThumbnail(isItems = false),
                                imageUrl = null,
                                onActivate = {
                                    lastMenuSelection = FavoritesView.CATEGORIES
                                    selectedSeries = null
                                    selectedCategory = null
                                    activeView = FavoritesView.CATEGORIES
                                    pendingViewFocus = true
                                },
                                onMoveLeft = onMoveLeft,
                                onMoveDown = {
                                    lastMenuSelection = FavoritesView.CATEGORIES
                                    selectedSeries = null
                                    selectedCategory = null
                                    activeView = FavoritesView.CATEGORIES
                                    pendingViewFocus = true
                                },
                                forceDarkText = isLightTheme(AppTheme.colors)
                        )
                    }
                }
            } else if (activeView == FavoritesView.ITEMS) {
                if (sortedContent.isEmpty()) {
                    val message =
                            if (hasFavoriteContentKeys) {
                                "Favorites saved, but details are missing. Open items to refresh."
                            } else {
                                "No favorite items yet"
                            }
                    EmptyFavoritesState(
                            message = message,
                            focusRequester = contentItemFocusRequester,
                            onMoveUp = { backFocusRequester.requestFocus() },
                            onMoveLeft = onMoveLeft
                    )
                } else {
                    if (settings.listViewEnabled) {
                        LazyColumn(
                                state = listState,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth().weight(1f)
                        ) {
                            items(
                                    count = sortedContent.size,
                                    key = { index -> "${stableContentKey(sortedContent[index])}#$index" }
                            ) { index ->
                                val item = sortedContent[index]
                                val seriesCardMeta = rememberSeriesCardMeta(item, contentRepository, authConfig)
                                val requester =
                                        when {
                                            item.id == resumeFocusId -> resumeFocusRequester
                                            item.id == returnFocusItem?.id -> returnFocusFocusRequester
                                            index == 0 -> itemsFirstFocusRequester
                                            else -> null
                                        }
                                ContentListItem(
                                        item = item,
                                        focusRequester = requester,
                                        additionalFocusRequesters =
                                                buildList {
                                                    if (index == 0 && requester != itemsFirstFocusRequester) {
                                                        add(itemsFirstFocusRequester)
                                                    }
                                                    if (item.id == resumeFocusId && requester != resumeFocusRequester) {
                                                        add(resumeFocusRequester)
                                                    }
                                                    if (item.id == returnFocusItem?.id &&
                                                            requester != returnFocusFocusRequester
                                                    ) {
                                                        add(returnFocusFocusRequester)
                                                    }
                                                },
                                        isFavorite = isItemFavorite(item),
                                        onActivate = {
                                            if (item.contentType == ContentType.SERIES &&
                                                            item.containerExtension.isNullOrBlank()
                                            ) {
                                                returnFocusItem = item
                                                pendingSeries = item
                                            } else if (item.contentType == ContentType.MOVIES) {
                                                returnFocusItem = item
                                                runCatching { returnFocusFocusRequester.requestFocus() }
                                                pendingSeries = null
                                                onMovieInfo(item, sortedContent)
                                            } else {
                                                pendingSeries = null
                                                onPlay(item, sortedContent)
                                            }
                                        },
                                        onFocused = { onItemFocused(item) },
                                        onMoveLeft = onMoveLeft,
                                        onMoveRight = { backFocusRequester.requestFocus() },
                                        onMoveUp =
                                                if (index == 0) {
                                                    { backFocusRequester.requestFocus() }
                                                } else {
                                                    null
                                                },
                                        onLongClick = { onToggleFavorite(item) }
                                )
                            }
                        }
                    } else {
                    LazyVerticalGrid(
                            columns = GridCells.Fixed(posterColumns),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            state = gridState
                    ) {
                        items(
                                count = sortedContent.size,
                                key = { index -> "${stableContentKey(sortedContent[index])}#$index" }
                        ) { index ->
                            val item = sortedContent[index]
                            val backDownTargetIndex =
                                    (posterColumns - 1).coerceAtMost(sortedContent.lastIndex)
                            val requester =
                                    when {
                                        item.id == resumeFocusId -> resumeFocusRequester
                                        item.id == returnFocusItem?.id -> returnFocusFocusRequester
                                        index == 0 -> itemsFirstFocusRequester
                                        index == backDownTargetIndex -> backDownFocusRequester
                                        else -> null
                                    }
                            val isLeftEdge = index % posterColumns == 0
                            val isRightEdge =
                                    ((index + 1) % posterColumns == 0) ||
                                            index == sortedContent.lastIndex
                            val isTopRow = index < posterColumns
                            val seriesCardMeta =
                                    rememberSeriesCardMeta(item, contentRepository, authConfig)
                            val posterHint =
                                    item.contentType == ContentType.MOVIES ||
                                            (item.contentType == ContentType.SERIES &&
                                                    item.containerExtension.isNullOrBlank())
                            ContentCard(
                                    item = item,
                                    subtitleOverride = seriesCardMeta.subtitle,
                                    showComingSoonBadge = seriesCardMeta.isComingSoon,
                                    focusRequester = requester,
                                    isLeftEdge = isLeftEdge,
                                    isRightEdge = isRightEdge,
                                    isFavorite = isItemFavorite(item),
                                    onActivate = {
                                        if (item.contentType == ContentType.SERIES &&
                                                        item.containerExtension.isNullOrBlank()
                                        ) {
                                            returnFocusItem = item
                                            pendingSeries = item
                                        } else if (item.contentType == ContentType.MOVIES) {
                                            returnFocusItem = item
                                            runCatching { returnFocusFocusRequester.requestFocus() }
                                            pendingSeries = null
                                            onMovieInfo(item, sortedContent)
                                        } else {
                                            pendingSeries = null
                                            onPlay(item, sortedContent)
                                        }
                                    },
                                    onFocused = onItemFocused,
                                    onMoveLeft = onMoveLeft,
                                    onMoveRight = { backFocusRequester.requestFocus() },
                                    onMoveUp =
                                            if (isTopRow) {
                                                { backFocusRequester.requestFocus() }
                                            } else {
                                                null
                                            },
                                    onLongClick = { onToggleFavorite(item) },
                                    isPoster = posterHint,
                                    fontScaleFactor = if (posterHint) posterFontScale else 1f
                            )
                        }
                    }
                    }
                }
            } else {
                if (selectedCategory != null) {
                    val category = selectedCategory!!

                    // Create pagerFlow and lazyItems OUTSIDE the selectedSeries conditional
                    // so they persist when entering/exiting SeriesSeasonsScreen
                    val pagerFlow =
                            remember(category.id, authConfig) {
                                contentRepository.categoryPager(
                                                category.type,
                                                category.id,
                                                authConfig
                                        )
                                        .flow
                            }
                    val lazyItems = pagerFlow.collectAsLazyPagingItems()
                    LaunchedEffect(lazyItems.itemCount) {
                        selectedCategoryContentCount = lazyItems.itemCount
                    }

                    LaunchedEffect(
                            pendingCategoryEnterFocus,
                            lazyItems.itemCount,
                            lazyItems.loadState.refresh,
                            selectedSeries
                    ) {
                        if (!pendingCategoryEnterFocus || selectedSeries != null) {
                            return@LaunchedEffect
                        }
                        // Wait for items to be available before attempting focus
                        if (lazyItems.itemCount == 0) return@LaunchedEffect
                        requestFocusWithFrameRetries(contentItemFocusRequester, frameRetries = 2)
                        pendingCategoryEnterFocus = false
                    }
                    LaunchedEffect(pendingSeriesReturnFocus, selectedSeries, lazyItems.itemCount, resumeFocusId) {
                        if (pendingSeriesReturnFocus && selectedSeries == null && selectedCategory != null) {
                            // Wait for items to be available
                            if (lazyItems.itemCount == 0) return@LaunchedEffect
                            val shouldResume =
                                    resumeFocusId != null &&
                                            lazyItems.itemSnapshotList.items.any { it?.id == resumeFocusId }
                            val requester =
                                    if (shouldResume) {
                                        resumeFocusRequester
                                    } else {
                                        contentItemFocusRequester
                                    }
                            requestFocusWithFrameRetries(requester, frameRetries = 2)
                            pendingSeriesReturnFocus = false
                        }
                    }

                    if (selectedSeries != null) {
                        val activeSeries = selectedSeries!!
                        val closeSeriesDetails = {
                            pendingSeriesPlaybackTransition = false
                            onItemFocused(activeSeries)
                            runCatching { contentItemFocusRequester.requestFocus() }
                            pendingSeriesReturnFocus = true
                            selectedSeries = null
                            pendingSeriesInfo = null
                            pendingEpisodeFocus = false
                        }
                        val dismissSeriesDetailsForPlayback = {
                            pendingSeriesPlaybackTransition = true
                            selectedSeries = null
                            pendingSeriesInfo = null
                            pendingEpisodeFocus = false
                            pendingSeriesReturnFocus = false
                        }
                        FullscreenSeriesDetailsDialog(onDismissRequest = closeSeriesDetails) {
                            SeriesSeasonsScreen(
                                    seriesItem = activeSeries,
                                    contentRepository = contentRepository,
                                    authConfig = authConfig,
                                    continueWatchingEntries = continueWatchingEntries,
                                    contentItemFocusRequester = contentItemFocusRequester,
                                    resumeFocusId = resumeFocusId,
                                    resumeFocusRequester = resumeFocusRequester,
                                    episodesFocusRequester = episodesFocusRequester,
                                    pendingEpisodeFocus = pendingEpisodeFocus,
                                    onEpisodeFocusHandled = { pendingEpisodeFocus = false },
                                    onItemFocused = onItemFocused,
                                    onPlay = { playItem, items ->
                                        dismissSeriesDetailsForPlayback()
                                        onSeriesPlaybackStart(activeSeries)
                                        onPlay(playItem, items)
                                    },
                                    onPlayWithPosition = { playItem, items, position ->
                                        dismissSeriesDetailsForPlayback()
                                        onSeriesPlaybackStart(activeSeries)
                                        onPlayWithPosition(playItem, items, position)
                                    },
                                    onMoveLeft = {},
                                    onBack = closeSeriesDetails,
                                    onToggleFavorite = onToggleFavorite,
                                    onRemoveContinueWatching = onRemoveContinueWatching,
                                    isItemFavorite = isItemFavorite,
                                    focusPlayOnOpen = true
                            )
                        }
                    } else {
                        // Focus is managed by user navigation - no auto-focus on content load
                        Text(
                                text = category.name,
                                color = AppTheme.colors.textPrimary,
                                fontSize = 16.sp,
                                fontFamily = AppTheme.fontFamily,
                                fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        if (lazyItems.loadState.refresh is LoadState.Loading &&
                                        lazyItems.itemCount == 0
                        ) {
                            Text(
                                    text = "Loading content...",
                                    color = AppTheme.colors.textSecondary,
                                    fontSize = 14.sp,
                                    fontFamily = AppTheme.fontFamily,
                                    letterSpacing = 0.6.sp,
                                    modifier =
                                            Modifier.focusRequester(contentItemFocusRequester)
                                                    .focusable()
                            )
                        } else if (lazyItems.loadState.refresh is LoadState.Error) {
                            Text(
                                    text = "Content failed to load",
                                    color = AppTheme.colors.error,
                                    fontSize = 14.sp,
                                    fontFamily = AppTheme.fontFamily,
                                    letterSpacing = 0.6.sp,
                                    modifier =
                                            Modifier.focusRequester(contentItemFocusRequester)
                                                    .focusable()
                            )
                        } else if (lazyItems.itemCount == 0) {
                            Text(
                                    text = "No content yet",
                                    color = AppTheme.colors.textSecondary,
                                    fontSize = 14.sp,
                                    fontFamily = AppTheme.fontFamily,
                                    letterSpacing = 0.6.sp,
                                    modifier =
                                            Modifier.focusRequester(contentItemFocusRequester)
                                                    .focusable()
                            )
                        } else {
                            val contentColumns =
                                    if (category.type == ContentType.LIVE) {
                                        liveColumns
                                    } else {
                                        posterColumns
                                    }
                            if (settings.listViewEnabled) {
                                LazyColumn(
                                        state = categoryContentListState,
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth().weight(1f)
                                ) {
                                    items(
                                            count = lazyItems.itemCount,
                                            key = { index ->
                                                lazyItems[index]?.let { "${stableContentKey(it)}#$index" }
                                                        ?: "fav-cat-item-placeholder-$index"
                                            }
                                    ) { index ->
                                        val item = lazyItems[index]
                                        if (item == null) {
                                            Box(
                                                    modifier = Modifier.fillMaxWidth().height(72.dp),
                                                    contentAlignment = Alignment.CenterStart
                                            ) {
                                                Text(
                                                        text = "Loading...",
                                                        color = AppTheme.colors.textSecondary,
                                                        fontSize = 12.sp,
                                                        fontFamily = AppTheme.fontFamily
                                                )
                                            }
                                        } else {
                                            val requester =
                                                    when {
                                                        item.id == resumeFocusId -> resumeFocusRequester
                                                        item.id == returnFocusItem?.id -> returnFocusFocusRequester
                                                        index == 0 -> contentItemFocusRequester
                                                        else -> null
                                                    }
                                            ContentListItem(
                                                    item = item,
                                                    focusRequester = requester,
                                                    additionalFocusRequesters =
                                                            buildList {
                                                                if (index == 0 && requester != contentItemFocusRequester) {
                                                                    add(contentItemFocusRequester)
                                                                }
                                                                if (item.id == returnFocusItem?.id &&
                                                                        requester != returnFocusFocusRequester
                                                                ) {
                                                                    add(returnFocusFocusRequester)
                                                                }
                                                            },
                                                    isFavorite = isItemFavorite(item),
                                                    onActivate = {
                                                        if (category.type == ContentType.SERIES &&
                                                                        item.containerExtension.isNullOrBlank()
                                                        ) {
                                                            returnFocusItem = item
                                                            pendingSeries = item
                                                        } else if (category.type == ContentType.MOVIES) {
                                                            returnFocusItem = item
                                                            runCatching { returnFocusFocusRequester.requestFocus() }
                                                            pendingSeries = null
                                                            onMovieInfo(item, lazyItems.itemSnapshotList.items)
                                                        } else {
                                                            pendingSeries = null
                                                            onPlay(item, lazyItems.itemSnapshotList.items)
                                                        }
                                                    },
                                                    onFocused = { onItemFocused(item) },
                                                    onMoveLeft = onMoveLeft,
                                                    onMoveRight = { backFocusRequester.requestFocus() },
                                                    onMoveUp =
                                                            if (index == 0) {
                                                                { backFocusRequester.requestFocus() }
                                                            } else {
                                                                null
                                                            },
                                                    onLongClick = { onToggleFavorite(item) }
                                            )
                                        }
                                    }
                                }
                            } else {
                            LazyVerticalGrid(
                                    columns = GridCells.Fixed(contentColumns),
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    modifier = Modifier.fillMaxWidth().weight(1f),
                                    state = categoryContentGridState
                            ) {
                                items(
                                        count = lazyItems.itemCount,
                                        key = { index ->
                                            lazyItems[index]?.let { "${stableContentKey(it)}#$index" }
                                                ?: "fav-cat-item-placeholder-$index"
                                        }
                                ) { index ->
                                    val item = lazyItems[index]
                                    val backDownTargetIndex =
                                            if (lazyItems.itemCount > 0) {
                                                (contentColumns - 1).coerceAtMost(lazyItems.itemCount - 1)
                                            } else {
                                                -1
                                            }
                                    val requester =
                                            when {
                                                index == backDownTargetIndex -> backDownFocusRequester
                                                item?.id != null && item.id == resumeFocusId ->
                                                        resumeFocusRequester
                                                index == 0 -> contentItemFocusRequester
                                                else -> null
                                            }
                                    val isLeftEdge = index % contentColumns == 0
                                    val isRightEdge =
                                            ((index + 1) % contentColumns == 0) ||
                                                    index == lazyItems.itemCount - 1
                                    val isTopRow = index < contentColumns
                                    val seriesCardMeta =
                                            rememberSeriesCardMeta(
                                                    item,
                                                    contentRepository,
                                                    authConfig
                                            )
                                    val posterHint =
                                            category.type == ContentType.MOVIES ||
                                                    category.type == ContentType.SERIES
                                    ContentCard(
                                            item = item,
                                            subtitleOverride = seriesCardMeta.subtitle,
                                            showComingSoonBadge = seriesCardMeta.isComingSoon,
                                            focusRequester = requester,
                                            isLeftEdge = isLeftEdge,
                                            isRightEdge = isRightEdge,
                                            isFavorite = item != null && isItemFavorite(item),
                                            onActivate =
                                                    if (item != null) {
                                                        {
                                                            if (category.type ==
                                                                            ContentType.SERIES &&
                                                                            item.containerExtension
                                                                                    .isNullOrBlank()
                                                            ) {
                                                                pendingSeries = item
                                                            } else if (category.type == ContentType.MOVIES) {
                                                                pendingSeries = null
                                                                onMovieInfo(
                                                                        item,
                                                                        lazyItems
                                                                                .itemSnapshotList
                                                                                .items
                                                                )
                                                            } else {
                                                                pendingSeries = null
                                                                onPlay(
                                                                        item,
                                                                        lazyItems
                                                                                .itemSnapshotList
                                                                                .items
                                                                )
                                                            }
                                                        }
                                                    } else {
                                                        null
                                            },
                                            onFocused = onItemFocused,
                                            onMoveLeft = onMoveLeft,
                                            onMoveRight = { backFocusRequester.requestFocus() },
                                            onMoveUp =
                                                    if (isTopRow) {
                                                        { backFocusRequester.requestFocus() }
                                                    } else {
                                                        null
                                                    },
                                            onLongClick =
                                                    if (item != null) {
                                                        { onToggleFavorite(item) }
                                                    } else {
                                                        null
                                                    },
                                            forceDarkText = category.type == ContentType.LIVE,
                                            useContrastText =
                                                    category.type == ContentType.MOVIES ||
                                                            category.type == ContentType.SERIES,
                                            isPoster = posterHint,
                                            fontScaleFactor = if (posterHint) posterFontScale else 1f
                                    )
                                }
                            }
                            }
                        }
                    }
                } else {
                    if (sortedCategories.isEmpty()) {
                        val message =
                                if (hasFavoriteCategoryKeys) {
                                    "Favorites saved, but details are missing. Open categories to refresh."
                                } else {
                                    "No favorite categories yet"
                                }
                        EmptyFavoritesState(
                                message = message,
                                focusRequester = contentItemFocusRequester,
                                onMoveUp = { backFocusRequester.requestFocus() },
                                onMoveLeft = onMoveLeft
                        )
                    } else {
                        if (settings.listViewEnabled) {
                            LazyColumn(
                                    state = favoriteCategoryListState,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth().weight(1f)
                            ) {
                                items(
                                    count = sortedCategories.size,
                                    key = { index -> "${stableCategoryKey(sortedCategories[index])}#$index" }
                                ) { index ->
                                    val category = sortedCategories[index]
                                    val isReturnTargetById =
                                            pendingCategoryReturnFocus &&
                                                    lastSelectedFavoriteCategoryId != null &&
                                                    category.id == lastSelectedFavoriteCategoryId
                                    val isReturnTargetByIndex =
                                            pendingCategoryReturnFocus &&
                                                    lastSelectedFavoriteCategoryId == null &&
                                                    index == lastSelectedFavoriteCategoryIndex
                                    val categoryThumbnailUrl by
                                            produceState<String?>(
                                                    initialValue = null,
                                                    key1 = category.id,
                                                    key2 = category.type,
                                                    key3 = authConfig
                                            ) {
                                                value =
                                                        contentRepository.categoryThumbnail(
                                                                category.type,
                                                                category.id,
                                                                authConfig
                                                        )
                                            }
                                    CategoryCard(
                                            label = category.name,
                                            focusRequester =
                                                    if (isReturnTargetById || isReturnTargetByIndex ||
                                                                    (!pendingCategoryReturnFocus && index == 0)) {
                                                        contentItemFocusRequester
                                                    } else {
                                                        null
                                                    },
                                            isLeftEdge = true,
                                            isRightEdge = true,
                                            isFavorite = isCategoryFavorite(category),
                                            thumbnail = categoryThumbnail(category.type),
                                            imageUrl = categoryThumbnailUrl,
                                            onActivate = {
                                                selectedSeries = null
                                                lastSelectedFavoriteCategoryId = category.id
                                                lastSelectedFavoriteCategoryIndex = index
                                                selectedCategory = category
                                                pendingCategoryEnterFocus = true
                                                pendingCategoryReturnFocus = false
                                            },
                                            onMoveLeft = onMoveLeft,
                                            onMoveRight = { backFocusRequester.requestFocus() },
                                            onMoveUp =
                                                    if (index == 0) {
                                                        { backFocusRequester.requestFocus() }
                                                    } else {
                                                        null
                                                    },
                                            onLongClick = { onToggleCategoryFavorite(category) },
                                            forceDarkText = category.type == ContentType.LIVE,
                                            useContrastText =
                                                    category.type == ContentType.MOVIES ||
                                                            category.type == ContentType.SERIES,
                                            isListItem = true
                                    )
                                }
                            }
                        } else {
                        LazyVerticalGrid(
                                columns = GridCells.Fixed(categoryColumns),
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                modifier = Modifier.fillMaxWidth().weight(1f),
                                state = gridState
                        ) {
                            items(
                                count = sortedCategories.size,
                                key = { index -> "${stableCategoryKey(sortedCategories[index])}#$index" }
                            ) { index ->
                                val category = sortedCategories[index]
                                val backDownTargetIndex =
                                        (categoryColumns - 1).coerceAtMost(sortedCategories.lastIndex)
                                val isReturnTargetById =
                                        pendingCategoryReturnFocus &&
                                                lastSelectedFavoriteCategoryId != null &&
                                                category.id == lastSelectedFavoriteCategoryId
                                val isReturnTargetByIndex =
                                        pendingCategoryReturnFocus &&
                                                lastSelectedFavoriteCategoryId == null &&
                                                index == lastSelectedFavoriteCategoryIndex
                                val requester =
                                        when {
                                            isReturnTargetById || isReturnTargetByIndex ->
                                                    contentItemFocusRequester
                                            !pendingCategoryReturnFocus && index == 0 ->
                                                    contentItemFocusRequester
                                            index == backDownTargetIndex -> backDownFocusRequester
                                            else -> null
                                        }
                                val isLeftEdge = index % categoryColumns == 0
                                val isRightEdge =
                                        ((index + 1) % categoryColumns == 0) ||
                                                index == sortedCategories.lastIndex
                                val isTopRow = index < categoryColumns
                                val categoryThumbnailUrl by
                                        produceState<String?>(
                                                initialValue = null,
                                                key1 = category.id,
                                                key2 = category.type,
                                                key3 = authConfig
                                        ) {
                                            value =
                                                    contentRepository.categoryThumbnail(
                                                            category.type,
                                                            category.id,
                                                            authConfig
                                                    )
                                        }
                                CategoryCard(
                                        label = category.name,
                                        focusRequester = requester,
                                        isLeftEdge = isLeftEdge,
                                        isRightEdge = isRightEdge,
                                        isFavorite = isCategoryFavorite(category),
                                        thumbnail = categoryThumbnail(category.type),
                                        imageUrl = categoryThumbnailUrl,
                                        onActivate = {
                                            selectedSeries = null
                                            lastSelectedFavoriteCategoryId = category.id
                                            lastSelectedFavoriteCategoryIndex = index
                                            selectedCategory = category
                                            pendingCategoryEnterFocus = true
                                            pendingCategoryReturnFocus = false
                                        },
                                        onMoveLeft = onMoveLeft,
                                        onMoveRight = { backFocusRequester.requestFocus() },
                                        onMoveUp =
                                                if (isTopRow) {
                                                    { backFocusRequester.requestFocus() }
                                                } else {
                                                    null
                                                },
                                        onLongClick = { onToggleCategoryFavorite(category) },
                                        forceDarkText = category.type == ContentType.LIVE,
                                        useContrastText =
                                                category.type == ContentType.MOVIES ||
                                                        category.type == ContentType.SERIES
                                )
                            }
                        }
                        }
                    }
                }
            }
        }
        if (pendingSeriesPlaybackTransition && selectedSeries == null && !isPlaybackActive) {
            Box(
                    modifier =
                            Modifier.fillMaxSize()
                                    .background(
                                            Brush.verticalGradient(
                                                    colors =
                                                            listOf(
                                                                    AppTheme.colors.background,
                                                                    AppTheme.colors.backgroundAlt
                                                            )
                                            )
                                    )
            )
        }
    }
}

@Composable
private fun ColumnScope.EmptyFavoritesState(
        message: String,
        focusRequester: FocusRequester,
        onMoveUp: (() -> Unit)? = null,
        onMoveLeft: (() -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val shape = RoundedCornerShape(14.dp)
    val borderColor = if (isFocused) AppTheme.colors.focus else AppTheme.colors.borderStrong
    val backgroundColor = AppTheme.colors.surface
    Box(
            modifier =
                    Modifier.fillMaxWidth()
                            .weight(1f)
                            .focusRequester(focusRequester)
                            .focusable(interactionSource = interactionSource)
                            .onKeyEvent {
                                if (it.type != KeyEventType.KeyDown) {
                                    false
                                } else if (it.key == Key.DirectionUp && onMoveUp != null) {
                                    onMoveUp()
                                    true
                                } else if (it.key == Key.DirectionLeft && onMoveLeft != null) {
                                    onMoveLeft()
                                    true
                                } else {
                                    false
                                }
                            }
                            .clip(shape)
                            .background(backgroundColor)
                            .border(1.dp, borderColor, shape)
                            .padding(16.dp),
            contentAlignment = Alignment.Center
    ) {
        Text(
                text = message,
                color = AppTheme.colors.textSecondary,
                fontSize = 14.sp,
                fontFamily = AppTheme.fontFamily,
                letterSpacing = 0.6.sp
        )
    }
}

@Composable
fun CategorySectionScreen(
        contentRepository: ContentRepository,
        authConfig: AuthConfig,
        settings: SettingsState,
        onListViewChanged: (Boolean) -> Unit = {},
        navLayoutExpanded: Boolean,
        isPlaybackActive: Boolean,
        continueWatchingEntries: List<ContinueWatchingEntry>,
        contentItemFocusRequester: FocusRequester,
        resumeFocusId: String?,
        resumeFocusRequester: FocusRequester,
        onItemFocused: (ContentItem) -> Unit,
        onPlay: (ContentItem, List<ContentItem>) -> Unit,
        onPlayWithPosition: (ContentItem, List<ContentItem>, Long?) -> Unit,
        onMovieInfo: (ContentItem, List<ContentItem>) -> Unit,
        onMoveLeft: () -> Unit,
        onToggleFavorite: (ContentItem) -> Unit,
        onRemoveContinueWatching: (ContentItem) -> Unit,
        onToggleCategoryFavorite: (CategoryItem) -> Unit,
        isItemFavorite: (ContentItem) -> Boolean,
        onSeriesPlaybackStart: (ContentItem) -> Unit,
        isCategoryFavorite: (CategoryItem) -> Boolean
) {
    val shape = RoundedCornerShape(18.dp)
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var activeType by remember { mutableStateOf(ContentType.LIVE) }
    var selectedCategory by remember { mutableStateOf<CategoryItem?>(null) }
    var selectedSeries by remember { mutableStateOf<ContentItem?>(null) }
    var pendingSeries by remember { mutableStateOf<ContentItem?>(null) }
    var pendingSeriesInfo by remember { mutableStateOf<SeriesInfo?>(null) }
    var pendingSeriesReturnFocus by remember { mutableStateOf(false) }
    var pendingCategoryReturnFocus by remember { mutableStateOf(false) }
    var pendingCategoryEnterFocus by remember { mutableStateOf(false) }
    var lastSelectedCategoryId by remember { mutableStateOf<String?>(null) }
    var lastSelectedCategoryIndex by remember { mutableIntStateOf(0) }
    var lastCategoryContentIndex by remember { mutableIntStateOf(0) }
    var lastCategoryContentId by remember { mutableStateOf<String?>(null) }
    var categories by remember { mutableStateOf<List<CategoryItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var filteredCategoryCount by remember { mutableIntStateOf(0) }
    var selectedCategoryContentCount by remember { mutableIntStateOf(0) }
    val searchState = rememberDebouncedSearchState(key = activeType)
    // Live uses landscape cards (3 cols at 100%), Movies/Series use poster cards (4 cols at 100%)
    val basePosterColumns = remember(settings.uiScale, activeType) {
        if (activeType == ContentType.LIVE) {
            kotlin.math.ceil(3.0 / settings.uiScale).toInt().coerceIn(3, 6)
        } else {
            kotlin.math.ceil(4.0 / settings.uiScale).toInt().coerceIn(4, 8)
        }
    }
    val posterColumns = rememberReflowColumns(basePosterColumns, navLayoutExpanded)
    val posterFontScale = remember(posterColumns, activeType) {
        if (activeType == ContentType.LIVE) 3f / posterColumns.toFloat() else 4f / posterColumns.toFloat()
    }
    val categoryColumns = rememberReflowColumns(3, navLayoutExpanded)
    val categoryGridState = rememberLazyGridState()
    val categoryListState = rememberLazyListState()
    val contentGridState = rememberLazyGridState()
    val contentListState = rememberLazyListState()
    val tabFocusRequesters = remember { ContentType.entries.map { FocusRequester() } }
    val backTabFocusRequester = remember { FocusRequester() }
    val searchFocusRequester = remember { FocusRequester() }
    val viewToggleFocusRequester = remember { FocusRequester() }
    val searchDownCategoryFocusRequester = remember { FocusRequester() }
    val searchDownContentFocusRequester = remember { FocusRequester() }
    val episodesFocusRequester = remember { FocusRequester() }
    var pendingEpisodeFocus by remember { mutableStateOf(false) }
    val useStackedHeader = settings.uiScale >= 1.2f
    val selectedTypeTabFocusRequester = tabFocusRequesters.getOrNull(activeType.ordinal)

    val activeQuery = searchState.debouncedQuery

    BackHandler(enabled = selectedCategory != null && selectedSeries == null) {
        selectedCategory = null
        pendingCategoryReturnFocus = true
    }

    LaunchedEffect(activeType, authConfig) {
        isLoading = true
        errorMessage = null
        selectedCategory = null
        selectedSeries = null
        pendingSeries = null
        pendingSeriesInfo = null
        pendingSeriesReturnFocus = false
        pendingCategoryReturnFocus = false
        pendingCategoryEnterFocus = false
        lastSelectedCategoryId = null
        lastSelectedCategoryIndex = 0
        pendingEpisodeFocus = false
        lastCategoryContentIndex = 0
        lastCategoryContentId = null
        runCatching { contentRepository.loadCategories(activeType, authConfig) }
                .onSuccess { categories = it }
                .onFailure { errorMessage = it.message ?: "Failed to load categories" }
        isLoading = false
    }

    LaunchedEffect(settings.listViewEnabled, selectedCategory?.id) {
        if (selectedCategory != null) {
            if (settings.listViewEnabled) {
                contentListState.scrollToItem(contentGridState.firstVisibleItemIndex.coerceAtLeast(0))
            } else {
                contentGridState.scrollToItem(contentListState.firstVisibleItemIndex.coerceAtLeast(0))
            }
        }
    }

    LaunchedEffect(settings.listViewEnabled) {
        if (selectedCategory == null) {
            if (settings.listViewEnabled) {
                categoryListState.scrollToItem(categoryGridState.firstVisibleItemIndex.coerceAtLeast(0))
            } else {
                categoryGridState.scrollToItem(categoryListState.firstVisibleItemIndex.coerceAtLeast(0))
            }
        }
    }

    LaunchedEffect(pendingSeries?.streamId, authConfig) {
        val item = pendingSeries ?: return@LaunchedEffect
        val infoResult = runCatching { contentRepository.loadSeriesInfo(item, authConfig) }
        val info = infoResult.getOrNull()
        if (info == null) {
            val message =
                if (infoResult.exceptionOrNull() != null) {
                    "Failed to load content info"
                } else {
                    "No details available"
                }
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
        pendingSeriesInfo = info
        runCatching { contentRepository.loadSeriesSeasons(item.streamId, authConfig) }
        runCatching { contentRepository.loadSeriesEpisodes(item.streamId, authConfig) }
        if (pendingSeries?.streamId != item.streamId) return@LaunchedEffect
        pendingSeries = null
        selectedSeries = item
    }

    LaunchedEffect(
            pendingCategoryReturnFocus,
            selectedCategory,
            selectedSeries,
            categories.size,
            activeQuery,
            lastSelectedCategoryId,
            lastSelectedCategoryIndex
    ) {
        if (!pendingCategoryReturnFocus || selectedCategory != null || selectedSeries != null) {
            return@LaunchedEffect
        }
        // Wait for categories to be available
        if (categories.isEmpty()) return@LaunchedEffect
        val filteredCategories =
                if (activeQuery.isBlank()) {
                    categories
                } else {
                    withContext(Dispatchers.Default) {
                        categories.filter { SearchNormalizer.matchesTitle(it.name, activeQuery) }
                    }
                }
        if (filteredCategories.isEmpty()) {
            pendingCategoryReturnFocus = false
            return@LaunchedEffect
        }
        val returnTargetIndex =
                lastSelectedCategoryId?.let { targetId ->
                    filteredCategories.indexOfFirst { it.id == targetId }
                }?.takeIf { it >= 0 } ?: lastSelectedCategoryIndex.coerceIn(0, filteredCategories.lastIndex)
        if (returnTargetIndex > 0) {
            runCatching {
                if (settings.listViewEnabled) categoryListState.scrollToItem(returnTargetIndex)
                else categoryGridState.scrollToItem(returnTargetIndex)
            }
        }
        // Request the tracked category card focus (or fallback card) once it is attached.
        repeat(10) {
            withFrameNanos {}
            if (runCatching { contentItemFocusRequester.requestFocus() }.getOrDefault(false)) {
                pendingCategoryReturnFocus = false
                return@LaunchedEffect
            }
        }
        pendingCategoryReturnFocus = false
    }

    // Don't auto-focus content when category changes - user must press Right to navigate there

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
                modifier =
                        Modifier.fillMaxSize()
                                .padding(start = 32.dp, end = 32.dp, top = 4.dp, bottom = 12.dp)
                                .clip(shape)
                                .background(
                                        Brush.verticalGradient(
                                                colors =
                                                        listOf(AppTheme.colors.background, AppTheme.colors.backgroundAlt)
                                        )
                                )
                                .border(1.dp, AppTheme.colors.border, shape)
                                .padding(20.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                val tabsContent: @Composable () -> Unit = tabs@{
                    if (selectedSeries != null) return@tabs
                    if (selectedCategory != null) {
                        CategoryTypeTab(
                                label = "Back",
                                selected = false,
                                focusRequester = backTabFocusRequester,
                                onActivate = {
                                    if (selectedSeries != null) {
                                        val seriesItem = selectedSeries!!
                                        onItemFocused(seriesItem)
                                        runCatching { contentItemFocusRequester.requestFocus() }
                                        pendingSeriesReturnFocus = true
                                        selectedSeries = null
                                    } else {
                                        selectedCategory = null
                                        pendingCategoryReturnFocus = true
                                    }
                                },
                                onMoveLeft = { searchFocusRequester.requestFocus() },
                                onMoveRight = { tabFocusRequesters.first().requestFocus() }
                        )
                    }
                    ContentType.entries.forEachIndexed { index, type ->
                        val requester = tabFocusRequesters[index]
                        CategoryTypeTab(
                                label = type.label,
                                selected = activeType == type,
                                focusRequester = requester,
                                icon =
                                        when (type) {
                                            ContentType.LIVE -> CategoryTypeTabIcon.LIVE
                                            ContentType.MOVIES -> CategoryTypeTabIcon.MOVIES
                                            ContentType.SERIES -> CategoryTypeTabIcon.SERIES
                                        },
                                onActivate = { activeType = type },
                                onMoveLeft =
                                        if (index > 0) {
                                            { tabFocusRequesters[index - 1].requestFocus() }
                                        } else if (selectedCategory != null) {
                                            { backTabFocusRequester.requestFocus() }
                                        } else {
                                            { searchFocusRequester.requestFocus() }
                                        },
                                onMoveRight =
                                        if (index < tabFocusRequesters.lastIndex) {
                                            { tabFocusRequesters[index + 1].requestFocus() }
                                        } else {
                                            { viewToggleFocusRequester.requestFocus() }
                                        }
                        )
                    }
                }

                val searchContent: @Composable () -> Unit = {
                    SearchInput(
                            query = searchState.query,
                            onQueryChange = { searchState.query = it },
                            placeholder = "Search...",
                            focusRequester = searchFocusRequester,
                            modifier = Modifier.width(240.dp).height(32.dp),
                            onMoveLeft = { viewToggleFocusRequester.requestFocus() },
                            onMoveRight = {
                                if (selectedCategory != null) {
                                    backTabFocusRequester.requestFocus()
                                } else {
                                    selectedTypeTabFocusRequester?.requestFocus()
                                            ?: tabFocusRequesters.firstOrNull()?.requestFocus()
                                }
                            },
                            onMoveUp = {
                                if (selectedCategory != null) {
                                    backTabFocusRequester.requestFocus()
                                } else {
                                    selectedTypeTabFocusRequester?.requestFocus()
                                            ?: tabFocusRequesters.firstOrNull()?.requestFocus()
                                }
                            },
                            onMoveDown = {
                                if (selectedSeries != null) {
                                    pendingEpisodeFocus = true
                                } else if (selectedCategory != null) {
                                    val targetIndex =
                                            (if (settings.listViewEnabled) 0 else posterColumns - 1)
                                                    .coerceAtMost(selectedCategoryContentCount - 1)
                                    val focused =
                                            if (targetIndex >= 0) {
                                                runCatching {
                                                    if (settings.listViewEnabled) contentItemFocusRequester.requestFocus()
                                                    else searchDownContentFocusRequester.requestFocus()
                                                }.getOrDefault(false)
                                            } else {
                                                false
                                            }
                                    if (!focused) {
                                        if (targetIndex >= 0) {
                                            coroutineScope.launch {
                                                if (settings.listViewEnabled) {
                                                    runCatching { contentListState.scrollToItem(targetIndex) }
                                                } else {
                                                    runCatching { contentGridState.scrollToItem(targetIndex) }
                                                }
                                                withFrameNanos {}
                                                val focusedAfterScroll =
                                                        runCatching {
                                                            if (settings.listViewEnabled) contentItemFocusRequester.requestFocus()
                                                            else searchDownContentFocusRequester.requestFocus()
                                                        }.getOrDefault(false)
                                                if (!focusedAfterScroll) {
                                                    runCatching { contentItemFocusRequester.requestFocus() }
                                                }
                                            }
                                        } else {
                                            runCatching { contentItemFocusRequester.requestFocus() }
                                        }
                                    }
                                } else {
                                    val targetIndex =
                                            (if (settings.listViewEnabled) 0 else categoryColumns - 1)
                                                    .coerceAtMost(filteredCategoryCount - 1)
                                    val focused =
                                            if (targetIndex >= 0) {
                                                runCatching {
                                                    if (settings.listViewEnabled) {
                                                        contentItemFocusRequester.requestFocus()
                                                    } else {
                                                        searchDownCategoryFocusRequester.requestFocus()
                                                    }
                                                }.getOrDefault(false)
                                            } else {
                                                false
                                            }
                                    if (!focused) {
                                        if (targetIndex >= 0) {
                                            coroutineScope.launch {
                                                runCatching {
                                                    if (settings.listViewEnabled) {
                                                        categoryListState.scrollToItem(targetIndex)
                                                    } else {
                                                        categoryGridState.scrollToItem(targetIndex)
                                                    }
                                                }
                                                withFrameNanos {}
                                                val focusedAfterScroll =
                                                        runCatching {
                                                            if (settings.listViewEnabled) {
                                                                contentItemFocusRequester.requestFocus()
                                                            } else {
                                                                searchDownCategoryFocusRequester.requestFocus()
                                                            }
                                                        }.getOrDefault(false)
                                                if (!focusedAfterScroll) {
                                                    runCatching { contentItemFocusRequester.requestFocus() }
                                                }
                                            }
                                        } else {
                                            runCatching { contentItemFocusRequester.requestFocus() }
                                        }
                                    }
                                }
                            },
                            onSearch = { searchState.performSearch() }
                    )
                }

                if (useStackedHeader) {
                    if (selectedSeries == null) {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                            Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                            ) {
                                tabsContent()
                                ContentViewToggle(
                                        isListView = settings.listViewEnabled,
                                        focusRequester = viewToggleFocusRequester,
                                        onToggle = { onListViewChanged(!settings.listViewEnabled) },
                                        onMoveLeft = { tabFocusRequesters.last().requestFocus() },
                                        onMoveRight = { searchFocusRequester.requestFocus() },
                                        onMoveDown = {
                                            if (selectedCategory != null) {
                                                contentItemFocusRequester.requestFocus()
                                            } else if (settings.listViewEnabled) {
                                                contentItemFocusRequester.requestFocus()
                                            } else {
                                                searchDownCategoryFocusRequester.requestFocus()
                                            }
                                        }
                                )
                                searchContent()
                            }
                        }
                    }
                } else {
                    Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (selectedSeries == null) {
                            Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                            ) {
                                tabsContent()
                                ContentViewToggle(
                                        isListView = settings.listViewEnabled,
                                        focusRequester = viewToggleFocusRequester,
                                        onToggle = { onListViewChanged(!settings.listViewEnabled) },
                                        onMoveLeft = { tabFocusRequesters.last().requestFocus() },
                                        onMoveRight = { searchFocusRequester.requestFocus() },
                                        onMoveDown = {
                                            if (selectedCategory != null) {
                                                contentItemFocusRequester.requestFocus()
                                            } else if (settings.listViewEnabled) {
                                                contentItemFocusRequester.requestFocus()
                                            } else {
                                                searchDownCategoryFocusRequester.requestFocus()
                                            }
                                        }
                                )
                                searchContent()
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (selectedCategory != null) {
                val category = selectedCategory!!
                val useContrastText = activeType == ContentType.MOVIES || activeType == ContentType.SERIES
                val forceDarkText = activeType == ContentType.LIVE

                // Create pagerFlow and lazyItems OUTSIDE the selectedSeries conditional
                // so they persist when entering/exiting SeriesSeasonsScreen
                val pagerFlow =
                        remember(category.id, activeType, authConfig, activeQuery) {
                            if (activeQuery.isBlank()) {
                                contentRepository.categoryPager(
                                                activeType,
                                                category.id,
                                                authConfig
                                        )
                                        .flow
                            } else {
                                contentRepository.categorySearchPager(
                                                activeType,
                                                category.id,
                                                activeQuery,
                                                authConfig
                                        )
                                        .flow
                            }
                        }
                val lazyItems = pagerFlow.collectAsLazyPagingItems()
                LaunchedEffect(lazyItems.itemCount) {
                    selectedCategoryContentCount = lazyItems.itemCount
                }

                LaunchedEffect(
                        pendingCategoryEnterFocus,
                        lazyItems.itemCount,
                        lazyItems.loadState.refresh
                ) {
                    if (!pendingCategoryEnterFocus || selectedSeries != null)
                            return@LaunchedEffect
                    // Wait for items to be available before attempting focus
                    if (lazyItems.itemCount == 0) return@LaunchedEffect
                    // Force focus to the first content card (or mapped resume target), not the Back button.
                    repeat(6) {
                        withFrameNanos {}
                        val focused =
                                runCatching { contentItemFocusRequester.requestFocus() }
                                        .getOrDefault(false)
                        if (focused) {
                            pendingCategoryEnterFocus = false
                            return@LaunchedEffect
                        }
                    }
                    pendingCategoryEnterFocus = false
                }
                LaunchedEffect(
                        pendingSeriesReturnFocus,
                        selectedSeries,
                        lazyItems.itemCount,
                        resumeFocusId
                ) {
                    if (pendingSeriesReturnFocus && selectedSeries == null) {
                        // Wait for items to be available
                        if (lazyItems.itemCount == 0) return@LaunchedEffect
                        val itemsSnapshot = lazyItems.itemSnapshotList.items
                        val lastId = lastCategoryContentId
                        val lastIdIndex =
                                if (lastId != null) {
                                    itemsSnapshot.indexOfFirst { it?.id == lastId }
                                } else {
                                    -1
                                }
                        val targetIndex =
                                when {
                                    lastIdIndex >= 0 -> lastIdIndex
                                    lastCategoryContentIndex > 0 ->
                                            lastCategoryContentIndex.coerceAtMost(
                                                    (lazyItems.itemCount - 1).coerceAtLeast(0)
                                            )
                                    else -> 0
                                }
                        if (targetIndex > 0) {
                            contentGridState.scrollToItem(targetIndex)
                        }
                        val resumeId = lastId ?: resumeFocusId
                        val shouldResume =
                                resumeId != null && itemsSnapshot.any { it?.id == resumeId }
                        val requester =
                                if (shouldResume) {
                                    resumeFocusRequester
                                } else {
                                    contentItemFocusRequester
                                }
                        requestFocusWithFrameRetries(requester, frameRetries = 2)
                        pendingSeriesReturnFocus = false
                    }
                }

                // Use Box to overlay SeriesSeasonsScreen while keeping content grid in composition
                // This preserves scroll position when navigating back from series detail
                Box(modifier = Modifier.weight(1f)) {
                    // Content grid column - always in composition
                    Column(
                            modifier = Modifier
                                    .fillMaxSize()
                                    .alpha(if (selectedSeries != null) 0f else 1f)
                    ) {
                        // Don't auto-focus content - user must press Right to navigate there
                        Text(
                                text = if (activeQuery.isBlank()) category.name else "Search results",
                                color = AppTheme.colors.textPrimary,
                                fontSize = 16.sp,
                                fontFamily = AppTheme.fontFamily,
                                fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        if (lazyItems.loadState.refresh is LoadState.Loading && lazyItems.itemCount == 0
                        ) {
                            Text(
                                    text =
                                            if (activeQuery.isBlank()) "Loading content..."
                                            else "Searching...",
                                    color = AppTheme.colors.textSecondary,
                                    fontSize = 14.sp,
                                    fontFamily = AppTheme.fontFamily,
                                    letterSpacing = 0.6.sp,
                                    modifier =
                                            if (selectedSeries == null)
                                                Modifier.focusRequester(contentItemFocusRequester)
                                                        .focusable()
                                            else Modifier
                            )
                        } else if (lazyItems.loadState.refresh is LoadState.Error) {
                            Text(
                                    text =
                                            if (activeQuery.isBlank()) "Content failed to load"
                                            else "Search failed to load",
                                    color = AppTheme.colors.error,
                                    fontSize = 14.sp,
                                    fontFamily = AppTheme.fontFamily,
                                    letterSpacing = 0.6.sp,
                                    modifier =
                                            if (selectedSeries == null)
                                                Modifier.focusRequester(contentItemFocusRequester)
                                                        .focusable()
                                            else Modifier
                            )
                        } else if (lazyItems.itemCount == 0) {
                            Text(
                                    text =
                                            if (activeQuery.isBlank()) "No content yet"
                                            else "No results found",
                                    color = AppTheme.colors.textSecondary,
                                    fontSize = 14.sp,
                                    fontFamily = AppTheme.fontFamily,
                                    letterSpacing = 0.6.sp,
                                    modifier =
                                            if (selectedSeries == null)
                                                Modifier.focusRequester(contentItemFocusRequester)
                                                        .focusable()
                                            else Modifier
                            )
                        } else {
                            if (settings.listViewEnabled) {
                                LazyColumn(
                                        state = contentListState,
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth().weight(1f)
                                ) {
                                    items(
                                            count = lazyItems.itemCount,
                                            key = { index ->
                                                lazyItems[index]?.let { "${stableContentKey(it)}#$index" }
                                                        ?: "cat-item-placeholder-$index"
                                            }
                                    ) { index ->
                                        val item = lazyItems[index]
                                        if (item != null) {
                                            val requester =
                                                    when {
                                                        item.id == lastCategoryContentId || item.id == resumeFocusId ->
                                                                resumeFocusRequester
                                                        index == 0 -> contentItemFocusRequester
                                                        else -> null
                                                    }
                                            ContentListItem(
                                                    item = item,
                                                    focusRequester = requester,
                                                    additionalFocusRequesters =
                                                            buildList {
                                                                if (index == 0 && requester != contentItemFocusRequester) {
                                                                    add(contentItemFocusRequester)
                                                                }
                                                                if (index == 0 && requester != searchDownContentFocusRequester &&
                                                                        !settings.listViewEnabled
                                                                ) {
                                                                    add(searchDownContentFocusRequester)
                                                                }
                                                            },
                                                    isFavorite = isItemFavorite(item),
                                                    onActivate = {
                                                        if (activeType == ContentType.SERIES && item.containerExtension.isNullOrBlank()) {
                                                            pendingSeries = item
                                                        } else if (activeType == ContentType.MOVIES) {
                                                            pendingSeries = null
                                                            onMovieInfo(item, lazyItems.itemSnapshotList.items)
                                                        } else {
                                                            pendingSeries = null
                                                            onPlay(item, lazyItems.itemSnapshotList.items)
                                                        }
                                                    },
                                                    onFocused = {
                                                        lastCategoryContentIndex = index
                                                        lastCategoryContentId = item.id
                                                        onItemFocused(item)
                                                    },
                                                    onMoveLeft = onMoveLeft,
                                                    onMoveRight = { backTabFocusRequester.requestFocus() },
                                                    onMoveUp =
                                                            if (index == 0) {
                                                                { searchFocusRequester.requestFocus() }
                                                            } else {
                                                                null
                                                            },
                                                    onLongClick = { onToggleFavorite(item) }
                                            )
                                        }
                                    }
                                }
                            } else {
                            LazyVerticalGrid(
                                    columns = GridCells.Fixed(posterColumns),
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    modifier = Modifier.fillMaxWidth().weight(1f),
                                    state = contentGridState,
                                    userScrollEnabled = selectedSeries == null
                            ) {
                                items(
                                        count = lazyItems.itemCount,
                                        key = { index ->
                                            lazyItems[index]?.let { "${stableContentKey(it)}#$index" }
                                                ?: "cat-item-placeholder-$index"
                                        }
                                ) { index ->
                                    val item = lazyItems[index]
                                    val isLeftEdge = index % posterColumns == 0
                                    val isRightEdge =
                                            ((index + 1) % posterColumns == 0) ||
                                                    index == lazyItems.itemCount - 1
                                    val isTopRow = index < posterColumns
                                    val searchDownIndex =
                                            if (lazyItems.itemCount > 0) {
                                                (posterColumns - 1)
                                                        .coerceAtMost(lazyItems.itemCount - 1)
                                            } else {
                                                -1
                                            }
                                    val requester =
                                            if (selectedSeries == null) {
                                                when {
                                                    index == searchDownIndex ->
                                                            searchDownContentFocusRequester
                                                    item?.id != null &&
                                                            (item.id == lastCategoryContentId ||
                                                                    item.id == resumeFocusId) ->
                                                            resumeFocusRequester
                                                    index == 0 -> contentItemFocusRequester
                                                    else -> null
                                                }
                                            } else null
                                    val seriesCardMeta =
                                            rememberSeriesCardMeta(
                                                    item,
                                                    contentRepository,
                                                    authConfig
                                            )
                                    val posterHint =
                                            activeType == ContentType.MOVIES ||
                                                    activeType == ContentType.SERIES
                                    ContentCard(
                                            item = item,
                                            subtitleOverride = seriesCardMeta.subtitle,
                                            showComingSoonBadge = seriesCardMeta.isComingSoon,
                                            focusRequester = requester,
                                            isLeftEdge = isLeftEdge,
                                            isRightEdge = isRightEdge,
                                            isFavorite = item != null && isItemFavorite(item),
                                            onActivate =
                                                    if (item != null && selectedSeries == null) {
                                                        {
                                                            if (activeType == ContentType.SERIES &&
                                                                            item.containerExtension
                                                                                    .isNullOrBlank()
                                                            ) {
                                                                pendingSeries = item
                                                            } else if (activeType == ContentType.MOVIES) {
                                                                pendingSeries = null
                                                                onMovieInfo(
                                                                        item,
                                                                        lazyItems.itemSnapshotList.items
                                                                )
                                                            } else {
                                                                pendingSeries = null
                                                                onPlay(
                                                                        item,
                                                                        lazyItems.itemSnapshotList.items
                                                                )
                                                            }
                                                        }
                                                    } else {
                                                        null
                                                    },
                                            onFocused =
                                                    if (selectedSeries == null) {
                                                        { focusedItem ->
                                                            lastCategoryContentIndex = index
                                                            lastCategoryContentId = focusedItem.id
                                                            onItemFocused(focusedItem)
                                                        }
                                                    } else {
                                                        { _ -> }
                                                    },
                                            onMoveLeft =
                                                    { if (selectedSeries == null) onMoveLeft() },
                                            onMoveRight =
                                                    {
                                                        if (selectedSeries == null) {
                                                            backTabFocusRequester.requestFocus()
                                                        }
                                                    },
                                            onMoveUp =
                                                    if (isTopRow && selectedSeries == null) {
                                                        { searchFocusRequester.requestFocus() }
                                                    } else {
                                                        null
                                                    },
                                            onLongClick =
                                                    if (item != null && selectedSeries == null) {
                                                        { onToggleFavorite(item) }
                                                    } else {
                                                        null
                                            },
                                            forceDarkText = forceDarkText,
                                            useContrastText = useContrastText,
                                            isPoster = posterHint,
                                            fontScaleFactor = if (posterHint) posterFontScale else 1f
                                    )
                                }
                            }
                            }
                        }
                    }

                    // SeriesSeasonsScreen overlay - shown on top when selected
                    if (selectedSeries != null) {
                        val activeSeries = selectedSeries!!
                        val pinSeriesReturnTarget = {
                            onItemFocused(activeSeries)
                            lastCategoryContentId = activeSeries.id
                            val activeSeriesIndex =
                                    lazyItems.itemSnapshotList.items.indexOfFirst {
                                        it?.id == activeSeries.id
                                    }
                            if (activeSeriesIndex >= 0) {
                                lastCategoryContentIndex = activeSeriesIndex
                            }
                        }
                        val closeSeriesDetails = {
                            onItemFocused(activeSeries)
                            runCatching { contentItemFocusRequester.requestFocus() }
                            pendingSeriesReturnFocus = true
                            selectedSeries = null
                            pendingSeriesInfo = null
                            pendingEpisodeFocus = false
                        }
                        val dismissSeriesDetailsForPlayback = {
                            selectedSeries = null
                            pendingSeriesInfo = null
                            pendingEpisodeFocus = false
                            pendingSeriesReturnFocus = false
                        }
                        FullscreenSeriesDetailsDialog(onDismissRequest = closeSeriesDetails) {
                            SeriesSeasonsScreen(
                                    seriesItem = activeSeries,
                                    contentRepository = contentRepository,
                                    authConfig = authConfig,
                                    continueWatchingEntries = continueWatchingEntries,
                                    contentItemFocusRequester = contentItemFocusRequester,
                                    resumeFocusId = resumeFocusId,
                                    resumeFocusRequester = resumeFocusRequester,
                                    episodesFocusRequester = episodesFocusRequester,
                                    pendingEpisodeFocus = pendingEpisodeFocus,
                                    onEpisodeFocusHandled = { pendingEpisodeFocus = false },
                                    onItemFocused = onItemFocused,
                                    onPlay = { playItem, items ->
                                        pinSeriesReturnTarget()
                                        dismissSeriesDetailsForPlayback()
                                        onSeriesPlaybackStart(activeSeries)
                                        onPlay(playItem, items)
                                    },
                                    onPlayWithPosition = { playItem, items, position ->
                                        pinSeriesReturnTarget()
                                        dismissSeriesDetailsForPlayback()
                                        onSeriesPlaybackStart(activeSeries)
                                        onPlayWithPosition(playItem, items, position)
                                    },
                                    onMoveLeft = {},
                                    onBack = closeSeriesDetails,
                                    onToggleFavorite = onToggleFavorite,
                                    onRemoveContinueWatching = onRemoveContinueWatching,
                                    isItemFavorite = isItemFavorite,
                                    prefetchedInfo = pendingSeriesInfo,
                                    forceDarkText = forceDarkText,
                                    focusPlayOnOpen = true
                            )
                        }
                    }
                }
            } else if (isLoading) {
                Text(
                        text = "Loading categories...",
                        color = AppTheme.colors.textSecondary,
                        fontSize = 14.sp,
                        fontFamily = AppTheme.fontFamily,
                        letterSpacing = 0.6.sp,
                        modifier = Modifier.focusRequester(contentItemFocusRequester).focusable()
                )
            } else if (errorMessage != null) {
                Text(
                        text = errorMessage ?: "Failed to load categories",
                        color = AppTheme.colors.error,
                        fontSize = 14.sp,
                        fontFamily = AppTheme.fontFamily,
                        letterSpacing = 0.6.sp,
                        modifier = Modifier.focusRequester(contentItemFocusRequester).focusable()
                )
            } else {
                val filteredCategoriesState =
                        remember { mutableStateOf<List<CategoryItem>>(emptyList()) }
                LaunchedEffect(categories, activeQuery) {
                    filteredCategoriesState.value =
                            if (activeQuery.isBlank()) {
                                categories
                            } else {
                                withContext(Dispatchers.Default) {
                                    categories.filter {
                                        SearchNormalizer.matchesTitle(it.name, activeQuery)
                                    }
                                }
                            }
                    filteredCategoryCount = filteredCategoriesState.value.size
                }
                val filteredCategories = filteredCategoriesState.value
                // Focus is managed by user navigation - no auto-focus on content load
                if (activeQuery.isNotBlank() && filteredCategories.isEmpty()) {
                    Text(
                            text = "No categories found",
                            color = AppTheme.colors.textSecondary,
                            fontSize = 14.sp,
                            fontFamily = AppTheme.fontFamily,
                            letterSpacing = 0.6.sp,
                            modifier =
                                    Modifier.focusRequester(contentItemFocusRequester).focusable()
                    )
                } else {
                    val searchDownIndex =
                            if (filteredCategories.isNotEmpty()) {
                                (if (settings.listViewEnabled) 0 else categoryColumns - 1)
                                        .coerceAtMost(filteredCategories.lastIndex)
                            } else {
                                -1
                            }
                    val returnTargetIndex =
                            if (pendingCategoryReturnFocus && filteredCategories.isNotEmpty()) {
                                val byId =
                                        lastSelectedCategoryId?.let { targetId ->
                                            filteredCategories.indexOfFirst { it.id == targetId }
                                        } ?: -1
                                if (byId >= 0) {
                                    byId
                                } else {
                                    lastSelectedCategoryIndex.coerceIn(0, filteredCategories.lastIndex)
                                }
                            } else {
                                -1
                            }
                    if (settings.listViewEnabled) {
                        LazyColumn(
                                state = categoryListState,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth().weight(1f)
                        ) {
                            items(
                                count = filteredCategories.size,
                                key = { index -> "${stableCategoryKey(filteredCategories[index])}#$index" }
                            ) { index ->
                                val category = filteredCategories[index]
                                val requester =
                                        if (pendingCategoryReturnFocus && index == returnTargetIndex) {
                                            contentItemFocusRequester
                                        } else if (!pendingCategoryReturnFocus && index == 0) {
                                            contentItemFocusRequester
                                        } else {
                                            null
                                        }
                                val categoryThumbnailUrl by
                                        produceState<String?>(
                                                initialValue = null,
                                                key1 = category.id,
                                                key2 = category.type,
                                                key3 = authConfig
                                        ) {
                                            value =
                                                    contentRepository.categoryThumbnail(
                                                            category.type,
                                                            category.id,
                                                            authConfig
                                                    )
                                        }
                                CategoryCard(
                                        label = category.name,
                                        focusRequester = requester,
                                        isLeftEdge = true,
                                        isRightEdge = true,
                                        isFavorite = isCategoryFavorite(category),
                                        thumbnail = categoryThumbnail(category.type),
                                        imageUrl = categoryThumbnailUrl,
                                        onActivate = {
                                            selectedSeries = null
                                            lastSelectedCategoryId = category.id
                                            lastSelectedCategoryIndex = index
                                            selectedCategory = category
                                            pendingCategoryEnterFocus = true
                                            pendingCategoryReturnFocus = false
                                            lastCategoryContentIndex = 0
                                            lastCategoryContentId = null
                                        },
                                        onMoveLeft = onMoveLeft,
                                        onMoveRight = { searchFocusRequester.requestFocus() },
                                        onMoveUp =
                                                if (index == 0) {
                                                    { searchFocusRequester.requestFocus() }
                                                } else {
                                                    null
                                                },
                                        onLongClick = { onToggleCategoryFavorite(category) },
                                        forceDarkText = activeType == ContentType.LIVE,
                                        useContrastText =
                                                activeType == ContentType.MOVIES ||
                                                        activeType == ContentType.SERIES,
                                        isListItem = true
                                )
                            }
                        }
                    } else {
                        LazyVerticalGrid(
                                columns = GridCells.Fixed(categoryColumns),
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                modifier = Modifier.fillMaxWidth().weight(1f),
                                state = categoryGridState
                        ) {
                            items(
                                count = filteredCategories.size,
                                key = { index -> "${stableCategoryKey(filteredCategories[index])}#$index" }
                            ) { index ->
                                val category = filteredCategories[index]
                                val requester =
                                        when {
                                            pendingCategoryReturnFocus && index == returnTargetIndex ->
                                                    contentItemFocusRequester
                                            index == searchDownIndex -> searchDownCategoryFocusRequester
                                            !pendingCategoryReturnFocus && index == 0 ->
                                                    contentItemFocusRequester
                                            else -> null
                                        }
                                val isLeftEdge = index % categoryColumns == 0
                                val isRightEdge =
                                        ((index + 1) % categoryColumns == 0) ||
                                                index == filteredCategories.lastIndex
                                val isTopRow = index < categoryColumns
                                val categoryThumbnailUrl by
                                        produceState<String?>(
                                                initialValue = null,
                                                key1 = category.id,
                                                key2 = category.type,
                                                key3 = authConfig
                                        ) {
                                            value =
                                                    contentRepository.categoryThumbnail(
                                                            category.type,
                                                            category.id,
                                                            authConfig
                                                    )
                                        }
                                CategoryCard(
                                        label = category.name,
                                        focusRequester = requester,
                                        isLeftEdge = isLeftEdge,
                                        isRightEdge = isRightEdge,
                                        isFavorite = isCategoryFavorite(category),
                                        thumbnail = categoryThumbnail(category.type),
                                        imageUrl = categoryThumbnailUrl,
                                        onActivate = {
                                            selectedSeries = null
                                            lastSelectedCategoryId = category.id
                                            lastSelectedCategoryIndex = index
                                            selectedCategory = category
                                            pendingCategoryEnterFocus = true
                                            pendingCategoryReturnFocus = false
                                            lastCategoryContentIndex = 0
                                            lastCategoryContentId = null
                                        },
                                        onMoveLeft = onMoveLeft,
                                        onMoveRight = { searchFocusRequester.requestFocus() },
                                        onMoveUp =
                                                if (isTopRow) {
                                                    { searchFocusRequester.requestFocus() }
                                                } else {
                                                    null
                                                },
                                        onLongClick = { onToggleCategoryFavorite(category) },
                                        forceDarkText = activeType == ContentType.LIVE,
                                        useContrastText =
                                                activeType == ContentType.MOVIES ||
                                                        activeType == ContentType.SERIES
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class ContinueWatchingDisplayEntry(
        val key: String,
        val displayItem: ContentItem,
        val resumeItem: ContentItem,
        val parentItem: ContentItem?,
        val sourceItems: List<ContentItem>,
        val positionMs: Long,
        val durationMs: Long,
        val timestampMs: Long
)

private fun provisionalContinueWatchingSeriesParent(item: ContentItem): ContentItem? {
    if (item.contentType != ContentType.SERIES || item.containerExtension.isNullOrBlank()) {
        return null
    }
    val parentSeriesId = item.parentSeriesId?.takeUnless { it.isBlank() } ?: return null
    val parentTitle = stripEpisodeSuffixes(item.title).takeUnless { it.isBlank() } ?: item.title
    return item.copy(
            id = parentSeriesId,
            title = parentTitle,
            subtitle = "",
            section = Section.SERIES,
            contentType = ContentType.SERIES,
            streamId = parentSeriesId,
            containerExtension = null,
            parentSeriesId = null
    )
}

@Composable
fun ContinueWatchingScreen(
        contentRepository: ContentRepository,
        authConfig: AuthConfig,
        settings: SettingsState,
        onListViewChanged: (Boolean) -> Unit = {},
        navLayoutExpanded: Boolean,
        isPlaybackActive: Boolean,
        continueWatchingItems: List<ContinueWatchingEntry>,
        contentItemFocusRequester: FocusRequester,
        resumeFocusId: String?,
        resumeFocusRequester: FocusRequester,
        onItemFocused: (ContentItem) -> Unit,
        onPlay: (ContentItem, Long, ContentItem?) -> Unit,
        onPlayWithPosition: (ContentItem, List<ContentItem>, Long?) -> Unit,
        onMovieInfo: (ContentItem, List<ContentItem>) -> Unit,
        onSeriesPlaybackStart: (ContentItem) -> Unit,
        onMoveLeft: () -> Unit,
        onToggleFavorite: (ContentItem) -> Unit,
        onRemoveEntry: (ContentItem) -> Unit,
        onClearAll: () -> Unit,
        isItemFavorite: (ContentItem) -> Boolean
) {

    val context = LocalContext.current
    val shape = RoundedCornerShape(18.dp)
    val coroutineScope = rememberCoroutineScope()
    // Use 4 columns at 100% (poster sizing, since continue watching includes mixed content)
    val baseColumns = remember(settings.uiScale) {
        kotlin.math.ceil(4.0 / settings.uiScale).toInt().coerceIn(4, 8)
    }
    val columns = rememberReflowColumns(baseColumns, navLayoutExpanded)
    val resolvedParents = remember { androidx.compose.runtime.mutableStateMapOf<String, ContentItem>() }
    val parentResolutionAttempted =
            remember { androidx.compose.runtime.mutableStateMapOf<String, Boolean>() }
    val posterFontScale = remember(columns) { 4f / columns.toFloat() }
    val resolvedParentsSnapshot = resolvedParents.toMap()
    val displayEntries =
            remember(continueWatchingItems, resolvedParentsSnapshot) {
                fun displayGroupingKey(entry: ContinueWatchingEntry): String {
                    val canonicalSeriesId =
                            entry.parentItem?.streamId?.takeUnless { it.isBlank() }
                                    ?: entry.parentItem?.id?.takeUnless { it.isBlank() }
                                    ?: resolvedParentsSnapshot[entry.key]?.streamId?.takeUnless { it.isBlank() }
                                    ?: resolvedParentsSnapshot[entry.key]?.id?.takeUnless { it.isBlank() }
                                    ?: entry.item.parentSeriesId?.takeUnless { it.isBlank() }
                    return if (entry.item.contentType == ContentType.SERIES &&
                            !canonicalSeriesId.isNullOrBlank()
                    ) {
                        "series:$canonicalSeriesId"
                    } else {
                        val itemIdentity =
                                entry.item.streamId?.takeUnless { it.isBlank() } ?: entry.item.id
                        "item:${entry.item.contentType.name}:$itemIdentity"
                    }
                }
                val grouped =
                        continueWatchingItems.groupBy { entry ->
                            displayGroupingKey(entry)
                        }
                grouped.entries.mapNotNull { (groupKey, group) ->
                    val latest = group.maxByOrNull { it.timestampMs } ?: return@mapNotNull null
                    val latestSeriesParent =
                            group.asSequence()
                                    .filter { it.parentItem != null }
                                    .maxByOrNull { it.timestampMs }
                                    ?.parentItem
                                    ?: group.asSequence()
                                            .mapNotNull { entry ->
                                                resolvedParentsSnapshot[entry.key]?.let { parent ->
                                                    entry.timestampMs to parent
                                                }
                                            }
                                            .maxByOrNull { it.first }
                                            ?.second
                    val provisionalSeriesParent =
                            latestSeriesParent
                                    ?: latest.parentItem
                                    ?: provisionalContinueWatchingSeriesParent(latest.item)
                    val displayItem = provisionalSeriesParent ?: latest.item
                    val resumeLabel =
                            if (latest.item.contentType == ContentType.SERIES) {
                                formatEpisodeLabel(latest.item, separator = " - ")?.let { "Resume $it" }
                            } else {
                                null
                            }
                    val displayItemWithSubtitle =
                            if (resumeLabel != null) {
                                displayItem.copy(subtitle = resumeLabel)
                            } else {
                                displayItem
                            }
                    ContinueWatchingDisplayEntry(
                            key = groupKey,
                            displayItem = displayItemWithSubtitle,
                            resumeItem = latest.item,
                            parentItem = latestSeriesParent ?: latest.parentItem,
                            sourceItems =
                                    group.map { it.item }.distinctBy {
                                        val identity = it.streamId?.takeUnless { id -> id.isBlank() } ?: it.id
                                        "${it.contentType.name}:$identity"
                                    },
                            positionMs = latest.positionMs,
                            durationMs = latest.durationMs,
                            timestampMs = latest.timestampMs
                    )
                }.sortedByDescending { it.timestampMs }
            }
    val hasItems = displayEntries.isNotEmpty()
    var showClearDialog by remember { mutableStateOf(false) }
    var selectedSeries by remember { mutableStateOf<ContentItem?>(null) }
    var pendingSeries by remember { mutableStateOf<ContentItem?>(null) }
    var pendingSeriesInfo by remember { mutableStateOf<SeriesInfo?>(null) }
    var pendingEpisodeFocus by remember { mutableStateOf(false) }
    var pendingSeriesReturnFocus by remember { mutableStateOf(false) }
    var returnFocusItem by remember { mutableStateOf<ContentItem?>(null) }
    var pendingResumeItem by remember { mutableStateOf<ContentItem?>(null) }
    var pendingResumePositionMs by remember { mutableStateOf<Long?>(null) }
    var pendingSeriesPlaybackTransition by remember { mutableStateOf(false) }
    var showFirstSeriesLaunchLoading by remember { mutableStateOf(false) }
    var firstSeriesLaunchLoadingShown by remember { mutableStateOf(false) }
    val episodesFocusRequester = remember { FocusRequester() }
    val clearAllFocusRequester = remember { FocusRequester() }
    val clearAllDownFocusRequester = remember { FocusRequester() }
    val returnFocusFocusRequester = remember { FocusRequester() }
    val gridState = rememberLazyGridState()
    val listState = rememberLazyListState()
    val viewToggleFocusRequester = remember { FocusRequester() }
    val movieQueueItems =
            remember(displayEntries) {
                displayEntries.mapNotNull { entry ->
                    entry.displayItem.takeIf {
                        entry.resumeItem.contentType == ContentType.MOVIES
                    }
                }
            }
    val resolveSeriesParent: suspend (ContentItem) -> ContentItem? = { resumeItem ->
        val stableParentId = resumeItem.parentSeriesId?.takeUnless { it.isBlank() }
        if (!stableParentId.isNullOrBlank()) {
            contentRepository.findSeriesItemById(stableParentId, authConfig)
                ?: resolveSeriesParentByTitle(contentRepository, authConfig, resumeItem)
        } else {
            resolveSeriesParentByTitle(contentRepository, authConfig, resumeItem)
        }
    }

    LaunchedEffect(continueWatchingItems, authConfig) {
        val currentKeys = continueWatchingItems.asSequence().map { it.key }.toSet()
        resolvedParents.keys
            .filterNot { it in currentKeys }
            .toList()
            .forEach { resolvedParents.remove(it) }
        parentResolutionAttempted.keys
            .filterNot { it in currentKeys }
            .toList()
            .forEach { parentResolutionAttempted.remove(it) }
        continueWatchingItems
            .filter { entry ->
                entry.item.contentType == ContentType.SERIES && entry.parentItem == null &&
                    !resolvedParents.containsKey(entry.key) &&
                    parentResolutionAttempted[entry.key] != true
            }
            .forEach { entry ->
                val resolved = resolveSeriesParent(entry.item)
                if (resolved != null) {
                    resolvedParents[entry.key] = resolved
                }
                parentResolutionAttempted[entry.key] = true
            }
    }

    LaunchedEffect(pendingSeries) {
        val series = pendingSeries ?: return@LaunchedEffect
        val infoResult = runCatching { contentRepository.loadSeriesInfo(series, authConfig) }
        pendingSeriesInfo = infoResult.getOrNull()
        selectedSeries = series
        pendingSeries = null
        pendingEpisodeFocus = false
        if (showFirstSeriesLaunchLoading) {
            showFirstSeriesLaunchLoading = false
            firstSeriesLaunchLoadingShown = true
        }
    }

    LaunchedEffect(pendingSeriesReturnFocus, selectedSeries, displayEntries.size, resumeFocusId) {
        if (!pendingSeriesReturnFocus || selectedSeries != null || displayEntries.isEmpty()) {
            return@LaunchedEffect
        }
        val returnId = returnFocusItem?.id
        val requester = when {
            returnId != null && returnId == resumeFocusId -> resumeFocusRequester
            returnId != null -> returnFocusFocusRequester
            resumeFocusId != null && displayEntries.any { entry ->
                entry.displayItem.id == resumeFocusId ||
                    resolvedParents[entry.key]?.id == resumeFocusId
            } -> resumeFocusRequester
            else -> contentItemFocusRequester
        }
        requestFocusWithFrameRetries(requester, frameRetries = 5)
        returnFocusItem = null
        pendingSeriesReturnFocus = false
    }

    LaunchedEffect(pendingSeriesPlaybackTransition, isPlaybackActive) {
        if (!pendingSeriesPlaybackTransition) return@LaunchedEffect
        if (isPlaybackActive) {
            pendingSeriesPlaybackTransition = false
            return@LaunchedEffect
        }
        delay(1500)
        if (!isPlaybackActive) {
            pendingSeriesPlaybackTransition = false
        }
    }

    LaunchedEffect(settings.listViewEnabled) {
        if (settings.listViewEnabled) {
            listState.scrollToItem(gridState.firstVisibleItemIndex.coerceAtLeast(0))
        } else {
            gridState.scrollToItem(listState.firstVisibleItemIndex.coerceAtLeast(0))
        }
    }

    // Focus is managed by user navigation - no auto-focus on screen load

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
                modifier =
                        Modifier.fillMaxSize()
                                .padding(start = 32.dp, end = 32.dp, top = 4.dp, bottom = 12.dp)
                                .clip(shape)
                                .background(
                                        Brush.verticalGradient(
                                                colors =
                                                        listOf(AppTheme.colors.background, AppTheme.colors.backgroundAlt)
                                        )
                                )
                                .border(1.dp, AppTheme.colors.border, shape)
                                .padding(20.dp)
        ) {
            if (selectedSeries != null) {
                val activeSeries = selectedSeries!!
                val closeSeriesDetails = {
                    pendingSeriesPlaybackTransition = false
                    val itemToFocus = returnFocusItem ?: activeSeries
                    val returnId = itemToFocus.id
                    runCatching {
                        if (returnId == resumeFocusId) resumeFocusRequester.requestFocus()
                        else returnFocusFocusRequester.requestFocus()
                    }
                    selectedSeries = null
                    pendingSeriesInfo = null
                    pendingEpisodeFocus = false
                    pendingSeriesReturnFocus = true
                    onItemFocused(itemToFocus)
                    Unit
                }
                val dismissSeriesDetailsForPlayback = {
                    pendingSeriesPlaybackTransition = true
                    selectedSeries = null
                    pendingSeriesInfo = null
                    pendingEpisodeFocus = false
                    pendingSeriesReturnFocus = false
                }
                FullscreenSeriesDetailsDialog(onDismissRequest = closeSeriesDetails) {
                    SeriesSeasonsScreen(
                            seriesItem = activeSeries,
                            contentRepository = contentRepository,
                            authConfig = authConfig,
                            continueWatchingEntries = continueWatchingItems,
                            showClearContinueWatching = true,
                            contentItemFocusRequester = contentItemFocusRequester,
                            resumeFocusId = resumeFocusId,
                            resumeFocusRequester = resumeFocusRequester,
                            episodesFocusRequester = episodesFocusRequester,
                            pendingEpisodeFocus = pendingEpisodeFocus,
                            onEpisodeFocusHandled = { pendingEpisodeFocus = false },
                            onItemFocused = onItemFocused,
                            onPlay = { playItem, items ->
                                dismissSeriesDetailsForPlayback()
                                onSeriesPlaybackStart(activeSeries)
                                onPlayWithPosition(playItem, items, null)
                            },
                            onPlayWithPosition = { playItem, items, position ->
                                dismissSeriesDetailsForPlayback()
                                onSeriesPlaybackStart(activeSeries)
                                onPlayWithPosition(playItem, items, position)
                            },
                            onMoveLeft = {},
                            onBack = closeSeriesDetails,
                            onToggleFavorite = onToggleFavorite,
                            onRemoveContinueWatching = onRemoveEntry,
                            isItemFavorite = isItemFavorite,
                            prefetchedInfo = pendingSeriesInfo,
                            focusPlayOnOpen = true,
                            preferredResumeItem = pendingResumeItem,
                            preferredResumePositionMs = pendingResumePositionMs
                    )
                }
            } else {
                Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hasItems) {
                        val clearAllDownTargetIndex =
                                (if (settings.listViewEnabled) 0 else columns - 1)
                                        .coerceAtMost(displayEntries.lastIndex)
                        ContentViewToggle(
                                isListView = settings.listViewEnabled,
                                focusRequester = viewToggleFocusRequester,
                                onToggle = { onListViewChanged(!settings.listViewEnabled) },
                                onMoveLeft = onMoveLeft,
                                onMoveRight = { clearAllFocusRequester.requestFocus() },
                                onMoveDown = {
                                    runCatching { clearAllDownFocusRequester.requestFocus() }
                                }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        FocusableButton(
                                onClick = { showClearDialog = true },
                                colors =
                                        ButtonDefaults.buttonColors(
                                                containerColor = AppTheme.colors.surfaceAlt,
                                                contentColor = AppTheme.colors.textPrimary
                                        ),
                                modifier =
                                        Modifier.focusRequester(clearAllFocusRequester)
                                                .onPreviewKeyEvent {
                                                    if (it.type != KeyEventType.KeyDown ||
                                                            it.key != Key.DirectionDown
                                                    ) {
                                                        false
                                                    } else if (clearAllDownTargetIndex < 0) {
                                                        false
                                                    } else {
                                                        val focused =
                                                                runCatching {
                                                                    clearAllDownFocusRequester
                                                                            .requestFocus()
                                                                }.getOrDefault(false)
                                                        if (!focused) {
                                                            coroutineScope.launch {
                                                                if (settings.listViewEnabled) {
                                                                    runCatching { listState.scrollToItem(clearAllDownTargetIndex) }
                                                                } else {
                                                                    runCatching { gridState.scrollToItem(clearAllDownTargetIndex) }
                                                                }
                                                                withFrameNanos {}
                                                                val focusedAfterScroll =
                                                                        runCatching {
                                                                            clearAllDownFocusRequester
                                                                                    .requestFocus()
                                                                        }.getOrDefault(false)
                                                                if (!focusedAfterScroll) {
                                                                    runCatching {
                                                                        contentItemFocusRequester
                                                                                .requestFocus()
                                                                    }
                                                                }
                                                            }
                                                        }
                                                        true
                                                    }
                                                }
                                                .height(36.dp)
                        ) {
                            Text(
                                    text = "Clear all",
                                    fontSize = 12.sp,
                                    fontFamily = AppTheme.fontFamily,
                                    fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (showFirstSeriesLaunchLoading) {
                    Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                    ) {
                        Row(
                                modifier =
                                        Modifier.clip(RoundedCornerShape(999.dp))
                                                .background(AppTheme.colors.surfaceAlt.copy(alpha = 0.92f))
                                                .border(
                                                        width = 1.dp,
                                                        color = AppTheme.colors.border,
                                                        shape = RoundedCornerShape(999.dp)
                                                )
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = AppTheme.colors.accent
                            )
                            Text(
                                    text = "Loading series...",
                                    color = AppTheme.colors.textSecondary,
                                    fontSize = 11.sp,
                                    fontFamily = AppTheme.fontFamily,
                                    fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                if (displayEntries.isEmpty()) {
                    Text(
                            text = "No items in progress",
                            color = AppTheme.colors.textSecondary,
                            fontSize = 14.sp,
                            fontFamily = AppTheme.fontFamily,
                            letterSpacing = 0.6.sp,
                            modifier = Modifier.focusRequester(contentItemFocusRequester).focusable()
                    )
                } else {
                    val clearAllDownTargetIndex =
                            (if (settings.listViewEnabled) 0 else columns - 1)
                                    .coerceAtMost(displayEntries.lastIndex)
                    if (settings.listViewEnabled) {
                        LazyColumn(
                                state = listState,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth().weight(1f)
                        ) {
                            items(
                                    count = displayEntries.size,
                                    key = { index -> displayEntries[index].key }
                            ) { index ->
                                val entry = displayEntries[index]
                                val resolvedParent = resolvedParents[entry.key]
                                val item = resolvedParent ?: entry.displayItem
                                val progressPercent =
                                        if (entry.durationMs > 0) {
                                            ((entry.positionMs * 100) / entry.durationMs).toInt()
                                        } else {
                                            0
                                        }
                                val requester =
                                        when {
                                            item.id == resumeFocusId -> resumeFocusRequester
                                            item.id == returnFocusItem?.id -> returnFocusFocusRequester
                                            index == clearAllDownTargetIndex -> clearAllDownFocusRequester
                                            index == 0 -> contentItemFocusRequester
                                            else -> null
                                        }
                                ContentListItem(
                                        item = item,
                                        focusRequester = requester,
                                        additionalFocusRequesters =
                                                buildList {
                                                    if (index == 0 && requester != contentItemFocusRequester) {
                                                        add(contentItemFocusRequester)
                                                    }
                                                    if (item.id == resumeFocusId && requester != resumeFocusRequester) {
                                                        add(resumeFocusRequester)
                                                    }
                                                    if (item.id == returnFocusItem?.id &&
                                                            requester != returnFocusFocusRequester
                                                    ) {
                                                        add(returnFocusFocusRequester)
                                                    }
                                                },
                                        isFavorite = isItemFavorite(item),
                                        trailingLabel = "$progressPercent% watched",
                                        onActivate = {
                                            when (entry.resumeItem.contentType) {
                                                ContentType.MOVIES -> {
                                                    returnFocusItem = item
                                                    runCatching { returnFocusFocusRequester.requestFocus() }
                                                    onMovieInfo(item, movieQueueItems)
                                                }
                                                ContentType.SERIES -> {
                                                    if (!firstSeriesLaunchLoadingShown) {
                                                        showFirstSeriesLaunchLoading = true
                                                    }
                                                    val seriesItem =
                                                            resolvedParent ?: entry.parentItem ?: item.takeIf {
                                                                it.contentType == ContentType.SERIES &&
                                                                        it.containerExtension.isNullOrBlank()
                                                            }
                                                    if (seriesItem != null) {
                                                        returnFocusItem = item
                                                        pendingResumeItem = entry.resumeItem
                                                        pendingResumePositionMs = entry.positionMs
                                                        pendingSeries = seriesItem
                                                    } else {
                                                        coroutineScope.launch {
                                                            val resolved = resolveSeriesParent(entry.resumeItem)
                                                            if (resolved != null) {
                                                                resolvedParents[entry.key] = resolved
                                                                returnFocusItem = item
                                                                pendingResumeItem = entry.resumeItem
                                                                pendingResumePositionMs = entry.positionMs
                                                                pendingSeriesInfo = null
                                                                pendingSeries = resolved
                                                            }
                                                        }
                                                    }
                                                }
                                                else -> onPlay(entry.resumeItem, entry.positionMs, entry.parentItem)
                                            }
                                        },
                                        onFocused = { onItemFocused(item) },
                                        onMoveLeft = onMoveLeft,
                                        onMoveRight = { clearAllFocusRequester.requestFocus() },
                                        onMoveUp =
                                                if (index == 0) {
                                                    { clearAllFocusRequester.requestFocus() }
                                                } else {
                                                    null
                                                },
                                        onMenuAction = { entry.sourceItems.forEach(onRemoveEntry) },
                                        onLongClick = { onToggleFavorite(item) }
                                )
                            }
                        }
                    } else {
                    LazyVerticalGrid(
                            columns = GridCells.Fixed(columns),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            state = gridState
                    ) {
                        items(
                                count = displayEntries.size,
                                key = { index -> displayEntries[index].key }
                        ) { index ->
                            val entry = displayEntries[index]
                            val resolvedParent = resolvedParents[entry.key]
                            val displayItem = resolvedParent ?: entry.displayItem
                            val item = displayItem
                            val requester =
                                    when {
                                        item.id == resumeFocusId -> resumeFocusRequester
                                        item.id == returnFocusItem?.id -> returnFocusFocusRequester
                                        index == clearAllDownTargetIndex -> clearAllDownFocusRequester
                                        index == 0 -> contentItemFocusRequester
                                        else -> null
                                    }
                            val isLeftEdge = index % columns == 0
                            val isRightEdge =
                                    ((index + 1) % columns == 0) ||
                                            index == displayEntries.lastIndex

                            val progressPercent =
                                    if (entry.durationMs > 0) {
                                        ((entry.positionMs * 100) / entry.durationMs).toInt()
                                    } else {
                                        0
                                    }

                            ContinueWatchingCard(
                                    entry = entry,
                                    focusRequester = requester,
                                    isLeftEdge = isLeftEdge,
                                    isRightEdge = isRightEdge,
                                    isFavorite = isItemFavorite(item),
                                    progressPercent = progressPercent,
                                    fontScaleFactor = posterFontScale,
                                    onActivate = {
                                        when (entry.resumeItem.contentType) {
                                            ContentType.MOVIES -> {
                                                returnFocusItem = item
                                                runCatching { returnFocusFocusRequester.requestFocus() }
                                                onMovieInfo(item, movieQueueItems)
                                            }
                                            ContentType.SERIES -> {
                                                if (!firstSeriesLaunchLoadingShown) {
                                                    showFirstSeriesLaunchLoading = true
                                                }
                                                val seriesItem =
                                                        resolvedParent
                                                                ?: entry.parentItem
                                                                ?: item.takeIf {
                                                                    it.contentType == ContentType.SERIES &&
                                                                            it.containerExtension.isNullOrBlank()
                                                                }
                                                if (seriesItem != null) {
                                                    returnFocusItem = item
                                                    pendingResumeItem = entry.resumeItem
                                                    pendingResumePositionMs = entry.positionMs
                                                    pendingSeries = seriesItem
                                                } else {
                                                    coroutineScope.launch {
                                                        val resolved = resolveSeriesParent(entry.resumeItem)
                                                        if (resolved != null) {
                                                            resolvedParents[entry.key] = resolved
                                                            returnFocusItem = item
                                                            pendingResumeItem = entry.resumeItem
                                                            pendingResumePositionMs = entry.positionMs
                                                            pendingSeriesInfo = null
                                                            pendingSeries = resolved
                                                        } else {
                                                            showFirstSeriesLaunchLoading = false
                                                            Toast.makeText(
                                                                context,
                                                                "Unable to open series details right now",
                                                                Toast.LENGTH_SHORT
                                                            ).show()
                                                        }
                                                    }
                                                }
                                            }
                                            else -> onPlay(entry.resumeItem, entry.positionMs, entry.parentItem)
                                        }
                                    },
                                    onFocused = { onItemFocused(item) },
                                    onMoveLeft = onMoveLeft,
                                    onMoveRight = { clearAllFocusRequester.requestFocus() },
                                    onLongClick = { onToggleFavorite(item) },
                                    onRemove = { entry.sourceItems.forEach(onRemoveEntry) }
                            )
                        }
                    }
                    }
                }
            }
        }
        if (pendingSeriesPlaybackTransition && selectedSeries == null && !isPlaybackActive) {
            Box(
                    modifier =
                            Modifier.fillMaxSize()
                                    .background(
                                            Brush.verticalGradient(
                                                    colors =
                                                            listOf(
                                                                    AppTheme.colors.background,
                                                                    AppTheme.colors.backgroundAlt
                                                            )
                                            )
                                    )
            )
        }
    }

    if (showClearDialog) {
        AppDialog(onDismissRequest = { showClearDialog = false }) {
            val colors = AppTheme.colors
            Box(
                modifier =
                    Modifier
                        .width(420.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                        .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "Clear Continue Watching?",
                        color = colors.textPrimary,
                        fontSize = 16.sp,
                        fontFamily = AppTheme.fontFamily,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "This will remove all items from your Continue Watching list.",
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        fontFamily = AppTheme.fontFamily
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FocusableButton(
                            onClick = {
                                onClearAll()
                                showClearDialog = false
                            },
                            modifier = Modifier.weight(1f).height(40.dp),
                            colors =
                                ButtonDefaults.buttonColors(
                                    containerColor = colors.accent,
                                    contentColor = colors.textOnAccent
                                )
                        ) {
                            Text(
                                text = "Clear all",
                                fontFamily = AppTheme.fontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            )
                        }
                        FocusableButton(
                            onClick = { showClearDialog = false },
                            modifier = Modifier.weight(1f).height(40.dp),
                            colors =
                                ButtonDefaults.buttonColors(
                                    containerColor = colors.surfaceAlt,
                                    contentColor = colors.textPrimary
                                )
                        ) {
                            Text(
                                text = "Cancel",
                                fontFamily = AppTheme.fontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SeriesSeasonsScreen(
        seriesItem: ContentItem,
        contentRepository: ContentRepository,
        authConfig: AuthConfig,
        continueWatchingEntries: List<ContinueWatchingEntry> = emptyList(),
        showClearContinueWatching: Boolean = false,
        topInsetDp: Dp = 0.dp,
        contentItemFocusRequester: FocusRequester,
        resumeFocusId: String?,
        resumeFocusRequester: FocusRequester,
        episodesFocusRequester: FocusRequester,
        pendingEpisodeFocus: Boolean,
        onEpisodeFocusHandled: () -> Unit,
        onItemFocused: (ContentItem) -> Unit,
        onPlay: (ContentItem, List<ContentItem>) -> Unit,
        onPlayWithPosition:
                (ContentItem, List<ContentItem>, Long?) -> Unit =
                { item, items, _ -> onPlay(item, items) },
        onMoveLeft: () -> Unit,
        onBack: () -> Unit,
        onToggleFavorite: (ContentItem) -> Unit,
        onRemoveContinueWatching: (ContentItem) -> Unit = {},
        isItemFavorite: (ContentItem) -> Boolean,
        forceDarkText: Boolean = false,
        onMoveUpFromTop: (() -> Unit)? = null,
        prefetchedInfo: SeriesInfo? = null,
        focusPlayOnOpen: Boolean = true,
        preferredResumeItem: ContentItem? = null,
        preferredResumePositionMs: Long? = null
) {
    BackHandler(enabled = true) { onBack() }
    val colors = AppTheme.colors
    var seasonGroups by remember { mutableStateOf<List<SeasonGroup>>(emptyList()) }
    var selectedSeasonIndex by remember { mutableIntStateOf(0) }
    var isSeasonLoading by remember { mutableStateOf(true) }
    var seasonError by remember { mutableStateOf<String?>(null) }
    var seriesInfo by remember(seriesItem.streamId, prefetchedInfo) {
        mutableStateOf(prefetchedInfo)
    }
    var allEpisodes by remember { mutableStateOf<List<ContentItem>>(emptyList()) }
    var allEpisodesError by remember { mutableStateOf<String?>(null) }
    var initialSeasonSet by remember { mutableStateOf(false) }
    var showSeasonMenu by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf(SeriesDetailTab.EPISODES) }
    var headerCollapsed by remember { mutableStateOf(false) }
    var episodesViewportExpanded by remember { mutableStateOf(false) }
    var internalEpisodeFocusRequested by remember { mutableStateOf(false) }
    val episodesListState = rememberLazyListState()
    val episodesListScope = rememberCoroutineScope()
    val closeFocusRequester = remember { FocusRequester() }
    val tabFocusRequesters = remember { listOf(FocusRequester(), FocusRequester()) }
    val playFocusRequester = remember { FocusRequester() }
    val seasonFocusRequester = remember { FocusRequester() }
    val favoriteFocusRequester = remember { FocusRequester() }
    val clearFocusRequester = remember { FocusRequester() }
    val readMoreFocusRequester = remember { FocusRequester() }
    val episodesTabRequester = contentItemFocusRequester
    val castTabRequester = tabFocusRequesters[1]
    val context = LocalContext.current
    val vodPlaybackStateRepository = remember { VodPlaybackStateRepository(context) }
    val vodPlaybackStateEntries by
        vodPlaybackStateRepository.entriesForConfig(authConfig)
            .collectAsStateWithLifecycle(initialValue = emptyList())
    val vodPlaybackStateByMediaId =
        remember(vodPlaybackStateEntries) {
            vodPlaybackStateEntries.associateBy { it.mediaId }
        }

    LaunchedEffect(seriesItem.streamId, focusPlayOnOpen) {
        headerCollapsed = false
        episodesViewportExpanded = false
        internalEpisodeFocusRequested = false
        if (focusPlayOnOpen) {
            requestFocusWithFrameRetries(playFocusRequester, frameRetries = 5)
        } else {
            requestFocusWithFrameRetries(contentItemFocusRequester, frameRetries = 5)
        }
    }

    LaunchedEffect(seriesItem.streamId, authConfig) {
        val result = runCatching { contentRepository.loadSeriesInfo(seriesItem, authConfig) }
        seriesInfo = result.getOrNull()
    }

    LaunchedEffect(seriesItem.streamId, authConfig) {
        isSeasonLoading = true
        seasonError = null
        selectedSeasonIndex = 0
        initialSeasonSet = false
        val result = runCatching {
            contentRepository.loadSeriesSeasons(seriesItem.streamId, authConfig)
        }
        result
            .onSuccess { summaries ->
                val grouped =
                    summaries
                        .map { summary ->
                            SeasonGroup(
                                label = summary.label,
                                displayLabel = buildSeasonLabel(summary.label),
                                seasonNumber = seasonNumberFromLabel(summary.label),
                                episodeCount = summary.episodeCount
                            )
                        }
                        .sortedWith(
                            compareBy<SeasonGroup> { it.seasonNumber }.thenBy { it.displayLabel }
                        )
                seasonGroups = grouped
                selectedSeasonIndex = 0
            }
            .onFailure { error -> seasonError = error.message ?: "Failed to load seasons" }
        isSeasonLoading = false
    }

    LaunchedEffect(seriesItem.streamId, authConfig) {
        allEpisodesError = null
        allEpisodes = emptyList()
        val result = runCatching {
            contentRepository.loadSeriesEpisodes(seriesItem.streamId, authConfig)
        }
        result
            .onSuccess { episodes -> allEpisodes = episodes }
            .onFailure { error -> allEpisodesError = error.message ?: "Failed to load episodes" }
    }

    val resumeEntry =
        remember(allEpisodes, continueWatchingEntries) {
            if (allEpisodes.isEmpty()) {
                null
            } else {
                val episodeIds = allEpisodes.map { it.streamId }.toHashSet()
                continueWatchingEntries
                    .filter { entry ->
                        entry.item.contentType == ContentType.SERIES &&
                            episodeIds.contains(entry.item.streamId)
                    }
                    .maxByOrNull { it.timestampMs }
            }
        }
    val continueWatchingEntriesForSeries =
        remember(allEpisodes, continueWatchingEntries) {
            if (allEpisodes.isEmpty()) {
                emptyList()
            } else {
                val episodeIds = allEpisodes.map { it.streamId }.toHashSet()
                continueWatchingEntries.filter { entry ->
                    entry.item.contentType == ContentType.SERIES &&
                        episodeIds.contains(entry.item.streamId)
                }
            }
        }
    val resumePositionsById =
        remember(allEpisodes, vodPlaybackStateByMediaId) {
            allEpisodes
                .associate { episode ->
                    val mediaId = queueMediaIdFor(episode)
                    episode.id to (vodPlaybackStateByMediaId[mediaId]?.positionMs ?: 0L)
                }
        }
    val preferredResumeEpisode =
        remember(preferredResumeItem, allEpisodes) {
            val preferred = preferredResumeItem
            if (preferred == null) {
                null
            } else {
                allEpisodes.firstOrNull {
                    it.id == preferred.id || it.streamId == preferred.streamId
                } ?: preferred
            }
        }
    val effectiveResumeItem = preferredResumeEpisode ?: resumeEntry?.item
    val resumePositionMs =
        preferredResumePositionMs?.takeIf { it > 0 } ?: resumeEntry?.positionMs?.takeIf { it > 0 }
    val resumeSeasonLabel = effectiveResumeItem?.seasonLabel
        ?: extractSeasonLabel(effectiveResumeItem?.subtitle)
    val resumeSeasonNumber =
        resumeSeasonLabel?.let { seasonNumberFromLabel(it) }?.takeIf { it != Int.MAX_VALUE }

    LaunchedEffect(seasonGroups, resumeSeasonNumber, initialSeasonSet) {
        if (!initialSeasonSet && seasonGroups.isNotEmpty()) {
            val targetIndex =
                if (resumeSeasonNumber != null) {
                    seasonGroups.indexOfFirst { it.seasonNumber == resumeSeasonNumber }
                } else {
                    -1
                }
            selectedSeasonIndex = if (targetIndex >= 0) targetIndex else 0
            initialSeasonSet = true
        }
    }

    val selectedSeason = seasonGroups.getOrNull(selectedSeasonIndex)
    val selectedSeasonLabel = selectedSeason?.label
    val seasonEpisodes =
        remember(allEpisodes, selectedSeasonLabel) {
            if (selectedSeasonLabel.isNullOrBlank()) {
                emptyList()
            } else {
                val selectedSeasonNumber = seasonNumberFromLabel(selectedSeasonLabel)
                allEpisodes.filter { episode ->
                    val episodeSeason =
                        episode.seasonLabel
                            ?: extractSeasonLabel(episode.subtitle)
                    val episodeSeasonNumber =
                        episodeSeason?.let(::seasonNumberFromLabel) ?: Int.MAX_VALUE
                    if (selectedSeasonNumber != Int.MAX_VALUE && episodeSeasonNumber != Int.MAX_VALUE) {
                        episodeSeasonNumber == selectedSeasonNumber
                    } else {
                        episodeSeason == selectedSeasonLabel
                    }
                }
            }
        }
    var seasonFullEpisodes by remember(seriesItem.streamId, selectedSeasonLabel, authConfig) {
        mutableStateOf<List<ContentItem>>(emptyList())
    }
    val pagerFlow =
        remember(seriesItem.streamId, selectedSeasonLabel, authConfig) {
            val label = selectedSeasonLabel
            if (label.isNullOrBlank()) {
                flowOf(androidx.paging.PagingData.empty())
            } else {
                contentRepository.seriesSeasonPager(seriesItem.streamId, label, authConfig).flow
            }
        }
    val lazyItems = pagerFlow.collectAsLazyPagingItems()
    LaunchedEffect(seriesItem.streamId, selectedSeasonLabel, authConfig) {
        val label = selectedSeasonLabel
        seasonFullEpisodes = emptyList()
        if (!label.isNullOrBlank()) {
            contentRepository.prefetchSeriesSeasonFull(seriesItem.streamId, label, authConfig)
            val cachedSeason =
                contentRepository.peekSeriesSeasonFullCache(
                    seriesItem.streamId,
                    label,
                    authConfig
                )
            if (!cachedSeason.isNullOrEmpty()) {
                seasonFullEpisodes = cachedSeason
            } else {
                runCatching {
                    contentRepository.loadSeriesSeasonFull(seriesItem.streamId, label, authConfig)
                }.onSuccess { fullSeason ->
                    seasonFullEpisodes = fullSeason
                }
            }
        }
    }

    val firstEpisode =
        remember(allEpisodes) {
            allEpisodes.minWithOrNull(
                compareBy<ContentItem>(
                    { it.seasonLabel?.let(::seasonNumberFromLabel) ?: Int.MAX_VALUE },
                    { it.episodeNumber?.toIntOrNull() ?: Int.MAX_VALUE },
                    { it.title }
                )
            )
        }
    val fallbackEpisode =
        seasonFullEpisodes.firstOrNull()
            ?: lazyItems.itemSnapshotList.items.firstOrNull()
    val playTarget = effectiveResumeItem ?: firstEpisode ?: fallbackEpisode
    val playLabelSuffix =
        effectiveResumeItem?.let { formatEpisodeLabel(it, separator = " - ") }
            ?: playTarget?.let { formatEpisodeLabel(it, separator = ":") }
    val playLabel =
        if (effectiveResumeItem != null && playLabelSuffix != null) {
            "Resume $playLabelSuffix"
        } else {
            "Play - ${playLabelSuffix ?: "S1:E1"}"
        }

    val episodesLabel =
        if (seasonEpisodes.isNotEmpty()) {
            seasonEpisodes.size
        } else if (seasonFullEpisodes.isNotEmpty()) {
            seasonFullEpisodes.size
        } else {
            selectedSeason?.episodeCount ?: lazyItems.itemCount
        }
    val releaseLabel = formatReleaseYear(seriesInfo?.releaseDate, seriesInfo?.year)
    val ratingValue = ratingToStars(seriesInfo?.rating)
    val description =
        seriesInfo?.description?.takeIf { it.isNotBlank() } ?: "No description available."
    var plotOverflow by remember(description) { mutableStateOf(false) }
    var showPlotDialog by remember { mutableStateOf(false) }
    val showReadMore = description != "No description available." && plotOverflow

    val runtimeDensity = LocalDensity.current
    val screenHeight = with(runtimeDensity) { LocalWindowInfo.current.containerSize.height.toDp() }
    val availableHeight = (screenHeight - topInsetDp).coerceAtLeast(320.dp)
    val appScale = LocalAppScale.current
    val baseDensity = LocalAppBaseDensity.current ?: runtimeDensity
    val uiScaleDelta = (1f - appScale.uiScale).coerceAtLeast(0f)
    val episodesViewportHeight = (120.dp + (uiScaleDelta * 150f).dp).coerceIn(120.dp, 180.dp)
    val reservedBelowHeader = episodesViewportHeight + 76.dp
    val headerMaxByRatio = availableHeight * 0.44f
    val headerMaxByReserve = availableHeight - reservedBelowHeader
    val headerExpandedHeight =
        minOf(headerMaxByRatio, headerMaxByReserve).coerceIn(200.dp, 320.dp)
    val headerCollapsedHeight = 0.dp
    val expandEpisodesSection = {
        activeTab = SeriesDetailTab.EPISODES
        headerCollapsed = true
        episodesViewportExpanded = true
        internalEpisodeFocusRequested = true
    }
    val collapseEpisodesSectionToHeader: (Boolean) -> Unit = { requestHeaderFocus ->
        internalEpisodeFocusRequested = false
        episodesViewportExpanded = false
        headerCollapsed = false
        if (requestHeaderFocus) {
            runCatching { contentItemFocusRequester.requestFocus() }
        }
    }
    val normalizeEpisodesListOffset: () -> Unit = {
        val currentFirstIndex = episodesListState.firstVisibleItemIndex
        if (episodesListState.firstVisibleItemScrollOffset != 0) {
            episodesListScope.launch {
                episodesListState.scrollToItem(currentFirstIndex, 0)
            }
        }
    }
    val headerHeight = if (headerCollapsed) headerCollapsedHeight else headerExpandedHeight
    val ratingAreaHeight = if (headerHeight > 0.dp) 24.dp else 0.dp
    val posterHeight = (headerHeight - ratingAreaHeight).coerceAtLeast(0.dp)
    val posterWidth = posterHeight * 0.68f
    val containerPadding = 20.dp
    val headerSpacer = 10.dp
    val seriesDetailsScale = remember(appScale.uiScale) {
        (1.05f * (1f + (appScale.uiScale - 1f) * 0.5f)).coerceIn(0.9f, 1.25f)
    }
    val seriesDetailsDensity = remember(seriesDetailsScale, baseDensity, appScale.fontScale) {
        Density(
            density = baseDensity.density * seriesDetailsScale,
            fontScale = baseDensity.fontScale * seriesDetailsScale * appScale.fontScale
        )
    }

    CompositionLocalProvider(LocalDensity provides seriesDetailsDensity) {
        Column(
            modifier =
                Modifier.fillMaxSize()
                    .background(colors.surface)
                    .padding(containerPadding)
        ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = seriesItem.title,
                color = colors.textPrimary,
                fontSize = 22.sp,
                fontFamily = AppTheme.fontFamily,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            TopBarButton(
                label = "CLOSE",
                onActivate = onBack,
                modifier =
                    Modifier.focusRequester(closeFocusRequester)
                        .onFocusChanged {
                            if (it.isFocused) {
                                collapseEpisodesSectionToHeader(false)
                            }
                        },
                onMoveLeft = onMoveLeft,
                onMoveDown = {
                    if (!headerCollapsed && showReadMore) {
                        readMoreFocusRequester.requestFocus()
                    } else if (!headerCollapsed) {
                        favoriteFocusRequester.requestFocus()
                    } else {
                        episodesTabRequester.requestFocus()
                    }
                }
            )
        }

        Spacer(modifier = Modifier.height(headerSpacer))

        if (headerHeight > 0.dp) {
            Row(
                modifier =
                    Modifier.fillMaxWidth()
                        .height(headerHeight)
                        .clipToBounds(),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
            val context = LocalContext.current
            val imageRequest =
                remember(seriesItem.imageUrl) {
                    buildTvImageRequest(
                        context = context,
                        imageUrl = seriesItem.imageUrl,
                        targetSizePx = 600
                    )
                }
            Column(
                modifier = Modifier.width(posterWidth),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (posterHeight > 0.dp) {
                    if (imageRequest != null) {
                        AsyncImage(
                            model = imageRequest,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            filterQuality = FilterQuality.Low,
                            modifier =
                                Modifier.width(posterWidth)
                                    .height(posterHeight)
                                    .clip(RoundedCornerShape(14.dp))
                        )
                    } else {
                        Box(
                            modifier =
                                Modifier.width(posterWidth)
                                    .height(posterHeight)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.surfaceAlt)
                        )
                    }
                }
                if (ratingAreaHeight > 0.dp) {
                    Box(
                        modifier =
                            Modifier.width(posterWidth)
                                .height(ratingAreaHeight),
                        contentAlignment = Alignment.Center
                    ) {
                        if (ratingValue != null) {
                            RatingStars(
                                rating = ratingValue,
                                starSize = 14.dp,
                                spacing = 2.dp
                            )
                        } else {
                            Text(
                                text = "N/A",
                                color = colors.textPrimary,
                                fontSize = 12.sp,
                                fontFamily = AppTheme.fontFamily,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(DETAIL_ROW_SPACING)
                ) {
                MovieInfoRow(label = "Directed By:", value = seriesInfo?.director)
                MovieInfoRow(label = "Release Date:", value = releaseLabel)
                MovieInfoRow(label = "Genre:", value = seriesInfo?.genre)
                MovieInfoRow(label = "Cast:", value = seriesInfo?.cast)

                Text(
                    text = "Plot:",
                    color = colors.textSecondary,
                    fontSize = 13.sp,
                    fontFamily = AppTheme.fontFamily
                )
                if (showReadMore) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val readMoreInteraction = remember { MutableInteractionSource() }
                        val isReadMoreFocused by readMoreInteraction.collectIsFocusedAsState()
                        Text(
                            text = description,
                            color = colors.textPrimary,
                            fontSize = 13.sp,
                            fontFamily = AppTheme.fontFamily,
                            lineHeight = 18.sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            onTextLayout = { plotOverflow = it.hasVisualOverflow },
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier =
                                Modifier.focusRequester(readMoreFocusRequester)
                                    .focusable(interactionSource = readMoreInteraction)
                                    .onKeyEvent {
                                        if (it.type != KeyEventType.KeyDown) {
                                            false
                                        } else if (it.key == Key.Enter ||
                                                it.key == Key.NumPadEnter ||
                                                it.key == Key.DirectionCenter
                                        ) {
                                            showPlotDialog = true
                                            true
                                        } else if (it.key == Key.DirectionUp) {
                                            closeFocusRequester.requestFocus()
                                            true
                                        } else if (it.key == Key.DirectionDown) {
                                            favoriteFocusRequester.requestFocus()
                                            true
                                        } else {
                                            false
                                        }
                                    }
                                    .clip(RoundedCornerShape(6.dp))
                                    .then(
                                        if (isReadMoreFocused) {
                                            Modifier.border(1.dp, colors.focus, RoundedCornerShape(6.dp))
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                    .clickable(
                                        interactionSource = readMoreInteraction,
                                        indication = null
                                    ) { showPlotDialog = true }
                        ) {
                            Text(
                                text = "Read more",
                                color = colors.accent,
                                fontSize = 12.sp,
                                fontFamily = AppTheme.fontFamily,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                } else {
                    Text(
                        text = description,
                        color = colors.textPrimary,
                        fontSize = 13.sp,
                        fontFamily = AppTheme.fontFamily,
                        lineHeight = 18.sp,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        onTextLayout = { plotOverflow = it.hasVisualOverflow }
                    )
                }
                }
            }
        }

        if (showPlotDialog) {
            PlotDialog(
                title = seriesItem.title,
                plot = description,
                onDismiss = { showPlotDialog = false }
            )
        }

        Spacer(modifier = Modifier.height(if (headerCollapsed) 6.dp else 8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CategoryTypeTab(
                    label = "Episodes (${episodesLabel.coerceAtLeast(0)})",
                    selected = activeTab == SeriesDetailTab.EPISODES,
                    focusRequester = episodesTabRequester,
                    onFocused = { collapseEpisodesSectionToHeader(false) },
                    onActivate = { activeTab = SeriesDetailTab.EPISODES },
                    onMoveDown = expandEpisodesSection,
                    onMoveLeft = {
                        collapseEpisodesSectionToHeader(false)
                        onMoveLeft()
                    },
                    onMoveRight = { castTabRequester.requestFocus() },
                    onMoveUp = {
                        collapseEpisodesSectionToHeader(false)
                        if (!headerCollapsed && showReadMore) {
                            readMoreFocusRequester.requestFocus()
                        } else {
                            closeFocusRequester.requestFocus()
                        }
                    }
                )
                CategoryTypeTab(
                    label = "Cast",
                    selected = activeTab == SeriesDetailTab.CAST,
                    focusRequester = castTabRequester,
                    onFocused = { collapseEpisodesSectionToHeader(false) },
                    onActivate = {
                        activeTab = SeriesDetailTab.CAST
                        collapseEpisodesSectionToHeader(false)
                    },
                    onMoveLeft = { episodesTabRequester.requestFocus() },
                    onMoveRight = { playFocusRequester.requestFocus() },
                    onMoveUp = {
                        collapseEpisodesSectionToHeader(false)
                        if (!headerCollapsed && showReadMore) {
                            readMoreFocusRequester.requestFocus()
                        } else {
                            closeFocusRequester.requestFocus()
                        }
                    }
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FocusableButton(
                    onClick = {
                        val target = playTarget
                        if (target != null) {
                            val seasonLabel =
                                resumeSeasonLabel ?: target.seasonLabel ?: selectedSeasonLabel
                            val cachedSeason =
                                if (!seasonLabel.isNullOrBlank()) {
                                    contentRepository.peekSeriesSeasonFullCache(
                                        seriesItem.streamId,
                                        seasonLabel,
                                        authConfig
                                    )
                                } else {
                                    null
                                }
                            val fallbackEpisodes = lazyItems.itemSnapshotList.items
                            val queueItems =
                                when {
                                    seasonEpisodes.isNotEmpty() -> seasonEpisodes
                                    seasonFullEpisodes.isNotEmpty() -> seasonFullEpisodes
                                    cachedSeason != null -> cachedSeason
                                    else -> fallbackEpisodes
                                }
                            val resumePosition =
                                if (effectiveResumeItem?.id == target.id) {
                                    resumePositionMs
                                } else {
                                    null
                                }
                            onPlayWithPosition(target, queueItems, resumePosition)
                        }
                    },
                    modifier =
                        Modifier.width(200.dp)
                            .focusRequester(playFocusRequester)
                            .onKeyEvent {
                                if (it.type != KeyEventType.KeyDown) {
                                    false
                                } else if (it.key == Key.DirectionUp) {
                                    if (!headerCollapsed && showReadMore) {
                                        readMoreFocusRequester.requestFocus()
                                    } else {
                                        closeFocusRequester.requestFocus()
                                    }
                                    true
                                } else if (it.key == Key.DirectionRight) {
                                    seasonFocusRequester.requestFocus()
                                    true
                                } else if (it.key == Key.DirectionLeft) {
                                    collapseEpisodesSectionToHeader(false)
                                    castTabRequester.requestFocus()
                                    true
                                } else if (it.key == Key.DirectionDown) {
                                    expandEpisodesSection()
                                    true
                                } else {
                                    false
                                }
                            }
                            .onFocusChanged {
                                if (it.isFocused) {
                                    collapseEpisodesSectionToHeader(false)
                                }
                            },
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = colors.textOnAccent
                        )
                ) {
                    Text(
                        text = playLabel,
                        fontSize = 13.sp,
                        fontFamily = AppTheme.fontFamily,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Box {
                    val seasonButtonLabel =
                        selectedSeason?.label?.takeIf { it.isNotBlank() }?.let { "Season - $it" }
                            ?: "Select season"
                    FocusableButton(
                        onClick = { showSeasonMenu = true },
                        enabled = seasonGroups.isNotEmpty(),
                        modifier =
                            Modifier.width(180.dp)
                                .focusRequester(seasonFocusRequester)
                                .onKeyEvent {
                                if (it.type != KeyEventType.KeyDown) {
                                    false
                                } else if (it.key == Key.DirectionLeft) {
                                    playFocusRequester.requestFocus()
                                    true
                                } else if (it.key == Key.DirectionRight) {
                                    favoriteFocusRequester.requestFocus()
                                    true
                                } else if (it.key == Key.DirectionUp) {
                                    if (!headerCollapsed && showReadMore) {
                                        readMoreFocusRequester.requestFocus()
                                    } else {
                                        closeFocusRequester.requestFocus()
                                    }
                                    true
                                } else if (it.key == Key.DirectionDown) {
                                    expandEpisodesSection()
                                    true
                                } else {
                                    false
                                }
                            }
                                .onFocusChanged {
                                    if (it.isFocused) {
                                        collapseEpisodesSectionToHeader(false)
                                    }
                                },
                        colors =
                            ButtonDefaults.buttonColors(
                                containerColor = colors.surfaceAlt,
                                contentColor = colors.textPrimary
                            )
                    ) {
                        Text(
                            text = "$seasonButtonLabel \u25BE",
                            fontSize = 12.sp,
                            fontFamily = AppTheme.fontFamily,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                if (showSeasonMenu) {
                    SeasonSelectionDialog(
                        seasons = seasonGroups,
                        selectedIndex = selectedSeasonIndex,
                        onSelect = { index ->
                            selectedSeasonIndex = index
                            showSeasonMenu = false
                            seasonFocusRequester.requestFocus()
                        },
                        onDismiss = {
                            showSeasonMenu = false
                            seasonFocusRequester.requestFocus()
                        }
                    )
                }
                FocusableButton(
                    onClick = { onToggleFavorite(seriesItem) },
                    modifier =
                        Modifier.size(48.dp)
                            .focusRequester(favoriteFocusRequester)
                            .onKeyEvent {
                                if (it.type != KeyEventType.KeyDown) {
                                    false
                                } else if (it.key == Key.DirectionLeft) {
                                    seasonFocusRequester.requestFocus()
                                    true
                                } else if (it.key == Key.DirectionRight) {
                                    if (continueWatchingEntriesForSeries.isNotEmpty()) {
                                        clearFocusRequester.requestFocus()
                                    } else {
                                        closeFocusRequester.requestFocus()
                                    }
                                    true
                                } else if (it.key == Key.DirectionUp) {
                                    if (!headerCollapsed && showReadMore) {
                                        readMoreFocusRequester.requestFocus()
                                    } else {
                                        closeFocusRequester.requestFocus()
                                    }
                                    true
                                } else if (it.key == Key.DirectionDown) {
                                    expandEpisodesSection()
                                    true
                                } else {
                                    false
                                }
                            }
                            .onFocusChanged {
                                if (it.isFocused) {
                                    collapseEpisodesSectionToHeader(false)
                                }
                            },
                    contentPadding = PaddingValues(0.dp),
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = colors.surfaceAlt,
                            contentColor = colors.textPrimary
                        )
                ) {
                    Icon(
                        imageVector =
                            if (isItemFavorite(seriesItem)) {
                                Icons.Filled.Favorite
                            } else {
                                Icons.Outlined.FavoriteBorder
                            },
                        contentDescription = "Favorite",
                        tint = if (isItemFavorite(seriesItem)) Color(0xFFEF5350) else colors.textPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                if (showClearContinueWatching && continueWatchingEntriesForSeries.isNotEmpty()) {
                    FocusableButton(
                        onClick = {
                            val itemsToRemove =
                                continueWatchingEntriesForSeries
                                    .map { it.item }
                                    .distinctBy { it.id }
                            itemsToRemove.forEach { onRemoveContinueWatching(it) }
                            if (itemsToRemove.isNotEmpty()) {
                                Toast.makeText(
                                        context,
                                        "Removed from Continue Watching",
                                        Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        modifier =
                            Modifier.height(48.dp)
                                .focusRequester(clearFocusRequester)
                                .onKeyEvent {
                                    if (it.type != KeyEventType.KeyDown) {
                                        false
                                    } else if (it.key == Key.DirectionLeft) {
                                        favoriteFocusRequester.requestFocus()
                                        true
                                    } else if (it.key == Key.DirectionRight) {
                                        closeFocusRequester.requestFocus()
                                        true
                                    } else if (it.key == Key.DirectionUp) {
                                        if (!headerCollapsed && showReadMore) {
                                            readMoreFocusRequester.requestFocus()
                                        } else {
                                            closeFocusRequester.requestFocus()
                                        }
                                        true
                                    } else if (it.key == Key.DirectionDown) {
                                        expandEpisodesSection()
                                        true
                                    } else {
                                        false
                                    }
                                }
                                .onFocusChanged {
                                    if (it.isFocused) {
                                        collapseEpisodesSectionToHeader(false)
                                    }
                                },
                        colors =
                            ButtonDefaults.buttonColors(
                                containerColor = colors.surfaceAlt,
                                contentColor = colors.textPrimary
                            )
                    ) {
                        Text(
                            text = "Clear from list",
                            fontSize = 11.sp,
                            fontFamily = AppTheme.fontFamily,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        when (activeTab) {
            SeriesDetailTab.CAST -> {
                val castText = seriesInfo?.cast?.takeIf { it.isNotBlank() }
                if (castText.isNullOrBlank()) {
                    Text(
                        text = "No cast information available.",
                        color = colors.textSecondary,
                        fontSize = 13.sp,
                        fontFamily = AppTheme.fontFamily
                    )
                } else {
                    val castNames =
                        castText.split(",").map { it.trim() }.filter { it.isNotBlank() }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        castNames.forEach { name ->
                            Text(
                                text = name,
                                color = colors.textPrimary,
                                fontSize = 13.sp,
                                fontFamily = AppTheme.fontFamily
                            )
                        }
                    }
                }
            }
            SeriesDetailTab.EPISODES -> {
                val fallbackEpisodes = lazyItems.itemSnapshotList.items
                val displayEpisodes =
                    when {
                        seasonEpisodes.isNotEmpty() -> seasonEpisodes
                        seasonFullEpisodes.isNotEmpty() -> seasonFullEpisodes
                        else -> fallbackEpisodes
                    }
                val hasSeasonEpisodeStructure =
                    seasonGroups.isNotEmpty() ||
                        !selectedSeasonLabel.isNullOrBlank() ||
                        allEpisodes.isNotEmpty() ||
                        displayEpisodes.isNotEmpty()
                val shouldShowEpisodesLoading =
                    hasSeasonEpisodeStructure &&
                        lazyItems.loadState.refresh is LoadState.Loading &&
                        lazyItems.itemCount == 0
                val shouldShowComingSoon =
                    displayEpisodes.isEmpty() &&
                        !isSeasonLoading &&
                        seasonError == null &&
                        allEpisodesError == null &&
                        seasonGroups.isEmpty() &&
                        allEpisodes.isEmpty()
                val shouldRequestEpisodeFocus = pendingEpisodeFocus || internalEpisodeFocusRequested
                if (isSeasonLoading) {
                    Text(
                        text = "Loading seasons...",
                        color = colors.textSecondary,
                        fontSize = 13.sp,
                        fontFamily = AppTheme.fontFamily
                    )
                } else if (seasonError != null) {
                    Text(
                        text = seasonError ?: "Failed to load seasons",
                        color = colors.error,
                        fontSize = 13.sp,
                        fontFamily = AppTheme.fontFamily
                    )
                } else if (shouldShowComingSoon) {
                    Text(
                        text = "Coming soon",
                        color = colors.textSecondary,
                        fontSize = 13.sp,
                        fontFamily = AppTheme.fontFamily
                    )
                } else if (shouldShowEpisodesLoading) {
                    Text(
                        text = "Loading episodes...",
                        color = colors.textSecondary,
                        fontSize = 13.sp,
                        fontFamily = AppTheme.fontFamily
                    )
                } else if (lazyItems.loadState.refresh is LoadState.Error) {
                    Text(
                        text = "Episodes failed to load",
                        color = colors.error,
                        fontSize = 13.sp,
                        fontFamily = AppTheme.fontFamily
                    )
                } else if (displayEpisodes.isEmpty()) {
                    val emptyText =
                        if (allEpisodesError != null) {
                            allEpisodesError ?: "No episodes yet"
                        } else {
                            "No episodes yet"
                        }
                    Text(
                        text = emptyText,
                        color = colors.textSecondary,
                        fontSize = 13.sp,
                        fontFamily = AppTheme.fontFamily
                    )
                } else {
                    BoxWithConstraints(
                        modifier = Modifier.fillMaxWidth().weight(1f)
                    ) {
                        val compactRevealFraction =
                            (episodesViewportHeight / maxHeight).coerceIn(0f, 1f)
                        val revealProgress =
                            if (episodesViewportExpanded) 1f else compactRevealFraction
                        Box(
                            modifier =
                                Modifier.fillMaxSize()
                                    .clipToBounds()
                                    .drawWithContent {
                                        val revealHeightPx = size.height * revealProgress
                                        clipRect(bottom = revealHeightPx) {
                                            this@drawWithContent.drawContent()
                                        }
                                    }
                        ) {
                            LazyColumn(
                                state = episodesListState,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                userScrollEnabled = episodesViewportExpanded,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(
                                    count = displayEpisodes.size,
                                    key = { index -> "${stableContentKey(displayEpisodes[index])}#$index" }
                                ) { index ->
                                    val item = displayEpisodes[index]
                                    val requester =
                                        when {
                                            item.id == resumeFocusId -> resumeFocusRequester
                                            index == 0 -> episodesFocusRequester
                                            else -> null
                                        }
                                    if (index == 0 && shouldRequestEpisodeFocus && requester != null) {
                                        LaunchedEffect(
                                            shouldRequestEpisodeFocus,
                                            requester,
                                            episodesViewportExpanded
                                        ) {
                                            withFrameNanos {}
                                            requester.requestFocus()
                                            normalizeEpisodesListOffset()
                                            if (pendingEpisodeFocus) {
                                                onEpisodeFocusHandled()
                                            }
                                            internalEpisodeFocusRequested = false
                                        }
                                    }
                                    SeriesEpisodeRow(
                                        item = item,
                                        fallbackImageUrl = seriesItem.imageUrl,
                                        progressPercent = run {
                                            val playbackState =
                                                vodPlaybackStateByMediaId[queueMediaIdFor(item)]
                                            val positionMs = playbackState?.positionMs?.takeIf { it > 0 } ?: 0L
                                            val durationMs = playbackState?.durationMs?.takeIf { it > 0 } ?: 0L
                                            if (positionMs > 0L && durationMs > 0L) {
                                                ((positionMs * 100L) / durationMs).toInt().coerceIn(0, 100)
                                            } else {
                                                0
                                            }
                                        },
                                        focusRequester = requester,
                                        forceDarkText = forceDarkText,
                                        onActivate = {
                                            val label = selectedSeasonLabel
                                            val cachedSeason =
                                                if (!label.isNullOrBlank()) {
                                                    contentRepository.peekSeriesSeasonFullCache(
                                                        seriesItem.streamId,
                                                        label,
                                                        authConfig
                                                    )
                                                } else {
                                                    null
                                                }
                                            val queueItems =
                                                when {
                                                    seasonEpisodes.isNotEmpty() -> seasonEpisodes
                                                    seasonFullEpisodes.isNotEmpty() ->
                                                        seasonFullEpisodes
                                                    cachedSeason != null -> cachedSeason
                                                    else -> fallbackEpisodes
                                                }
                                            val resumePosition =
                                                resumePositionsById[item.id]?.takeIf { it > 0 }
                                            onPlayWithPosition(item, queueItems, resumePosition)
                                        },
                                        onFocused = {
                                            headerCollapsed = true
                                            episodesViewportExpanded = true
                                            onItemFocused(item)
                                        },
                                        onMoveLeft = onMoveLeft,
                                        onMoveUp =
                                            if (index == 0) {
                                                { collapseEpisodesSectionToHeader(true) }
                                            } else {
                                                null
                                            }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }
}

private enum class SeriesDetailTab {
    EPISODES,
    CAST
}

@Composable
private fun SeriesEpisodeRow(
        item: ContentItem,
        fallbackImageUrl: String?,
        progressPercent: Int,
        focusRequester: FocusRequester?,
        forceDarkText: Boolean,
        onActivate: () -> Unit,
        onFocused: (() -> Unit)? = null,
        onFocusLost: (() -> Unit)? = null,
        onMoveLeft: (() -> Unit)? = null,
        onMoveUp: (() -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val rowFallbackFocusRequester = remember(item.id) { FocusRequester() }
    val rowFocusRequester = focusRequester ?: rowFallbackFocusRequester
    val readMoreFocusRequester = remember(item.id) { FocusRequester() }
    val readMoreInteraction = remember { MutableInteractionSource() }
    val isReadMoreFocused by readMoreInteraction.collectIsFocusedAsState()
    val shape = RoundedCornerShape(12.dp)
    val colors = AppTheme.colors
    val borderColor = if (isFocused) colors.focus else colors.border
    val backgroundColor = if (isFocused) colors.surfaceAlt else colors.surfaceAlt
    val titleColor = if (forceDarkText) colors.textPrimary else colors.textPrimary
    val subtitleColor = if (forceDarkText) colors.textSecondary else colors.textSecondary
    val ratingValue = ratingToStars(item.rating)
    val durationLabel = formatDuration(item.duration)
    val description =
            item.description?.takeIf { it.isNotBlank() } ?: "No description available."
    var descriptionOverflow by remember(item.id, description) { mutableStateOf(false) }
    var showEpisodePlotDialog by remember(item.id) { mutableStateOf(false) }
    val showEpisodeReadMore = description != "No description available." && descriptionOverflow
    val context = LocalContext.current
    val imageRequest =
            remember(item.imageUrl, fallbackImageUrl) {
                buildTvImageRequest(
                    context = context,
                    imageUrl = item.imageUrl ?: fallbackImageUrl,
                    targetSizePx = 400
                )
            }
    LaunchedEffect(isFocused) {
        if (isFocused) {
            onFocused?.invoke()
        } else {
            onFocusLost?.invoke()
        }
    }

    Box(
            modifier =
                    Modifier.fillMaxWidth()
                            .focusRequester(rowFocusRequester)
                            .focusable(interactionSource = interactionSource)
                            .onKeyEvent {
                                if (it.type != KeyEventType.KeyDown) {
                                    false
                                } else if (it.key == Key.DirectionLeft && onMoveLeft != null) {
                                    onMoveLeft()
                                    true
                                } else if (it.key == Key.DirectionRight && showEpisodeReadMore) {
                                    readMoreFocusRequester.requestFocus()
                                    true
                                } else if (it.key == Key.DirectionUp && onMoveUp != null) {
                                    onMoveUp()
                                    true
                                } else if (it.key == Key.Enter ||
                                        it.key == Key.NumPadEnter ||
                                        it.key == Key.DirectionCenter
                                ) {
                                    onActivate()
                                    true
                                } else {
                                    false
                                }
                            }
                            .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    onClick = onActivate
                            )
                            .clip(shape)
                            .background(backgroundColor)
                            .border(1.dp, borderColor, shape)
                            .padding(10.dp)
    ) {
        Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Top
        ) {
            val thumbModifier =
                    Modifier.width(184.dp)
                            .height(104.dp)
                            .clip(RoundedCornerShape(10.dp))
            Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (imageRequest != null) {
                    AsyncImage(
                            model = imageRequest,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            filterQuality = FilterQuality.Low,
                            modifier = thumbModifier
                    )
                } else {
                    Box(
                            modifier = thumbModifier.background(colors.surfaceAlt)
                    )
                }
                if (progressPercent > 0) {
                    Box(
                            modifier =
                                    Modifier.width(184.dp)
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(colors.overlaySoft)
                    ) {
                        Box(
                                modifier =
                                        Modifier.fillMaxWidth(progressPercent / 100f)
                                                .fillMaxHeight()
                                                .background(colors.accent)
                        )
                    }
                }
            }
            Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                        text = item.title,
                        color = titleColor,
                        fontSize = 14.sp,
                        fontFamily = AppTheme.fontFamily,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                )
                Text(
                        text = item.subtitle,
                        color = subtitleColor,
                        fontSize = 11.sp,
                        fontFamily = AppTheme.fontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                )
                Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                ) {
                    if (ratingValue != null) {
                        RatingStars(
                                rating = ratingValue,
                                starSize = 12.dp,
                                spacing = 2.dp
                        )
                    }
                    if (!durationLabel.isNullOrBlank()) {
                        EpisodeMetaChip(label = durationLabel)
                    }
                }
                if (showEpisodeReadMore) {
                    Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                                text = description,
                                color = subtitleColor,
                                fontSize = 12.sp,
                                fontFamily = AppTheme.fontFamily,
                                lineHeight = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                onTextLayout = { descriptionOverflow = it.hasVisualOverflow },
                                modifier = Modifier.weight(1f)
                        )
                        Box(
                                modifier =
                                        Modifier.focusRequester(readMoreFocusRequester)
                                                .focusable(interactionSource = readMoreInteraction)
                                                .onKeyEvent {
                                                    if (it.type != KeyEventType.KeyDown) {
                                                        false
                                                    } else if (it.key == Key.DirectionLeft) {
                                                        rowFocusRequester.requestFocus()
                                                        true
                                                    } else if (it.key == Key.DirectionUp && onMoveUp != null) {
                                                        onMoveUp()
                                                        true
                                                    } else if (it.key == Key.Enter ||
                                                                    it.key == Key.NumPadEnter ||
                                                                    it.key == Key.DirectionCenter
                                                    ) {
                                                        showEpisodePlotDialog = true
                                                        true
                                                    } else {
                                                        false
                                                    }
                                                }
                                                .clip(RoundedCornerShape(6.dp))
                                                .then(
                                                        if (isReadMoreFocused) {
                                                            Modifier.border(
                                                                    1.dp,
                                                                    colors.focus,
                                                                    RoundedCornerShape(6.dp)
                                                            )
                                                        } else {
                                                            Modifier
                                                        }
                                                )
                                                .padding(horizontal = 4.dp, vertical = 1.dp)
                                                .clickable(
                                                        interactionSource = readMoreInteraction,
                                                        indication = null
                                                ) { showEpisodePlotDialog = true }
                        ) {
                            Text(
                                    text = "Read more",
                                    color = colors.accent,
                                    fontSize = 11.sp,
                                    fontFamily = AppTheme.fontFamily,
                                    fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                } else {
                    Text(
                            text = description,
                            color = subtitleColor,
                            fontSize = 12.sp,
                            fontFamily = AppTheme.fontFamily,
                            lineHeight = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            onTextLayout = { descriptionOverflow = it.hasVisualOverflow }
                    )
                }
            }
        }
    }

    if (showEpisodePlotDialog) {
        PlotDialog(
                title = item.title,
                plot = description,
                onDismiss = { showEpisodePlotDialog = false }
        )
    }
}

@Composable
private fun EpisodeMetaChip(label: String) {
    val colors = AppTheme.colors
    Box(
            modifier =
                    Modifier.clip(RoundedCornerShape(6.dp))
                            .background(colors.surfaceAlt)
                            .border(1.dp, colors.border, RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
                text = label,
                color = colors.textPrimary,
                fontSize = 11.sp,
                fontFamily = AppTheme.fontFamily,
                fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun SeasonSelectionDialog(
    seasons: List<SeasonGroup>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = AppTheme.colors
    val coroutineScope = rememberCoroutineScope()
    val itemFocusRequesters =
        remember(seasons.size) { List(seasons.size) { FocusRequester() } }
    val initialIndex = selectedIndex.coerceIn(0, (seasons.size - 1).coerceAtLeast(0))

    LaunchedEffect(seasons.size, initialIndex) {
        if (seasons.isNotEmpty()) {
            itemFocusRequesters.getOrNull(initialIndex)?.requestFocus()
                ?: itemFocusRequesters.firstOrNull()?.requestFocus()
        }
    }

    AppDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.38f)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.background)
                .border(1.dp, colors.borderStrong, RoundedCornerShape(12.dp))
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Season",
                    color = colors.textPrimary,
                    fontSize = 18.sp,
                    fontFamily = AppTheme.fontFamily,
                    fontWeight = FontWeight.Bold
                )
                if (seasons.isEmpty()) {
                    Text(
                        text = "No seasons available",
                        color = colors.textSecondary,
                        fontSize = 14.sp,
                        fontFamily = AppTheme.fontFamily
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(seasons) { index, season ->
                            SeasonOption(
                                label = season.displayLabel,
                                isSelected = index == selectedIndex,
                                focusRequester = itemFocusRequesters[index],
                                onSelect = {
                                    onSelect(index)
                                    coroutineScope.launch {
                                        delay(80)
                                        onDismiss()
                                    }
                                },
                                onNavigateUp = {
                                    if (index > 0) {
                                        itemFocusRequesters[index - 1].requestFocus()
                                    }
                                },
                                onNavigateDown = {
                                    if (index < seasons.lastIndex) {
                                        itemFocusRequesters[index + 1].requestFocus()
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SeasonOption(
    label: String,
    isSelected: Boolean,
    focusRequester: FocusRequester,
    onSelect: () -> Unit,
    onNavigateUp: () -> Unit,
    onNavigateDown: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val colors = AppTheme.colors

    val backgroundColor = when {
        isFocused -> colors.accent
        isSelected -> colors.accentMutedAlt
        else -> colors.surface
    }
    val borderColor = when {
        isFocused -> colors.focus
        isSelected -> colors.accent
        else -> colors.border
    }
    val textColor = if (isFocused) colors.textOnAccent else colors.textPrimary

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .focusable(interactionSource = interactionSource)
            .onKeyEvent {
                if (it.type != KeyEventType.KeyDown) {
                    false
                } else when (it.key) {
                    Key.DirectionUp -> {
                        onNavigateUp()
                        true
                    }
                    Key.DirectionDown -> {
                        onNavigateDown()
                        true
                    }
                    Key.Enter, Key.NumPadEnter, Key.DirectionCenter -> {
                        onSelect()
                        true
                    }
                    else -> false
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onSelect
            )
            .clip(RoundedCornerShape(8.dp))
            .background(backgroundColor)
            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 15.sp,
            fontFamily = AppTheme.fontFamily,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
private fun PlotDialog(
    title: String,
    plot: String,
    onDismiss: () -> Unit
) {
    val colors = AppTheme.colors
    val scrollState = rememberScrollState()
    val closeFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) { closeFocusRequester.requestFocus() }

    AppDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.6f)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.background)
                .border(1.dp, colors.borderStrong, RoundedCornerShape(12.dp))
                .padding(24.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = title,
                    color = colors.textPrimary,
                    fontSize = 20.sp,
                    fontFamily = AppTheme.fontFamily,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Plot",
                    color = colors.textSecondary,
                    fontSize = 14.sp,
                    fontFamily = AppTheme.fontFamily,
                    fontWeight = FontWeight.SemiBold
                )
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 140.dp, max = 360.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.surface)
                            .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                            .verticalScroll(scrollState)
                            .padding(14.dp)
                ) {
                    Text(
                        text = plot,
                        color = colors.textPrimary,
                        fontSize = 14.sp,
                        fontFamily = AppTheme.fontFamily,
                        lineHeight = 20.sp
                    )
                }
                FocusableButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(closeFocusRequester),
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = colors.textOnAccent
                        )
                ) {
                    Text(
                        text = "Close",
                        fontSize = 14.sp,
                        fontFamily = AppTheme.fontFamily,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun UpdatePromptDialog(
    release: UpdateRelease,
    isDownloading: Boolean,
    onUpdate: () -> Unit,
    onLater: () -> Unit
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(16.dp)
    val updateFocusRequester = remember { FocusRequester() }
    val laterFocusRequester = remember { FocusRequester() }

    LaunchedEffect(isDownloading) {
        if (!isDownloading) {
            updateFocusRequester.requestFocus()
        }
    }
    AppDialog(
        onDismissRequest = onLater,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                // Keep this dialog narrower so it feels centered on large TV screens.
                // Follow-up tune to keep the popup visually compact on wide displays.
                .fillMaxWidth(0.40f)
                .widthIn(min = 360.dp, max = 680.dp)
                .clip(shape)
                .background(colors.surface)
                .border(1.dp, colors.borderStrong, shape)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Update available",
                color = colors.textPrimary,
                fontSize = 22.sp,
                fontFamily = AppTheme.fontFamily,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Version ${release.versionName} is ready to install.",
                color = colors.textSecondary,
                fontSize = 14.sp,
                fontFamily = AppTheme.fontFamily
            )
            Spacer(modifier = Modifier.height(4.dp))
            if (isDownloading) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.backgroundAlt)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Downloading update...",
                        color = colors.textSecondary,
                        fontSize = 13.sp,
                        fontFamily = AppTheme.fontFamily
                    )
                    LinearProgressIndicator(
                        progress = { 0.35f },
                        modifier = Modifier.fillMaxWidth(),
                        color = colors.accent,
                        trackColor = colors.surfaceAlt
                    )
                }
            } else {
                Text(
                    text = "Install now or choose Later.",
                    color = colors.textTertiary,
                    fontSize = 13.sp,
                    fontFamily = AppTheme.fontFamily
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FocusableButton(
                    onClick = onUpdate,
                    enabled = !isDownloading,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .focusRequester(updateFocusRequester),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.textOnAccent,
                        disabledContainerColor = colors.surfaceAlt,
                        disabledContentColor = colors.textTertiary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    focusBorderWidth = 1.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = if (isDownloading) "Updating..." else "Update now",
                        fontFamily = AppTheme.fontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FocusableButton(
                    onClick = onLater,
                    enabled = !isDownloading,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .focusRequester(laterFocusRequester),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.surfaceAlt,
                        contentColor = colors.textPrimary,
                        disabledContainerColor = colors.surfaceAlt,
                        disabledContentColor = colors.textTertiary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    focusBorderWidth = 1.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "Later",
                        fontFamily = AppTheme.fontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun PlaybackRecoveryDialog(
    onCancel: () -> Unit,
    onRestartApp: () -> Unit,
    onOpenAppSettings: () -> Unit
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(16.dp)
    val restartFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        restartFocusRequester.requestFocus()
    }

    AppDialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.50f)
                .widthIn(min = 420.dp, max = 760.dp)
                .clip(shape)
                .background(colors.surface)
                .border(1.dp, colors.borderStrong, shape)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Playback recovery needed",
                color = colors.textPrimary,
                fontSize = 22.sp,
                fontFamily = AppTheme.fontFamily,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Playback failed repeatedly and the app could not recover automatically. Restart App usually fixes it.",
                color = colors.textSecondary,
                fontSize = 14.sp,
                fontFamily = AppTheme.fontFamily,
                lineHeight = 20.sp
            )
            Text(
                text = "If it still stays stuck, open App Settings and press Force stop, then reopen the app.",
                color = colors.textTertiary,
                fontSize = 13.sp,
                fontFamily = AppTheme.fontFamily,
                lineHeight = 18.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FocusableButton(
                    onClick = onRestartApp,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .focusRequester(restartFocusRequester),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.textOnAccent
                    ),
                    shape = RoundedCornerShape(12.dp),
                    focusBorderWidth = 1.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "Restart App",
                        fontFamily = AppTheme.fontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FocusableButton(
                    onClick = onOpenAppSettings,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.surfaceAlt,
                        contentColor = colors.textPrimary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    focusBorderWidth = 1.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "Open App Settings",
                        fontFamily = AppTheme.fontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FocusableButton(
                    onClick = onCancel,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.surfaceAlt,
                        contentColor = colors.textPrimary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    focusBorderWidth = 1.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "Cancel",
                        fontFamily = AppTheme.fontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun extractSeasonLabel(subtitle: String?): String? {
    if (subtitle.isNullOrBlank()) return null
    val match = Regex("S(\\d+)").find(subtitle)
    return match?.groupValues?.getOrNull(1)
}

private fun extractEpisodeLabel(subtitle: String?): String? {
    if (subtitle.isNullOrBlank()) return null
    val match = Regex("E(\\d+)").find(subtitle)
    return match?.groupValues?.getOrNull(1)
}

private fun formatEpisodeLabel(item: ContentItem, separator: String): String? {
    val season = item.seasonLabel ?: extractSeasonLabel(item.subtitle)
    val episode = item.episodeNumber ?: extractEpisodeLabel(item.subtitle)
    return formatSeasonEpisodeLabel(season, episode, separator)
}

private fun formatSeasonEpisodeLabel(
        season: String?,
        episode: String?,
        separator: String
): String? {
    val seasonText = season?.trim()?.takeIf { it.isNotEmpty() }
    val episodeText = episode?.trim()?.takeIf { it.isNotEmpty() }
    if (seasonText == null || episodeText == null) return null
    return "S${seasonText}${separator}E${episodeText}"
}

private data class SeasonGroup(
        val label: String,
        val displayLabel: String,
        val seasonNumber: Int,
        val episodeCount: Int
)

private fun buildSeasonLabel(rawLabel: String): String {
    val label = rawLabel.ifBlank { "1" }
    return "Season $label"
}

private fun seasonNumberFromLabel(label: String): Int {
    val digits = label.filter { it.isDigit() }
    return digits.toIntOrNull() ?: Int.MAX_VALUE
}

@Composable
fun SeriesEpisodesScreen(
        seriesItem: ContentItem,
        contentRepository: ContentRepository,
        authConfig: AuthConfig,
        contentItemFocusRequester: FocusRequester,
        resumeFocusId: String?,
        resumeFocusRequester: FocusRequester,
        onItemFocused: (ContentItem) -> Unit,
        onPlay: (ContentItem, List<ContentItem>) -> Unit,
        onMoveLeft: () -> Unit,
        onBack: () -> Unit,
        onToggleFavorite: (ContentItem) -> Unit,
        isItemFavorite: (ContentItem) -> Boolean
) {
    BackHandler(enabled = true) { onBack() }
    val pagerFlow =
            remember(seriesItem.streamId, authConfig) {
                contentRepository.seriesPager(seriesItem.streamId, authConfig).flow
            }
    val lazyItems = pagerFlow.collectAsLazyPagingItems()
    val columns = 1
    val backFocusRequester = remember { FocusRequester() }

    // Focus is managed by user navigation - no auto-focus on content load

    Column(modifier = Modifier.fillMaxSize()) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TopBarButton(
                    label = "BACK",
                    onActivate = onBack,
                    modifier = Modifier.focusRequester(backFocusRequester),
                    onMoveLeft = onMoveLeft
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                    text = seriesItem.title,
                    color = AppTheme.colors.textPrimary,
                    fontSize = 16.sp,
                    fontFamily = AppTheme.fontFamily,
                    fontWeight = FontWeight.Medium
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        if (lazyItems.loadState.refresh is LoadState.Loading && lazyItems.itemCount == 0) {
            Text(
                    text = "Loading episodes...",
                    color = AppTheme.colors.textSecondary,
                    fontSize = 14.sp,
                    fontFamily = AppTheme.fontFamily,
                    letterSpacing = 0.6.sp,
                    modifier = Modifier.focusRequester(contentItemFocusRequester).focusable()
            )
        } else if (lazyItems.loadState.refresh is LoadState.Error) {
            Text(
                    text = "Episodes failed to load",
                    color = AppTheme.colors.error,
                    fontSize = 14.sp,
                    fontFamily = AppTheme.fontFamily,
                    letterSpacing = 0.6.sp,
                    modifier = Modifier.focusRequester(contentItemFocusRequester).focusable()
            )
        } else if (lazyItems.itemCount == 0) {
            Text(
                    text = "No episodes yet",
                    color = AppTheme.colors.textSecondary,
                    fontSize = 14.sp,
                    fontFamily = AppTheme.fontFamily,
                    letterSpacing = 0.6.sp,
                    modifier = Modifier.focusRequester(contentItemFocusRequester).focusable()
            )
        } else {
            LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth().weight(1f)
            ) {
                items(
                        count = lazyItems.itemCount,
                        key = { index ->
                            lazyItems[index]?.let { "${stableContentKey(it)}#$index" } ?: "episode-placeholder-$index"
                        }
                ) { index ->
                    val item = lazyItems[index]
                    val requester =
                            when {
                                item?.id != null && item.id == resumeFocusId -> resumeFocusRequester
                                index == 0 -> contentItemFocusRequester
                                else -> null
                            }
                    val isLeftEdge = index % columns == 0
                    val isTopRow = index < columns
                    ContentCard(
                            item = item,
                            focusRequester = requester,
                            isLeftEdge = isLeftEdge,
                            isFavorite = item != null && isItemFavorite(item),
                            onActivate =
                                    if (item != null) {
                                        { onPlay(item, lazyItems.itemSnapshotList.items) }
                                    } else {
                                        null
                                    },
                            onFocused = onItemFocused,
                            onMoveLeft = onMoveLeft,
                            onMoveUp =
                                    if (isTopRow) {
                                        { backFocusRequester.requestFocus() }
                                    } else {
                                        null
                                    },
                            onLongClick =
                                    if (item != null) {
                                        { onToggleFavorite(item) }
                                    } else {
                                        null
                                    },
                            titleFontSize = 13.sp,
                            subtitleFontSize = 10.sp
                    )
                }
            }
        }
    }
}
