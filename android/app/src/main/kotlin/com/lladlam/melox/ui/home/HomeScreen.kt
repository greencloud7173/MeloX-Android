package com.lladlam.melox.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.lladlam.melox.R
import com.lladlam.melox.core.music.model.MusicPlaylistSummary
import com.lladlam.melox.core.music.model.MusicTrack
import com.lladlam.melox.ui.navigation.LocalMeloXFloatingDockClearance

@Composable
fun HomeScreen(
    viewModel: HomeViewModel = viewModel(),
    onOpenAccount: (Long) -> Unit = {},
    onOpenLogin: () -> Unit = {},
    onOpenPlaylist: (MusicPlaylistSummary) -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HomeContent(
        state = state,
        onRefresh = viewModel::refresh,
        onPlayTrack = viewModel::playTrack,
        onPlayAll = viewModel::playAll,
        onOpenPlaylist = onOpenPlaylist,
        onOpenAccount = onOpenAccount,
        onOpenLogin = onOpenLogin,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeContent(
    state: HomeUiState,
    onRefresh: () -> Unit,
    onPlayTrack: (MusicTrack, List<MusicTrack>) -> Unit,
    onPlayAll: (List<MusicTrack>, Boolean) -> Unit,
    onOpenPlaylist: (MusicPlaylistSummary) -> Unit,
    onOpenAccount: (Long) -> Unit,
    onOpenLogin: () -> Unit,
) {
    val dockClearance = LocalMeloXFloatingDockClearance.current
    val pullToRefreshState = rememberPullToRefreshState()
    val listState = rememberLazyListState()
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        PullToRefreshBox(
            modifier = Modifier
                .widthIn(max = 1160.dp)
                .fillMaxWidth()
                .fillMaxSize(),
            isRefreshing = state.isRefreshing,
            onRefresh = onRefresh,
            state = pullToRefreshState,
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = pullToRefreshState,
                    isRefreshing = state.isRefreshing,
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
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                item(key = "page_title") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Text(
                                text = stringResource(R.string.nav_home),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        HomeAccountButton(
                            account = state.account,
                            onClick = {
                                val userId = state.account.userId
                                if (userId != null && userId > 0L) {
                                    onOpenAccount(userId)
                                } else {
                                    onOpenLogin()
                                }
                            },
                        )
                    }
                }

                if (state.isLoading) {
                    item(key = "home_loading") {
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
                                    text = stringResource(R.string.home_loading),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                        }
                    }
                }

                if (state.recommendations.isNotEmpty()) {
                    item(key = "recommended") {
                        TrackSection(
                            title = stringResource(R.string.home_recommended),
                            tracks = state.recommendations,
                            currentTitle = state.playback.title,
                            currentArtist = state.playback.artist,
                            onTrackClick = { track -> onPlayTrack(track, state.recommendations) },
                            onPlayAll = { onPlayAll(state.recommendations, false) },
                        )
                    }
                }

                if (state.playlists.isNotEmpty()) {
                    item(key = "playlists") {
                        PlaylistSection(
                            title = stringResource(R.string.home_playlists),
                            playlists = state.playlists,
                            showPlayCount = state.showPlaylistPlayCount,
                            onPlaylistClick = onOpenPlaylist,
                        )
                    }
                }

                if (state.dailyRecommendations.isNotEmpty()) {
                    item(key = "daily_recommendations") {
                        TrackSection(
                            title = stringResource(R.string.home_daily_recommendations),
                            tracks = state.dailyRecommendations,
                            currentTitle = state.playback.title,
                            currentArtist = state.playback.artist,
                            onTrackClick = { track -> onPlayTrack(track, state.dailyRecommendations) },
                            onPlayAll = { onPlayAll(state.dailyRecommendations, false) },
                        )
                    }
                }

                if (state.newReleases.isNotEmpty()) {
                    item(key = "new_releases") {
                        TrackSection(
                            title = stringResource(R.string.home_new_releases),
                            tracks = state.newReleases,
                            currentTitle = state.playback.title,
                            currentArtist = state.playback.artist,
                            onTrackClick = { track -> onPlayTrack(track, state.newReleases) },
                            onPlayAll = { onPlayAll(state.newReleases, false) },
                        )
                    }
                }

                if (state.trendingRecommendations.isNotEmpty()) {
                    item(key = "trending_recommendations") {
                        TrackSection(
                            title = stringResource(R.string.home_trending_recommendations),
                            tracks = state.trendingRecommendations,
                            currentTitle = state.playback.title,
                            currentArtist = state.playback.artist,
                            onTrackClick = {
                                track -> onPlayTrack(track, state.trendingRecommendations)
                            },
                            onPlayAll = { onPlayAll(state.trendingRecommendations, false) },
                        )
                    }
                }

                if (state.tailoredRecommendations.isNotEmpty()) {
                    item(key = "tailored_recommendations") {
                        TrackSection(
                            title = stringResource(R.string.home_tailored_recommendations),
                            tracks = state.tailoredRecommendations,
                            currentTitle = state.playback.title,
                            currentArtist = state.playback.artist,
                            onTrackClick = {
                                track -> onPlayTrack(track, state.tailoredRecommendations)
                            },
                            onPlayAll = { onPlayAll(state.tailoredRecommendations, false) },
                        )
                    }
                }

                if (state.chartPlaylists.isNotEmpty()) {
                    item(key = "chart_playlists") {
                        PlaylistSection(
                            title = stringResource(R.string.home_chart_playlists),
                            playlists = state.chartPlaylists,
                            showPlayCount = state.showPlaylistPlayCount,
                            onPlaylistClick = onOpenPlaylist,
                        )
                    }
                }

                if (state.radarPlaylists.isNotEmpty()) {
                    item(key = "radar_playlists") {
                        PlaylistSection(
                            title = stringResource(R.string.home_radar_playlists),
                            playlists = state.radarPlaylists,
                            showPlayCount = state.showPlaylistPlayCount,
                            onPlaylistClick = onOpenPlaylist,
                        )
                    }
                }

                if (state.personalPlaylists.isNotEmpty()) {
                    item(key = "personal_playlists") {
                        PlaylistSection(
                            title = stringResource(R.string.home_personal_playlists),
                            playlists = state.personalPlaylists,
                            showPlayCount = state.showPlaylistPlayCount,
                            onPlaylistClick = onOpenPlaylist,
                        )
                    }
                }

                if (state.regionalRecommendations.isNotEmpty()) {
                    item(key = "regional_recommendations") {
                        TrackSection(
                            title = stringResource(R.string.home_regional_recommendations),
                            tracks = state.regionalRecommendations,
                            currentTitle = state.playback.title,
                            currentArtist = state.playback.artist,
                            onTrackClick = {
                                track -> onPlayTrack(track, state.regionalRecommendations)
                            },
                            onPlayAll = { onPlayAll(state.regionalRecommendations, false) },
                        )
                    }
                }

                if (state.roamingRecommendations.isNotEmpty()) {
                    item(key = "roaming_recommendations") {
                        TrackSection(
                            title = stringResource(R.string.home_roaming_recommendations),
                            tracks = state.roamingRecommendations,
                            currentTitle = state.playback.title,
                            currentArtist = state.playback.artist,
                            onTrackClick = {
                                track -> onPlayTrack(track, state.roamingRecommendations)
                            },
                            onPlayAll = { onPlayAll(state.roamingRecommendations, false) },
                        )
                    }
                }

                if (state.similarRecommendations.isNotEmpty()) {
                    item(key = "similar_recommendations") {
                        TrackSection(
                            title = stringResource(R.string.home_similar_recommendations),
                            tracks = state.similarRecommendations,
                            currentTitle = state.playback.title,
                            currentArtist = state.playback.artist,
                            onTrackClick = {
                                track -> onPlayTrack(track, state.similarRecommendations)
                            },
                            onPlayAll = { onPlayAll(state.similarRecommendations, false) },
                        )
                    }
                }

                item(key = "recently_played") {
                    TrackSection(
                        title = stringResource(R.string.home_recent),
                        tracks = state.recentlyPlayed,
                        currentTitle = state.playback.title,
                        currentArtist = state.playback.artist,
                        emptyText = stringResource(R.string.home_empty_recent),
                        onTrackClick = { track -> onPlayTrack(track, state.recentlyPlayed) },
                        onPlayAll = { onPlayAll(state.recentlyPlayed, false) },
                    )
                }

                state.error?.let { error ->
                    item(key = "home_error") {
                        ErrorCard(error = error, onRetry = onRefresh)
                    }
                }

            }
        }
    }
}

