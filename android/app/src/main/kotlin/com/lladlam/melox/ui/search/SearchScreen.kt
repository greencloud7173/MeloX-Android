package com.lladlam.melox.ui.search

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import coil3.compose.AsyncImage
import com.lladlam.melox.R
import com.lladlam.melox.core.music.model.MusicAlbumSummary
import com.lladlam.melox.core.music.model.MusicArtistSummary
import com.lladlam.melox.core.music.model.MusicPlaylistSummary
import com.lladlam.melox.core.music.model.MusicResourceId
import com.lladlam.melox.core.music.model.MusicTrack
import com.lladlam.melox.core.network.MeloXSearchKind
import com.lladlam.melox.core.network.MeloXSearchMediaItem
import com.lladlam.melox.playback.PlaybackTrackIdentity
import com.lladlam.melox.ui.navigation.LocalMeloXFloatingDockClearance
import com.lladlam.melox.ui.navigation.MeloXFloatingPageTitle
import com.lladlam.melox.ui.navigation.MeloXSecondaryScrollableTabs
import com.lladlam.melox.ui.playback.PlaybackDockUiState
import java.util.Locale

@Composable
fun SearchScreen(
    playback: PlaybackDockUiState,
    viewModel: SearchViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val searchNavController = rememberNavController()
    val startDestination = SearchRoutes.page(state.selectedRoute)

    key(state.sourceId) {
        NavHost(
            navController = searchNavController,
            startDestination = startDestination,
            modifier = Modifier.fillMaxSize(),
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None },
        ) {
            SearchRoute.entries.forEach { route ->
                composable(SearchRoutes.page(route)) {
                    SearchPageContent(
                        route = route,
                        state = state,
                        playback = playback,
                        onSelectRoute = { selected ->
                            if (selected != route) {
                                viewModel.selectRoute(selected)
                                searchNavController.navigate(SearchRoutes.page(selected)) {
                                    popUpTo(startDestination) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        onQueryChange = viewModel::updateQuery,
                        onSubmit = viewModel::submitSearch,
                        onRefresh = viewModel::refresh,
                        onHistoryClick = viewModel::useHistory,
                        onDeleteHistory = viewModel::deleteHistory,
                        onClearHistory = viewModel::clearHistory,
                        onPlayTrack = viewModel::playTrack,
                        onPlayPlaylist = viewModel::playPlaylist,
                        onPlayAlbum = viewModel::playAlbum,
                        onPlayArtist = viewModel::playArtist,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchPageContent(
    route: SearchRoute,
    state: SearchUiState,
    playback: PlaybackDockUiState,
    onSelectRoute: (SearchRoute) -> Unit,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onRefresh: () -> Unit,
    onHistoryClick: (String) -> Unit,
    onDeleteHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    onPlayTrack: (MusicTrack, List<MusicTrack>) -> Unit,
    onPlayPlaylist: (MusicPlaylistSummary) -> Unit,
    onPlayAlbum: (MusicAlbumSummary) -> Unit,
    onPlayArtist: (MusicArtistSummary) -> Unit,
) {
    val listState = rememberLazyListState()
    val pullState = rememberPullToRefreshState()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val dockClearance = LocalMeloXFloatingDockClearance.current
    val query = state.query.trim()
    val hasResults = state.tracks.isNotEmpty() ||
        state.playlists.isNotEmpty() ||
        state.albums.isNotEmpty() ||
        state.artists.isNotEmpty() ||
        state.media.isNotEmpty()
    val submit: () -> Unit = {
        onSubmit()
        focusManager.clearFocus()
        keyboardController?.hide()
        Unit
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        PullToRefreshBox(
            modifier = Modifier
                .widthIn(max = 1040.dp)
                .fillMaxSize(),
            isRefreshing = query.isNotBlank() && state.isLoading,
            onRefresh = onRefresh,
            state = pullState,
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = pullState,
                    isRefreshing = query.isNotBlank() && state.isLoading,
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
                item(key = "search_page_title") {
                    MeloXFloatingPageTitle(
                        title = stringResource(R.string.nav_search),
                    )
                }
                if (state.availableRoutes.size > 1) {
                    item(key = "search_routes") {
                        SearchRouteTabs(
                            routes = state.availableRoutes,
                            selectedRoute = route,
                            onSelectRoute = onSelectRoute,
                        )
                    }
                }
                item(key = "search_field") {
                    SearchField(
                        query = state.query,
                        onQueryChange = onQueryChange,
                        onSubmit = submit,
                    )
                }

                if (query.isBlank()) {
                    item(key = "search_history_header") {
                        SearchHistoryHeader(
                            hasHistory = state.history.isNotEmpty(),
                            onClearHistory = onClearHistory,
                        )
                    }
                    if (state.history.isEmpty()) {
                        item(key = "search_history_empty") {
                            SearchStatusCard(
                                icon = Icons.Rounded.History,
                                title = stringResource(R.string.search_history_empty_title),
                                body = stringResource(R.string.search_history_empty_body),
                            )
                        }
                        item(key = "search_prompt") {
                            SearchStatusCard(
                                icon = Icons.Rounded.Search,
                                title = stringResource(R.string.search_prompt_title),
                                body = stringResource(R.string.search_prompt_body),
                            )
                        }
                    } else {
                        items(
                            items = state.history,
                            key = { "search_history_${it.id ?: it.query.lowercase()}" },
                        ) { item ->
                            SearchHistoryRow(
                                item = item,
                                onClick = { onHistoryClick(item.query) },
                                onDelete = { onDeleteHistory(item.query) },
                            )
                        }
                    }
                    return@LazyColumn
                }

                state.error?.let { error ->
                    item(key = "search_error") {
                        SearchErrorCard(
                            error = error,
                            onRetry = onRefresh,
                        )
                    }
                }
                if (state.isLoading || !state.hasSearched) {
                    item(key = "search_loading") {
                        SearchLoadingCard()
                    }
                } else if (!hasResults && state.error == null) {
                    item(key = "search_no_results") {
                        SearchStatusCard(
                            icon = Icons.Rounded.Search,
                            title = stringResource(R.string.search_no_results),
                            body = stringResource(R.string.search_no_results_body),
                        )
                    }
                } else {
                    when (route) {
                        SearchRoute.Songs -> items(
                            items = state.tracks,
                            key = { track -> track.id.stableKey() },
                        ) { track ->
                            SearchTrackRow(
                                track = track,
                                current = playback.isCurrentTrack(track),
                                onClick = { onPlayTrack(track, state.tracks) },
                            )
                        }

                        SearchRoute.Playlists -> items(
                            items = state.playlists,
                            key = { playlist -> playlist.id.stableKey() },
                        ) { playlist ->
                            SearchCollectionRow(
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
                                onClick = { onPlayPlaylist(playlist) },
                            )
                        }

                        SearchRoute.Albums -> items(
                            items = state.albums,
                            key = { album -> album.id.stableKey() },
                        ) { album ->
                            SearchCollectionRow(
                                title = album.title,
                                subtitle = album.artists
                                    .joinToString(" / ") { it.name }
                                    .ifBlank { stringResource(R.string.library_unknown_artist) },
                                artworkUrl = album.artworkUrl,
                                fallbackIcon = Icons.Rounded.Album,
                                shape = MaterialTheme.shapes.large,
                                onClick = { onPlayAlbum(album) },
                            )
                        }

                        SearchRoute.Artists -> items(
                            items = state.artists,
                            key = { artist -> artist.id.stableKey() },
                        ) { artist ->
                            SearchCollectionRow(
                                title = artist.name,
                                subtitle = artist.description
                                    .orEmpty()
                                    .ifBlank { stringResource(R.string.search_page_artists) },
                                artworkUrl = artist.artworkUrl,
                                fallbackIcon = Icons.Rounded.Person,
                                shape = CircleShape,
                                onClick = { onPlayArtist(artist) },
                            )
                        }

                        SearchRoute.Podcasts,
                        SearchRoute.Users,
                        -> items(
                            items = state.media,
                            key = { item -> "${item.kind.name}:${item.id}" },
                        ) { item ->
                            SearchMediaRow(item = item)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchRouteTabs(
    routes: List<SearchRoute>,
    selectedRoute: SearchRoute,
    onSelectRoute: (SearchRoute) -> Unit,
) {
    val selectedIndex = routes.indexOf(selectedRoute).coerceAtLeast(0)
    MeloXSecondaryScrollableTabs(
        labels = routes.map { stringResource(it.titleRes) },
        selectedIndex = selectedIndex,
        onSelected = { index -> routes.getOrNull(index)?.let(onSelectRoute) },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
) {
    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text(stringResource(R.string.search_hint)) },
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = stringResource(R.string.search_submit),
            )
        },
        trailingIcon = {
            if (query.isNotBlank()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.search_clear_query),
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
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
    )
}

@Composable
private fun SearchHistoryHeader(
    hasHistory: Boolean,
    onClearHistory: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.search_recent),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        if (hasHistory) {
            TextButton(onClick = onClearHistory) {
                Text(stringResource(R.string.search_clear_history))
            }
        }
    }
}

@Composable
private fun SearchHistoryRow(
    item: SearchHistoryItem,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        ListItem(
            headlineContent = {
                Text(
                    text = item.query,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingContent = {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            trailingContent = {
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.search_delete_history),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            colors = androidx.compose.material3.ListItemDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
        )
    }
}

@Composable
private fun SearchTrackRow(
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
            SearchArtwork(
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
                contentDescription = stringResource(R.string.search_play_result, track.title),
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
private fun SearchCollectionRow(
    title: String,
    subtitle: String,
    artworkUrl: String?,
    fallbackIcon: ImageVector,
    shape: Shape,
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
            SearchArtwork(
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
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = stringResource(R.string.search_play_result, title),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun SearchMediaRow(item: MeloXSearchMediaItem) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SearchArtwork(
                url = item.artworkUrl,
                fallbackIcon = if (item.kind == MeloXSearchKind.Users) {
                    Icons.Rounded.Person
                } else {
                    Icons.Rounded.Headphones
                },
                modifier = Modifier.size(56.dp),
                shape = if (item.kind == MeloXSearchKind.Users) {
                    CircleShape
                } else {
                    MaterialTheme.shapes.large
                },
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.subtitle.ifBlank {
                        stringResource(
                            if (item.kind == MeloXSearchKind.Users) {
                                R.string.search_user_result
                            } else {
                                R.string.search_podcast_result
                            },
                        )
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SearchLoadingCard() {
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
                text = stringResource(R.string.search_loading),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

@Composable
private fun SearchErrorCard(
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
                    text = stringResource(R.string.search_error),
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
                Text(stringResource(R.string.search_retry))
            }
        }
    }
}

@Composable
private fun SearchStatusCard(
    icon: ImageVector,
    title: String,
    body: String,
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

@Composable
private fun SearchArtwork(
    url: String?,
    fallbackIcon: ImageVector,
    modifier: Modifier,
    shape: Shape,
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

private fun MusicResourceId.stableKey(): String = "${sourceId.value}:$value"

internal fun PlaybackDockUiState.isCurrentTrack(track: MusicTrack): Boolean {
    if (!isActive) return false
    val currentId = currentTrack?.id ?: mediaId?.let(PlaybackTrackIdentity::decode)
    return currentId == track.id
}

private fun formatDuration(milliseconds: Long): String {
    val seconds = milliseconds.coerceAtLeast(0L) / 1_000L
    return String.format(Locale.ROOT, "%d:%02d", seconds / 60L, seconds % 60L)
}
