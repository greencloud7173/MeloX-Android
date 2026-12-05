package com.lladlam.melox.ui.player

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.QueuePlayNext
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lladlam.melox.R
import com.lladlam.melox.core.music.model.MusicSource
import com.lladlam.melox.core.music.model.MusicTrack
import com.lladlam.melox.core.network.MeloXMusicComment
import coil3.compose.AsyncImage
import java.text.DateFormat
import java.util.Date
import java.util.Locale

private enum class PlayerActionsPage {
    Main,
    SleepTimer,
    Playlists,
    Comments,
    CommentReplies,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerMoreActionsSheet(
    track: MusicTrack?,
    state: PlayerActionsUiState,
    onDismiss: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onToggleDownload: (MusicTrack) -> Unit,
    onLoadPlaylists: (MusicTrack) -> Unit,
    onAddToPlaylist: (MusicTrack, com.lladlam.melox.core.music.model.MusicPlaylistSummary) -> Unit,
    onSetSleepTimer: (Int) -> Unit,
    onCancelSleepTimer: () -> Unit,
    onClearMessage: () -> Unit,
    onLoadComments: (MusicTrack?) -> Unit,
    onLoadMoreComments: (MusicTrack?) -> Unit,
    onLoadCommentReplies: (MusicTrack?, MeloXMusicComment) -> Unit,
    onLoadMoreCommentReplies: (MusicTrack?) -> Unit,
) {
    val context = LocalContext.current
    var page by rememberSaveable { mutableStateOf(PlayerActionsPage.Main.name) }
    var showInfo by rememberSaveable { mutableStateOf(false) }
    val activePage = runCatching { PlayerActionsPage.valueOf(page) }
        .getOrDefault(PlayerActionsPage.Main)

    LaunchedEffect(activePage, track?.id) {
        when {
            activePage == PlayerActionsPage.Playlists &&
                track != null &&
                !state.playlistsLoading -> onLoadPlaylists(track)
            activePage == PlayerActionsPage.Comments &&
                !state.commentsLoading -> onLoadComments(track)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 12.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (activePage != PlayerActionsPage.Main) {
                    IconButton(
                        onClick = {
                            page = if (activePage == PlayerActionsPage.CommentReplies) {
                                PlayerActionsPage.Comments.name
                            } else {
                                PlayerActionsPage.Main.name
                            }
                        },
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.player_playlists_back),
                        )
                    }
                }
                Text(
                    text = stringResource(
                        when (activePage) {
                            PlayerActionsPage.Main -> R.string.player_more_actions
                            PlayerActionsPage.SleepTimer -> R.string.player_sleep_timer_title
                            PlayerActionsPage.Playlists -> R.string.player_playlists_title
                            PlayerActionsPage.Comments -> R.string.player_comments_title
                            PlayerActionsPage.CommentReplies -> R.string.player_comments_replies
                        },
                    ),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.player_action_close),
                    )
                }
            }

            state.message?.let { message ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onClearMessage) {
                            Text(stringResource(R.string.player_action_close))
                        }
                    }
                }
            }

            when (activePage) {
                PlayerActionsPage.Main -> PlayerActionsMainPage(
                    track = track,
                    state = state,
                    onShowInfo = { showInfo = true },
                    onPlayNext = {
                        onPlayNext()
                        onDismiss()
                    },
                    onAddToQueue = {
                        onAddToQueue()
                        onDismiss()
                    },
                    onToggleDownload = onToggleDownload,
                    onOpenPlaylists = { page = PlayerActionsPage.Playlists.name },
                    onOpenComments = { page = PlayerActionsPage.Comments.name },
                    onOpenSleepTimer = { page = PlayerActionsPage.SleepTimer.name },
                    onShare = {
                        shareTrack(context, track)
                        onDismiss()
                    },
                )
                PlayerActionsPage.SleepTimer -> SleepTimerPage(
                    state = state,
                    onSetSleepTimer = {
                        onSetSleepTimer(it)
                        onDismiss()
                    },
                    onCancel = {
                        onCancelSleepTimer()
                        onDismiss()
                    },
                )
                PlayerActionsPage.Playlists -> PlaylistsPage(
                    track = track,
                    state = state,
                    onAddToPlaylist = { trackValue, playlist ->
                        onAddToPlaylist(trackValue, playlist)
                        page = PlayerActionsPage.Main.name
                    },
                )
                PlayerActionsPage.Comments -> CommentsPage(
                    track = track,
                    state = state,
                    onCommentClick = { comment ->
                        onLoadCommentReplies(track, comment)
                        page = PlayerActionsPage.CommentReplies.name
                    },
                    onLoadMore = { onLoadMoreComments(track) },
                )
                PlayerActionsPage.CommentReplies -> CommentRepliesPage(
                    state = state,
                    onLoadMore = { onLoadMoreCommentReplies(track) },
                )
            }
        }
    }

    if (showInfo) {
        SongInformationDialog(
            track = track,
            onDismiss = { showInfo = false },
        )
    }
}

