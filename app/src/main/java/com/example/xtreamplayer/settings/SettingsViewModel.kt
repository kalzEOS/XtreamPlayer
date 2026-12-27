package com.example.xtreamplayer.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import com.example.xtreamplayer.ui.theme.AppFont
import androidx.lifecycle.viewModelScope
import com.example.xtreamplayer.sync.SyncScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: SettingsRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {
    private var subtitleAppearanceSaveJob: Job? = null
    private var pendingSubtitleAppearance: SubtitleAppearanceSettings? = null

    init {
        viewModelScope.launch {
            repository.migrateBootSettingsToDataStore()
            // Restore any active background sync schedule after process restart.
            val savedInterval = repository.settings.firstOrNull()?.syncScheduleInterval
                ?: SyncScheduleInterval.OFF
            SyncScheduler.schedule(context, savedInterval)
        }
    }

    val settings: StateFlow<SettingsState> = repository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = repository.cachedSettings()
    )

    fun toggleAutoPlayNext() {
        viewModelScope.launch {
            repository.setAutoPlayNext(!settings.value.autoPlayNext)
        }
    }

    fun setNextEpisodeThreshold(seconds: Int) {
        viewModelScope.launch {
            repository.setNextEpisodeThreshold(seconds)
        }
    }

    fun toggleVodBufferEnabled() {
        viewModelScope.launch {
            repository.setVodBufferEnabled(!settings.value.vodBufferEnabled)
        }
    }

    fun setVodBufferSeconds(seconds: Int) {
        viewModelScope.launch {
            repository.setVodBufferSeconds(seconds)
        }
    }

    fun toggleSubtitles() {
        viewModelScope.launch {
            repository.setSubtitlesEnabled(!settings.value.subtitlesEnabled)
        }
    }

    fun toggleLiveRewindEnabled() {
        viewModelScope.launch {
            repository.setLiveRewindEnabled(!settings.value.liveRewindEnabled)
        }
    }

    fun toggleDualLiveEnabled() {
        viewModelScope.launch {
            repository.setDualLiveEnabled(!settings.value.dualLiveEnabled)
        }
    }

    fun setLiveBufferMode(mode: LiveBufferMode) {
        viewModelScope.launch {
            repository.setLiveBufferMode(mode)
        }
    }

    fun setSubtitleCacheAutoClearInterval(intervalMs: Long) {
        viewModelScope.launch {
            repository.setSubtitleCacheAutoClearInterval(intervalMs)
        }
    }

    fun setSubtitleAppearance(appearance: SubtitleAppearanceSettings) {
        pendingSubtitleAppearance = appearance
        subtitleAppearanceSaveJob?.cancel()
        subtitleAppearanceSaveJob =
            viewModelScope.launch {
                delay(SUBTITLE_APPEARANCE_SAVE_DEBOUNCE_MS)
                val pending = pendingSubtitleAppearance ?: return@launch
                repository.setSubtitleAppearance(pending)
                pendingSubtitleAppearance = null
            }
    }

    fun flushPendingSubtitleAppearance() {
        val pending = pendingSubtitleAppearance ?: return
        subtitleAppearanceSaveJob?.cancel()
        subtitleAppearanceSaveJob = null
        pendingSubtitleAppearance = null
        viewModelScope.launch {
            repository.setSubtitleAppearance(pending)
        }
    }

    fun setMatchFrameRateEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setMatchFrameRateEnabled(enabled)
        }
    }

    fun toggleCheckUpdatesOnStartup() {
        viewModelScope.launch {
            repository.setCheckUpdatesOnStartup(!settings.value.checkUpdatesOnStartup)
        }
    }

    fun toggleRefreshOnStartup() {
        viewModelScope.launch {
            repository.setRefreshOnStartup(!settings.value.refreshOnStartup)
        }
    }

    fun setSyncScheduleInterval(interval: SyncScheduleInterval) {
        viewModelScope.launch {
            repository.setSyncScheduleInterval(interval)
            SyncScheduler.schedule(context, interval)
        }
    }

    fun toggleRememberLogin() {
        viewModelScope.launch {
            repository.setRememberLogin(!settings.value.rememberLogin)
        }
    }

    fun toggleAutoSignIn() {
        viewModelScope.launch {
            repository.setAutoSignIn(!settings.value.autoSignIn)
        }
    }

    fun setAppTheme(theme: AppThemeOption) {
        viewModelScope.launch {
            repository.setAppTheme(theme)
        }
    }

    fun setAppFont(font: AppFont) {
        viewModelScope.launch {
            repository.setAppFont(font)
        }
    }

    fun setUiScale(scale: Float) {
        viewModelScope.launch {
            repository.setUiScale(scale)
        }
    }

    fun setFontScale(scale: Float) {
        viewModelScope.launch {
            repository.setFontScale(scale)
        }
    }

    fun setListViewEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setListViewEnabled(enabled)
        }
    }

    fun toggleClockFormat() {
        val next =
            if (settings.value.clockFormat == ClockFormatOption.AM_PM) {
                ClockFormatOption.HOUR_24
            } else {
                ClockFormatOption.AM_PM
            }
        viewModelScope.launch {
            repository.setClockFormat(next)
        }
    }

    fun setOpenSubtitlesApiKey(apiKey: String) {
        viewModelScope.launch {
            repository.setOpenSubtitlesApiKey(apiKey)
        }
    }

    fun setOpenSubtitlesUserAgent(userAgent: String) {
        viewModelScope.launch {
            repository.setOpenSubtitlesUserAgent(userAgent)
        }
    }

    override fun onCleared() {
        subtitleAppearanceSaveJob?.cancel()
        super.onCleared()
    }

    private companion object {
        const val SUBTITLE_APPEARANCE_SAVE_DEBOUNCE_MS = 150L
    }
}
