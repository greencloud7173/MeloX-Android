package com.lladlam.melox.ui.player

import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.lladlam.melox.R
import com.lladlam.melox.core.lyrics.LyricLine
import com.lladlam.melox.core.lyrics.LyricsDocument
import com.lladlam.melox.core.settings.MeloXSettingsRuntime
import com.lladlam.melox.ui.navigation.MeloXMotion
import com.lladlam.melox.ui.playback.PlaybackDockUiState
import com.lladlam.melox.ui.playback.PlaybackOrderMode
import com.lladlam.melox.ui.theme.MeloXDisplayPreferences
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.util.Locale

private enum class PlayerMode {
    Cover,
    Lyrics,
}

@Composable
fun MeloXPlayerScreen(
    playback: PlaybackDockUiState,
    onBack: () -> Unit,
    onTogglePlayback: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onCyclePlaybackOrder: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    lyricsViewModel: PlayerLyricsViewModel = viewModel(),
    actionsViewModel: PlayerActionsViewModel = viewModel(),
) {
    val lyricsState by lyricsViewModel.uiState.collectAsStateWithLifecycle()
    val actionsState by actionsViewModel.uiState.collectAsStateWithLifecycle()
    var modeName by rememberSaveable { mutableStateOf(PlayerMode.Cover.name) }
    var actionsOpen by rememberSaveable { mutableStateOf(false) }
    val mode = runCatching { PlayerMode.valueOf(modeName) }.getOrDefault(PlayerMode.Cover)
    val track = playback.currentTrack

    LaunchedEffect(
        playback.mediaId,
        playback.title,
        playback.artist,
        playback.album,
        playback.artworkUrl,
        playback.durationMs,
    ) {
        lyricsViewModel.load(
            mediaId = playback.mediaId,
            title = playback.title,
            artist = playback.artist,
            album = playback.album,
            artworkUrl = playback.artworkUrl,
            durationMs = playback.durationMs,
        )
    }
    LaunchedEffect(track?.id) { actionsViewModel.refresh(track) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.background,
                    ),
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            PlayerTopBar(
                playback = playback,
                onBack = onBack,
                isFavorite = actionsState.isFavorite,
                favoriteResolved = actionsState.favoriteResolved,
                favoriteEnabled = track != null &&
                    actionsState.favoriteResolved &&
                    !actionsState.isBusy,
                onToggleFavorite = { track?.let(actionsViewModel::toggleFavorite) },
                onCyclePlaybackOrder = onCyclePlaybackOrder,
                onOpenActions = { actionsOpen = true },
            )
            AnimatedContent(
                targetState = mode,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                transitionSpec = {
                    fadeIn(MeloXMotion.enterEffects(170)) togetherWith
                        fadeOut(MeloXMotion.exitEffects(115))
                },
                label = "playerMode",
            ) { activeMode ->
                when (activeMode) {
                    PlayerMode.Cover -> PlayerCoverMode(
                        playback = playback,
                        onTogglePlayback = onTogglePlayback,
                        onPrevious = onPrevious,
                        onNext = onNext,
                        onSeek = onSeek,
                    )
                    PlayerMode.Lyrics -> PlayerLyricsMode(
                        playback = playback,
                        lyricsState = lyricsState,
                        onSeek = onSeek,
                    )
                }
            }
            PlayerModeSelector(
                selected = mode,
                onSelect = { modeName = it.name },
            )
        }
    }

    if (actionsOpen) {
        PlayerMoreActionsSheet(
            track = track,
            state = actionsState,
            onDismiss = { actionsOpen = false },
            onPlayNext = onPlayNext,
            onAddToQueue = onAddToQueue,
            onToggleDownload = actionsViewModel::toggleDownload,
            onLoadPlaylists = actionsViewModel::loadWritablePlaylists,
            onAddToPlaylist = actionsViewModel::addToPlaylist,
            onSetSleepTimer = actionsViewModel::setSleepTimer,
            onCancelSleepTimer = actionsViewModel::cancelSleepTimer,
            onClearMessage = actionsViewModel::clearMessage,
            onLoadComments = actionsViewModel::loadComments,
            onLoadMoreComments = actionsViewModel::loadMoreComments,
            onLoadCommentReplies = actionsViewModel::loadCommentReplies,
            onLoadMoreCommentReplies = actionsViewModel::loadMoreCommentReplies,
        )
    }
}

