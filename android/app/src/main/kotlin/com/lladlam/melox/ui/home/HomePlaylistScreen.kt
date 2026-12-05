package com.lladlam.melox.ui.home

import android.app.Application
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.lladlam.melox.R
import com.lladlam.melox.core.music.model.MusicPlaylistSummary
import com.lladlam.melox.core.music.model.MusicTrack
import com.lladlam.melox.ui.playback.MeloXQueuePlayback
import com.lladlam.melox.ui.library.loadPlaylistTracksForPresentation
import com.lladlam.melox.ui.library.LibrarySearchField
import com.lladlam.melox.ui.library.filterTracksForPlaylistSearch
import com.lladlam.melox.ui.navigation.LocalMeloXFloatingDockClearance
import com.lladlam.melox.ui.playback.PlaybackDockUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class HomePlaylistUiState(
    val tracks: List<MusicTrack> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
)

class HomePlaylistViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val _uiState = MutableStateFlow(HomePlaylistUiState())
    val uiState = _uiState.asStateFlow()
    private var loadedKey: String? = null

    fun load(playlist: MusicPlaylistSummary) {
        val key = "${playlist.id.sourceId.value}:${playlist.id.value}"
        if (loadedKey == key && (_uiState.value.isLoading || _uiState.value.tracks.isNotEmpty())) {
            return
        }
        loadedKey = key
        viewModelScope.launch {
            _uiState.value = HomePlaylistUiState(isLoading = true)
            try {
                val tracks = loadPlaylistTracksForPresentation(appContext, playlist)
                _uiState.value = HomePlaylistUiState(tracks = tracks, isLoading = false)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                _uiState.value = HomePlaylistUiState(
                    isLoading = false,
                    error = error.message ?: error::class.java.simpleName,
                )
            }
        }
    }

    fun retry(playlist: MusicPlaylistSummary) {
        loadedKey = null
        load(playlist)
    }

    fun play(
        playlist: MusicPlaylistSummary,
        track: MusicTrack,
        tracks: List<MusicTrack>,
    ) {
        if (tracks.isEmpty()) return
        MeloXQueuePlayback.playQueue(
            context = appContext,
            tracks = tracks,
            selectedTrackId = track.id,
            playlistId = playlist.id.value.toLongOrNull(),
        )
    }

    fun playAll(
        playlist: MusicPlaylistSummary,
        tracks: List<MusicTrack>,
        shuffle: Boolean,
    ) {
        if (tracks.isNotEmpty()) {
            MeloXQueuePlayback.playAll(
                context = appContext,
                tracks = tracks,
                shuffle = shuffle,
                playlistId = playlist.id.value.toLongOrNull(),
            )
        }
    }
}

@Composable
fun HomePlaylistScreen(
    playlist: MusicPlaylistSummary,
    playback: PlaybackDockUiState,
    onBack: () -> Unit,
) {
    val key = "${playlist.id.sourceId.value}:${playlist.id.value}"
    val viewModel: HomePlaylistViewModel = viewModel(key = "home-playlist-$key")
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val dockClearance = LocalMeloXFloatingDockClearance.current
    var query by rememberSaveable(key) { mutableStateOf("") }
    val visibleTracks = remember(state.tracks, query) {
        filterTracksForPlaylistSearch(state.tracks, query)
    }
    LaunchedEffect(key) { viewModel.load(playlist) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 960.dp)
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = 20.dp,
                top = 12.dp,
                end = 20.dp,
                bottom = 28.dp + dockClearance,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header") {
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
                    Text(
                        text = playlist.title,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            item(key = "hero") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(20.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AsyncImage(
                            model = playlist.artworkUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(116.dp)
                                .clip(MaterialTheme.shapes.large),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            Text(
                                text = playlist.title,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                            playlist.creatorName?.takeIf(String::isNotBlank)?.let {
                                Text(
                                    text = it,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            val trackCount = playlist.trackCount
                                ?.takeIf { it > 0 }
                                ?: state.tracks.size.takeIf { it > 0 }
                            trackCount?.let {
                                Text(
                                    text = stringResource(R.string.library_track_count, it),
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }
            }
            item(key = "playlist_search") {
                LibrarySearchField(
                    query = query,
                    onQueryChange = { query = it },
                    placeholderRes = R.string.library_playlist_search_hint,
                )
            }
            item(key = "actions") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = { viewModel.playAll(playlist, state.tracks, false) },
                        modifier = Modifier.weight(1f),
                        enabled = state.tracks.isNotEmpty(),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.size(6.dp))
                        Text(stringResource(R.string.library_play_all))
                    }
                    FilledTonalButton(
                        onClick = { viewModel.playAll(playlist, state.tracks, true) },
                        modifier = Modifier.weight(1f),
                        enabled = state.tracks.isNotEmpty(),
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = null)
                        Spacer(Modifier.size(6.dp))
                        Text(stringResource(R.string.library_shuffle))
                    }
                }
            }
            if (state.isLoading) {
                item(key = "loading") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Row(
                            modifier = Modifier.padding(24.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            CircularProgressIndicator(Modifier.size(26.dp))
                            Text(stringResource(R.string.library_loading))
                        }
                    }
                }
            }
            state.error?.let { error ->
                item(key = "error") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.errorContainer,
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = error,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                            FilledTonalButton(onClick = { viewModel.retry(playlist) }) {
                                Text(stringResource(R.string.library_retry))
                            }
                        }
                    }
                }
            }
            if (!state.isLoading && state.error == null && state.tracks.isEmpty()) {
                item(key = "empty") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Text(
                            text = stringResource(R.string.library_detail_empty),
                            modifier = Modifier.padding(22.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (
                !state.isLoading &&
                state.error == null &&
                state.tracks.isNotEmpty() &&
                visibleTracks.isEmpty()
            ) {
                item(key = "search_empty") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Text(
                            text = stringResource(R.string.library_no_search_results),
                            modifier = Modifier.padding(22.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            itemsIndexed(
                items = visibleTracks,
                key = { _, track -> "${track.id.sourceId.value}:${track.id.value}" },
            ) { index, track ->
                val playing = playback.isActive &&
                    playback.title == track.title &&
                    playback.artist == track.artistText
                ListItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .clickable { viewModel.play(playlist, track, state.tracks) },
                    leadingContent = {
                        Text(
                            text = (index + 1).toString(),
                            modifier = Modifier.size(28.dp),
                            color = if (playing) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    },
                    headlineContent = {
                        Text(
                            text = track.title,
                            fontWeight = if (playing) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    supportingContent = {
                        Text(
                            text = track.artistText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    trailingContent = {
                        IconButton(
                            onClick = { viewModel.play(playlist, track, state.tracks) },
                        ) {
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
                )
            }
        }
    }
}
