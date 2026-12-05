package com.lladlam.melox.ui.settings

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lladlam.melox.core.account.NeteaseSessionStore
import com.lladlam.melox.core.dailyhistory.DailyHistoryEntry
import com.lladlam.melox.core.dailyhistory.DailyHistoryStore
import com.lladlam.melox.core.dailyhistory.accountKeyOf
import com.lladlam.melox.core.download.MeloXDownloadStore
import com.lladlam.melox.core.download.MeloXProviderDownloadStore
import com.lladlam.melox.core.music.provider.MeloXUnifiedFavorites
import com.lladlam.melox.core.network.MeloXListenTogetherRoom
import com.lladlam.melox.core.network.MeloXMessageContact
import com.lladlam.melox.core.network.NeteaseMusicOperationsClient
import com.lladlam.melox.core.network.NeteaseSearchClient
import com.lladlam.melox.core.provider.kugou.KugouLiteCheckInState
import com.lladlam.melox.core.provider.kugou.KugouLiteCheckInStore
import com.lladlam.melox.core.provider.kugou.KugouLiteDailyCheckIn
import com.lladlam.melox.core.recognition.SongRecognitionClient
import com.lladlam.melox.core.recognition.SongRecognitionResult
import com.lladlam.melox.core.remoteconfig.MeloXRemoteConfigConsent
import com.lladlam.melox.core.remoteconfig.MeloXRemoteConfigRuntime
import com.lladlam.melox.core.remoteconfig.MeloXRemoteConfigStatus
import com.lladlam.melox.core.settings.MeloXPreferenceSignals
import com.lladlam.melox.core.settings.MeloXSettingsPreferences
import com.lladlam.melox.core.settings.MeloXSettingsRuntime
import com.lladlam.melox.ui.navigation.MeloXDestination
import com.lladlam.melox.ui.navigation.MeloXNavigationPreferences
import com.lladlam.melox.ui.playback.MeloXQueuePlayback
import com.lladlam.melox.ui.theme.MeloXDisplayPreferences
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SettingsStorageSnapshot(
    val cacheBytes: Long = 0L,
    val legacyDownloadCount: Int = 0,
    val legacyDownloadBytes: Long = 0L,
    val providerDownloadCount: Int = 0,
    val providerDownloadBytes: Long = 0L,
)

data class SettingsFeatureUiState(
    val musicArea: String = "全部",
    val showPlaylistPlayCount: Boolean = true,
    val downloadLyrics: Boolean = true,
    val podcastsEnabled: Boolean = true,
    val listeningHistoryEnabled: Boolean = true,
    val downloadsEnabled: Boolean = true,
    val cloudMusicEnabled: Boolean = true,
    val lyricAdvanceMs: Int = 0,
    val lyricLanguage: String = "system",
    val lyricNotificationsEnabled: Boolean = false,
    val lyricNotificationNextLine: Boolean = false,
    val lyricNotificationProgress: Boolean = true,
    val lyricNotificationArtwork: Boolean = true,
    val lyricNotificationBackgroundOnly: Boolean = false,
    val lyricNotificationDismissWhenPaused: Boolean = true,
    val autoSyncWordLyricsEnabled: Boolean = false,
    val lyricStrongBindingEnabled: Boolean = false,
    val storage: SettingsStorageSnapshot = SettingsStorageSnapshot(),
    val storageLoading: Boolean = false,
    val recognitionBusy: Boolean = false,
    val recognitionResults: List<SongRecognitionResult> = emptyList(),
    val contactsLoading: Boolean = false,
    val contacts: List<MeloXMessageContact> = emptyList(),
    val listenTogetherBusy: Boolean = false,
    val listenTogetherRoom: MeloXListenTogetherRoom? = null,
    val listenTogetherError: String? = null,
    val kugouState: KugouLiteCheckInState = KugouLiteCheckInState(),
    val kugouBusy: Boolean = false,
    val kugouMessage: String? = null,
    val dailyHistoryLoading: Boolean = false,
    val dailyHistoryDates: List<String> = emptyList(),
    val selectedDailyHistory: DailyHistoryEntry? = null,
    val dailyHistoryError: String? = null,
    val remoteConfigStatus: MeloXRemoteConfigStatus = MeloXRemoteConfigStatus(),
    val remoteConfigConsent: Boolean = false,
    val message: String? = null,
)

class SettingsFeatureViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val _uiState = MutableStateFlow(readInitialState())
    val uiState = _uiState.asStateFlow()

    private val operations by lazy {
        NeteaseMusicOperationsClient(
            cookieProvider = { NeteaseSessionStore.readCookie(appContext) },
        )
    }
    private val searchClient by lazy {
        NeteaseSearchClient(cookieProvider = { NeteaseSessionStore.readCookie(appContext) })
    }
    private var recognitionClient: SongRecognitionClient? = null

    init {
        viewModelScope.launch {
            MeloXRemoteConfigRuntime.status.collect { status ->
                _uiState.update {
                    it.copy(
                        remoteConfigStatus = status,
                        remoteConfigConsent = MeloXRemoteConfigConsent.enabled(appContext),
                    )
                }
            }
        }
    }

    fun setMusicArea(area: String) = updatePreference {
        MeloXSettingsPreferences.setString(appContext, "music_area", area)
        _uiState.update { it.copy(musicArea = area) }
    }

    fun setShowPlaylistPlayCount(enabled: Boolean) = updatePreference {
        MeloXSettingsPreferences.setBoolean(appContext, "show_playlist_play_count", enabled)
        _uiState.update { it.copy(showPlaylistPlayCount = enabled) }
    }

    fun setDownloadLyrics(enabled: Boolean) = updatePreference {
        MeloXSettingsPreferences.setBoolean(appContext, "download_lyrics", enabled)
        _uiState.update { it.copy(downloadLyrics = enabled) }
    }

    fun setPodcastsEnabled(enabled: Boolean) = setFeatureFlag(
        key = "feature_podcasts",
        enabled = enabled,
        update = { it.copy(podcastsEnabled = enabled) },
    )

    fun setListeningHistoryEnabled(enabled: Boolean) = setFeatureFlag(
        key = "feature_history",
        enabled = enabled,
        update = { it.copy(listeningHistoryEnabled = enabled) },
    )

    fun setDownloadsEnabled(enabled: Boolean) = setFeatureFlag(
        key = "feature_downloads",
        enabled = enabled,
        update = { it.copy(downloadsEnabled = enabled) },
    )

    fun setCloudMusicEnabled(enabled: Boolean) = setFeatureFlag(
        key = "feature_cloud",
        enabled = enabled,
        update = { it.copy(cloudMusicEnabled = enabled) },
    )

    fun setKeepScreenOn(enabled: Boolean) {
        MeloXDisplayPreferences.setKeepScreenOn(appContext, enabled)
    }

    fun setArtworkMotion(enabled: Boolean) {
        MeloXDisplayPreferences.setArtworkMotion(appContext, enabled)
    }

    fun setReduceMotion(enabled: Boolean) {
        MeloXDisplayPreferences.setReduceMotion(appContext, enabled)
    }

    fun setLyricAdvanceMs(value: Int) {
        val safe = value.coerceIn(-5_000, 5_000)
        MeloXSettingsPreferences.setInt(appContext, "lyrics_advance_ms", safe)
        _uiState.update { it.copy(lyricAdvanceMs = safe) }
    }

    fun setLyricLanguage(language: String) {
        MeloXSettingsPreferences.setString(appContext, "lyric_language", language)
        _uiState.update { it.copy(lyricLanguage = language) }
    }

    fun setLyricNotificationsEnabled(enabled: Boolean) {
        MeloXSettingsPreferences.setBoolean(appContext, "lyrics_notifications_enabled", enabled)
        _uiState.update { it.copy(lyricNotificationsEnabled = enabled) }
    }

    fun setLyricNotificationNextLine(enabled: Boolean) {
        MeloXSettingsPreferences.setBoolean(appContext, "lyrics_notification_next_line", enabled)
        _uiState.update { it.copy(lyricNotificationNextLine = enabled) }
    }

    fun setLyricNotificationProgress(enabled: Boolean) {
        MeloXSettingsPreferences.setBoolean(appContext, "lyrics_notification_progress", enabled)
        _uiState.update { it.copy(lyricNotificationProgress = enabled) }
    }

    fun setLyricNotificationArtwork(enabled: Boolean) {
        MeloXSettingsPreferences.setBoolean(appContext, "lyrics_notification_artwork", enabled)
        _uiState.update { it.copy(lyricNotificationArtwork = enabled) }
    }

    fun setLyricNotificationBackgroundOnly(enabled: Boolean) {
        MeloXSettingsPreferences.setBoolean(appContext, "lyrics_notification_background_only", enabled)
        _uiState.update { it.copy(lyricNotificationBackgroundOnly = enabled) }
    }

    fun setLyricNotificationDismissWhenPaused(enabled: Boolean) {
        MeloXSettingsPreferences.setBoolean(appContext, "lyrics_notification_dismiss_paused", enabled)
        _uiState.update { it.copy(lyricNotificationDismissWhenPaused = enabled) }
    }

    fun setAutoSyncWordLyrics(enabled: Boolean) {
        MeloXSettingsPreferences.setBoolean(appContext, "autosync_word_lyrics_enabled", enabled)
        _uiState.update { it.copy(autoSyncWordLyricsEnabled = enabled) }
    }

    fun setLyricStrongBinding(enabled: Boolean) {
        MeloXSettingsPreferences.setBoolean(appContext, "experimental_lyric_strong_binding", enabled)
        _uiState.update { it.copy(lyricStrongBindingEnabled = enabled) }
    }

    fun setNavigationEnabled(destination: MeloXDestination, enabled: Boolean) {
        MeloXNavigationPreferences.setEnabled(appContext, destination, enabled)
    }

    fun setDefaultDestination(destination: MeloXDestination) {
        MeloXNavigationPreferences.setDefault(appContext, destination)
    }

    fun refreshStorage() {
        viewModelScope.launch {
            _uiState.update { it.copy(storageLoading = true) }
            val snapshot = withContext(Dispatchers.IO) {
                val legacy = MeloXDownloadStore.get(appContext).downloads
                val provider = MeloXProviderDownloadStore.get(appContext).downloads
                SettingsStorageSnapshot(
                    cacheBytes = directorySize(appContext.cacheDir) +
                        appContext.externalCacheDir?.let(::directorySize).orZero(),
                    legacyDownloadCount = legacy.size,
                    legacyDownloadBytes = legacy.sumOf { it.byteCount },
                    providerDownloadCount = provider.size,
                    providerDownloadBytes = provider.sumOf { it.byteCount },
                )
            }
            _uiState.update { it.copy(storage = snapshot, storageLoading = false) }
        }
    }

    fun clearCache() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                appContext.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
                appContext.externalCacheDir?.listFiles()?.forEach { it.deleteRecursively() }
            }
            refreshStorage()
        }
    }

    fun clearDownloads() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                MeloXDownloadStore.get(appContext).removeAll()
                val provider = MeloXProviderDownloadStore.get(appContext)
                provider.downloads.map { it.track.id }.forEach(provider::remove)
            }
            refreshStorage()
        }
    }

    fun recognizeSong() {
        if (_uiState.value.recognitionBusy) return
        _uiState.update {
            it.copy(recognitionBusy = true, recognitionResults = emptyList(), message = null)
        }
        viewModelScope.launch {
            try {
                val client = recognitionClient ?: SongRecognitionClient(appContext).also {
                    recognitionClient = it
                }
                val results = withContext(Dispatchers.IO) { client.recognize(9) }
                _uiState.update {
                    it.copy(recognitionBusy = false, recognitionResults = results)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                _uiState.update {
                    it.copy(
                        recognitionBusy = false,
                        message = error.message ?: error::class.java.simpleName,
                    )
                }
            }
        }
    }

    fun playRecognitionResult(result: SongRecognitionResult) {
        MeloXQueuePlayback.playAll(
            appContext,
            _uiState.value.recognitionResults.map { MeloXUnifiedFavorites.fromNetease(it.song) },
            startPositionMs = result.startTimeMs,
        )
    }

    fun loadContacts() {
        if (_uiState.value.contactsLoading) return
        _uiState.update { it.copy(contactsLoading = true, message = null) }
        viewModelScope.launch {
            try {
                val cookie = NeteaseSessionStore.readCookie(appContext)
                require(NeteaseSessionStore.containsMusicU(cookie)) { "请先登录网易云音乐" }
                val userId = searchClient.accountProfile().userId
                val contacts = withContext(Dispatchers.IO) {
                    operations.messageContacts(userId)
                }
                _uiState.update { it.copy(contactsLoading = false, contacts = contacts) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                _uiState.update {
                    it.copy(
                        contactsLoading = false,
                        message = error.message ?: error::class.java.simpleName,
                    )
                }
            }
        }
    }

    fun refreshListenTogetherRoom() {
        runListenTogetherAction {
            operations.listenTogetherRoomStatus()
        }
    }

    fun createListenTogetherRoom() {
        runListenTogetherAction {
            operations.createListenTogetherRoom()
        }
    }

    fun joinListenTogetherRoom(roomId: String, inviterId: String) {
        if (roomId.isBlank() || inviterId.isBlank()) {
            _uiState.update { it.copy(listenTogetherError = "房间号和邀请人 ID 不能为空") }
            return
        }
        runListenTogetherAction {
            operations.joinListenTogetherRoom(roomId.trim(), inviterId.trim())
        }
    }

    fun endListenTogetherRoom() {
        val room = _uiState.value.listenTogetherRoom ?: return
        runListenTogetherAction {
            operations.endListenTogetherRoom(room.id)
            null
        }
    }

    fun refreshKugouCheckIn() {
        viewModelScope.launch {
            val state = withContext(Dispatchers.IO) { KugouLiteCheckInStore.read(appContext) }
            _uiState.update { it.copy(kugouState = state) }
        }
    }

    fun setKugouAutoCheckIn(enabled: Boolean) {
        KugouLiteCheckInStore.setAutoEnabled(appContext, enabled)
        _uiState.update { it.copy(kugouState = it.kugouState.copy(autoEnabled = enabled)) }
    }

    fun runKugouCheckIn() {
        if (_uiState.value.kugouBusy) return
        _uiState.update { it.copy(kugouBusy = true, kugouMessage = null) }
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    KugouLiteDailyCheckIn.run(
                        context = appContext,
                        force = true,
                        requireAutoEnabled = false,
                    )
                }
                _uiState.update {
                    it.copy(
                        kugouBusy = false,
                        kugouState = KugouLiteCheckInStore.read(appContext),
                        kugouMessage = result?.message ?: "请先登录酷狗概念版",
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                _uiState.update {
                    it.copy(
                        kugouBusy = false,
                        kugouMessage = error.message ?: error::class.java.simpleName,
                    )
                }
            }
        }
    }

    fun loadDailyHistory() {
        if (_uiState.value.dailyHistoryLoading) return
        _uiState.update { it.copy(dailyHistoryLoading = true, dailyHistoryError = null) }
        viewModelScope.launch {
            try {
                val cookie = NeteaseSessionStore.readCookie(appContext)
                val key = accountKeyOf(cookie)
                val dates = withContext(Dispatchers.IO) {
                    DailyHistoryStore.listDateKeys(appContext, key)
                }
                val first = dates.firstOrNull()?.let { date ->
                    withContext(Dispatchers.IO) { DailyHistoryStore.read(appContext, key, date) }
                }
                _uiState.update {
                    it.copy(
                        dailyHistoryLoading = false,
                        dailyHistoryDates = dates,
                        selectedDailyHistory = first,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                _uiState.update {
                    it.copy(
                        dailyHistoryLoading = false,
                        dailyHistoryError = error.message ?: error::class.java.simpleName,
                    )
                }
            }
        }
    }

    fun selectDailyHistory(date: String) {
        viewModelScope.launch {
            val key = accountKeyOf(NeteaseSessionStore.readCookie(appContext))
            val entry = withContext(Dispatchers.IO) {
                DailyHistoryStore.read(appContext, key, date)
            }
            _uiState.update { it.copy(selectedDailyHistory = entry) }
        }
    }

    fun playDailyHistory(entry: DailyHistoryEntry, songId: Long) {
        val tracks = entry.songs.map(MeloXUnifiedFavorites::fromNetease)
        val selected = tracks.firstOrNull { it.id.value == songId.toString() } ?: tracks.firstOrNull()
        if (selected != null) {
            MeloXQueuePlayback.playQueue(appContext, tracks, selected.id)
        }
    }

    fun refreshRemoteConfig() {
        viewModelScope.launch {
            runCatching { MeloXRemoteConfigRuntime.refresh(force = true) }
                .onFailure {
                    _uiState.update { state -> state.copy(message = it.message) }
                }
        }
    }

    fun clearRemoteConfig() {
        viewModelScope.launch {
            MeloXRemoteConfigRuntime.clearCache(appContext)
            _uiState.update {
                it.copy(
                    remoteConfigStatus = MeloXRemoteConfigRuntime.status.value,
                    remoteConfigConsent = MeloXRemoteConfigConsent.enabled(appContext),
                )
            }
        }
    }

    fun setRemoteConfigConsent(enabled: Boolean) {
        if (enabled) {
            MeloXRemoteConfigConsent.accept(appContext)
        } else {
            MeloXRemoteConfigConsent.reject(appContext)
            viewModelScope.launch { MeloXRemoteConfigRuntime.clearCache(appContext) }
        }
        _uiState.update { it.copy(remoteConfigConsent = enabled) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }

    private fun setFeatureFlag(
        key: String,
        enabled: Boolean,
        update: (SettingsFeatureUiState) -> SettingsFeatureUiState,
    ) = updatePreference {
        MeloXSettingsPreferences.setBoolean(appContext, key, enabled)
        _uiState.update(update)
    }

    private fun updatePreference(block: () -> Unit) {
        block()
        MeloXPreferenceSignals.notifyChanged()
    }

    private fun runListenTogetherAction(action: suspend () -> MeloXListenTogetherRoom?) {
        if (_uiState.value.listenTogetherBusy) return
        _uiState.update {
            it.copy(listenTogetherBusy = true, listenTogetherError = null)
        }
        viewModelScope.launch {
            try {
                val room = withContext(Dispatchers.IO) { action() }
                _uiState.update {
                    it.copy(
                        listenTogetherBusy = false,
                        listenTogetherRoom = room,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                _uiState.update {
                    it.copy(
                        listenTogetherBusy = false,
                        listenTogetherError = error.message ?: error::class.java.simpleName,
                    )
                }
            }
        }
    }

    private fun readInitialState(): SettingsFeatureUiState = SettingsFeatureUiState(
        musicArea = MeloXSettingsPreferences.string(appContext, "music_area", "全部"),
        showPlaylistPlayCount =
            MeloXSettingsPreferences.boolean(appContext, "show_playlist_play_count", true),
        downloadLyrics =
            MeloXSettingsPreferences.boolean(appContext, "download_lyrics", true),
        podcastsEnabled =
            MeloXSettingsPreferences.boolean(appContext, "feature_podcasts", true),
        listeningHistoryEnabled =
            MeloXSettingsPreferences.boolean(appContext, "feature_history", true),
        downloadsEnabled =
            MeloXSettingsPreferences.boolean(appContext, "feature_downloads", true),
        cloudMusicEnabled =
            MeloXSettingsPreferences.boolean(appContext, "feature_cloud", true),
        lyricAdvanceMs = MeloXSettingsRuntime.lyricAdvanceMs,
        lyricLanguage = MeloXSettingsRuntime.lyricLanguage,
        lyricNotificationsEnabled = MeloXSettingsRuntime.lyricNotificationsEnabled,
        lyricNotificationNextLine = MeloXSettingsRuntime.lyricNotificationShowNextLine,
        lyricNotificationProgress = MeloXSettingsRuntime.lyricNotificationShowProgress,
        lyricNotificationArtwork = MeloXSettingsRuntime.lyricNotificationShowArtwork,
        lyricNotificationBackgroundOnly = MeloXSettingsRuntime.lyricNotificationBackgroundOnly,
        lyricNotificationDismissWhenPaused =
            MeloXSettingsRuntime.lyricNotificationDismissWhenPaused,
        autoSyncWordLyricsEnabled = MeloXSettingsRuntime.autoSyncWordLyricsEnabled,
        lyricStrongBindingEnabled = MeloXSettingsRuntime.lyricStrongBindingEnabled,
        kugouState = KugouLiteCheckInStore.read(appContext),
        remoteConfigStatus = MeloXRemoteConfigRuntime.status.value,
        remoteConfigConsent = MeloXRemoteConfigConsent.enabled(appContext),
    )

    private fun directorySize(file: File): Long =
        if (!file.exists()) 0L else file.walkTopDown().filter(File::isFile).sumOf(File::length)

    private fun Long?.orZero(): Long = this ?: 0L

    override fun onCleared() {
        recognitionClient?.close()
        recognitionClient = null
        super.onCleared()
    }
}