@Composable
private fun PlayerTopBar(
    playback: PlaybackDockUiState,
    onBack: () -> Unit,
    isFavorite: Boolean,
    favoriteResolved: Boolean,
    favoriteEnabled: Boolean,
    onToggleFavorite: () -> Unit,
    onCyclePlaybackOrder: () -> Unit,
    onOpenActions: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.settings_back),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.home_now_playing),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = playback.title.ifBlank {
                    stringResource(R.string.home_now_playing)
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(
            onClick = onToggleFavorite,
            enabled = favoriteEnabled,
        ) {
            if (favoriteResolved) {
                Icon(
                    imageVector = if (isFavorite) {
                        Icons.Rounded.Favorite
                    } else {
                        Icons.Rounded.FavoriteBorder
                    },
                    contentDescription = stringResource(
                        if (isFavorite) R.string.player_action_unlike else R.string.player_action_like,
                    ),
                    tint = if (isFavorite) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            } else {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        IconButton(onClick = onCyclePlaybackOrder) {
            val icon = when (playback.playbackOrder) {
                PlaybackOrderMode.Shuffle -> Icons.Rounded.Shuffle
                PlaybackOrderMode.RepeatAll -> Icons.Rounded.Repeat
                PlaybackOrderMode.RepeatOne -> Icons.Rounded.RepeatOne
            }
            val label = stringResource(
                when (playback.playbackOrder) {
                    PlaybackOrderMode.Shuffle -> R.string.player_order_shuffle
                    PlaybackOrderMode.RepeatAll -> R.string.player_order_repeat_all
                    PlaybackOrderMode.RepeatOne -> R.string.player_order_repeat_one
                },
            )
            Icon(
                imageVector = icon,
                contentDescription = label,
            )
        }
        IconButton(onClick = onOpenActions) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = stringResource(R.string.player_more_actions),
            )
        }
    }
}

