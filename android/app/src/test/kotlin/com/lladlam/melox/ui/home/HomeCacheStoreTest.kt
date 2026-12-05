package com.lladlam.melox.ui.home

import com.lladlam.melox.core.music.model.MusicAlbumRef
import com.lladlam.melox.core.music.model.MusicArtistRef
import com.lladlam.melox.core.music.model.MusicPlaylistSummary
import com.lladlam.melox.core.music.model.MusicResourceId
import com.lladlam.melox.core.music.model.MusicSource
import com.lladlam.melox.core.music.model.MusicTrack
import com.lladlam.melox.core.music.model.ProviderTrackMetadata
import com.lladlam.melox.core.music.model.TrackAvailability
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HomeCacheStoreTest {
    @Test
    fun `complete home snapshot round trips before refresh`() = runBlocking {
        val store = HomeCacheStore(tempDir())
        val snapshot = snapshot()

        store.save("account-a|netease", snapshot)

        val restored = store.load("account-a|netease")
        assertEquals(snapshot, restored)
        val initialState = restored!!.toHomeUiState()
        assertEquals(false, initialState.isLoading)
        assertEquals(1, initialState.playlists.size)
        assertEquals(1, initialState.dailyRecommendations.size)
        assertEquals(1, initialState.recentlyPlayed.size)
    }

    @Test
    fun `different account scopes cannot read each other's cached home`() = runBlocking {
        val store = HomeCacheStore(tempDir())
        store.save("account-a|netease", snapshot())

        assertNull(store.load("account-b|netease"))
    }

    private fun snapshot(): HomeContentSnapshot {
        val track = MusicTrack(
            id = MusicResourceId(MusicSource.Netease, "2058263032"),
            title = "Cached song",
            artists = listOf(MusicArtistRef(name = "Artist")),
            album = MusicAlbumRef(name = "Album", artworkUrl = "https://example.test/art.jpg"),
            durationMs = 180_000L,
            availability = TrackAvailability.Playable,
            providerMetadata = ProviderTrackMetadata.Netease(2058263032L),
        )
        val playlist = MusicPlaylistSummary(
            id = MusicResourceId(MusicSource.Netease, "991"),
            title = "Cached playlist",
            artworkUrl = "https://example.test/list.jpg",
            creatorName = "Creator",
            description = "Description",
            trackCount = 12,
            playCount = 345L,
            isEditable = false,
        )
        return HomeContentSnapshot(
            sourceName = "Netease Cloud Music",
            recommendations = listOf(track),
            dailyRecommendations = listOf(track),
            tailoredRecommendations = listOf(track),
            roamingRecommendations = listOf(track),
            regionalRecommendations = listOf(track),
            trendingRecommendations = listOf(track),
            similarRecommendations = listOf(track),
            recentlyPlayed = listOf(track),
            newReleases = listOf(track),
            playlists = listOf(playlist),
            radarPlaylists = listOf(playlist),
            chartPlaylists = listOf(playlist),
            personalPlaylists = listOf(playlist),
            showPlaylistPlayCount = true,
        )
    }

    private fun tempDir(): File {
        val directory = File.createTempFile("melox_home_cache_", "")
        directory.delete()
        directory.mkdirs()
        return directory
    }
}
