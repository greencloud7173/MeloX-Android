package com.lladlam.melox.ui.home

import android.app.Application
import android.content.ComponentName
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.lladlam.melox.core.account.NeteaseSessionStore
import com.lladlam.melox.core.library.NeteaseHomeContent
import com.lladlam.melox.core.library.NeteaseLibraryCache
import com.lladlam.melox.core.library.NeteaseLibraryClient
import com.lladlam.melox.core.library.NeteasePlaylistSummary
import com.lladlam.melox.core.network.NeteaseSearchClient
import com.lladlam.melox.core.music.model.MusicResourceId
import com.lladlam.melox.core.music.model.MusicPlaylistSummary
import com.lladlam.melox.core.music.model.MusicSource
import com.lladlam.melox.core.music.model.MusicTrack
import com.lladlam.melox.core.music.provider.HomeFeedCapability
import com.lladlam.melox.core.music.provider.MeloXMusicProviders
import com.lladlam.melox.core.music.provider.MeloXUnifiedFavorites
import com.lladlam.melox.core.music.provider.MusicProviderSelectionStore
import com.lladlam.melox.core.recommendation.LocalRecommendationStore
import com.lladlam.melox.core.recommendation.LocalRecommendationEngine
import com.lladlam.melox.core.recommendation.LocalTrackFeatures
import com.lladlam.melox.core.recommendation.MeloXHomeRecommendationPool
import com.lladlam.melox.core.settings.MeloXPreferenceSignals
import com.lladlam.melox.core.settings.MeloXSettingsPreferences
import com.lladlam.melox.playback.MeloXPlaybackService
import com.lladlam.melox.playback.PlaybackTrackIdentity
import com.lladlam.melox.ui.account.MeloXAccountEvents
import com.lladlam.melox.ui.playback.MeloXQueuePlayback
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val homeCacheStore = HomeCacheStore(appContext)
    private val _uiState = MutableStateFlow(
        HomeColdStartCache.current(appContext)?.toHomeUiState(
            showPlaylistPlayCount = MeloXSettingsPreferences.boolean(
                appContext,
                "show_playlist_play_count",
                true,
            ),
        ) ?: HomeUiState(),
    )
    val uiState = _uiState.asStateFlow()

    private var refreshJob: Job? = null
    private var cachePrimeJob: Job? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var cleared = false
    private val knownTracks = linkedMapOf<String, MusicTrack>()
    private var observedPlaybackKey: String? = null
    private var recordedPlaybackStart = false
    private var recordedPlaybackCompletion = false

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            updatePlayback(player)
        }
    }

    init {
        connectPlayback()
        viewModelScope.launch {
            while (isActive) {
                controller?.let(::updatePlayback)
                delay(500L)
            }
        }
        viewModelScope.launch {
            MusicProviderSelectionStore.changes.drop(1).collect {
                primeHomeCache(resetContent = true)
            }
        }
        viewModelScope.launch {
            MeloXPreferenceSignals.revision.drop(1).collect {
                primeHomeCache(resetContent = true)
            }
        }
        viewModelScope.launch {
            MeloXAccountEvents.revision.drop(1).collect {
                refreshAccount()
                primeHomeCache(resetContent = true)
            }
        }
        refreshAccount()
        primeHomeCache(resetContent = false)
    }

    fun refresh() {
        cachePrimeJob?.cancel()
        refresh(forceServer = true)
    }

    private fun refresh(forceServer: Boolean) {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            val selectedSource = MusicProviderSelectionStore.selectedSourceId(appContext)
            val homeCacheKey = homeUiCacheKey(appContext, selectedSource)
            val previous = _uiState.value
            _uiState.update {
                it.copy(
                    isLoading = previous.recommendations.isEmpty() &&
                        previous.recentlyPlayed.isEmpty() &&
                        previous.playlists.isEmpty(),
                    isRefreshing = true,
                    error = null,
                )
            }
            try {
                val loaded = loadHome(
                    selectedSource = selectedSource,
                    forceServer = forceServer,
                )
                if (selectedSource.builtIn != MusicSource.Netease || loaded.hasNeteaseHomeBlocks()) {
                    try {
                        homeCacheStore.save(homeCacheKey, loaded)
                        HomeColdStartCache.update(homeCacheKey, loaded)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Throwable) {
                        // A cache write failure must not discard a successful network refresh.
                    }
                }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        sourceName = loaded.sourceName,
                        recommendations = loaded.recommendations,
                        dailyRecommendations = loaded.dailyRecommendations,
                        tailoredRecommendations = loaded.tailoredRecommendations,
                        roamingRecommendations = loaded.roamingRecommendations,
                        regionalRecommendations = loaded.regionalRecommendations,
                        trendingRecommendations = loaded.trendingRecommendations,
                        similarRecommendations = loaded.similarRecommendations,
                        recentlyPlayed = loaded.recentlyPlayed,
                        newReleases = loaded.newReleases,
                        playlists = loaded.playlists,
                        radarPlaylists = loaded.radarPlaylists,
                        chartPlaylists = loaded.chartPlaylists,
                        personalPlaylists = loaded.personalPlaylists,
                        showPlaylistPlayCount = loaded.showPlaylistPlayCount,
                        error = null,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        error = error.message ?: error::class.java.simpleName,
                    )
                }
            }
        }
    }

    private fun primeHomeCache(resetContent: Boolean) {
        cachePrimeJob?.cancel()
        cachePrimeJob = viewModelScope.launch {
            if (resetContent) {
                _uiState.update { current ->
                    HomeUiState(
                        isLoading = true,
                        account = current.account,
                        playback = current.playback,
                    )
                }
            }
            val selectedSource = MusicProviderSelectionStore.selectedSourceId(appContext)
            val cache = NeteaseLibraryCache(appContext)
            val cacheKey = if (selectedSource.builtIn == MusicSource.Netease) {
                currentNeteaseHomeCacheKey(appContext)
            } else {
                null
            }
            val (cachedScreen, cachedNetease) = coroutineScope {
                val screen = async {
                    HomeColdStartCache.current(appContext)
                        ?: homeCacheStore.load(homeUiCacheKey(appContext, selectedSource))
                }
                val netease = async {
                    cacheKey?.let { key -> cache.loadHomeContent(key) }
                }
                screen.await() to netease.await()
            }
            val shouldRefresh = cacheKey == null ||
                cachedNetease == null ||
                NeteaseLibraryCache.beginHomeColdStartRefresh(cacheKey, cache.cacheDir)
            if (cachedScreen != null) {
                applyCachedHomeContent(cachedScreen, isRefreshing = shouldRefresh)
            } else if (cachedNetease != null) {
                applyCachedNeteaseHomeContent(cachedNetease, isRefreshing = shouldRefresh)
            }
            if (shouldRefresh) refresh(forceServer = false)
        }
    }

    private fun applyCachedHomeContent(
        content: HomeContentSnapshot,
        isRefreshing: Boolean,
    ) {
        _uiState.update { current ->
            current.copy(
                isLoading = false,
                isRefreshing = isRefreshing,
                sourceName = content.sourceName,
                recommendations = content.recommendations,
                dailyRecommendations = content.dailyRecommendations,
                tailoredRecommendations = content.tailoredRecommendations,
                roamingRecommendations = content.roamingRecommendations,
                regionalRecommendations = content.regionalRecommendations,
                trendingRecommendations = content.trendingRecommendations,
                similarRecommendations = content.similarRecommendations,
                recentlyPlayed = content.recentlyPlayed,
                newReleases = content.newReleases,
                playlists = content.playlists,
                radarPlaylists = content.radarPlaylists,
                chartPlaylists = content.chartPlaylists,
                personalPlaylists = content.personalPlaylists,
                showPlaylistPlayCount = MeloXSettingsPreferences.boolean(
                    appContext,
                    "show_playlist_play_count",
                    true,
                ),
                error = null,
            )
        }
    }

    private fun applyCachedNeteaseHomeContent(
        content: NeteaseHomeContent,
        isRefreshing: Boolean,
    ) {
        _uiState.update { current ->
            current.copy(
                isLoading = false,
                isRefreshing = isRefreshing,
                sourceName = MusicSource.Netease.displayName,
                dailyRecommendations = current.dailyRecommendations,
                tailoredRecommendations = content.tailoredSongs
                    .distinctBy { it.id }
                    .map(MeloXUnifiedFavorites::fromNetease),
                roamingRecommendations = content.roamingSongs
                    .distinctBy { it.id }
                    .map(MeloXUnifiedFavorites::fromNetease),
                regionalRecommendations = content.regionalSongs
                    .distinctBy { it.id }
                    .map(MeloXUnifiedFavorites::fromNetease),
                trendingRecommendations = content.recentlyTrending
                    .distinctBy { it.id }
                    .map(MeloXUnifiedFavorites::fromNetease),
                similarRecommendations = content.similarSongs
                    .distinctBy { it.id }
                    .map(MeloXUnifiedFavorites::fromNetease),
                newReleases = content.newSongs
                    .map(MeloXUnifiedFavorites::fromNetease)
                    .distinctTracks(),
                playlists = content.playlists
                    .distinctBy { it.id }
                    .map(NeteasePlaylistSummary::toMusicPlaylistSummary),
                radarPlaylists = content.radarPlaylists
                    .distinctBy { it.id }
                    .map(NeteasePlaylistSummary::toMusicPlaylistSummary),
                chartPlaylists = content.chartPlaylists
                    .distinctBy { it.id }
                    .map(NeteasePlaylistSummary::toMusicPlaylistSummary),
                personalPlaylists = content.personalPlaylists
                    .distinctBy { it.id }
                    .map(NeteasePlaylistSummary::toMusicPlaylistSummary),
                error = null,
            )
        }
    }

    fun refreshAccount() {
        viewModelScope.launch {
            val account = withContext(Dispatchers.IO) {
                val cookie = NeteaseSessionStore.readCookie(appContext)
                if (!NeteaseSessionStore.containsMusicU(cookie)) {
                    HomeAccountState()
                } else {
                    runCatching {
                        NeteaseSearchClient(cookieProvider = { cookie }).accountProfile()
                    }.fold(
                        onSuccess = { profile ->
                            HomeAccountState(
                                userId = profile.userId,
                                nickname = profile.nickname,
                                avatarUrl = profile.avatarUrl,
                                isLoggedIn = true,
                            )
                        },
                        onFailure = {
                            HomeAccountState(isLoggedIn = true)
                        },
                    )
                }
            }
            _uiState.update { it.copy(account = account) }
        }
    }

    fun playTrack(track: MusicTrack, queue: List<MusicTrack> = listOf(track)) {
        val playableQueue = queue.ifEmpty { listOf(track) }
        rememberTracks(playableQueue)
        MeloXQueuePlayback.playQueue(
            context = appContext,
            tracks = playableQueue,
            selectedTrackId = track.id,
        )
    }

    fun playAll(tracks: List<MusicTrack>, shuffle: Boolean = false) {
        if (tracks.isEmpty()) return
        rememberTracks(tracks)
        MeloXQueuePlayback.playAll(
            context = appContext,
            tracks = tracks,
            shuffle = shuffle,
        )
    }

    private suspend fun loadHome(
        selectedSource: com.lladlam.melox.core.music.model.SourceId,
        forceServer: Boolean,
    ): HomeContentSnapshot = withContext(Dispatchers.IO) {
        val registry = MeloXMusicProviders.create(appContext)
        val provider = registry[selectedSource]
            ?: error("${selectedSource.displayName} 当前不可用")
        val feed = withTimeoutOrNull(15_000L) {
            (provider as? HomeFeedCapability)?.homeFeed(
                playlistLimit = 12,
                newSongLimit = 24,
                rankingLimit = 8,
            )
        }
        val localRecommendations = runCatching {
            LocalRecommendationStore.readRecommendedTracks(appContext)
        }.getOrDefault(emptyList())
        val pool = MeloXHomeRecommendationPool.tracks

        val neteaseData = if (selectedSource.builtIn == MusicSource.Netease) {
            loadNeteaseHomeData(forceServer = forceServer)
        } else {
            NeteaseHomeData()
        }

        val feedTracks = feed?.newSongs.orEmpty() +
            feed?.rankings.orEmpty().flatMap { it.previewTracks }
        val recommendations = (
            if (selectedSource.builtIn == MusicSource.Netease) {
                localRecommendations + pool
            } else {
                feedTracks + localRecommendations + pool
            }
            )
            .distinctTracks()
            .take(24)
        val recentlyPlayed = if (neteaseData.recentTracks.isNotEmpty()) {
            neteaseData.recentTracks.distinctTracks().take(24)
        } else {
            recentTracksFromLocalHistory(
                features = LocalRecommendationStore.readFeatures(appContext),
                available = (
                    feedTracks +
                        localRecommendations +
                        pool +
                        neteaseData.dailyRecommendations +
                        neteaseData.tailoredRecommendations +
                        neteaseData.roamingRecommendations +
                        neteaseData.regionalRecommendations +
                        neteaseData.trendingRecommendations +
                        neteaseData.similarRecommendations +
                        neteaseData.newReleases
                    )
                    .distinctTracks(),
            )
        }
        val newReleases = (neteaseData.newReleases + feed?.newSongs.orEmpty())
            .distinctTracks()
            .take(20)
        val playlists = if (selectedSource.builtIn == MusicSource.Netease) {
            neteaseData.playlists
        } else {
            feed?.recommendedPlaylists.orEmpty()
        }.distinctBy { "${it.id.sourceId.value}:${it.id.value}" }.take(16)
        HomeContentSnapshot(
            sourceName = provider.displayName,
            recommendations = recommendations,
            dailyRecommendations = neteaseData.dailyRecommendations,
            tailoredRecommendations = neteaseData.tailoredRecommendations,
            roamingRecommendations = neteaseData.roamingRecommendations,
            regionalRecommendations = neteaseData.regionalRecommendations,
            trendingRecommendations = neteaseData.trendingRecommendations,
            similarRecommendations = neteaseData.similarRecommendations,
            recentlyPlayed = recentlyPlayed,
            newReleases = newReleases,
            playlists = playlists,
            radarPlaylists = neteaseData.radarPlaylists,
            chartPlaylists = neteaseData.chartPlaylists,
            personalPlaylists = neteaseData.personalPlaylists,
            showPlaylistPlayCount = MeloXSettingsPreferences.boolean(
                appContext,
                "show_playlist_play_count",
                true,
            ),
        )
    }

    private suspend fun loadNeteaseHomeData(
        forceServer: Boolean,
    ): NeteaseHomeData = coroutineScope {
        val cookie = NeteaseSessionStore.readCookie(appContext)
        val signedIn = NeteaseSessionStore.containsMusicU(cookie)
        val client = NeteaseLibraryClient(cookieProvider = { cookie })
        val home = async(Dispatchers.IO) {
            runCatching {
                client.homeContent(
                    limit = 16,
                    area = MeloXSettingsPreferences.string(appContext, "music_area", "全部"),
                    podcastsEnabled = false,
                    refresh = forceServer,
                )
            }.getOrNull()
        }
        val daily = async {
            if (!signedIn) return@async emptyList()
            runCatching { client.dailyRecommendedSongs() }.getOrDefault(emptyList())
        }
        val recent = async(Dispatchers.IO) {
            if (!signedIn) return@async emptyList()
            runCatching { client.recentSongsBlocking(50) }.getOrDefault(emptyList())
        }
        val content = home.await()
        content?.let {
            NeteaseLibraryCache(appContext).saveHomeContent(currentNeteaseHomeCacheKey(appContext), it)
        }
        NeteaseHomeData(
            dailyRecommendations = daily.await().map(MeloXUnifiedFavorites::fromNetease),
            tailoredRecommendations = content?.tailoredSongs.orEmpty()
                .distinctBy { it.id }
                .map(MeloXUnifiedFavorites::fromNetease),
            roamingRecommendations = content?.roamingSongs.orEmpty()
                .distinctBy { it.id }
                .map(MeloXUnifiedFavorites::fromNetease),
            regionalRecommendations = content?.regionalSongs.orEmpty()
                .distinctBy { it.id }
                .map(MeloXUnifiedFavorites::fromNetease),
            trendingRecommendations = content?.recentlyTrending.orEmpty()
                .distinctBy { it.id }
                .map(MeloXUnifiedFavorites::fromNetease),
            similarRecommendations = content?.similarSongs.orEmpty()
                .distinctBy { it.id }
                .map(MeloXUnifiedFavorites::fromNetease),
            recentTracks = recent.await().map(MeloXUnifiedFavorites::fromNetease),
            newReleases = content?.newSongs.orEmpty().map(MeloXUnifiedFavorites::fromNetease),
            playlists = content?.playlists.orEmpty()
                .distinctBy { it.id }
                .map(NeteasePlaylistSummary::toMusicPlaylistSummary),
            radarPlaylists = content?.radarPlaylists.orEmpty()
                .distinctBy { it.id }
                .map(NeteasePlaylistSummary::toMusicPlaylistSummary),
            chartPlaylists = content?.chartPlaylists.orEmpty()
                .distinctBy { it.id }
                .map(NeteasePlaylistSummary::toMusicPlaylistSummary),
            personalPlaylists = content?.personalPlaylists.orEmpty()
                .distinctBy { it.id }
                .map(NeteasePlaylistSummary::toMusicPlaylistSummary),
        )
    }

    private fun recentTracksFromLocalHistory(
        features: List<LocalTrackFeatures>,
        available: List<MusicTrack>,
    ): List<MusicTrack> = features
        .asSequence()
        .filter { it.lastPlayedAtMs > 0L }
        .sortedByDescending(LocalTrackFeatures::lastPlayedAtMs)
        .mapNotNull { feature ->
            available.firstOrNull { track ->
                normalized(track.title) == normalized(feature.title) &&
                    normalized(track.artistText) == normalized(feature.artist)
            }
        }
        .toList()
        .distinctTracks()
        .take(24)

    private fun connectPlayback() {
        val token = SessionToken(
            appContext,
            ComponentName(appContext, MeloXPlaybackService::class.java),
        )
        val future = MediaController.Builder(appContext, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                if (cleared) return@addListener
                runCatching {
                    val connected = future.get()
                    controller = connected
                    connected.addListener(playerListener)
                    updatePlayback(connected)
                }
            },
            ContextCompat.getMainExecutor(appContext),
        )
    }

    private fun updatePlayback(player: Player) {
        val item = player.currentMediaItem
        if (item == null) {
            observedPlaybackKey = null
            recordedPlaybackStart = false
            recordedPlaybackCompletion = false
            _uiState.update { it.copy(playback = HomePlaybackState()) }
            return
        }
        val metadata = item.mediaMetadata
        val extras = metadata.extras
        val title = extras?.getString("melox.system.original_title")
            ?: metadata.title?.toString().orEmpty()
                .ifBlank { extras?.getString(PlaybackTrackIdentity.TitleExtra).orEmpty() }
        val artist = extras?.getString("melox.system.original_artist")
            ?: metadata.artist?.toString().orEmpty()
                .ifBlank { extras?.getString(PlaybackTrackIdentity.ArtistExtra).orEmpty() }
        val artworkUrl = metadata.artworkUri?.toString()
            ?: extras?.getString(PlaybackTrackIdentity.ArtworkExtra)?.takeIf(String::isNotBlank)
        val duration = player.duration.takeUnless { it == C.TIME_UNSET || it < 0L } ?: 0L
        val position = player.currentPosition.coerceAtLeast(0L)
        val isPlaying = player.playWhenReady &&
            player.playbackState != Player.STATE_ENDED &&
            player.playbackSuppressionReason == Player.PLAYBACK_SUPPRESSION_REASON_NONE
        val playbackKey = item.mediaId.takeIf(String::isNotBlank)
        if (playbackKey != observedPlaybackKey) {
            observedPlaybackKey = playbackKey
            recordedPlaybackStart = false
            recordedPlaybackCompletion = false
        }
        if (playbackKey != null && isPlaying && !recordedPlaybackStart) {
            recordedPlaybackStart = true
            recordPlayback(playbackKey, title, artist, completed = false)
            PlaybackTrackIdentity.fromMediaItem(item)
                ?.let(::knownTrack)
                ?.let(::markRecentlyPlayed)
        }
        if (
            playbackKey != null &&
            duration > 0L &&
            position >= (duration * 0.85f).toLong() &&
            !recordedPlaybackCompletion
        ) {
            recordedPlaybackCompletion = true
            recordPlayback(playbackKey, title, artist, completed = true)
        }
        _uiState.update {
            it.copy(
                playback = HomePlaybackState(
                    isActive = true,
                    title = title,
                    artist = artist,
                    artworkUrl = artworkUrl,
                    isPlaying = isPlaying,
                    positionMs = position,
                    durationMs = duration,
                    hasNext = player.hasNextMediaItem(),
                ),
            )
        }
    }

    private fun rememberTracks(tracks: List<MusicTrack>) {
        tracks.forEach { track -> knownTracks[trackKey(track.id)] = track }
        while (knownTracks.size > 256) {
            knownTracks.remove(knownTracks.entries.first().key)
        }
    }

    private fun knownTrack(id: MusicResourceId): MusicTrack? =
        knownTracks[trackKey(id)]

    private fun markRecentlyPlayed(track: MusicTrack) {
        _uiState.update { state ->
            state.copy(
                recentlyPlayed = (listOf(track) + state.recentlyPlayed)
                    .distinctTracks()
                    .take(24),
            )
        }
    }

    private fun recordPlayback(
        trackKey: String,
        title: String,
        artist: String,
        completed: Boolean,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                LocalRecommendationStore.recordPlayback(
                    context = appContext,
                    trackKey = trackKey,
                    title = title,
                    artist = artist,
                    completed = completed,
                )
                if (
                    LocalRecommendationStore.isAlgorithmEnabled(appContext) &&
                    LocalRecommendationStore.hasPersonalizationConsent(appContext)
                ) {
                    LocalRecommendationEngine.start(appContext)
                }
            }
        }
    }

    override fun onCleared() {
        cleared = true
        controller?.removeListener(playerListener)
        controller?.release()
        controller = null
        controllerFuture?.cancel(true)
        controllerFuture = null
        super.onCleared()
    }

    private data class NeteaseHomeData(
        val dailyRecommendations: List<MusicTrack> = emptyList(),
        val tailoredRecommendations: List<MusicTrack> = emptyList(),
        val roamingRecommendations: List<MusicTrack> = emptyList(),
        val regionalRecommendations: List<MusicTrack> = emptyList(),
        val trendingRecommendations: List<MusicTrack> = emptyList(),
        val similarRecommendations: List<MusicTrack> = emptyList(),
        val recentTracks: List<MusicTrack> = emptyList(),
        val newReleases: List<MusicTrack> = emptyList(),
        val playlists: List<MusicPlaylistSummary> = emptyList(),
        val radarPlaylists: List<MusicPlaylistSummary> = emptyList(),
        val chartPlaylists: List<MusicPlaylistSummary> = emptyList(),
        val personalPlaylists: List<MusicPlaylistSummary> = emptyList(),
    )

}

