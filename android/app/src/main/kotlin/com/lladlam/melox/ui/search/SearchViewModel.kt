package com.lladlam.melox.ui.search

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lladlam.melox.core.account.NeteaseSessionStore
import com.lladlam.melox.core.music.model.MusicAlbumSummary
import com.lladlam.melox.core.music.model.MusicArtistRef
import com.lladlam.melox.core.music.model.MusicArtistSummary
import com.lladlam.melox.core.music.model.MusicPlaylistSummary
import com.lladlam.melox.core.music.model.MusicResourceId
import com.lladlam.melox.core.music.model.MusicSource
import com.lladlam.melox.core.music.model.MusicTrack
import com.lladlam.melox.core.music.provider.AlbumCapability
import com.lladlam.melox.core.music.provider.ArtistCapability
import com.lladlam.melox.core.music.provider.CatalogSearchCapability
import com.lladlam.melox.core.music.provider.MeloXMusicProviders
import com.lladlam.melox.core.music.provider.MusicProvider
import com.lladlam.melox.core.music.provider.MusicProviderSelectionStore
import com.lladlam.melox.core.music.provider.PlaylistCapability
import com.lladlam.melox.core.music.provider.SearchCapability
import com.lladlam.melox.core.music.provider.UnifiedMusicService
import com.lladlam.melox.core.music.provider.loadAllAlbumTracks
import com.lladlam.melox.core.music.provider.loadAllArtistTracks
import com.lladlam.melox.core.music.provider.loadAllPlaylistTracks
import com.lladlam.melox.core.network.MeloXSearchMediaItem
import com.lladlam.melox.core.network.NeteaseUniversalSearchClient
import com.lladlam.melox.ui.playback.MeloXQueuePlayback
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SearchViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val _uiState = MutableStateFlow(initialState())
    val uiState = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var debounceJob: Job? = null
    private val neteaseUniversal by lazy {
        NeteaseUniversalSearchClient(
            cookieProvider = { NeteaseSessionStore.readCookie(appContext) },
        )
    }

    init {
        viewModelScope.launch {
            MusicProviderSelectionStore.changes.drop(1).collect {
                searchJob?.cancel()
                debounceJob?.cancel()
                _uiState.value = initialState()
            }
        }
    }

    fun updateQuery(query: String) {
        debounceJob?.cancel()
        searchJob?.cancel()
        _uiState.update {
            it.copy(
                query = query,
                isLoading = false,
                hasSearched = false,
                tracks = emptyList(),
                playlists = emptyList(),
                albums = emptyList(),
                artists = emptyList(),
                media = emptyList(),
                error = null,
            )
        }
        if (query.isBlank()) return
        debounceJob = viewModelScope.launch {
            delay(550L)
            searchNow(recordHistory = false)
        }
    }

    fun submitSearch() {
        val query = _uiState.value.query.trim()
        if (query.isBlank()) return
        _uiState.update { it.copy(query = query) }
        searchNow(recordHistory = true)
    }

    fun useHistory(query: String) {
        debounceJob?.cancel()
        searchJob?.cancel()
        _uiState.update { it.copy(query = query) }
        searchNow(recordHistory = true)
    }

    fun selectRoute(route: SearchRoute) {
        if (route == _uiState.value.selectedRoute || route !in _uiState.value.availableRoutes) return
        _uiState.update {
            it.copy(
                selectedRoute = route,
                isLoading = false,
                hasSearched = false,
                tracks = emptyList(),
                playlists = emptyList(),
                albums = emptyList(),
                artists = emptyList(),
                media = emptyList(),
                error = null,
            )
        }
        if (_uiState.value.query.isNotBlank()) searchNow(recordHistory = false)
    }

    fun refresh() {
        debounceJob?.cancel()
        searchNow(recordHistory = false)
    }

    fun deleteHistory(query: String) {
        _uiState.update { it.copy(history = SearchHistoryStore.remove(appContext, query)) }
    }

    fun clearHistory() {
        _uiState.update { it.copy(history = SearchHistoryStore.clear(appContext)) }
    }

    fun playTrack(track: MusicTrack, queue: List<MusicTrack>) {
        MeloXQueuePlayback.playQueue(
            context = appContext,
            tracks = queue.ifEmpty { listOf(track) },
            selectedTrackId = track.id,
        )
    }

    fun playPlaylist(playlist: MusicPlaylistSummary) {
        runCollectionAction(
            playlistId = playlist.id.value.toLongOrNull(),
        ) {
            val provider = providerFor(playlist.id.sourceId) ?: return@runCollectionAction null
            val capability = provider as? PlaylistCapability
                ?: error("${provider.displayName} 暂不支持读取歌单")
            capability.loadAllPlaylistTracks(playlist).tracks
        }
    }

    fun playAlbum(album: MusicAlbumSummary) {
        runCollectionAction {
            val provider = providerFor(album.id.sourceId) ?: return@runCollectionAction null
            val capability = provider as? AlbumCapability
                ?: error("${provider.displayName} 暂不支持读取专辑")
            capability.loadAllAlbumTracks(album).tracks
        }
    }

    fun playArtist(artist: MusicArtistSummary) {
        runCollectionAction {
            val provider = providerFor(artist.id.sourceId) ?: return@runCollectionAction null
            val capability = provider as? ArtistCapability
                ?: error("${provider.displayName} 暂不支持读取艺人")
            capability.loadAllArtistTracks(artist).tracks
        }
    }

    private fun searchNow(recordHistory: Boolean) {
        val state = _uiState.value
        val query = state.query.trim()
        if (query.isBlank()) return
        val route = state.selectedRoute
        val sourceId = state.sourceId
        debounceJob?.cancel()
        searchJob?.cancel()

        val history = if (recordHistory) {
            SearchHistoryStore.add(appContext, query)
        } else {
            state.history
        }
        _uiState.update {
            it.copy(
                query = query,
                history = history,
                isLoading = true,
                hasSearched = true,
                tracks = emptyList(),
                playlists = emptyList(),
                albums = emptyList(),
                artists = emptyList(),
                media = emptyList(),
                error = null,
            )
        }
        searchJob = viewModelScope.launch {
            try {
                val loaded = withContext(Dispatchers.IO) {
                    executeSearch(sourceId, route, query)
                }
                if (
                    _uiState.value.query != query ||
                    _uiState.value.selectedRoute != route ||
                    _uiState.value.sourceId != sourceId
                ) {
                    return@launch
                }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        hasSearched = true,
                        tracks = loaded.tracks,
                        playlists = loaded.playlists,
                        albums = loaded.albums,
                        artists = loaded.artists,
                        media = loaded.media,
                        error = null,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                if (
                    _uiState.value.query == query &&
                    _uiState.value.selectedRoute == route &&
                    _uiState.value.sourceId == sourceId
                ) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            hasSearched = true,
                            error = error.message ?: error::class.java.simpleName,
                        )
                    }
                }
            }
        }
    }

    private suspend fun executeSearch(
        sourceId: String,
        route: SearchRoute,
        query: String,
    ): LoadedSearch {
        val registry = MeloXMusicProviders.create(appContext)
        if (route == SearchRoute.Songs && MusicProviderSelectionStore.unifiedEnabled(appContext)) {
            val sources = MusicProviderSelectionStore.unifiedSourceIds(appContext)
            if (sources.isNotEmpty()) {
                val aggregated = UnifiedMusicService(registry).searchSourceIds(
                    query = query,
                    sources = sources,
                    page = 1,
                    pageSizePerProvider = 20,
                )
                if (aggregated.tracks.isNotEmpty()) {
                    return LoadedSearch(
                        tracks = aggregated.tracks.distinctBy {
                            "${it.id.sourceId.value}:${it.id.value}"
                        },
                    )
                }
            }
        }
        val source = com.lladlam.melox.core.music.model.SourceId.parse(sourceId)
            ?: error("当前音乐源不可用")
        val provider = registry[source]
            ?: error("${source.displayName} 当前不可用")
        if (source.builtIn == MusicSource.Netease) {
            if (route == SearchRoute.Songs) {
                return LoadedSearch(
                    tracks = searchSongs(provider, query),
                )
            }
            val media = neteaseUniversal.searchMedia(query, route.kind, limit = 40)
            return when (route) {
                SearchRoute.Albums -> LoadedSearch(
                    albums = media.map(::neteaseAlbum),
                )
                SearchRoute.Artists -> LoadedSearch(
                    artists = media.map(::neteaseArtist),
                )
                SearchRoute.Playlists -> LoadedSearch(
                    playlists = media.map(::neteasePlaylist),
                )
                SearchRoute.Podcasts,
                SearchRoute.Users,
                -> LoadedSearch(media = media)
                SearchRoute.Songs -> error("unreachable search route")
            }
        }

        return when (route) {
            SearchRoute.Songs -> LoadedSearch(tracks = searchSongs(provider, query))
            SearchRoute.Albums -> LoadedSearch(
                albums = catalog(provider).searchAlbums(query, pageSize = 40).items,
            )
            SearchRoute.Artists -> LoadedSearch(
                artists = catalog(provider).searchArtists(query, pageSize = 40).items,
            )
            SearchRoute.Playlists -> LoadedSearch(
                playlists = catalog(provider).searchPlaylists(query, pageSize = 40).items,
            )
            SearchRoute.Podcasts,
            SearchRoute.Users,
            -> error("${provider.displayName} 暂不支持此类搜索")
        }
    }

    private suspend fun searchSongs(provider: MusicProvider, query: String): List<MusicTrack> {
        val capability = provider as? SearchCapability
            ?: error("${provider.displayName} 暂不支持歌曲搜索")
        return capability.searchSongs(query, page = 1, pageSize = 40).items
            .distinctBy { "${it.id.sourceId.value}:${it.id.value}" }
    }

    private fun catalog(provider: MusicProvider): CatalogSearchCapability =
        provider as? CatalogSearchCapability
            ?: error("${provider.displayName} 暂不支持目录搜索")

    private fun runCollectionAction(
        playlistId: Long? = null,
        loadTracks: suspend () -> List<MusicTrack>?,
    ) {
        viewModelScope.launch {
            try {
                val tracks = withContext(Dispatchers.IO) { loadTracks() }.orEmpty()
                if (tracks.isNotEmpty()) {
                    MeloXQueuePlayback.playAll(
                        context = appContext,
                        tracks = tracks,
                        playlistId = playlistId,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                _uiState.update {
                    it.copy(error = error.message ?: error::class.java.simpleName)
                }
            }
        }
    }

    private fun providerFor(sourceId: com.lladlam.melox.core.music.model.SourceId): MusicProvider? {
        val provider = MeloXMusicProviders.create(appContext)[sourceId]
        if (provider == null) {
            _uiState.update { it.copy(error = "${sourceId.displayName} 当前不可用") }
        }
        return provider
    }

    private fun initialState(): SearchUiState {
        val sourceId = MusicProviderSelectionStore.selectedSourceId(appContext)
        val provider = runCatching { MeloXMusicProviders.create(appContext)[sourceId] }.getOrNull()
        val routes = availableRoutes(sourceId.builtIn, provider)
        return SearchUiState(
            sourceId = sourceId.value,
            sourceName = provider?.displayName ?: sourceId.displayName,
            availableRoutes = routes,
            selectedRoute = SearchRoute.Songs.takeIf { it in routes } ?: routes.first(),
            history = SearchHistoryStore.read(appContext),
        )
    }

    private fun availableRoutes(source: MusicSource?, provider: MusicProvider?): List<SearchRoute> {
        if (source == MusicSource.Netease) return SearchRoute.entries
        return buildList {
            add(SearchRoute.Songs)
            if (provider is CatalogSearchCapability) {
                add(SearchRoute.Playlists)
                add(SearchRoute.Albums)
                add(SearchRoute.Artists)
            }
        }
    }

    private fun neteaseAlbum(item: MeloXSearchMediaItem) = MusicAlbumSummary(
        id = MusicResourceId(MusicSource.Netease, item.id.toString()),
        title = item.title,
        artworkUrl = item.artworkUrl,
        artists = listOf(
            MusicArtistRef(name = item.subtitle.ifBlank { "未知艺术家" }),
        ),
        trackCount = item.trackCount.takeIf { it > 0 }?.toLong(),
    )

    private fun neteaseArtist(item: MeloXSearchMediaItem) = MusicArtistSummary(
        id = MusicResourceId(MusicSource.Netease, item.id.toString()),
        name = item.title,
        artworkUrl = item.artworkUrl,
        description = item.subtitle.takeIf(String::isNotBlank),
    )

    private fun neteasePlaylist(item: MeloXSearchMediaItem) = MusicPlaylistSummary(
        id = MusicResourceId(MusicSource.Netease, item.id.toString()),
        title = item.title,
        artworkUrl = item.artworkUrl,
        creatorName = item.subtitle.takeIf(String::isNotBlank),
        trackCount = item.trackCount.takeIf { it > 0 },
        isEditable = false,
    )

    private data class LoadedSearch(
        val tracks: List<MusicTrack> = emptyList(),
        val playlists: List<MusicPlaylistSummary> = emptyList(),
        val albums: List<MusicAlbumSummary> = emptyList(),
        val artists: List<MusicArtistSummary> = emptyList(),
        val media: List<MeloXSearchMediaItem> = emptyList(),
    )
}
