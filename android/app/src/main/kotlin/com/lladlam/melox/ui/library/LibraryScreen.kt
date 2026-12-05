package com.lladlam.melox.ui.library

import androidx.annotation.StringRes
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import coil3.compose.AsyncImage
import com.lladlam.melox.R
import com.lladlam.melox.core.music.model.MusicAlbumSummary
import com.lladlam.melox.core.music.model.MusicArtistSummary
import com.lladlam.melox.core.music.model.MusicPlaylistSummary
import com.lladlam.melox.core.music.model.MusicResourceId
import com.lladlam.melox.core.music.model.MusicSource
import com.lladlam.melox.core.music.model.MusicTrack
import com.lladlam.melox.ui.navigation.LocalMeloXFloatingDockClearance
import com.lladlam.melox.ui.navigation.MeloXFloatingPageTitle
import com.lladlam.melox.ui.navigation.MeloXMotion
import com.lladlam.melox.ui.navigation.MeloXSecondaryScrollableTabs
import com.lladlam.melox.ui.playback.PlaybackDockUiState
import java.util.Locale

private const val SourceArgument = "source"
private const val IdArgument = "id"

@Composable
fun LibraryScreen(
    playback: PlaybackDockUiState,
    viewModel: LibraryViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val detail by viewModel.detailState.collectAsStateWithLifecycle()
    val libraryNavController = rememberNavController()
    val startDestination = LibraryRoutes.page(state.initialPage)

    key(state.sourceId) {
        NavHost(
            navController = libraryNavController,
            startDestination = startDestination,
            modifier = Modifier.fillMaxSize(),
            enterTransition = { EnterTransition.None },
            exitTransition = {
                if (targetState.destination.route.orEmpty().isLibraryDetailRoute()) {
                    fadeOut(MeloXMotion.exitEffects(220))
                } else {
                    ExitTransition.None
                }
            },
            popEnterTransition = {
                if (initialState.destination.route.orEmpty().isLibraryDetailRoute()) {
                    fadeIn(MeloXMotion.enterEffects(160))
                } else {
                    EnterTransition.None
                }
            },
            popExitTransition = { ExitTransition.None },
        ) {
            LibraryPage.entries.forEach { page ->
                composable(LibraryRoutes.page(page)) {
                    LibraryPageContent(
                        page = page,
                        state = state,
                        playback = playback,
                        onSelectPage = { selected ->
                            if (selected != page) {
                                libraryNavController.navigate(LibraryRoutes.page(selected)) {
                                    popUpTo(startDestination) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            } else if (selected == LibraryPage.Cloud) {
                                viewModel.refreshCloud()
                            } else if (selected == LibraryPage.Podcasts) {
                                viewModel.refreshPodcasts()
                            }
                        },
                        onRefresh = viewModel::refresh,
                        onRefreshCloud = viewModel::refreshCloud,
                        onRefreshPodcasts = viewModel::refreshPodcasts,
                        onPlayTrack = viewModel::playTrack,
                        onPlayCloudTrack = viewModel::playCloudTrack,
                        onPlayAll = viewModel::playAll,
                        onPlayCloudAll = viewModel::playCloudAll,
                        onOpenPlaylist = { playlist ->
                            libraryNavController.navigate(LibraryRoutes.playlistDetail(playlist))
                        },
                        onOpenAlbum = { album ->
                            libraryNavController.navigate(LibraryRoutes.albumDetail(album))
                        },
                        onOpenArtist = { artist ->
                            libraryNavController.navigate(LibraryRoutes.artistDetail(artist))
                        },
                    )
                }
            }

            composable(
                route = LibraryRoutes.PlaylistDetailPattern,
                arguments = detailArguments(),
                enterTransition = { fadeIn(MeloXMotion.enterEffects(160)) },
                exitTransition = { ExitTransition.None },
                popEnterTransition = { EnterTransition.None },
                popExitTransition = { fadeOut(MeloXMotion.exitEffects(220)) },
            ) { entry ->
                val playlist = state.playlists.findByRoute(entry.arguments?.routeIdentity())
                LibraryDetailRoute(
                    kind = LibraryDetailKind.Playlist,
                    playlist = playlist,
                    album = null,
                    artist = null,
                    state = state,
                    detail = detail,
                    playback = playback,
                    onLoadPlaylist = viewModel::loadPlaylistDetail,
                    onLoadAlbum = viewModel::loadAlbumDetail,
                    onLoadArtist = viewModel::loadArtistDetail,
                    onPlayTrack = { track, tracks ->
                        viewModel.playTrack(
                            track = track,
                            queue = tracks,
                            playlistId = playlist?.id?.value?.toLongOrNull(),
                        )
                    },
                    onPlayAll = { tracks, shuffle ->
                        viewModel.playAll(
                            tracks = tracks,
                            shuffle = shuffle,
                            playlistId = playlist?.id?.value?.toLongOrNull(),
                        )
                    },
                    onBack = { libraryNavController.popBackStack() },
                )
            }
            composable(
                route = LibraryRoutes.AlbumDetailPattern,
                arguments = detailArguments(),
                enterTransition = { fadeIn(MeloXMotion.enterEffects(160)) },
                exitTransition = { ExitTransition.None },
                popEnterTransition = { EnterTransition.None },
                popExitTransition = { fadeOut(MeloXMotion.exitEffects(220)) },
            ) { entry ->
                val album = state.albums.findByRoute(entry.arguments?.routeIdentity())
                LibraryDetailRoute(
                    kind = LibraryDetailKind.Album,
                    playlist = null,
                    album = album,
                    artist = null,
                    state = state,
                    detail = detail,
                    playback = playback,
                    onLoadPlaylist = viewModel::loadPlaylistDetail,
                    onLoadAlbum = viewModel::loadAlbumDetail,
                    onLoadArtist = viewModel::loadArtistDetail,
                    onPlayTrack = { track, tracks ->
                        viewModel.playTrack(track = track, queue = tracks)
                    },
                    onPlayAll = { tracks, shuffle ->
                        viewModel.playAll(tracks = tracks, shuffle = shuffle)
                    },
                    onBack = { libraryNavController.popBackStack() },
                )
            }
            composable(
                route = LibraryRoutes.ArtistDetailPattern,
                arguments = detailArguments(),
                enterTransition = { fadeIn(MeloXMotion.enterEffects(160)) },
                exitTransition = { ExitTransition.None },
                popEnterTransition = { EnterTransition.None },
                popExitTransition = { fadeOut(MeloXMotion.exitEffects(220)) },
            ) { entry ->
                val artist = state.artists.findByRoute(entry.arguments?.routeIdentity())
                LibraryDetailRoute(
                    kind = LibraryDetailKind.Artist,
                    playlist = null,
                    album = null,
                    artist = artist,
                    state = state,
                    detail = detail,
                    playback = playback,
                    onLoadPlaylist = viewModel::loadPlaylistDetail,
                    onLoadAlbum = viewModel::loadAlbumDetail,
                    onLoadArtist = viewModel::loadArtistDetail,
                    onPlayTrack = { track, tracks ->
                        viewModel.playTrack(track = track, queue = tracks)
                    },
                    onPlayAll = { tracks, shuffle ->
                        viewModel.playAll(tracks = tracks, shuffle = shuffle)
                    },
                    onBack = { libraryNavController.popBackStack() },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LibraryPageContent(
    page: LibraryPage,
    state: LibraryUiState,
    playback: PlaybackDockUiState,
    onSelectPage: (LibraryPage) -> Unit,
    onRefresh: () -> Unit,
    onRefreshCloud: () -> Unit,
    onRefreshPodcasts: () -> Unit,
    onPlayTrack: (MusicTrack, List<MusicTrack>) -> Unit,
    onPlayCloudTrack: (MusicTrack, List<MusicTrack>) -> Unit,
    onPlayAll: (List<MusicTrack>, Boolean) -> Unit,
    onPlayCloudAll: (List<MusicTrack>, Boolean) -> Unit,
    onOpenPlaylist: (MusicPlaylistSummary) -> Unit,
    onOpenAlbum: (MusicAlbumSummary) -> Unit,
    onOpenArtist: (MusicArtistSummary) -> Unit,
) {
    var query by rememberSaveable(page.routeSegment, state.sourceId) { mutableStateOf("") }
    val listState = rememberLazyListState()
    val pullState = rememberPullToRefreshState()
    val dockClearance = LocalMeloXFloatingDockClearance.current
    val normalizedQuery = query.trim()

    val sourceTracks = page.tracksFrom(state)
    val sourcePlaylists = if (page == LibraryPage.Playlists) state.playlists else emptyList()
    val sourceAlbums = if (page == LibraryPage.Albums) state.albums else emptyList()
    val sourceArtists = if (page == LibraryPage.Artists) state.artists else emptyList()
    val visibleTracks = remember(sourceTracks, normalizedQuery) {
        sourceTracks.filter { track ->
            normalizedQuery.isBlank() ||
                track.title.contains(normalizedQuery, ignoreCase = true) ||
                track.artistText.contains(normalizedQuery, ignoreCase = true) ||
                track.album?.name.orEmpty().contains(normalizedQuery, ignoreCase = true)
        }
    }
    val visiblePlaylists = remember(sourcePlaylists, normalizedQuery) {
        sourcePlaylists.filter { playlist ->
            normalizedQuery.isBlank() ||
                playlist.title.contains(normalizedQuery, ignoreCase = true) ||
                playlist.creatorName.orEmpty().contains(normalizedQuery, ignoreCase = true)
        }
    }
    val visibleAlbums = remember(sourceAlbums, normalizedQuery) {
        sourceAlbums.filter { album ->
            normalizedQuery.isBlank() ||
                album.title.contains(normalizedQuery, ignoreCase = true) ||
                album.artists.any { it.name.contains(normalizedQuery, ignoreCase = true) }
        }
    }
    val visibleArtists = remember(sourceArtists, normalizedQuery) {
        sourceArtists.filter { artist ->
            normalizedQuery.isBlank() ||
                artist.name.contains(normalizedQuery, ignoreCase = true) ||
                artist.description.orEmpty().contains(normalizedQuery, ignoreCase = true)
        }
    }
    val rawCount = sourceTracks.size + sourcePlaylists.size + sourceAlbums.size + sourceArtists.size
    val visibleCount = visibleTracks.size +
        visiblePlaylists.size +
        visibleAlbums.size +
        visibleArtists.size
    val signedOutNetease = state.sourceId == MusicSource.Netease.storageValue && !state.isLoggedIn
    val refreshing = when (page) {
        LibraryPage.Cloud -> state.isCloudRefreshing
        LibraryPage.Podcasts -> state.isPodcastsRefreshing
        else -> state.isLoading
    }

    LaunchedEffect(page, state.sourceId) {
        when (page) {
            LibraryPage.Cloud -> onRefreshCloud()
            LibraryPage.Podcasts -> onRefreshPodcasts()
            else -> Unit
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        PullToRefreshBox(
            modifier = Modifier
                .widthIn(max = 1040.dp)
                .fillMaxSize(),
            isRefreshing = refreshing,
            onRefresh = when (page) {
                LibraryPage.Cloud -> onRefreshCloud
                LibraryPage.Podcasts -> onRefreshPodcasts
                else -> onRefresh
            },
            state = pullState,
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = pullState,
                    isRefreshing = refreshing,
                    modifier = Modifier.align(Alignment.TopCenter),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            },
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    top = 16.dp,
                    end = 20.dp,
                    bottom = 16.dp + dockClearance,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "page_title") {
                    MeloXFloatingPageTitle(
                        title = stringResource(page.titleRes),
                    )
                }
                item(key = "library_tabs") {
                    LibraryTabs(
                        pages = state.availablePages,
                        selectedPage = page,
                        onSelectPage = onSelectPage,
                    )
                }
                if (page.supportsLibrarySearch) {
                    item(key = "library_search") {
                        LibrarySearchField(
                            query = query,
                            onQueryChange = { query = it },
                        )
                    }
                }
                state.error?.let { error ->
                    item(key = "library_error") {
                        LibraryErrorCard(
                            error = error,
                            onRetry = onRefresh,
                        )
                    }
                }
                if (visibleTracks.isNotEmpty() && page.usesTrackList) {
                    item(key = "library_play_all") {
                        LibraryPlayActions(
                            onPlayAll = {
                                if (page == LibraryPage.Cloud) {
                                    onPlayCloudAll(visibleTracks, false)
                                } else {
                                    onPlayAll(visibleTracks, false)
                                }
                            },
                            onShuffle = {
                                if (page == LibraryPage.Cloud) {
                                    onPlayCloudAll(visibleTracks, true)
                                } else {
                                    onPlayAll(visibleTracks, true)
                                }
                            },
                        )
                    }
                }

                when {
                    state.isLoading && rawCount == 0 -> item(key = "library_loading") {
                        LibraryLoadingCard()
                    }

                    state.error != null && rawCount == 0 -> Unit

                    rawCount == 0 -> item(key = "library_empty") {
                        LibraryEmptyState(
                            page = page,
                            sourceName = state.sourceName,
                            signedOutNetease = signedOutNetease,
                        )
                    }

                    visibleCount == 0 -> item(key = "library_no_search_results") {
                        LibraryStatusCard(
                            icon = Icons.Rounded.Search,
                            title = stringResource(R.string.library_no_search_results),
                        )
                    }

                    else -> when (page) {
                        LibraryPage.Playlists -> items(
                            items = visiblePlaylists,
                            key = { playlist -> playlist.id.stableKey() },
                        ) { playlist ->
                            LibraryCollectionRow(
                                title = playlist.title,
                                subtitle = playlist.creatorName
                                    .orEmpty()
                                    .ifBlank {
                                        stringResource(
                                            R.string.library_track_count,
                                            playlist.trackCount ?: 0,
                                        )
                                    },
                                artworkUrl = playlist.artworkUrl,
                                fallbackIcon = Icons.AutoMirrored.Rounded.QueueMusic,
                                shape = MaterialTheme.shapes.large,
                                onClick = { onOpenPlaylist(playlist) },
                            )
                        }

                        LibraryPage.Albums -> items(
                            items = visibleAlbums,
                            key = { album -> album.id.stableKey() },
                        ) { album ->
                            LibraryCollectionRow(
                                title = album.title,
                                subtitle = album.artists
                                    .joinToString(" / ") { it.name }
                                    .ifBlank { stringResource(R.string.library_unknown_artist) },
                                artworkUrl = album.artworkUrl,
                                fallbackIcon = Icons.Rounded.Album,
                                shape = MaterialTheme.shapes.large,
                                onClick = { onOpenAlbum(album) },
                            )
                        }

                        LibraryPage.Artists -> items(
                            items = visibleArtists,
                            key = { artist -> artist.id.stableKey() },
                        ) { artist ->
                            LibraryCollectionRow(
                                title = artist.name,
                                subtitle = artist.description
                                    .orEmpty()
                                    .ifBlank {
                                        artist.songCount?.let {
                                            stringResource(R.string.library_track_count, it)
                                        }.orEmpty()
                                    },
                                artworkUrl = artist.artworkUrl,
                                fallbackIcon = Icons.Rounded.Person,
                                shape = CircleShape,
                                onClick = { onOpenArtist(artist) },
                            )
                        }

                        else -> items(
                            items = visibleTracks,
                            key = { track -> track.id.stableKey() },
                        ) { track ->
                            LibraryTrackRow(
                                track = track,
                                current = playback.isCurrent(track),
                                onClick = {
                                    if (page == LibraryPage.Cloud) {
                                        onPlayCloudTrack(track, visibleTracks)
                                    } else {
                                        onPlayTrack(track, visibleTracks)
                                    }
                                },
                            )
                        }
                    }
                }

            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LibraryTabs(
    pages: List<LibraryPage>,
    selectedPage: LibraryPage,
    onSelectPage: (LibraryPage) -> Unit,
) {
    if (pages.size <= 1) return
    val selectedIndex = pages.indexOf(selectedPage).coerceAtLeast(0)
    MeloXSecondaryScrollableTabs(
        labels = pages.map { stringResource(it.titleRes) },
        selectedIndex = selectedIndex,
        onSelected = { index -> pages.getOrNull(index)?.let(onSelectPage) },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun LibraryPlayActions(
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TextButton(
            onClick = onPlayAll,
            modifier = Modifier.weight(1f),
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
            )
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.library_play_all))
        }
        TextButton(
            onClick = onShuffle,
            modifier = Modifier.weight(1f),
        ) {
            Icon(
                imageVector = Icons.Rounded.Shuffle,
                contentDescription = null,
            )
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.library_shuffle))
        }
    }
}

@Composable
internal fun LibrarySearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    @StringRes placeholderRes: Int = R.string.library_search_hint,
) {
    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text(stringResource(placeholderRes)) },
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
            )
        },
        trailingIcon = {
            if (query.isNotBlank()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.library_clear_search),
                    )
                }
            }
        },
        singleLine = true,
        shape = MaterialTheme.shapes.extraLarge,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            errorIndicatorColor = Color.Transparent,
        ),
    )
}