@Composable
private fun PlayerActionsMainPage(
    track: MusicTrack?,
    state: PlayerActionsUiState,
    onShowInfo: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onToggleDownload: (MusicTrack) -> Unit,
    onOpenPlaylists: () -> Unit,
    onOpenComments: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onShare: () -> Unit,
) {
    LazyColumn {
        item {
            PlayerActionRow(
                icon = Icons.Rounded.Info,
                title = stringResource(R.string.player_action_song_info),
                enabled = track != null,
                onClick = onShowInfo,
            )
        }
        item {
            PlayerActionRow(
                icon = Icons.Rounded.Forum,
                title = stringResource(R.string.player_action_comments),
                enabled = track?.id?.sourceId?.builtIn == MusicSource.Netease,
                onClick = onOpenComments,
            )
        }
        item {
            PlayerActionRow(
                icon = Icons.Rounded.QueuePlayNext,
                title = stringResource(R.string.player_action_play_next),
                enabled = track != null,
                onClick = onPlayNext,
            )
        }
        item {
            PlayerActionRow(
                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                title = stringResource(R.string.player_action_add_queue),
                enabled = track != null,
                onClick = onAddToQueue,
            )
        }
        item {
            PlayerActionRow(
                icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                title = stringResource(R.string.player_action_add_playlist),
                enabled = track != null && !state.isBusy,
                onClick = onOpenPlaylists,
            )
        }
        item {
            PlayerActionRow(
                icon = if (state.isDownloaded) Icons.Rounded.DeleteOutline else Icons.Rounded.Download,
                title = stringResource(
                    when {
                        state.isDownloaded -> R.string.player_action_delete_download
                        state.isDownloading -> R.string.player_action_downloading
                        else -> R.string.player_action_download
                    },
                ),
                enabled = track != null && !state.isBusy && !state.isDownloading,
                onClick = { track?.let(onToggleDownload) },
            )
        }
        item {
            PlayerActionRow(
                icon = Icons.Rounded.Bedtime,
                title = stringResource(R.string.player_action_sleep_timer),
                subtitle = state.sleepTimerEndMs.takeIf { it > System.currentTimeMillis() }
                    ?.let {
                        stringResource(
                            R.string.player_sleep_active,
                            DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(it)),
                        )
                    },
                onClick = onOpenSleepTimer,
            )
        }
        item {
            PlayerActionRow(
                icon = Icons.Rounded.Share,
                title = stringResource(R.string.player_action_share),
                enabled = track != null,
                onClick = onShare,
            )
        }
    }
}

@Composable
private fun SleepTimerPage(
    state: PlayerActionsUiState,
    onSetSleepTimer: (Int) -> Unit,
    onCancel: () -> Unit,
) {
    LazyColumn {
        if (state.sleepTimerEndMs > System.currentTimeMillis()) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        text = stringResource(
                            R.string.player_sleep_active,
                            DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(state.sleepTimerEndMs)),
                        ),
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
            item {
                PlayerActionRow(
                    icon = Icons.Rounded.Close,
                    title = stringResource(R.string.player_sleep_cancel),
                    onClick = onCancel,
                )
            }
            item {
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            }
        }
        items(listOf(15, 30, 45, 60, 90)) { minutes ->
            PlayerActionRow(
                icon = Icons.Rounded.Bedtime,
                title = stringResource(R.string.player_sleep_minutes, minutes),
                onClick = { onSetSleepTimer(minutes) },
            )
        }
    }
}

