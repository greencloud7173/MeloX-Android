package com.lladlam.melox.ui.library

import android.content.Context
import com.lladlam.melox.core.account.NeteaseSessionStore
import com.lladlam.melox.core.library.NeteasePlaylistDetail
import com.lladlam.melox.core.library.NeteaseLibraryCache
import com.lladlam.melox.core.library.NeteaseLibraryClient
import com.lladlam.melox.core.library.NeteasePlaylistSummary
import com.lladlam.melox.core.music.model.MusicResourceId
import com.lladlam.melox.core.music.model.MusicPlaylistSummary
import com.lladlam.melox.core.music.model.MusicSource
import com.lladlam.melox.core.music.model.MusicTrack
import com.lladlam.melox.core.music.provider.MeloXMusicProviders
import com.lladlam.melox.core.music.provider.MeloXUnifiedFavorites
import com.lladlam.melox.core.music.provider.PlaylistCapability
import com.lladlam.melox.core.music.provider.loadAllPlaylistTracks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class PlaylistPresentationDetail(
    val summary: MusicPlaylistSummary,
    val tracks: List<MusicTrack>,
)

/**
 * Read-only presentation loader shared by the library and home playlist routes.
 * NetEase playlists intentionally use NeteaseLibraryClient instead of the
 * provider-neutral PlaylistCapability.
 */
internal suspend fun loadPlaylistTracksForPresentation(
    context: Context,
    playlist: MusicPlaylistSummary,
): List<MusicTrack> = withContext(Dispatchers.IO) {
    if (playlist.id.sourceId.builtIn == MusicSource.Netease) {
        return@withContext loadNeteasePlaylistDetailForPresentation(
            context = context,
            playlistId = requireNotNull(playlist.id.value.toLongOrNull()),
        ).tracks
    }

    val provider = MeloXMusicProviders.create(context)[playlist.id.sourceId]
        ?: error("${playlist.id.sourceId.displayName} 当前不可用")
    val capability = provider as? PlaylistCapability
        ?: error("${provider.displayName} 暂不支持读取歌单")
    capability.loadAllPlaylistTracks(playlist).tracks
        .distinctPlaylistTracks()
}

internal suspend fun loadNeteasePlaylistDetailForPresentation(
    context: Context,
    playlistId: Long,
    force: Boolean = false,
): PlaylistPresentationDetail = withContext(Dispatchers.IO) {
    require(playlistId > 0L) { "无效的网易云歌单 ID" }
    val cache = NeteaseLibraryCache(context)
    val cached = cache.loadPlaylistDetail(playlistId)
    if (
        !force &&
        cached != null &&
        !NeteaseLibraryCache.beginPlaylistColdStartRefresh(playlistId, cache.cacheDir)
    ) {
        return@withContext cached.toPresentationDetail()
    }

    val cookie = NeteaseSessionStore.readCookie(context)
    val result = runCatching {
        NeteaseLibraryClient(cookieProvider = { cookie }).playlistDetail(playlistId)
    }
    result.onSuccess { detail ->
        cache.savePlaylistDetail(playlistId, detail)
    }
    val detail = result.getOrNull()
        ?: cached
        ?: throw (result.exceptionOrNull() ?: IllegalStateException("网易云歌单加载失败"))
    detail.toPresentationDetail()
}

private fun NeteasePlaylistDetail.toPresentationDetail(): PlaylistPresentationDetail =
    PlaylistPresentationDetail(
        summary = summary.toMusicPlaylistSummary(),
        tracks = songs
            .map(MeloXUnifiedFavorites::fromNetease)
            .distinctPlaylistTracks(),
    )

private fun NeteasePlaylistSummary.toMusicPlaylistSummary(): MusicPlaylistSummary =
    MusicPlaylistSummary(
        id = MusicResourceId(MusicSource.Netease, id.toString()),
        title = name,
        artworkUrl = coverUrl,
        creatorName = creatorName.takeIf(String::isNotBlank),
        description = description,
        trackCount = trackCount,
        playCount = playCount,
        isEditable = false,
    )

private fun List<MusicTrack>.distinctPlaylistTracks(): List<MusicTrack> =
    distinctBy { "${it.id.sourceId.value}:${it.id.value}" }
