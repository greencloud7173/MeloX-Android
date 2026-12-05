package com.lladlam.melox.ui.search

import org.junit.Assert.assertEquals
import org.junit.Test

class SearchRoutesTest {
    @Test
    fun `search routes preserve original result kinds`() {
        assertEquals(
            listOf(
                "search/page/Songs",
                "search/page/Albums",
                "search/page/Artists",
                "search/page/Playlists",
                "search/page/Podcasts",
                "search/page/Users",
            ),
            SearchRoute.entries.map(SearchRoutes::page),
        )
    }

    @Test
    fun `history is newest first deduplicated and bounded`() {
        val current = listOf(
            SearchHistoryItem(id = 30L, query = "Rock", timestamp = 30L),
            SearchHistoryItem(id = 20L, query = "Jazz", timestamp = 20L),
        )

        assertEquals(
            listOf(
                SearchHistoryItem(id = 40L, query = "rock", timestamp = 40L),
                SearchHistoryItem(id = 20L, query = "Jazz", timestamp = 20L),
            ),
            mergeSearchHistory(current, " rock ", 40L, limit = 15),
        )
        assertEquals(
            2,
            mergeSearchHistory(current, "Pop", 40L, limit = 2).size,
        )
    }
}