@Composable
private fun TrackSection(
    title: String,
    tracks: List<MusicTrack>,
    currentTitle: String,
    currentArtist: String,
    onTrackClick: (MusicTrack) -> Unit,
    onPlayAll: () -> Unit,
    emptyText: String? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(
            title = title,
            actionLabel = if (tracks.isNotEmpty()) stringResource(R.string.home_play_all) else null,
            onAction = onPlayAll,
        )
        if (tracks.isEmpty()) {
            if (emptyText != null) EmptySection(emptyText)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                tracks.forEach { track ->
                    TrackListRow(
                        track = track,
                        playing = currentTitle == track.title && currentArtist == track.artistText,
                        onClick = { onTrackClick(track) },
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeAccountButton(
    account: HomeAccountState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.size(42.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        if (account.avatarUrl.isNullOrBlank()) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = stringResource(R.string.account_profile_title),
                    modifier = Modifier.size(23.dp),
                )
            }
        } else {
            AsyncImage(
                model = account.avatarUrl,
                contentDescription = account.nickname.ifBlank {
                    stringResource(R.string.account_profile_title)
                },
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape),
            )
        }
    }
}

@Composable
private fun PlaylistSection(
    title: String,
    playlists: List<MusicPlaylistSummary>,
    showPlayCount: Boolean,
    onPlaylistClick: (MusicPlaylistSummary) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(title = title)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(end = 20.dp),
        ) {
            items(playlists, key = { "${it.id.sourceId.value}:${it.id.value}" }) { playlist ->
                PlaylistCard(
                    playlist = playlist,
                    showPlayCount = showPlayCount,
                    onClick = { onPlaylistClick(playlist) },
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.weight(1f))
        if (actionLabel != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel)
                Spacer(Modifier.width(4.dp))
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun TrackListRow(
    track: MusicTrack,
    playing: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = if (playing) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
    ) {
        ListItem(
            headlineContent = {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            supportingContent = {
                Text(
                    text = track.artistText.ifBlank {
                        stringResource(R.string.home_unknown_artist)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingContent = {
                Artwork(
                    url = track.artworkUrl,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(MaterialTheme.shapes.medium),
                )
            },
            trailingContent = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (playing) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = stringResource(R.string.home_now_playing),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.home_play),
                        tint = if (playing) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            },
            colors = ListItemDefaults.colors(
                containerColor = if (playing) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
            ),
        )
    }
}

@Composable
private fun PlaylistCard(
    playlist: MusicPlaylistSummary,
    showPlayCount: Boolean,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .width(248.dp)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column {
            Box {
                Artwork(
                    url = playlist.artworkUrl,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(138.dp),
                )
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .size(40.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LibraryMusic,
                        contentDescription = stringResource(R.string.home_open_playlist),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = playlist.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = playlist.creatorName.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                playlist.trackCount?.let { count ->
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.home_track_count, count),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                playlist.playCount
                    ?.takeIf { showPlayCount && it > 0L }
                    ?.let { count ->
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = compactPlayCount(count),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
            }
        }
    }
}

@Composable
private fun EmptySection(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.LibraryMusic,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ErrorCard(error: String, onRetry: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
        ),
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.home_error),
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
                Text(stringResource(R.string.home_retry))
            }
        }
    }
}

@Composable
private fun Artwork(
    url: String?,
    modifier: Modifier = Modifier,
) {
    val placeholderModifier = modifier
        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
    if (url.isNullOrBlank()) {
        Box(placeholderModifier, contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.52f),
                modifier = Modifier.size(36.dp),
            )
        }
    } else {
        AsyncImage(
            model = url,
            contentDescription = null,
            modifier = placeholderModifier,
            contentScale = ContentScale.Crop,
        )
    }
}

private fun compactPlayCount(value: Long): String = when {
    value >= 100_000_000L -> String.format(java.util.Locale.ROOT, "%.1fB", value / 100_000_000.0)
    value >= 10_000L -> String.format(java.util.Locale.ROOT, "%.1fW", value / 10_000.0)
    else -> value.toString()
}

