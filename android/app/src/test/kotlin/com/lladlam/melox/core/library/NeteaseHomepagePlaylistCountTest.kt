package com.lladlam.melox.core.library

import org.junit.Assert.assertEquals
import org.junit.Test

class NeteaseHomepagePlaylistCountTest {
    @Test
    fun `reference playlists fill missing homepage track counts`() {
        val merged = mergeHomepagePlaylistTrackCounts(
            server = listOf(playlist(101, count = 0)),
            reference = listOf(playlist(101, count = 48)),
        )

        assertEquals(48, merged.single().trackCount)
    }

    @Test
    fun `homepage list remains authoritative when it already has a count`() {
        val merged = mergeHomepagePlaylistTrackCounts(
            server = listOf(playlist(101, count = 32)),
            reference = listOf(playlist(101, count = 48)),
        )

        assertEquals(32, merged.single().trackCount)
    }

    @Test
    fun `reference list is used when the official homepage block is absent`() {
        val merged = mergeHomepagePlaylistTrackCounts(
            server = emptyList(),
            reference = listOf(playlist(101, count = 48)),
        )

        assertEquals(listOf(101L), merged.map(NeteasePlaylistSummary::id))
    }

    private fun playlist(id: Long, count: Int) = NeteasePlaylistSummary(
        id = id,
        name = "Playlist $id",
        coverUrl = null,
        trackCount = count,
        creatorName = "",
    )
}
