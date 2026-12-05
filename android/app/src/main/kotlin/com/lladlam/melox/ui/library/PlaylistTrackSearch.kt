package com.lladlam.melox.ui.library

import com.lladlam.melox.core.music.model.MusicTrack

internal fun filterTracksForPlaylistSearch(
    tracks: List<MusicTrack>,
    query: String,
): List<MusicTrack> {
    val normalized = query.trim()
    if (normalized.isEmpty()) return tracks
    return tracks.filter { track ->
        track.title.contains(normalized, ignoreCase = true) ||
            track.artistText.contains(normalized, ignoreCase = true) ||
            track.album?.name.orEmpty().contains(normalized, ignoreCase = true)
    }
}
