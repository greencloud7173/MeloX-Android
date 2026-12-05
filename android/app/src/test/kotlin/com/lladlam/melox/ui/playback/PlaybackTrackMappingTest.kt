package com.lladlam.melox.ui.playback

import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackTrackMappingTest {
    @Test
    fun `menu track falls back to media metadata artist album and duration`() {
        val item = MediaItem.Builder()
            .setMediaId("melox:netease:12345")
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle("Song")
                    .setArtist("Artist A / Artist B")
                    .setAlbumTitle("Album")
                    .build(),
            )
            .build()

        val track = musicTrackFromMediaItem(item, fallbackDurationMs = 180_000L)

        requireNotNull(track)
        assertEquals("Artist A / Artist B", track.artistText)
        assertEquals("Album", track.album?.name)
        assertEquals(180_000L, track.durationMs)
    }
}