@Composable
private fun PlayerCoverMode(
    playback: PlaybackDockUiState,
    onTogglePlayback: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
    ) {
        val artworkSize = minOf(maxWidth * 0.78f, maxHeight * 0.55f)
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                PlayerArtwork(
                    url = playback.artworkUrl,
                    animate = playback.isPlaying &&
                        MeloXDisplayPreferences.artworkMotionEnabled &&
                        !MeloXDisplayPreferences.reduceMotion,
                    modifier = Modifier
                        .size(artworkSize)
                        .clip(MaterialTheme.shapes.extraLarge),
                )
            }
            Text(
                text = playback.title.ifBlank {
                    stringResource(R.string.home_now_playing)
                },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = playback.artist.ifBlank {
                    stringResource(R.string.home_unknown_artist)
                },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (playback.album.isNotBlank()) {
                Text(
                    text = playback.album,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(16.dp))
            PlayerProgress(
                playback = playback,
                onSeek = onSeek,
            )
            Spacer(Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(26.dp),
            ) {
                IconButton(
                    onClick = onPrevious,
                    enabled = playback.hasPrevious,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = stringResource(R.string.home_previous),
                    )
                }
                FilledIconButton(
                    onClick = onTogglePlayback,
                    modifier = Modifier.size(72.dp),
                ) {
                    Icon(
                        imageVector = if (playback.isPlaying) {
                            Icons.Rounded.Pause
                        } else {
                            Icons.Rounded.PlayArrow
                        },
                        contentDescription = stringResource(
                            if (playback.isPlaying) R.string.home_pause else R.string.home_play,
                        ),
                        modifier = Modifier.size(34.dp),
                    )
                }
                IconButton(
                    onClick = onNext,
                    enabled = playback.hasNext,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = stringResource(R.string.home_next),
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun PlayerProgress(
    playback: PlaybackDockUiState,
    onSeek: (Long) -> Unit,
) {
    var dragging by remember { mutableStateOf(false) }
    var sliderPosition by remember { mutableFloatStateOf(0f) }
    val duration = playback.durationMs.coerceAtLeast(0L)
    val displayed = if (dragging) sliderPosition else playback.positionMs.toFloat()
    Slider(
        value = displayed.coerceIn(0f, duration.coerceAtLeast(1L).toFloat()),
        onValueChange = {
            dragging = true
            sliderPosition = it
        },
        onValueChangeFinished = {
            onSeek(sliderPosition.toLong())
            dragging = false
        },
        enabled = duration > 0L,
        valueRange = 0f..duration.coerceAtLeast(1L).toFloat(),
    )
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = formatTime(displayed.toLong()),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = formatTime(duration),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PlayerLyricsMode(
    playback: PlaybackDockUiState,
    lyricsState: PlayerLyricsUiState,
    onSeek: (Long) -> Unit,
) {
    val document = lyricsState.document
    val highlighted by rememberActiveLyricIndex(
        document = document,
        basePositionMs = playback.positionMs,
        isPlaying = playback.isPlaying,
    )
    val smoothPosition = rememberSmoothLyricPosition(
        basePositionMs = playback.positionMs,
        isPlaying = playback.isPlaying,
    )
    val listState = rememberLazyListState()
    LaunchedEffect(highlighted, document) {
        highlighted?.takeUnless { document.isUnsynchronized }?.let { activeIndex ->
            val target = (activeIndex - 2).coerceAtLeast(0)
            if (MeloXDisplayPreferences.reduceMotion) {
                listState.scrollToItem(target)
            } else {
                listState.animateScrollToItem(target)
            }
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
    ) {
        if (lyricsState.isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(12.dp))
                    Text(stringResource(R.string.player_lyrics_loading))
                }
            }
            return@Column
        }
        if (document.lines.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.Lyrics,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(40.dp),
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = lyricsState.error ?: stringResource(R.string.player_lyrics_empty),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            return@Column
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 56.dp, bottom = 80.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            itemsIndexed(document.lines) { index, line ->
                LyricLineItem(
                    line = line,
                    selected = index == highlighted,
                    synchronized = !document.isUnsynchronized,
                    smoothPositionMs = smoothPosition,
                    onClick = { onSeek(line.timeMs) },
                )
            }
        }
    }
}

@Composable
private fun LyricLineItem(
    line: LyricLine,
    selected: Boolean,
    synchronized: Boolean,
    smoothPositionMs: State<Long>,
    onClick: () -> Unit,
) {
    val focus by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = if (MeloXDisplayPreferences.reduceMotion) {
            tween(1)
        } else {
            spring(dampingRatio = 0.82f, stiffness = 420f)
        },
        label = "lyric-focus",
    )
    val selectedColor = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant
    val animatedPosition = if (selected && synchronized) smoothPositionMs.value else 0L
    val lyricText = if (selected && synchronized) {
        animatedLyricText(
            line = line,
            positionMs = animatedPosition,
            activeColor = selectedColor,
            pendingColor = inactiveColor.copy(alpha = 0.58f),
        )
    } else {
        androidx.compose.ui.text.AnnotatedString(line.text)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (synchronized) Modifier.clickable(onClick = onClick) else Modifier)
            .graphicsLayer {
                alpha = if (selected) 1f else 0.58f + focus * 0.12f
                val scale = 0.975f + focus * 0.045f
                scaleX = scale
                scaleY = scale
            }
            .padding(horizontal = 8.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = lyricText,
            style = if (selected) {
                MaterialTheme.typography.titleLarge
            } else {
                MaterialTheme.typography.titleMedium
            },
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) selectedColor else inactiveColor.copy(alpha = 0.66f),
            textAlign = TextAlign.Center,
        )
        if (MeloXSettingsRuntime.showLyricTranslation) {
            line.translation?.takeIf(String::isNotBlank)?.let { translation ->
                Text(
                    text = translation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = inactiveColor.copy(alpha = if (selected) 0.9f else 0.48f),
                    modifier = Modifier.graphicsLayer {
                        alpha = 0.72f + focus * 0.28f
                    },
                    textAlign = TextAlign.Center,
                )
            }
        }
        if (MeloXSettingsRuntime.showLyricRomanization) {
            line.romanization?.takeIf(String::isNotBlank)?.let { romanization ->
                Text(
                    text = romanization,
                    style = MaterialTheme.typography.bodySmall,
                    color = inactiveColor.copy(alpha = 0.54f),
                    modifier = Modifier.graphicsLayer {
                        alpha = 0.6f + focus * 0.4f
                    },
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun rememberActiveLyricIndex(
    document: LyricsDocument,
    basePositionMs: Long,
    isPlaying: Boolean,
): State<Int?> = produceState(
    initialValue = document.highlightedIndex(basePositionMs),
    document,
    basePositionMs,
    isPlaying,
) {
    var last = document.highlightedIndex(basePositionMs)
    value = last
    val anchor = SystemClock.elapsedRealtime()
    while (isActive) {
        val next = document.highlightedIndex(
            if (isPlaying) {
                basePositionMs + (SystemClock.elapsedRealtime() - anchor)
            } else {
                basePositionMs
            },
        )
        if (next != last) {
            last = next
            value = next
        }
        delay(if (isPlaying) 16L else 120L)
    }
}

@Composable
private fun rememberSmoothLyricPosition(
    basePositionMs: Long,
    isPlaying: Boolean,
): State<Long> = produceState(
    initialValue = basePositionMs,
    basePositionMs,
    isPlaying,
) {
    value = basePositionMs
    if (!isPlaying) return@produceState
    val anchor = withFrameNanos { it }
    while (isActive) {
        withFrameNanos { frameTime ->
            value = basePositionMs + (frameTime - anchor) / 1_000_000L
        }
    }
}

private fun animatedLyricText(
    line: LyricLine,
    positionMs: Long,
    activeColor: Color,
    pendingColor: Color,
): androidx.compose.ui.text.AnnotatedString {
    val syllables = line.syllables.takeIf { it.isNotEmpty() }
    if (syllables == null) {
        val duration = line.durationMs?.coerceAtLeast(1L) ?: 1L
        val progress = ((positionMs - line.timeMs).toFloat() / duration).coerceIn(0f, 1f)
        val split = (line.text.length * progress).roundToInt().coerceIn(0, line.text.length)
        return buildAnnotatedString {
            withStyle(SpanStyle(color = activeColor)) {
                append(line.text.take(split))
            }
            withStyle(SpanStyle(color = pendingColor)) {
                append(line.text.drop(split))
            }
        }
    }
    return buildAnnotatedString {
        syllables.forEach { syllable ->
            val active = positionMs >= syllable.startTimeMs
            withStyle(
                SpanStyle(color = if (active) activeColor else pendingColor),
            ) {
                append(syllable.text)
            }
        }
    }
}

@Composable
private fun PlayerModeSelector(
    selected: PlayerMode,
    onSelect: (PlayerMode) -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 10.dp),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 2.dp,
    ) {
        Row(modifier = Modifier.padding(4.dp)) {
            PlayerModeButton(
                selected = selected == PlayerMode.Cover,
                icon = Icons.Rounded.Album,
                label = stringResource(R.string.player_cover_mode),
                onClick = { onSelect(PlayerMode.Cover) },
            )
            PlayerModeButton(
                selected = selected == PlayerMode.Lyrics,
                icon = Icons.Rounded.Lyrics,
                label = stringResource(R.string.player_lyrics_mode),
                onClick = { onSelect(PlayerMode.Lyrics) },
            )
        }
    }
}

@Composable
private fun RowScope.PlayerModeButton(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.weight(1f),
        shape = MaterialTheme.shapes.large,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            Color.Transparent
        },
        contentColor = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
    ) {
        Row(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun PlayerArtwork(
    url: String?,
    animate: Boolean,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "cover-motion")
    val scale by transition.animateFloat(
        initialValue = 1f,
        targetValue = if (animate) 1.018f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(4_200),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "cover-scale",
    )
    Surface(
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        shadowElevation = 10.dp,
    ) {
        if (url.isNullOrBlank()) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(64.dp),
                )
            }
        } else {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

private fun formatTime(milliseconds: Long): String {
    val totalSeconds = milliseconds.coerceAtLeast(0L) / 1_000L
    return String.format(Locale.ROOT, "%d:%02d", totalSeconds / 60L, totalSeconds % 60L)
}