private fun List<MusicTrack>.distinctTracks(): List<MusicTrack> =
    distinctBy { "${it.id.sourceId.value}:${it.id.value}" }

private fun HomeContentSnapshot.hasNeteaseHomeBlocks(): Boolean =
    playlists.isNotEmpty() ||
        newReleases.isNotEmpty() ||
        tailoredRecommendations.isNotEmpty() ||
        roamingRecommendations.isNotEmpty() ||
        regionalRecommendations.isNotEmpty() ||
        trendingRecommendations.isNotEmpty() ||
        similarRecommendations.isNotEmpty() ||
        radarPlaylists.isNotEmpty() ||
        chartPlaylists.isNotEmpty() ||
        personalPlaylists.isNotEmpty()

private fun trackKey(id: MusicResourceId): String = "${id.sourceId.value}:${id.value}"

private fun NeteasePlaylistSummary.toMusicPlaylistSummary(): MusicPlaylistSummary =
    providerPlaylist ?: MusicPlaylistSummary(
        id = MusicResourceId(MusicSource.Netease, id.toString()),
        title = name,
        artworkUrl = coverUrl,
        creatorName = creatorName.takeIf(String::isNotBlank),
        description = description,
        trackCount = trackCount,
        playCount = playCount,
        isEditable = false,
    )

private fun normalized(value: String): String =
    value.lowercase().filter(Char::isLetterOrDigit)

internal fun buildNeteaseHomeCacheKey(
    cookie: String,
    area: String,
    podcastsEnabled: Boolean,
): String = "${cookie.hashCode()}_${area}_$podcastsEnabled"
