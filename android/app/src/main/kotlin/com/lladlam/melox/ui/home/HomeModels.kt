package com.lladlam.melox.ui.home

import com.lladlam.melox.core.music.model.MusicPlaylistSummary
import com.lladlam.melox.core.music.model.MusicTrack

data class HomeUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val sourceName: String = "",
    val recommendations: List<MusicTrack> = emptyList(),
    val dailyRecommendations: List<MusicTrack> = emptyList(),
    val tailoredRecommendations: List<MusicTrack> = emptyList(),
    val roamingRecommendations: List<MusicTrack> = emptyList(),
    val regionalRecommendations: List<MusicTrack> = emptyList(),
    val trendingRecommendations: List<MusicTrack> = emptyList(),
    val similarRecommendations: List<MusicTrack> = emptyList(),
    val recentlyPlayed: List<MusicTrack> = emptyList(),
    val newReleases: List<MusicTrack> = emptyList(),
    val playlists: List<MusicPlaylistSummary> = emptyList(),
    val radarPlaylists: List<MusicPlaylistSummary> = emptyList(),
    val chartPlaylists: List<MusicPlaylistSummary> = emptyList(),
    val personalPlaylists: List<MusicPlaylistSummary> = emptyList(),
    val showPlaylistPlayCount: Boolean = true,
    val account: HomeAccountState = HomeAccountState(),
    val playback: HomePlaybackState = HomePlaybackState(),
    val error: String? = null,
)

data class HomeAccountState(
    val userId: Long? = null,
    val nickname: String = "",
    val avatarUrl: String? = null,
    val isLoggedIn: Boolean = false,
)

data class HomePlaybackState(
    val isActive: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val artworkUrl: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val hasNext: Boolean = false,
)
