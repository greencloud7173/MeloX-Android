package com.lladlam.melox.ui.playback

import android.content.Context
import androidx.media3.common.C
import com.lladlam.melox.core.model.SearchSong
import com.lladlam.melox.core.music.model.MusicResourceId
import com.lladlam.melox.core.music.model.MusicSource
import com.lladlam.melox.core.music.model.MusicTrack
import com.lladlam.melox.playback.PlaybackCommands
import com.lladlam.melox.playback.ProviderPlaybackCommands

/**
 * Presentation-level queue routing.
 *
 * NetEase keeps using its original queue contract, including cloud shuffle,
 * offline handling and playlist metadata. Dynamic providers and mixed-source
 * queues continue through the provider-neutral bridge.
 */
internal object MeloXQueuePlayback {
    fun playQueue(
        context: Context,
        tracks: List<MusicTrack>,
        selectedTrackId: MusicResourceId,
        startPositionMs: Long = C.TIME_UNSET,
        playlistId: Long? = null,
        onFailure: ((Throwable) -> Unit)? = null,
    ) {
        val netease = tracks.mapNotNull { it.toNeteaseSearchSong() }
        if (tracks.isNotEmpty() && netease.size == tracks.size) {
            val selectedId = selectedTrackId.value.toLongOrNull()
                ?.takeIf { selectedTrackId.sourceId.builtIn == MusicSource.Netease }
                ?: netease.first().id
            PlaybackCommands.playQueue(
                context = context,
                songs = netease,
                selectedSongId = selectedId,
                startPositionMs = startPositionMs,
                onFailure = onFailure,
                playlistId = playlistId,
            )
            return
        }
        ProviderPlaybackCommands.playQueue(
            context = context,
            tracks = tracks,
            selectedTrackId = selectedTrackId,
            startPositionMs = startPositionMs,
            onFailure = onFailure,
        )
    }

    fun playAll(
        context: Context,
        tracks: List<MusicTrack>,
        shuffle: Boolean = false,
        startPositionMs: Long = C.TIME_UNSET,
        playlistId: Long? = null,
        onFailure: ((Throwable) -> Unit)? = null,
    ) {
        val netease = tracks.mapNotNull { it.toNeteaseSearchSong() }
        if (tracks.isNotEmpty() && netease.size == tracks.size) {
            if (startPositionMs != C.TIME_UNSET) {
                val queue = if (shuffle) netease.shuffled() else netease
                PlaybackCommands.playQueue(
                    context = context,
                    songs = queue,
                    selectedSongId = queue.first().id,
                    startPositionMs = startPositionMs,
                    onFailure = onFailure,
                    playlistId = playlistId,
                )
                return
            }
            PlaybackCommands.playAll(
                context = context,
                songs = netease,
                shuffle = shuffle,
                onFailure = onFailure,
                playlistId = playlistId,
            )
            return
        }
        ProviderPlaybackCommands.playAll(
            context = context,
            tracks = tracks,
            shuffle = shuffle,
            startPositionMs = startPositionMs,
            onFailure = onFailure,
        )
    }

    fun playNext(context: Context, track: MusicTrack) {
        PlaybackCommands.playNext(context, track.toPlaybackSearchSong())
    }

    fun addToQueue(context: Context, track: MusicTrack) {
        PlaybackCommands.addToQueue(context, track.toPlaybackSearchSong())
    }

    internal fun MusicTrack.toNeteaseSearchSong(): SearchSong? {
        if (id.sourceId.builtIn != MusicSource.Netease) return null
        val numericId = id.value.toLongOrNull()?.takeIf { it > 0L } ?: return null
        return toSearchSong(numericId, providerTrack = null)
    }

    private fun MusicTrack.toPlaybackSearchSong(): SearchSong {
        val numericId = id.value
            .toLongOrNull()
            ?.takeIf { id.sourceId.builtIn == MusicSource.Netease && it > 0L }
            ?: 0L
        return toSearchSong(
            numericId = numericId,
            providerTrack = takeIf { id.sourceId.builtIn != MusicSource.Netease },
        )
    }

    private fun MusicTrack.toSearchSong(
        numericId: Long,
        providerTrack: MusicTrack?,
    ): SearchSong = SearchSong(
        id = numericId,
        name = title,
        artists = artistText,
        album = album?.name.orEmpty(),
        albumId = album?.id?.neteaseNumericId(),
        artistId = artists.firstOrNull()?.id?.neteaseNumericId(),
        artworkUrl = artworkUrl,
        durationMs = durationMs ?: 0L,
        providerTrack = providerTrack,
        bestQuality = bestQuality,
        bestBitrate = bestBitrate,
    )

    private fun MusicResourceId.neteaseNumericId(): Long? =
        takeIf { sourceId.builtIn == MusicSource.Netease }
            ?.value
            ?.toLongOrNull()
            ?.takeIf { it > 0L }
}
