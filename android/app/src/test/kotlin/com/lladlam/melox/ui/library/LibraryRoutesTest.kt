package com.lladlam.melox.ui.library

import com.lladlam.melox.core.music.model.MusicAlbumSummary
import com.lladlam.melox.core.music.model.MusicArtistSummary
import com.lladlam.melox.core.music.model.MusicPlaylistSummary
import com.lladlam.melox.core.music.model.MusicResourceId
import com.lladlam.melox.core.music.model.MusicSource
import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryRoutesTest {
    @Test
    fun `playlist is the first library route and songs page is removed`() {
        assertEquals(
            listOf(
                "library/page/Playlists",
                "library/page/Albums",
                "library/page/Artists",
                "library/page/Podcasts",
                "library/page/Cloud",
                "library/page/History",
                "library/page/Downloads",
            ),
            LibraryPage.entries.map(LibraryRoutes::page),
        )
    }

    @Test
    fun `detail routes retain source qualified resource identity`() {
        val id = MusicResourceId(MusicSource.Netease, "playlist/value")

        assertEquals(
            "library/detail/playlist/netease/playlist%2Fvalue",
            LibraryRoutes.playlistDetail(
                MusicPlaylistSummary(id = id, title = "Playlist"),
            ),
        )
        assertEquals(
            "library/detail/album/netease/playlist%2Fvalue",
            LibraryRoutes.albumDetail(
                MusicAlbumSummary(id = id, title = "Album"),
            ),
        )
        assertEquals(
            "library/detail/artist/netease/playlist%2Fvalue",
            LibraryRoutes.artistDetail(
                MusicArtistSummary(id = id, name = "Artist"),
            ),
        )
    }
}
