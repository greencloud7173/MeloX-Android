package com.lladlam.melox.ui.search

import androidx.annotation.StringRes
import com.lladlam.melox.R
import com.lladlam.melox.core.music.model.MusicAlbumSummary
import com.lladlam.melox.core.music.model.MusicArtistSummary
import com.lladlam.melox.core.music.model.MusicPlaylistSummary
import com.lladlam.melox.core.music.model.MusicTrack
import com.lladlam.melox.core.network.MeloXSearchKind
import com.lladlam.melox.core.network.MeloXSearchMediaItem

enum class SearchRoute(
    val kind: MeloXSearchKind,
    @param:StringRes val titleRes: Int,
) {
    Songs(MeloXSearchKind.Songs, R.string.search_page_songs),
    Albums(MeloXSearchKind.Albums, R.string.search_page_albums),
    Artists(MeloXSearchKind.Artists, R.string.search_page_artists),
    Playlists(MeloXSearchKind.Playlists, R.string.search_page_playlists),
    Podcasts(MeloXSearchKind.Podcasts, R.string.search_page_podcasts),
    Users(MeloXSearchKind.Users, R.string.search_page_users),
}

data class SearchHistoryItem(
    val id: Long? = null,
    val query: String,
    val timestamp: Long,
)

data class SearchUiState(
    val sourceId: String = "",
    val sourceName: String = "",
    val availableRoutes: List<SearchRoute> = listOf(SearchRoute.Songs),
    val selectedRoute: SearchRoute = SearchRoute.Songs,
    val query: String = "",
    val history: List<SearchHistoryItem> = emptyList(),
    val isLoading: Boolean = false,
    val hasSearched: Boolean = false,
    val tracks: List<MusicTrack> = emptyList(),
    val playlists: List<MusicPlaylistSummary> = emptyList(),
    val albums: List<MusicAlbumSummary> = emptyList(),
    val artists: List<MusicArtistSummary> = emptyList(),
    val media: List<MeloXSearchMediaItem> = emptyList(),
    val error: String? = null,
)

object SearchRoutes {
    const val Search = "search"

    fun page(route: SearchRoute): String = "search/page/${route.name}"
}
