package com.lladlam.melox.ui.library

import androidx.annotation.StringRes
import com.lladlam.melox.R
import com.lladlam.melox.core.music.model.MusicAlbumSummary
import com.lladlam.melox.core.music.model.MusicArtistSummary
import com.lladlam.melox.core.music.model.MusicPlaylistSummary
import com.lladlam.melox.core.music.model.MusicTrack

enum class LibraryPage(
    val routeSegment: String,
    @param:StringRes val titleRes: Int,
) {
    Playlists("Playlists", R.string.library_page_playlists),
    Albums("Albums", R.string.library_browse_albums),
    Artists("Artists", R.string.library_browse_artists),
    Podcasts("Podcasts", R.string.library_page_podcasts),
    Cloud("Cloud", R.string.library_page_cloud),
    History("History", R.string.library_page_history),
    Downloads("Downloads", R.string.library_page_downloads),
}

data class LibraryUiState(
    val sourceId: String = "",
    val sourceName: String = "",
    val availablePages: List<LibraryPage> = emptyList(),
    val initialPage: LibraryPage = LibraryPage.Playlists,
    val isLoading: Boolean = true,
    val isCloudRefreshing: Boolean = false,
    val isPodcastsRefreshing: Boolean = false,
    val isLoggedIn: Boolean = false,
    val songs: List<MusicTrack> = emptyList(),
    val playlists: List<MusicPlaylistSummary> = emptyList(),
    val albums: List<MusicAlbumSummary> = emptyList(),
    val artists: List<MusicArtistSummary> = emptyList(),
    val podcasts: List<MusicTrack> = emptyList(),
    val cloudTracks: List<MusicTrack> = emptyList(),
    val history: List<MusicTrack> = emptyList(),
    val downloads: List<MusicTrack> = emptyList(),
    val error: String? = null,
)

data class LibraryDetailUiState(
    val key: String? = null,
    val isLoading: Boolean = false,
    val tracks: List<MusicTrack> = emptyList(),
    val error: String? = null,
)

data class LibraryPlaylistDetailRequest(
    val playlist: MusicPlaylistSummary,
)

data class LibraryAlbumDetailRequest(
    val album: MusicAlbumSummary,
)

data class LibraryArtistDetailRequest(
    val artist: MusicArtistSummary,
)

object LibraryRoutes {
    const val PlaylistDetailPattern = "library/detail/playlist/{source}/{id}"
    const val AlbumDetailPattern = "library/detail/album/{source}/{id}"
    const val ArtistDetailPattern = "library/detail/artist/{source}/{id}"

    fun page(page: LibraryPage): String = "library/page/${page.routeSegment}"

    fun playlistDetail(playlist: MusicPlaylistSummary): String =
        "library/detail/playlist/${encode(playlist.id.sourceId.value)}/${encode(playlist.id.value)}"

    fun albumDetail(album: MusicAlbumSummary): String =
        "library/detail/album/${encode(album.id.sourceId.value)}/${encode(album.id.value)}"

    fun artistDetail(artist: MusicArtistSummary): String =
        "library/detail/artist/${encode(artist.id.sourceId.value)}/${encode(artist.id.value)}"

    private fun encode(value: String): String = buildString {
        val hex = "0123456789ABCDEF"
        value.toByteArray(Charsets.UTF_8).forEach { byte ->
            val valueByte = byte.toInt() and 0xff
            if (
                valueByte in 'A'.code..'Z'.code ||
                valueByte in 'a'.code..'z'.code ||
                valueByte in '0'.code..'9'.code ||
                valueByte == '-'.code ||
                valueByte == '.'.code ||
                valueByte == '_'.code ||
                valueByte == '~'.code
            ) {
                append(valueByte.toChar())
            } else {
                append('%')
                append(hex[valueByte shr 4])
                append(hex[valueByte and 0x0f])
            }
        }
    }
}
