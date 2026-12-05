package com.lladlam.melox.ui.library

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lladlam.melox.core.account.NeteaseSessionStore
import com.lladlam.melox.core.download.MeloXDownloadStore
import com.lladlam.melox.core.download.MeloXProviderDownloadStore
import com.lladlam.melox.core.library.NeteaseLibraryClient
import com.lladlam.melox.core.library.NeteaseLibraryCache
import com.lladlam.melox.core.library.NeteaseLibrarySnapshot
import com.lladlam.melox.core.library.NeteasePlaylistSummary
import com.lladlam.melox.core.model.SearchSong
import com.lladlam.melox.core.music.model.MusicAlbumSummary
import com.lladlam.melox.core.music.model.MusicArtistSummary
import com.lladlam.melox.core.music.model.MusicPlaylistSummary
import com.lladlam.melox.core.music.model.MusicResourceId
import com.lladlam.melox.core.music.model.MusicSource
import com.lladlam.melox.core.music.model.MusicTrack
import com.lladlam.melox.core.music.provider.AlbumCapability
import com.lladlam.melox.core.music.provider.ArtistCapability
import com.lladlam.melox.core.music.provider.LibraryCollectionCapability
import com.lladlam.melox.core.music.provider.MeloXMusicProviders
import com.lladlam.melox.core.music.provider.MeloXUnifiedFavorites
import com.lladlam.melox.core.music.provider.MusicProviderSelectionStore
import com.lladlam.melox.core.music.provider.PlaylistCapability
import com.lladlam.melox.core.music.provider.UserLibraryCapability
import com.lladlam.melox.core.music.provider.loadAllAlbumTracks
import com.lladlam.melox.core.music.provider.loadAllArtistTracks
import com.lladlam.melox.core.music.provider.loadAllPlaylistTracks
import com.lladlam.melox.core.network.NeteaseSearchClient
import com.lladlam.melox.core.network.NeteaseUniversalSearchClient
import com.lladlam.melox.core.settings.MeloXPreferenceSignals
import com.lladlam.melox.core.settings.MeloXSettingsPreferences
import com.lladlam.melox.playback.PlaybackCommands
import com.lladlam.melox.ui.playback.MeloXQueuePlayback
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LibraryViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val _uiState = MutableStateFlow(initialState())
    val uiState = _uiState.asStateFlow()
    private val _detailState = MutableStateFlow(LibraryDetailUiState())
    val detailState = _detailState.asStateFlow()

    private var refreshJob: Job? = null
    private var cloudRefreshJob: Job? = null
    private var podcastsRefreshJob: Job? = null
    private var detailJob: Job? = null
    private var coldStartRefreshPending = true

    init {
        refresh()
        viewModelScope.launch {
            MusicProviderSelectionStore.changes.drop(1).collect {
                _uiState.value = initialState()
                _detailState.value = LibraryDetailUiState()
                coldStartRefreshPending = true
                refresh()
            }
        }
        viewModelScope.launch {
            MeloXPreferenceSignals.revision.drop(1).collect {
                _uiState.value = initialState()
                refresh()
            }
        }
    }

    fun refresh() {
        cloudRefreshJob?.cancel()
        podcastsRefreshJob?.cancel()
        refreshJob?.cancel()
        val useColdStartGate = coldStartRefreshPending
        coldStartRefreshPending = false
        refreshJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    isCloudRefreshing = false,
                    isPodcastsRefreshing = false,
                    error = null,
                )
            }
            runCatching {
                withContext(Dispatchers.IO) {
                    loadLibrary(useColdStartGate = useColdStartGate)
                }
            }
                .onSuccess { loaded -> _uiState.value = loaded }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = error.message ?: error::class.java.simpleName,
                        )
                    }
                }
        }
    }

    fun refreshCloud() {
        val sourceId = MusicProviderSelectionStore.selectedSourceId(appContext)
        if (sourceId.builtIn != MusicSource.Netease) return
        cloudRefreshJob?.cancel()
        cloudRefreshJob = viewModelScope.launch {
            _uiState.update { it.copy(isCloudRefreshing = true, error = null) }
            try {
                val cookie = NeteaseSessionStore.readCookie(appContext)
                if (!NeteaseSessionStore.containsMusicU(cookie)) {
                    error("请先登录网易云音乐")
                }
                val tracks = withContext(Dispatchers.IO) {
                    NeteaseUniversalSearchClient(cookieProvider = { cookie })
                        .cloudSongs(limit = 200)
                        .values
                        .map { MeloXUnifiedFavorites.fromNetease(it.song) }
                        .distinctTracks()
                }
                _uiState.update {
                    it.copy(
                        isCloudRefreshing = false,
                        cloudTracks = tracks,
                        error = null,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                _uiState.update {
                    it.copy(
                        isCloudRefreshing = false,
                        error = error.message ?: error::class.java.simpleName,
                    )
                }
            }
        }
    }

    fun refreshPodcasts() {
        val sourceId = MusicProviderSelectionStore.selectedSourceId(appContext)
        if (sourceId.builtIn != MusicSource.Netease) return
        podcastsRefreshJob?.cancel()
        podcastsRefreshJob = viewModelScope.launch {
            _uiState.update { it.copy(isPodcastsRefreshing = true, error = null) }
            try {
                val cookie = NeteaseSessionStore.readCookie(appContext)
                if (!NeteaseSessionStore.containsMusicU(cookie)) {
                    error("请先登录网易云音乐")
                }
                val tracks = loadNeteasePodcastTracks(
                    client = NeteaseLibraryClient(cookieProvider = { cookie }),
                )
                _uiState.update {
                    it.copy(
                        isPodcastsRefreshing = false,
                        podcasts = tracks,
                        error = null,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                _uiState.update {
                    it.copy(
                        isPodcastsRefreshing = false,
                        error = error.message ?: error::class.java.simpleName,
                    )
                }
            }
        }
    }

    fun loadPlaylistDetail(playlist: MusicPlaylistSummary) {
        loadDetail("playlist:${key(playlist.id)}") {
            loadPlaylistTracksForPresentation(appContext, playlist)
        }
    }

    fun loadAlbumDetail(album: MusicAlbumSummary) {
        loadDetail("album:${key(album.id)}") {
            val provider = MeloXMusicProviders.create(appContext)[album.id.sourceId]
                ?: error("${album.id.sourceId.displayName} 当前不可用")
            val capability = provider as? AlbumCapability
                ?: error("${provider.displayName} 暂不支持读取专辑")
            capability.loadAllAlbumTracks(album).tracks.distinctTracks()
        }
    }

    fun loadArtistDetail(artist: MusicArtistSummary) {
        loadDetail("artist:${key(artist.id)}") {
            val provider = MeloXMusicProviders.create(appContext)[artist.id.sourceId]
                ?: error("${artist.id.sourceId.displayName} 当前不可用")
            val capability = provider as? ArtistCapability
                ?: error("${provider.displayName} 暂不支持读取艺人")
            capability.loadAllArtistTracks(artist).tracks.distinctTracks()
        }
    }

    fun playTrack(
        track: MusicTrack,
        queue: List<MusicTrack>,
        playlistId: Long? = null,
    ) {
        val playableQueue = queue.ifEmpty { listOf(track) }
        MeloXQueuePlayback.playQueue(
            context = appContext,
            tracks = playableQueue,
            selectedTrackId = track.id,
            playlistId = playlistId,
        )
    }

    fun playCloudTrack(track: MusicTrack, queue: List<MusicTrack>) {
        val songs = queue.mapNotNull { it.toLegacyCloudSong() }
        val selectedId = track.id.value.toLongOrNull()
        if (selectedId == null || songs.none { it.id == selectedId }) {
            playTrack(track, queue)
            return
        }
        PlaybackCommands.playQueue(
            context = appContext,
            songs = songs,
            selectedSongId = selectedId,
        )
    }

    fun playCloudAll(tracks: List<MusicTrack>, shuffle: Boolean = false) {
        val songs = tracks.mapNotNull { it.toLegacyCloudSong() }
        if (songs.isEmpty()) {
            playAll(tracks, shuffle)
            return
        }
        PlaybackCommands.playAll(
            context = appContext,
            songs = songs,
            shuffle = shuffle,
        )
    }

    fun playAll(
        tracks: List<MusicTrack>,
        shuffle: Boolean = false,
        playlistId: Long? = null,
    ) {
        if (tracks.isEmpty()) return
        MeloXQueuePlayback.playAll(
            context = appContext,
            tracks = tracks,
            shuffle = shuffle,
            playlistId = playlistId,
        )
    }

    private fun loadDetail(key: String, loader: suspend () -> List<MusicTrack>) {
        detailJob?.cancel()
        detailJob = viewModelScope.launch {
            _detailState.value = LibraryDetailUiState(key = key, isLoading = true)
            runCatching { withContext(Dispatchers.IO) { loader() } }
                .onSuccess { tracks ->
                    _detailState.value = LibraryDetailUiState(key = key, tracks = tracks)
                }
                .onFailure { error ->
                    _detailState.value = LibraryDetailUiState(
                        key = key,
                        error = error.message ?: error::class.java.simpleName,
                    )
                }
        }
    }

    private suspend fun loadLibrary(useColdStartGate: Boolean): LibraryUiState {
        val sourceId = MusicProviderSelectionStore.selectedSourceId(appContext)
        val registry = MeloXMusicProviders.create(appContext)
        val provider = registry[sourceId]
        val pages = availablePages(sourceId.builtIn, provider)
        val initialPage = pages.firstOrNull() ?: LibraryPage.Playlists
        val downloads = loadDownloads()

        if (sourceId.builtIn == MusicSource.Netease) {
            return loadNetease(
                sourceId = sourceId.value,
                pages = pages,
                initialPage = initialPage,
                downloads = downloads,
                useColdStartGate = useColdStartGate,
            )
        }

        val localFavorites = MeloXUnifiedFavorites.tracks(appContext)
            .filter { it.id.sourceId == sourceId }
            .distinctTracks()
        val library = provider as? UserLibraryCapability
        val playlistsResult = if (library != null) {
            runCatching {
                library.userPlaylists(page = 1, pageSize = 200).items
            }
        } else {
            Result.failure(IllegalStateException("${sourceId.displayName} 暂不支持读取账号歌单"))
        }
        val collections = provider as? LibraryCollectionCapability
        val albums = if (collections != null) {
            runCatching { collections.savedAlbums(page = 1, pageSize = 200).items }
                .getOrDefault(emptyList())
        } else emptyList()
        val artists = if (collections != null) {
            runCatching { collections.followedArtists(page = 1, pageSize = 200).items }
                .getOrDefault(emptyList())
        } else emptyList()
        return LibraryUiState(
            sourceId = sourceId.value,
            sourceName = provider?.displayName ?: sourceId.displayName,
            availablePages = pages,
            initialPage = initialPage,
            isLoading = false,
            isLoggedIn = library != null,
            songs = localFavorites,
            playlists = playlistsResult.getOrNull()
                .orEmpty()
                .ifEmpty {
                    _uiState.value
                        .takeIf { it.sourceId == sourceId.value }
                        ?.playlists
                        .orEmpty()
                },
            albums = albums,
            artists = artists,
            downloads = downloads,
            error = playlistsResult.exceptionOrNull()?.let { error ->
                error.message ?: error::class.java.simpleName
            },
        )
    }

    private suspend fun loadNetease(
        sourceId: String,
        pages: List<LibraryPage>,
        initialPage: LibraryPage,
        downloads: List<MusicTrack>,
        useColdStartGate: Boolean,
    ): LibraryUiState = coroutineScope {
        val cookie = NeteaseSessionStore.readCookie(appContext)
        val signedIn = NeteaseSessionStore.containsMusicU(cookie)
        val client = NeteaseLibraryClient(cookieProvider = { cookie })
        val unified = MeloXUnifiedFavorites.tracks(appContext)
            .filter { it.id.sourceId.builtIn == MusicSource.Netease }
        if (!signedIn) {
            return@coroutineScope LibraryUiState(
                sourceId = sourceId,
                sourceName = MusicSource.Netease.displayName,
                availablePages = pages,
                initialPage = initialPage,
                isLoading = false,
                songs = unified,
                downloads = downloads,
            )
        }

        val profile = async(Dispatchers.IO) {
            NeteaseSearchClient(cookieProvider = { cookie }).accountProfile()
        }
        val userId = profile.await().userId
        val cache = NeteaseLibraryCache(appContext)
        val cachedSnapshot = async(Dispatchers.IO) { cache.loadSnapshot(userId) }
        val cached = cachedSnapshot.await()
        if (
            useColdStartGate &&
            cached != null &&
            !NeteaseLibraryCache.beginLibraryColdStartRefresh(userId, cache.cacheDir)
        ) {
            return@coroutineScope cachedNeteaseLibraryState(
                sourceId = sourceId,
                pages = pages,
                initialPage = initialPage,
                downloads = downloads,
                snapshot = cached,
                unified = unified,
                error = null,
            )
        }

        val snapshotResult = async(Dispatchers.IO) {
            runCatching { client.snapshot(userId) }
        }
        val freshResult = snapshotResult.await()
        val fresh = freshResult.getOrNull()
        val fallbackPlaylists = withContext(Dispatchers.IO) {
            if (freshResult.isFailure) {
                runCatching { client.userPlaylistsBlocking(userId) }
            } else {
                Result.success(emptyList())
            }
        }
        val previousState = _uiState.value.takeIf { it.sourceId == sourceId }
        val previousPlaylists = previousState
            ?.playlists
            .orEmpty()
            .mapNotNull { playlist ->
                val id = playlist.id.value.toLongOrNull() ?: return@mapNotNull null
                NeteasePlaylistSummary(
                    id = id,
                    name = playlist.title,
                    coverUrl = playlist.artworkUrl,
                    trackCount = playlist.trackCount ?: 0,
                    creatorName = playlist.creatorName.orEmpty(),
                    playCount = playlist.playCount ?: 0L,
                    description = playlist.description,
                )
            }
        val playlists = selectNeteasePlaylists(
            fresh = fresh?.playlists,
            fallback = fallbackPlaylists.getOrNull(),
            cached = cached?.playlists,
            previous = previousPlaylists,
        )
        val effectiveSnapshot = fresh ?: cached?.copy(playlists = playlists)
        if (fresh != null) {
            cache.saveSnapshot(userId, fresh)
        } else if (playlists.isNotEmpty()) {
            cache.saveSnapshot(
                userId,
                NeteaseLibrarySnapshot(
                    playlists = playlists,
                    likedSongs = cached?.likedSongs.orEmpty(),
                    recentSongs = cached?.recentSongs.orEmpty(),
                    likedPlaylistId = cached?.likedPlaylistId
                        ?: playlists.firstOrNull { it.specialType == 5 }?.id,
                ),
            )
        }
        val likedTracks = effectiveSnapshot
            ?.likedSongs
            ?.map(MeloXUnifiedFavorites::fromNetease)
            ?: previousState?.songs.orEmpty()
        val historyTracks = effectiveSnapshot
            ?.recentSongs
            ?.map(MeloXUnifiedFavorites::fromNetease)
            ?.distinctTracks()
            ?: previousState?.history.orEmpty()
        val playlistError = freshResult.exceptionOrNull()
            ?.takeIf { playlists.isEmpty() }
            ?.message
            ?: fallbackPlaylists.exceptionOrNull()
                ?.takeIf { playlists.isEmpty() }
                ?.message
        LibraryUiState(
            sourceId = sourceId,
            sourceName = MusicSource.Netease.displayName,
            availablePages = pages,
            initialPage = initialPage,
            isLoading = false,
            isLoggedIn = true,
            songs = (likedTracks + unified).distinctTracks(),
            playlists = playlists.map(NeteasePlaylistSummary::toProviderSummary),
            history = historyTracks,
            cloudTracks = previousState?.cloudTracks.orEmpty(),
            podcasts = previousState?.podcasts.orEmpty(),
            downloads = downloads,
            error = playlistError,
        )
    }

    private fun cachedNeteaseLibraryState(
        sourceId: String,
        pages: List<LibraryPage>,
        initialPage: LibraryPage,
        downloads: List<MusicTrack>,
        snapshot: NeteaseLibrarySnapshot,
        unified: List<MusicTrack>,
        error: String?,
    ): LibraryUiState {
        val previous = _uiState.value.takeIf { it.sourceId == sourceId }
        return LibraryUiState(
            sourceId = sourceId,
            sourceName = MusicSource.Netease.displayName,
            availablePages = pages,
            initialPage = initialPage,
            isLoading = false,
            isLoggedIn = true,
            songs = (
                snapshot.likedSongs.map(MeloXUnifiedFavorites::fromNetease) +
                    unified
                ).distinctTracks(),
            playlists = snapshot.playlists.map(NeteasePlaylistSummary::toProviderSummary),
            history = snapshot.recentSongs
                .map(MeloXUnifiedFavorites::fromNetease)
                .distinctTracks(),
            cloudTracks = previous?.cloudTracks.orEmpty(),
            podcasts = previous?.podcasts.orEmpty(),
            downloads = downloads,
            error = error,
        )
    }

    private suspend fun loadNeteasePodcastTracks(
        client: NeteaseLibraryClient,
    ): List<MusicTrack> = withContext(Dispatchers.IO) {
        client.homeContent(limit = 20, podcastsEnabled = true).podcasts
            .mapNotNull { it.playbackSong }
            .map(MeloXUnifiedFavorites::fromNetease)
            .distinctTracks()
    }

    private fun loadDownloads(): List<MusicTrack> {
        val legacy = MeloXDownloadStore.get(appContext).downloads
            .map { MeloXUnifiedFavorites.fromNetease(it.song) }
        val provider = MeloXProviderDownloadStore.get(appContext).downloads.map { it.track }
        return (legacy + provider)
            .distinctTracks()
            .sortedByDescending { it.title }
    }

    private fun MusicTrack.toLegacyCloudSong(): SearchSong? {
        if (id.sourceId.builtIn != MusicSource.Netease) return null
        val numericId = id.value.toLongOrNull()?.takeIf { it > 0L } ?: return null
        return SearchSong(
            id = numericId,
            name = title,
            artists = artistText,
            album = album?.name.orEmpty(),
            artworkUrl = artworkUrl,
            durationMs = durationMs ?: 0L,
            providerTrack = null,
            bestQuality = bestQuality,
            bestBitrate = bestBitrate,
        )
    }

    private fun initialState(): LibraryUiState {
        val sourceId = MusicProviderSelectionStore.selectedSourceId(appContext)
        val provider = runCatching { MeloXMusicProviders.create(appContext)[sourceId] }.getOrNull()
        val pages = availablePages(sourceId.builtIn, provider)
        val initialPage = pages.firstOrNull() ?: LibraryPage.Playlists
        return LibraryUiState(
            sourceId = sourceId.value,
            sourceName = provider?.displayName ?: sourceId.displayName,
            availablePages = pages,
            initialPage = initialPage,
        )
    }

    private fun availablePages(
        source: MusicSource?,
        provider: com.lladlam.melox.core.music.provider.MusicProvider?,
    ): List<LibraryPage> = when (source) {
        MusicSource.Netease -> buildList {
            add(LibraryPage.Playlists)
            if (MeloXSettingsPreferences.boolean(appContext, "feature_podcasts", true)) {
                add(LibraryPage.Podcasts)
            }
            if (MeloXSettingsPreferences.boolean(appContext, "feature_cloud", true)) {
                add(LibraryPage.Cloud)
            }
            if (MeloXSettingsPreferences.boolean(appContext, "feature_history", true)) {
                add(LibraryPage.History)
            }
            if (MeloXSettingsPreferences.boolean(appContext, "feature_downloads", true)) {
                add(LibraryPage.Downloads)
            }
        }
        MusicSource.Local -> listOf(LibraryPage.Playlists)
        MusicSource.Bilibili -> listOf(LibraryPage.Playlists, LibraryPage.Downloads)
        null -> buildList {
            if (provider is UserLibraryCapability) add(LibraryPage.Playlists)
            if (provider is LibraryCollectionCapability) {
                add(LibraryPage.Albums)
                add(LibraryPage.Artists)
            }
        }.ifEmpty { listOf(LibraryPage.Playlists) }
        else -> buildList {
            add(LibraryPage.Playlists)
            if (provider is LibraryCollectionCapability) {
                add(LibraryPage.Albums)
                add(LibraryPage.Artists)
            }
        }
    }
}

private fun NeteasePlaylistSummary.toProviderSummary(): MusicPlaylistSummary =
    providerPlaylist ?: MusicPlaylistSummary(
        id = MusicResourceId(MusicSource.Netease, id.toString()),
        title = name,
        artworkUrl = coverUrl,
        creatorName = creatorName,
        description = description,
        trackCount = trackCount,
        playCount = playCount,
        isEditable = false,
    )

internal fun selectNeteasePlaylists(
    fresh: List<NeteasePlaylistSummary>?,
    fallback: List<NeteasePlaylistSummary>?,
    cached: List<NeteasePlaylistSummary>?,
    previous: List<NeteasePlaylistSummary>?,
): List<NeteasePlaylistSummary> =
    fresh
        ?: fallback?.takeIf(List<NeteasePlaylistSummary>::isNotEmpty)
        ?: cached?.takeIf(List<NeteasePlaylistSummary>::isNotEmpty)
        ?: previous.orEmpty()

private fun List<MusicTrack>.distinctTracks(): List<MusicTrack> =
    distinctBy { key(it.id) }

private fun key(id: MusicResourceId): String = "${id.sourceId.value}:${id.value}"
