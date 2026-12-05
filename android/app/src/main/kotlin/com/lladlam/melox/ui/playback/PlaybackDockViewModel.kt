package com.lladlam.melox.ui.playback

import android.app.Application
import android.content.ComponentName
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.lladlam.melox.core.music.model.MusicAlbumRef
import com.lladlam.melox.core.music.model.MusicArtistRef
import com.lladlam.melox.core.music.model.MusicSource
import com.lladlam.melox.core.music.model.MusicTrack
import com.lladlam.melox.core.music.model.ProviderTrackMetadata
import com.lladlam.melox.playback.MeloXPlaybackModePreferences
import com.lladlam.melox.playback.MeloXPlaybackService
import com.lladlam.melox.playback.PlaybackCommands
import com.lladlam.melox.playback.PlaybackTrackIdentity
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlaybackDockUiState(
    val isActive: Boolean = false,
    val mediaId: String? = null,
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val artworkUrl: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val hasPrevious: Boolean = false,
    val hasNext: Boolean = false,
    val playbackOrder: PlaybackOrderMode = PlaybackOrderMode.RepeatAll,
    val currentTrack: MusicTrack? = null,
)

class PlaybackDockViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val _uiState = MutableStateFlow(
        PlaybackDockUiState(playbackOrder = persistedPlaybackOrder()),
    )
    val uiState = _uiState.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var pendingPlayWhenReady: Boolean? = null
    private var cleared = false

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            updateState(player)
            applyPendingPlayback(player)
        }
    }

    init {
        connect()
        viewModelScope.launch {
            while (isActive) {
                controller?.let { active ->
                    updateState(active)
                    applyPendingPlayback(active)
                }
                delay(500L)
            }
        }
    }

    fun togglePlayback() {
        val playWhenReady = !_uiState.value.isPlaying
        pendingPlayWhenReady = playWhenReady
        _uiState.update { it.copy(isPlaying = playWhenReady) }
        controller?.let(::applyPendingPlayback)
    }

    fun skipNext() {
        controller?.takeIf(Player::hasNextMediaItem)?.seekToNextMediaItem()
    }

    fun skipPrevious() {
        val active = controller ?: return
        if (active.currentPosition > 3_000L || !active.hasPreviousMediaItem()) {
            active.seekTo(0L)
        } else {
            active.seekToPreviousMediaItem()
        }
    }

    fun seekTo(positionMs: Long) {
        val active = controller ?: return
        val duration = active.duration.takeUnless { it == C.TIME_UNSET || it < 0L } ?: return
        active.seekTo(positionMs.coerceIn(0L, duration))
    }

    fun cyclePlaybackOrder() {
        val next = _uiState.value.playbackOrder.next()
        val active = controller
        when (next) {
            PlaybackOrderMode.Shuffle -> {
                if (active != null) {
                    active.repeatMode = Player.REPEAT_MODE_ALL
                    PlaybackCommands.setExplicitShuffle(appContext, active, true)
                    MeloXPlaybackModePreferences.setRepeatMode(appContext, Player.REPEAT_MODE_ALL)
                } else {
                    MeloXPlaybackModePreferences.setRepeatMode(appContext, Player.REPEAT_MODE_ALL)
                    MeloXPlaybackModePreferences.setShuffle(appContext, true)
                }
            }
            PlaybackOrderMode.RepeatAll -> {
                if (active != null) {
                    PlaybackCommands.setExplicitShuffle(appContext, active, false)
                    active.repeatMode = Player.REPEAT_MODE_ALL
                    MeloXPlaybackModePreferences.setRepeatMode(appContext, Player.REPEAT_MODE_ALL)
                } else {
                    MeloXPlaybackModePreferences.setShuffle(appContext, false)
                    MeloXPlaybackModePreferences.setRepeatMode(appContext, Player.REPEAT_MODE_ALL)
                }
            }
            PlaybackOrderMode.RepeatOne -> {
                if (active != null) {
                    PlaybackCommands.setExplicitShuffle(appContext, active, false)
                    active.repeatMode = Player.REPEAT_MODE_ONE
                    MeloXPlaybackModePreferences.setRepeatMode(appContext, Player.REPEAT_MODE_ONE)
                } else {
                    MeloXPlaybackModePreferences.setShuffle(appContext, false)
                    MeloXPlaybackModePreferences.setRepeatMode(appContext, Player.REPEAT_MODE_ONE)
                }
            }
        }
        _uiState.update { it.copy(playbackOrder = next) }
    }

    fun playCurrentNext() {
        val track = currentTrack() ?: return
        MeloXQueuePlayback.playNext(appContext, track)
    }

    fun addCurrentToQueue() {
        val track = currentTrack() ?: return
        MeloXQueuePlayback.addToQueue(appContext, track)
    }

    fun currentTrack(): MusicTrack? {
        val item = controller?.currentMediaItem ?: return null
        PlaybackTrackIdentity.restoredTrack(item)?.let { return it }
        val id = PlaybackTrackIdentity.fromMediaItem(item) ?: return null
        val extras = item.mediaMetadata.extras
        val title = extras?.getString(PlaybackTrackIdentity.TitleExtra)
            ?.takeIf(String::isNotBlank)
            ?: item.mediaMetadata.title?.toString()?.takeIf(String::isNotBlank)
            ?: return null
        val artists = extras?.getString(PlaybackTrackIdentity.ArtistExtra)
            .orEmpty()
            .split(" / ")
            .map(String::trim)
            .filter(String::isNotBlank)
            .map { MusicArtistRef(name = it) }
        val albumName = extras?.getString(PlaybackTrackIdentity.AlbumExtra).orEmpty()
        val artwork = extras?.getString(PlaybackTrackIdentity.ArtworkExtra)
            ?.takeIf(String::isNotBlank)
            ?: item.mediaMetadata.artworkUri?.toString()
        return MusicTrack(
            id = id,
            title = title,
            artists = artists.ifEmpty { listOf(MusicArtistRef(name = "未知歌手")) },
            album = albumName.takeIf(String::isNotBlank)?.let {
                MusicAlbumRef(name = it, artworkUrl = artwork)
            },
            artworkUrl = artwork,
            durationMs = extras?.getLong(PlaybackTrackIdentity.DurationMsExtra)
                ?.takeIf { it > 0L },
            providerMetadata = id.sourceId.builtIn
                ?.takeIf { it == MusicSource.Netease }
                ?.let { MusicSource.Netease }
                ?.let { ProviderTrackMetadata.Netease(id.value.toLongOrNull() ?: 0L) }
                ?: ProviderTrackMetadata.Empty,
        )
    }

    private fun connect() {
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
                    updateState(connected)
                    applyPendingPlayback(connected)
                }
            },
            ContextCompat.getMainExecutor(appContext),
        )
    }

    private fun updateState(player: Player) {
        val item = player.currentMediaItem
        if (item == null) {
            _uiState.update {
                PlaybackDockUiState(
                    playbackOrder = persistedPlaybackOrder(),
                    currentTrack = null,
                )
            }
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
        val album = metadata.albumTitle?.toString().orEmpty()
            .ifBlank { extras?.getString(PlaybackTrackIdentity.AlbumExtra).orEmpty() }
        val artworkUrl = metadata.artworkUri?.toString()
            ?: extras?.getString(PlaybackTrackIdentity.ArtworkExtra)?.takeIf(String::isNotBlank)
        val duration = player.duration.takeUnless { it == C.TIME_UNSET || it < 0L } ?: 0L
        _uiState.update {
            PlaybackDockUiState(
                isActive = true,
                mediaId = item.mediaId,
                title = title,
                artist = artist,
                album = album,
                artworkUrl = artworkUrl,
                isPlaying = player.playWhenReady &&
                    player.playbackState != Player.STATE_ENDED &&
                    player.playbackSuppressionReason == Player.PLAYBACK_SUPPRESSION_REASON_NONE,
                positionMs = player.currentPosition.coerceAtLeast(0L),
                durationMs = duration,
                hasPrevious = player.hasPreviousMediaItem() || player.currentPosition > 3_000L,
                hasNext = player.hasNextMediaItem(),
                playbackOrder = PlaybackOrderMode.from(
                    shuffleEnabled = MeloXPlaybackModePreferences.shuffle(appContext),
                    repeatMode = player.repeatMode,
                ),
                currentTrack = musicTrackFromMediaItem(item, duration),
            )
        }
    }

    private fun applyPendingPlayback(player: Player) {
        val requested = pendingPlayWhenReady ?: return
        if (player.currentMediaItem == null) return
        pendingPlayWhenReady = null
        if (requested) player.play() else player.pause()
    }

    private fun trackFor(item: MediaItem, fallbackDurationMs: Long): MusicTrack? {
        PlaybackTrackIdentity.restoredTrack(item)?.let { return it }
        val id = PlaybackTrackIdentity.fromMediaItem(item) ?: return null
        val extras = item.mediaMetadata.extras
        val title = extras?.getString(PlaybackTrackIdentity.TitleExtra)
            ?.takeIf(String::isNotBlank)
            ?: item.mediaMetadata.title?.toString()?.takeIf(String::isNotBlank)
            ?: return null
        val artists = (
            extras?.getString(PlaybackTrackIdentity.ArtistExtra)
                ?.takeIf(String::isNotBlank)
                ?: item.mediaMetadata.artist?.toString()
                ?: ""
            )
            .split(" / ")
            .map(String::trim)
            .filter(String::isNotBlank)
            .map { MusicArtistRef(name = it) }
        val albumName = extras?.getString(PlaybackTrackIdentity.AlbumExtra)
            ?.takeIf(String::isNotBlank)
            ?: item.mediaMetadata.albumTitle?.toString().orEmpty()
        val artwork = extras?.getString(PlaybackTrackIdentity.ArtworkExtra)
            ?.takeIf(String::isNotBlank)
            ?: item.mediaMetadata.artworkUri?.toString()
        val numericNeteaseId = id.takeIf { it.sourceId.builtIn == MusicSource.Netease }
            ?.value
            ?.toLongOrNull()
            ?.takeIf { it > 0L }
        return MusicTrack(
            id = id,
            title = title,
            artists = artists.ifEmpty { listOf(MusicArtistRef(name = "未知歌手")) },
            album = albumName.takeIf(String::isNotBlank)?.let {
                MusicAlbumRef(name = it, artworkUrl = artwork)
            },
            artworkUrl = artwork,
            durationMs = extras?.getLong(PlaybackTrackIdentity.DurationMsExtra)
                ?.takeIf { it > 0L }
                ?: fallbackDurationMs.takeIf { it > 0L },
            providerMetadata = numericNeteaseId?.let(ProviderTrackMetadata::Netease)
                ?: ProviderTrackMetadata.Empty,
        )
    }

    private fun persistedPlaybackOrder(): PlaybackOrderMode =
        PlaybackOrderMode.from(
            shuffleEnabled = MeloXPlaybackModePreferences.shuffle(appContext),
            repeatMode = MeloXPlaybackModePreferences.repeatMode(appContext),
        )

    override fun onCleared() {
        cleared = true
        controller?.removeListener(playerListener)
        controller?.release()
        controller = null
        controllerFuture?.cancel(true)
        controllerFuture = null
        super.onCleared()
    }
}
