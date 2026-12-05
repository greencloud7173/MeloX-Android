package com.lladlam.melox.ui.library

import com.lladlam.melox.core.library.NeteasePlaylistSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryPlaylistFallbackTest {
    @Test
    fun `fresh playlist list remains authoritative even when empty`() {
        val result = selectNeteasePlaylists(
            fresh = emptyList(),
            fallback = listOf(playlist(2, "fallback")),
            cached = listOf(playlist(3, "cached")),
            previous = listOf(playlist(4, "previous")),
        )

        assertTrue(result.isEmpty())
    }

    @Test
    fun `playlist endpoint result survives a liked-song snapshot failure`() {
        val fallback = listOf(playlist(2, "online"))

        assertEquals(
            fallback,
            selectNeteasePlaylists(
                fresh = null,
                fallback = fallback,
                cached = listOf(playlist(3, "cached")),
                previous = listOf(playlist(4, "previous")),
            ),
        )
    }

    @Test
    fun `empty fallback retains cached online playlists`() {
        val cached = listOf(playlist(3, "cached"))

        assertEquals(
            cached,
            selectNeteasePlaylists(
                fresh = null,
                fallback = emptyList(),
                cached = cached,
                previous = emptyList(),
            ),
        )
    }

    private fun playlist(id: Long, name: String) = NeteasePlaylistSummary(
        id = id,
        name = name,
        coverUrl = null,
        trackCount = 0,
        creatorName = "",
    )
}