@Composable
private fun LibraryLoadingCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.padding(24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            CircularProgressIndicator(modifier = Modifier.size(28.dp))
            Text(
                text = stringResource(R.string.library_loading),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

@Composable
private fun LibraryErrorCard(
    error: String,
    onRetry: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.errorContainer,
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.library_error),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.78f),
                )
            }
            TextButton(onClick = onRetry) {
                Text(stringResource(R.string.library_retry))
            }
        }
    }
}

@Composable
private fun LibraryEmptyState(
    page: LibraryPage,
    sourceName: String,
    signedOutNetease: Boolean,
) {
    if (signedOutNetease && page != LibraryPage.Downloads) {
        LibraryStatusCard(
            icon = Icons.Rounded.LibraryMusic,
            title = stringResource(R.string.library_login_required),
            body = stringResource(R.string.library_login_body, sourceName),
        )
    } else {
        LibraryStatusCard(
            icon = page.icon,
            title = stringResource(page.emptyTextRes),
        )
    }
}

@Composable
private fun LibraryStatusCard(
    icon: ImageVector,
    title: String,
    body: String? = null,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.padding(22.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(12.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                if (!body.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun LibraryCollectionRow(
    title: String,
    subtitle: String,
    artworkUrl: String?,
    fallbackIcon: ImageVector,
    shape: androidx.compose.ui.graphics.Shape,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            LibraryArtwork(
                url = artworkUrl,
                fallbackIcon = fallbackIcon,
                modifier = Modifier.size(56.dp),
                shape = shape,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LibraryTrackRow(
    track: MusicTrack,
    current: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = if (current) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LibraryArtwork(
                url = track.artworkUrl,
                fallbackIcon = Icons.Rounded.MusicNote,
                modifier = Modifier.size(52.dp),
                shape = MaterialTheme.shapes.medium,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (current) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = listOfNotNull(
                        track.artistText.takeIf(String::isNotBlank),
                        track.album?.name?.takeIf(String::isNotBlank),
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            track.durationMs
                ?.takeIf { it > 0L }
                ?.let { duration ->
                    Text(
                        text = formatDuration(duration),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = stringResource(R.string.library_play_track, track.title),
                tint = if (current) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

@Composable
private fun LibraryArtwork(
    url: String?,
    fallbackIcon: ImageVector,
    modifier: Modifier,
    shape: androidx.compose.ui.graphics.Shape,
) {
    val container = MaterialTheme.colorScheme.surfaceContainerHighest
    if (url.isNullOrBlank()) {
        Box(
            modifier = modifier
                .clip(shape)
                .background(container),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = fallbackIcon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.62f),
            )
        }
    } else {
        AsyncImage(
            model = url,
            contentDescription = null,
            modifier = modifier
                .clip(shape)
                .background(container),
            contentScale = ContentScale.Crop,
        )
    }
}

private enum class LibraryDetailKind {
    Playlist,
    Album,
    Artist,
}

@Composable
private fun LibraryDetailRoute(
    kind: LibraryDetailKind,
    playlist: MusicPlaylistSummary?,
    album: MusicAlbumSummary?,
    artist: MusicArtistSummary?,
    state: LibraryUiState,
    detail: LibraryDetailUiState,
    playback: PlaybackDockUiState,
    onLoadPlaylist: (MusicPlaylistSummary) -> Unit,
    onLoadAlbum: (MusicAlbumSummary) -> Unit,
    onLoadArtist: (MusicArtistSummary) -> Unit,
    onPlayTrack: (MusicTrack, List<MusicTrack>) -> Unit,
    onPlayAll: (List<MusicTrack>, Boolean) -> Unit,
    onBack: () -> Unit,
) {
    val id = when (kind) {
        LibraryDetailKind.Playlist -> playlist?.id
        LibraryDetailKind.Album -> album?.id
        LibraryDetailKind.Artist -> artist?.id
    }

    LaunchedEffect(id) {
        when {
            playlist != null -> onLoadPlaylist(playlist)
            album != null -> onLoadAlbum(album)
            artist != null -> onLoadArtist(artist)
        }
    }

    if (id == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 1040.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    top = 16.dp,
                    end = 20.dp,
                    bottom = 16.dp + LocalMeloXFloatingDockClearance.current,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "missing_detail_back") {
                    LibraryDetailBackHeader(onBack = onBack)
                }
                item(key = "missing_detail") {
                    if (state.isLoading) {
                        LibraryLoadingCard()
                    } else {
                        LibraryStatusCard(
                            icon = Icons.Rounded.LibraryMusic,
                            title = stringResource(R.string.library_detail_not_found),
                        )
                    }
                }
            }
        }
        return
    }

    val expectedKey = "${kind.routeKey}:${id.stableKey()}"
    val activeDetail = detail.takeIf { it.key == expectedKey }
        ?: LibraryDetailUiState(key = expectedKey, isLoading = true)
    val title = when (kind) {
        LibraryDetailKind.Playlist -> playlist?.title
        LibraryDetailKind.Album -> album?.title
        LibraryDetailKind.Artist -> artist?.name
    }.orEmpty()
    val subtitle = when (kind) {
        LibraryDetailKind.Playlist -> playlist?.creatorName
            ?.takeIf(String::isNotBlank)
            ?.let { stringResource(R.string.library_playlist_creator, it) }
        LibraryDetailKind.Album -> album?.artists
            ?.joinToString(" / ") { it.name }
            ?.takeIf(String::isNotBlank)
        LibraryDetailKind.Artist -> artist?.songCount
            ?.let { stringResource(R.string.library_track_count, it) }
    }.orEmpty()
    val artworkUrl = when (kind) {
        LibraryDetailKind.Playlist -> playlist?.artworkUrl
        LibraryDetailKind.Album -> album?.artworkUrl
        LibraryDetailKind.Artist -> artist?.artworkUrl
    }
    val description = when (kind) {
        LibraryDetailKind.Playlist -> playlist?.description
        LibraryDetailKind.Album -> album?.releaseDate
        LibraryDetailKind.Artist -> artist?.description
    }?.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
    val tracks = activeDetail.tracks
    val isLoading = activeDetail.isLoading

    LibraryDetailContent(
        kind = kind,
        title = title,
        subtitle = subtitle,
        artworkUrl = artworkUrl,
        description = description,
        sourceName = id.sourceId.displayName,
        tracks = tracks,
        loading = isLoading,
        error = activeDetail.error,
        playback = playback,
        onPlayTrack = onPlayTrack,
        onPlayAll = onPlayAll,
        onRetry = {
            when {
                playlist != null -> onLoadPlaylist(playlist)
                album != null -> onLoadAlbum(album)
                artist != null -> onLoadArtist(artist)
            }
        },
        onBack = onBack,
    )
}

@Composable
private fun LibraryDetailContent(
    kind: LibraryDetailKind,
    title: String,
    subtitle: String,
    artworkUrl: String?,
    description: String?,
    sourceName: String,
    tracks: List<MusicTrack>,
    loading: Boolean,
    error: String?,
    playback: PlaybackDockUiState,
    onPlayTrack: (MusicTrack, List<MusicTrack>) -> Unit,
    onPlayAll: (List<MusicTrack>, Boolean) -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit,
) {
    var query by rememberSaveable(kind.routeKey, title) { mutableStateOf("") }
    val visibleTracks = remember(tracks, query) {
        if (kind == LibraryDetailKind.Playlist) {
            filterTracksForPlaylistSearch(tracks, query)
        } else {
            tracks
        }
    }
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 1040.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                top = 16.dp,
                end = 20.dp,
                bottom = 16.dp + LocalMeloXFloatingDockClearance.current,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "detail_header") {
                LibraryDetailHero(
                    kind = kind,
                    title = title,
                    subtitle = subtitle,
                    artworkUrl = artworkUrl,
                    description = description,
                    sourceName = sourceName,
                    trackCount = tracks.size,
                    enabled = tracks.isNotEmpty(),
                    onPlay = { onPlayAll(tracks, false) },
                    onShuffle = { onPlayAll(tracks, true) },
                    onBack = onBack,
                )
            }
            if (kind == LibraryDetailKind.Playlist) {
                item(key = "detail_search") {
                    LibrarySearchField(
                        query = query,
                        onQueryChange = { query = it },
                        placeholderRes = R.string.library_playlist_search_hint,
                    )
                }
            }
            if (error != null) {
                item(key = "detail_error") {
                    LibraryErrorCard(error = error, onRetry = onRetry)
                }
            }
            if (loading && tracks.isEmpty()) {
                item(key = "detail_loading") {
                    LibraryLoadingCard()
                }
            } else if (!loading && tracks.isEmpty() && error == null) {
                item(key = "detail_empty") {
                    LibraryStatusCard(
                        icon = kind.icon,
                        title = stringResource(R.string.library_detail_empty),
                    )
                }
            } else if (
                kind == LibraryDetailKind.Playlist &&
                visibleTracks.isEmpty()
            ) {
                item(key = "detail_search_empty") {
                    LibraryStatusCard(
                        icon = Icons.Rounded.Search,
                        title = stringResource(R.string.library_no_search_results),
                    )
                }
            } else {
                items(
                    items = visibleTracks,
                    key = { track -> track.id.stableKey() },
                ) { track ->
                    LibraryTrackRow(
                        track = track,
                        current = playback.isCurrent(track),
                        onClick = { onPlayTrack(track, tracks) },
                    )
                }
            }
        }
    }
}

@Composable
private fun LibraryDetailHero(
    kind: LibraryDetailKind,
    title: String,
    subtitle: String,
    artworkUrl: String?,
    description: String?,
    sourceName: String,
    trackCount: Int,
    enabled: Boolean,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onBack: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        tonalElevation = 3.dp,
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.library_back),
                    )
                }
                Spacer(Modifier.weight(1f))
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                ) {
                    Text(
                        text = sourceName,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LibraryArtwork(
                    url = artworkUrl,
                    fallbackIcon = kind.icon,
                    modifier = Modifier.size(132.dp),
                    shape = if (kind == LibraryDetailKind.Artist) {
                        CircleShape
                    } else {
                        MaterialTheme.shapes.large
                    },
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (subtitle.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (trackCount > 0) {
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = stringResource(R.string.library_track_count, trackCount),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.62f),
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.padding(top = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FilledTonalIconButton(
                    onClick = onPlay,
                    enabled = enabled,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.library_play_all),
                    )
                }
                FilledTonalIconButton(
                    onClick = onShuffle,
                    enabled = enabled,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = stringResource(R.string.library_shuffle),
                    )
                }
            }
            if (description != null) {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f),
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun LibraryDetailBackHeader(onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.library_back),
            )
        }
        Text(
            text = stringResource(R.string.nav_library),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

private fun detailArguments() = listOf(
    navArgument(SourceArgument) { type = NavType.StringType },
    navArgument(IdArgument) { type = NavType.StringType },
)

private data class RouteIdentity(
    val source: String,
    val id: String,
)

private fun android.os.Bundle?.routeIdentity(): RouteIdentity? {
    if (this == null) return null
    val source = getString(SourceArgument)?.takeIf(String::isNotBlank) ?: return null
    val id = getString(IdArgument)?.takeIf(String::isNotBlank) ?: return null
    return RouteIdentity(source = source, id = id)
}

private fun List<MusicPlaylistSummary>.findByRoute(identity: RouteIdentity?): MusicPlaylistSummary? =
    identity?.let { route ->
        firstOrNull {
            it.id.sourceId.value == route.source && it.id.value == route.id
        }
    }

private fun List<MusicAlbumSummary>.findByRoute(identity: RouteIdentity?): MusicAlbumSummary? =
    identity?.let { route ->
        firstOrNull {
            it.id.sourceId.value == route.source && it.id.value == route.id
        }
    }

private fun List<MusicArtistSummary>.findByRoute(identity: RouteIdentity?): MusicArtistSummary? =
    identity?.let { route ->
        firstOrNull {
            it.id.sourceId.value == route.source && it.id.value == route.id
        }
    }

private fun MusicResourceId.stableKey(): String = "${sourceId.value}:$value"

private fun PlaybackDockUiState.isCurrent(track: MusicTrack): Boolean =
    isActive && title == track.title && artist == track.artistText

private val LibraryPage.supportsLibrarySearch: Boolean
    get() = this == LibraryPage.Playlists ||
        this == LibraryPage.Albums ||
        this == LibraryPage.Artists ||
        this == LibraryPage.History

private val LibraryPage.usesTrackList: Boolean
    get() = this == LibraryPage.Podcasts ||
        this == LibraryPage.Cloud ||
        this == LibraryPage.History ||
        this == LibraryPage.Downloads

private val LibraryPage.icon: ImageVector
    get() = when (this) {
        LibraryPage.Playlists -> Icons.AutoMirrored.Rounded.QueueMusic
        LibraryPage.Albums -> Icons.Rounded.Album
        LibraryPage.Artists -> Icons.Rounded.Person
        LibraryPage.Podcasts -> Icons.Rounded.Headphones
        LibraryPage.Cloud -> Icons.Rounded.Cloud
        LibraryPage.History -> Icons.Rounded.History
        LibraryPage.Downloads -> Icons.Rounded.Download
    }

@get:StringRes
private val LibraryPage.emptyTextRes: Int
    get() = when (this) {
        LibraryPage.Playlists -> R.string.library_empty_playlists
        LibraryPage.Albums -> R.string.library_empty_albums
        LibraryPage.Artists -> R.string.library_empty_artists
        LibraryPage.Podcasts -> R.string.library_empty_podcasts
        LibraryPage.Cloud -> R.string.library_empty_cloud
        LibraryPage.History -> R.string.library_empty_history
        LibraryPage.Downloads -> R.string.library_empty_downloads
    }

private val LibraryDetailKind.icon: ImageVector
    get() = when (this) {
        LibraryDetailKind.Playlist -> Icons.AutoMirrored.Rounded.QueueMusic
        LibraryDetailKind.Album -> Icons.Rounded.Album
        LibraryDetailKind.Artist -> Icons.Rounded.Person
    }

private val LibraryDetailKind.routeKey: String
    get() = when (this) {
        LibraryDetailKind.Playlist -> "playlist"
        LibraryDetailKind.Album -> "album"
        LibraryDetailKind.Artist -> "artist"
    }

private fun LibraryPage.tracksFrom(state: LibraryUiState): List<MusicTrack> = when (this) {
    LibraryPage.Podcasts -> state.podcasts
    LibraryPage.Cloud -> state.cloudTracks
    LibraryPage.History -> state.history
    LibraryPage.Downloads -> state.downloads
    LibraryPage.Playlists,
    LibraryPage.Albums,
    LibraryPage.Artists,
    -> emptyList()
}

private fun formatDuration(milliseconds: Long): String {
    val seconds = milliseconds.coerceAtLeast(0L) / 1_000L
    return String.format(Locale.ROOT, "%d:%02d", seconds / 60L, seconds % 60L)
}

private fun String.isLibraryDetailRoute(): Boolean =
    this == LibraryRoutes.PlaylistDetailPattern ||
        this == LibraryRoutes.AlbumDetailPattern ||
        this == LibraryRoutes.ArtistDetailPattern
