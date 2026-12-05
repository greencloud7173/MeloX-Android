package com.lladlam.melox.ui.search

import com.lladlam.melox.core.music.model.MusicArtistRef
import com.lladlam.melox.core.music.model.MusicResourceId
import com.lladlam.melox.core.music.model.MusicSource
import com.lladlam.melox.core.music.model.MusicTrack
import com.lladlam.melox.playback.PlaybackTrackIdentity
import com.lladlam.melox.ui.playback.PlaybackDockUiState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchPlaybackHighlightTest {
    @Test
    fun `only the clicked resource id is highlighted when titles and artists match`() {
        val first = track("same-id-source-1")
        val second = track("same-id-source-2")
        val playback = PlaybackDockUiState(
            isActive = true,
            title = first.title,
            artist = first.artistText,
            currentTrack = first,
        )

        assertTrue(playback.isCurrentTrack(first))
        assertFalse(playback.isCurrentTrack(second))
    }

    @Test
    fun `media id is used when current track object is unavailable`() {
        val track = track("2058263032")
        val playback = PlaybackDockUiState(
            isActive = true,
            mediaId = "melox:netease:2058263032",
        )

        assertTrue(PlaybackTrackIdentity.decode(playback.mediaId!!) == track.id)
        assertTrue(playback.isCurrentTrack(track))
    }

    private fun track(id: String) = MusicTrack(
        id = MusicResourceId(MusicSource.Netease, id),
        title = "Same title",
        artists = listOf(MusicArtistRef(name = "Same artist")),
    )
}
