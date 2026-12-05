package com.lladlam.melox.ui.library

import com.lladlam.melox.core.music.model.MusicAlbumRef
import com.lladlam.melox.core.music.model.MusicArtistRef
import com.lladlam.melox.core.music.model.MusicResourceId
import com.lladlam.melox.core.music.model.MusicSource
import com.lladlam.melox.core.music.model.MusicTrack
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaylistTrackSearchTest {
    @Test
    fun `blank query returns the complete playlist queue`() {
        val tracks = listOf(track("One", "Artist A", "Album A"), track("Two", "Artist B", "Album B"))

        assertEquals(tracks, filterTracksForPlaylistSearch(tracks, "  "))
    }

    @Test
    fun `query matches title artist and album`() {
        val first = track("Moonlight", "Artist A", "Night")
        val second = track("Daylight", "Artist B", "Morning")
        val tracks = listOf(first, second)

        assertEquals(listOf(first), filterTracksForPlaylistSearch(tracks, "moon"))
        assertEquals(listOf(first), filterTracksForPlaylistSearch(tracks, "artist a"))
        assertEquals(listOf(first), filterTracksForPlaylistSearch(tracks, "night"))
    }

    @Test
    fun `query is case insensitive`() {
        val match = track("Moonlight", "Artist A", "Night")

        assertEquals(
            listOf(match),
            filterTracksForPlaylistSearch(listOf(match), "MOONLIGHT"),
        )
    }

    private fun track(title: String, artist: String, album: String) = MusicTrack(
        id = MusicResourceId(MusicSource.Netease, title),
        title = title,
        artists = listOf(MusicArtistRef(name = artist)),
        album = MusicAlbumRef(name = album),
    )
}