@Composable
private fun PlaylistsPage(
    track: MusicTrack?,
    state: PlayerActionsUiState,
    onAddToPlaylist: (
        MusicTrack,
        com.lladlam.melox.core.music.model.MusicPlaylistSummary,
    ) -> Unit,
) {
    if (state.playlistsLoading) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            CircularProgressIndicator(modifier = Modifier.size(26.dp))
            Text(stringResource(R.string.player_playlists_loading))
        }
        return
    }
    if (state.writablePlaylists.isEmpty()) {
        Text(
            text = stringResource(R.string.player_playlists_empty),
            modifier = Modifier.padding(24.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    LazyColumn {
        items(
            items = state.writablePlaylists,
            key = { "${it.id.sourceId.value}:${it.id.value}" },
        ) { playlist ->
            PlayerActionRow(
                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                title = playlist.title,
                subtitle = playlist.trackCount
                    ?.let { stringResource(R.string.library_track_count, it) }
                    .orEmpty(),
                enabled = track != null && !state.isBusy,
                onClick = { track?.let { onAddToPlaylist(it, playlist) } },
            )
        }
    }
}

@Composable
private fun CommentsPage(
    track: MusicTrack?,
    state: PlayerActionsUiState,
    onCommentClick: (MeloXMusicComment) -> Unit,
    onLoadMore: () -> Unit,
) {
    if (state.commentsLoading) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            CircularProgressIndicator(modifier = Modifier.size(26.dp))
            Text(stringResource(R.string.player_comments_loading))
        }
        return
    }
    if (state.commentsTotal > 0) {
        Text(
            text = stringResource(R.string.player_comments_total, state.commentsTotal),
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    LazyColumn {
        if (state.hotComments.isNotEmpty()) {
            item(key = "comments_hot_header") {
                CommentSectionHeader(stringResource(R.string.player_comments_hot))
            }
            items(
                items = state.hotComments,
                key = { "hot_${it.id}" },
            ) { comment ->
                CommentRow(
                    comment = comment,
                    onClick = { onCommentClick(comment) },
                )
            }
        }
        if (state.comments.isNotEmpty()) {
            item(key = "comments_latest_header") {
                CommentSectionHeader(stringResource(R.string.player_comments_latest))
            }
            items(
                items = state.comments,
                key = { "comment_${it.id}" },
            ) { comment ->
                CommentRow(
                    comment = comment,
                    onClick = { onCommentClick(comment) },
                )
            }
        }
        if (state.hotComments.isEmpty() && state.comments.isEmpty()) {
            item(key = "comments_empty") {
                Text(
                    text = stringResource(R.string.player_comments_empty),
                    modifier = Modifier.padding(24.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else if (state.commentsHasMore) {
            item(key = "comments_more") {
                TextButton(
                    onClick = onLoadMore,
                    enabled = !state.commentsLoadingMore,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (state.commentsLoadingMore) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(stringResource(R.string.player_comments_load_more))
                }
            }
        }
    }
}

@Composable
private fun CommentRepliesPage(
    state: PlayerActionsUiState,
    onLoadMore: () -> Unit,
) {
    state.selectedComment?.let { parent ->
        CommentRow(
            comment = parent,
            selected = true,
            onClick = {},
        )
    }
    if (state.repliesLoading) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp))
            Text(stringResource(R.string.player_comments_replies_loading))
        }
        return
    }
    LazyColumn {
        if (state.replies.isEmpty()) {
            item(key = "replies_empty") {
                Text(
                    text = stringResource(R.string.player_comments_replies_empty),
                    modifier = Modifier.padding(24.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(
                items = state.replies,
                key = { "reply_${it.id}" },
            ) { reply ->
                CommentRow(
                    comment = reply,
                    onClick = {},
                )
            }
            if (state.repliesHasMore) {
                item(key = "replies_more") {
                    TextButton(
                        onClick = onLoadMore,
                        enabled = !state.repliesLoadingMore,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (state.repliesLoadingMore) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(stringResource(R.string.player_comments_replies_load_more))
                    }
                }
            }
        }
    }
}

@Composable
private fun CommentSectionHeader(title: String) {
    Text(
        text = title,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
private fun CommentRow(
    comment: MeloXMusicComment,
    selected: Boolean = false,
    onClick: () -> Unit,
) {
    val clickable = !selected && comment.replyCount > 0
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .then(if (clickable) Modifier.clickable(onClick = onClick) else Modifier),
        shape = MaterialTheme.shapes.large,
        color = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            CommentAvatar(comment)
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = comment.user,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    comment.timeText.takeIf(String::isNotBlank)?.let { time ->
                        Text(
                            text = time,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = comment.content,
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (comment.likedCount > 0L || comment.replyCount > 0) {
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (comment.likedCount > 0L) {
                            Text(
                                text = stringResource(
                                    R.string.player_comments_liked,
                                    comment.likedCount,
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (comment.replyCount > 0) {
                            Text(
                                text = "${stringResource(R.string.player_comments_replies)} · ${comment.replyCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CommentAvatar(comment: MeloXMusicComment) {
    if (comment.avatarUrl.isNullOrBlank()) {
        Surface(
            modifier = Modifier.size(40.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = comment.user.take(1).ifBlank { "?" },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    } else {
        AsyncImage(
            model = comment.avatarUrl,
            contentDescription = null,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape),
            contentScale = ContentScale.Crop,
        )
    }
}

@Composable
private fun PlayerActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    ListItem(
        headlineContent = {
            Text(
                text = title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        supportingContent = subtitle?.takeIf(String::isNotBlank)?.let {
            {
                Text(
                    text = it,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        leadingContent = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                },
            )
        },
        trailingContent = {
            if (enabled) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        colors = ListItemDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            disabledHeadlineColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
        ),
        modifier = Modifier.then(
            if (enabled) {
                Modifier.clickable(onClick = onClick)
            } else {
                Modifier
            },
        ),
    )
}

@Composable
private fun SongInformationDialog(
    track: MusicTrack?,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.player_song_info_title)) },
        text = {
            if (track == null) {
                Text(stringResource(R.string.player_action_song_info))
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SongInfoLine(R.string.player_song_info_title_label, track.title)
                    SongInfoLine(R.string.player_song_info_artist_label, track.artistText)
                    SongInfoLine(
                        R.string.player_song_info_album_label,
                        track.album?.name.orEmpty().ifBlank { "—" },
                    )
                    SongInfoLine(
                        R.string.player_song_info_duration_label,
                        formatActionDuration(track.durationMs ?: 0L),
                    )
                    SongInfoLine(
                        R.string.player_song_info_source_label,
                        track.id.sourceId.displayName,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.player_action_close))
            }
        },
    )
}

@Composable
private fun SongInfoLine(labelRes: Int, value: String) {
    Column {
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

private fun shareTrack(
    context: android.content.Context,
    track: MusicTrack?,
) {
    if (track == null) return
    val url = track.id.takeIf { it.sourceId.builtIn == MusicSource.Netease }
        ?.value
        ?.toLongOrNull()
        ?.let { "https://music.163.com/#/song?id=$it" }
    val text = buildString {
        append(track.title)
        append("\n")
        append(track.artistText)
        if (url != null) append("\n").append(url)
    }
    val intent = Intent.createChooser(
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        },
        context.getString(R.string.player_action_share),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
}

private fun formatActionDuration(milliseconds: Long): String {
    val seconds = milliseconds.coerceAtLeast(0L) / 1_000L
    return String.format(Locale.ROOT, "%d:%02d", seconds / 60L, seconds % 60L)
}
