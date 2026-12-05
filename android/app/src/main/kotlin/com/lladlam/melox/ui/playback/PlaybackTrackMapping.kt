package com.lladlam.melox.ui.playback

import androidx.media3.common.MediaItem
import com.lladlam.melox.core.music.model.MusicAlbumRef
import com.lladlam.melox.core.music.model.MusicArtistRef
import com.lladlam.melox.core.music.model.MusicSource
import com.lladlam.melox.core.music.model.MusicTrack
import com.lladlam.melox.core.music.model.ProviderTrackMetadata
import com.lladlam.melox.playback.PlaybackTrackIdentity

internal fun musicTrackFromMediaItem(
    item: MediaItem,
    fallbackDurationMs: Long,
): MusicTrack? {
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
        artists = artists.ifEmpty { listOf(MusicArtistRef(name = "Unknown artist")) },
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
