package com.lladlam.melox.ui.player

import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.util.Rational
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.lladlam.melox.playback.MeloXPlaybackService
import com.lladlam.melox.ui.playback.PlaybackDockUiState

/**
 * Bridge from the playback service's media action to the activity-owned PiP
 * surface. The activity owns the window transition; this object only installs
 * the handler and describes the system actions.
 */
internal object MeloXFloatingLyricsPip {
    @Volatile
    private var handler: ((MeloXPlaybackService) -> Boolean)? = null

    fun install(requestHandler: ((MeloXPlaybackService) -> Boolean)?) {
        handler = requestHandler
    }

    fun uninstall(requestHandler: (MeloXPlaybackService) -> Boolean) {
        synchronized(this) {
            if (handler === requestHandler) handler = null
        }
    }

    fun request(service: MeloXPlaybackService): Boolean = handler?.invoke(service) ?: false

    @RequiresApi(Build.VERSION_CODES.O)
    fun params(context: Context, isPlaying: Boolean): PictureInPictureParams {
        fun action(
            requestCode: Int,
            serviceAction: String,
            iconRes: Int,
            title: String,
        ): RemoteAction {
            val pendingIntent = PendingIntent.getService(
                context,
                requestCode,
                Intent(context, MeloXPlaybackService::class.java).setAction(serviceAction),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            return RemoteAction(
                Icon.createWithResource(context, iconRes),
                title,
                title,
                pendingIntent,
            )
        }

        return PictureInPictureParams.Builder()
            .setAspectRatio(Rational(16, 9))
            .apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setSeamlessResizeEnabled(true)
                }
            }
            .setActions(
                listOf(
                    action(
                        requestCode = 701,
                        serviceAction = MeloXPlaybackService.ACTION_PREVIOUS,
                        iconRes = android.R.drawable.ic_media_previous,
                        title = "上一首",
                    ),
                    action(
                        requestCode = 702,
                        serviceAction = MeloXPlaybackService.ACTION_TOGGLE_PLAYBACK,
                        iconRes = if (isPlaying) {
                            android.R.drawable.ic_media_pause
                        } else {
                            android.R.drawable.ic_media_play
                        },
                        title = if (isPlaying) "暂停" else "播放",
                    ),
                    action(
                        requestCode = 703,
                        serviceAction = MeloXPlaybackService.ACTION_NEXT,
                        iconRes = android.R.drawable.ic_media_next,
                        title = "下一首",
                    ),
                ),
            )
            .build()
    }
}

@Composable
internal fun MeloXFloatingLyricsPipScreen(
    playback: PlaybackDockUiState,
    lyricsViewModel: PlayerLyricsViewModel,
    modifier: Modifier = Modifier,
) {
    val lyrics by lyricsViewModel.uiState.collectAsStateWithLifecycle()
    val track = playback.currentTrack
    LaunchedEffect(playback.mediaId, track?.id) {
        lyricsViewModel.load(
            mediaId = playback.mediaId,
            title = track?.title ?: playback.title,
            artist = track?.artistText ?: playback.artist,
            album = track?.album?.name ?: playback.album,
            artworkUrl = track?.artworkUrl ?: playback.artworkUrl,
            durationMs = track?.durationMs ?: playback.durationMs,
        )
    }

    val document = lyrics.document
    val currentIndex = document.highlightedIndex(playback.positionMs) ?: -1
    val current = document.lines.getOrNull(currentIndex)
    val next = document.lines.getOrNull(currentIndex + 1)
    val title = track?.title ?: playback.title.ifBlank { "正在播放" }
    val artist = track?.artistText ?: playback.artist

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = track?.artworkUrl ?: playback.artworkUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = current?.text ?: title,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                current?.translation?.takeIf(String::isNotBlank)?.let { translation ->
                    Text(
                        text = translation,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = artist,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                next?.text?.takeIf(String::isNotBlank)?.let { nextLine ->
                    Text(
                        text = nextLine,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
