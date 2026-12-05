package com.lladlam.melox.core.provider.netease

import com.lladlam.melox.core.audio.MusicQuality
import com.lladlam.melox.core.audio.NeteaseQualityClient
import com.lladlam.melox.core.account.NeteaseSessionStore
import com.lladlam.melox.core.library.NeteaseLibraryClient
import com.lladlam.melox.core.lyrics.LyricsDocument
import com.lladlam.melox.core.music.model.AudioQualityTier
import com.lladlam.melox.core.music.model.MusicAlbumRef
import com.lladlam.melox.core.music.model.MusicArtistRef
import com.lladlam.melox.core.music.model.MusicPage
import com.lladlam.melox.core.music.model.MusicResourceId
import com.lladlam.melox.core.music.model.MusicSource
import com.lladlam.melox.core.music.model.MusicTrack
import com.lladlam.melox.core.music.model.PlaybackResolution
import com.lladlam.melox.core.music.model.ProviderTrackMetadata
import com.lladlam.melox.core.music.model.TrackAvailability
import com.lladlam.melox.core.music.provider.LyricsCapability
import com.lladlam.melox.core.music.provider.LocalAggregationCapability
import com.lladlam.melox.core.music.provider.MusicCapability
import com.lladlam.melox.core.music.provider.MusicProvider
import com.lladlam.melox.core.music.provider.PlaybackCapability
import com.lladlam.melox.core.music.provider.SearchCapability
import com.lladlam.melox.core.music.provider.FavoriteStateCapability
import com.lladlam.melox.core.network.NeteaseMusicOperationsClient
import com.lladlam.melox.core.network.NeteaseSearchClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient

/**
 * Compatibility adapter around the already migrated NetEase implementation.
 * NetEase-native capabilities remain in the existing Netease* clients so future
 * MeloX iOS migrations can keep their current one-to-one structure.
 */
class NeteaseProvider(
    private val cookieProvider: () -> String = { "" },
    private val httpClient: OkHttpClient = com.lladlam.melox.core.network.MeloXHttpClient.shared,
) : MusicProvider, SearchCapability, LyricsCapability, PlaybackCapability,
    LocalAggregationCapability, FavoriteStateCapability {
    override val source: MusicSource = MusicSource.Netease
    override val displayName: String = source.displayName
    override val capabilities: Set<MusicCapability> = setOf(
        MusicCapability.Search,
        MusicCapability.Playback,
        MusicCapability.Lyrics,
        MusicCapability.Favorites,
        MusicCapability.Library,
        MusicCapability.Playlists,
        MusicCapability.Albums,
        MusicCapability.Artists,
        MusicCapability.Comments,
        MusicCapability.HomeRecommendations,
        MusicCapability.DailyRecommendations,
        MusicCapability.Rankings,
        MusicCapability.Podcasts,
        MusicCapability.CloudMusic,
        MusicCapability.PrivateFm,
        MusicCapability.HeartMode,
        MusicCapability.ListenTogether,
        MusicCapability.Messages,
        MusicCapability.Recognition,
    )

    private val searchClient = NeteaseSearchClient(
        httpClient = httpClient,
        cookieProvider = cookieProvider,
    )
    private val qualityClient = NeteaseQualityClient(
        cookieProvider = cookieProvider,
        httpClient = httpClient,
    )
    private val operationsClient = NeteaseMusicOperationsClient(
        cookieProvider = cookieProvider,
        httpClient = httpClient,
    )
    private val libraryClient = NeteaseLibraryClient(
        cookieProvider = cookieProvider,
        httpClient = httpClient,
    )
    private val favoriteStateMutex = Mutex()
    private var favoriteIdsCache: FavoriteIdsCache? = null

    override suspend fun searchSongs(
        query: String,
        page: Int,
        pageSize: Int,
    ): MusicPage<MusicTrack> {
        if (page < 1) return MusicPage(emptyList(), 1, pageSize.coerceAtLeast(1), 0)
        // Current NeteaseSearchClient mirrors the iOS first-page path. Keep it
        // untouched during the no-behaviour-change migration; pagination can be
        // delegated to NeteaseUniversalSearchClient when UI starts requesting it.
        if (page > 1) return MusicPage(emptyList(), page, pageSize.coerceAtLeast(1), null, false)
        val size = pageSize.coerceIn(1, 50)
        // The original NetEase SearchScreen enriches missing artwork after search.
        // Unified search must do the same before mapping into provider-neutral tracks,
        // otherwise the Compose row receives a blank artwork URL.
        val songs = searchClient.ensureArtwork(searchClient.searchSongs(query, size)).map { song ->
            MusicTrack(
                id = MusicResourceId(MusicSource.Netease, song.id.toString()),
                title = song.name,
                artists = song.artists
                    .split(" / ")
                    .map(String::trim)
                    .filter(String::isNotBlank)
                    .map { MusicArtistRef(name = it) },
                album = song.album.takeIf(String::isNotBlank)?.let {
                    MusicAlbumRef(name = it, artworkUrl = song.artworkUrl)
                },
                artworkUrl = song.artworkUrl,
                durationMs = song.durationMs.takeIf { it > 0L },
                availability = TrackAvailability.Playable,
                providerMetadata = ProviderTrackMetadata.Netease(song.id),
                bestQuality = song.bestQuality,
                bestBitrate = song.bestBitrate,
            )
        }
        return MusicPage(
            items = songs,
            page = page,
            pageSize = size,
            total = null,
            hasMore = songs.size >= size,
        )
    }

    override suspend fun lyrics(track: MusicTrack): LyricsDocument =
        searchClient.lyrics(track.requireNeteaseId())

    override suspend fun setFavorite(track: MusicTrack, favorite: Boolean) {
        val songId = track.requireNeteaseId()
        operationsClient.setSongLiked(songId, favorite)
        favoriteStateMutex.withLock {
            val cache = favoriteIdsCache
            if (cache != null && cache.cookie == cookieProvider()) {
                favoriteIdsCache = cache.copy(
                    loadedAtMs = System.currentTimeMillis(),
                    ids = if (favorite) cache.ids + songId else cache.ids - songId,
                )
            } else {
                favoriteIdsCache = null
            }
        }
    }

    override suspend fun isFavorite(track: MusicTrack): Boolean {
        val songId = track.requireNeteaseId()
        val cookie = cookieProvider()
        if (!NeteaseSessionStore.containsMusicU(cookie)) return false
        return favoriteStateMutex.withLock {
            val now = System.currentTimeMillis()
            favoriteIdsCache
                ?.takeIf { it.cookie == cookie && now - it.loadedAtMs <= FAVORITE_CACHE_TTL_MS }
                ?.let { return@withLock songId in it.ids }
            val userId = searchClient.accountProfile(cookie).userId
            val ids = withContext(Dispatchers.IO) {
                libraryClient.likedSongIdsBlocking(userId).toSet()
            }
            favoriteIdsCache = FavoriteIdsCache(cookie, now, ids)
            songId in ids
        }
    }

    override suspend fun aggregationTracks(page: Int, pageSize: Int): MusicPage<MusicTrack> =
        withContext(Dispatchers.IO) {
            if (page > 1) return@withContext MusicPage(emptyList(), page, pageSize, 0L, false)
            val cookie = cookieProvider()
            val userId = cookie
                .takeIf { NeteaseSessionStore.containsMusicU(it) }
                ?.let { runCatching { searchClient.accountProfile(it).userId }.getOrNull() }
                ?: return@withContext MusicPage(emptyList(), page, pageSize, 0L, false)
            val snapshot = NeteaseLibraryClient(cookieProvider, httpClient).snapshot(userId)
            val songs = (snapshot.likedSongs + snapshot.recentSongs).distinctBy { it.id }
            MusicPage(
                items = songs.map { song ->
                    MusicTrack(
                        id = MusicResourceId(MusicSource.Netease, song.id.toString()),
                        title = song.name,
                        artists = song.artists.split(" / ").map(String::trim).filter(String::isNotBlank).map { MusicArtistRef(name = it) },
                        album = song.album.takeIf(String::isNotBlank)?.let { MusicAlbumRef(name = it, artworkUrl = song.artworkUrl) },
                        artworkUrl = song.artworkUrl,
                        durationMs = song.durationMs.takeIf { it > 0L },
                        providerMetadata = ProviderTrackMetadata.Netease(song.id),
                    )
                },
                page = page,
                pageSize = pageSize,
                total = songs.size.toLong(),
            )
        }

    override suspend fun resolvePlayback(
        track: MusicTrack,
        quality: AudioQualityTier,
    ): PlaybackResolution = withContext(Dispatchers.IO) {
        val requested = quality.toNeteaseQuality()
        val result = qualityClient.playbackSourceBlocking(track.requireNeteaseId(), requested)
        PlaybackResolution.Playable(
            url = result.url,
            requestedQuality = quality,
            actualQuality = result.quality?.toTier(),
            bitrate = result.bitrate,
            format = result.format,
        )
    }
}

private fun MusicTrack.requireNeteaseId(): Long {
    require(id.source == MusicSource.Netease) {
        "NeteaseProvider cannot handle ${id.source.storageValue} track"
    }
    return (providerMetadata as? ProviderTrackMetadata.Netease)?.numericId
        ?: id.value.toLongOrNull()
        ?: error("invalid NetEase track id: ${id.value}")
}

private data class FavoriteIdsCache(
    val cookie: String,
    val loadedAtMs: Long,
    val ids: Set<Long>,
)

private const val FAVORITE_CACHE_TTL_MS = 60_000L

private fun AudioQualityTier.toNeteaseQuality(): MusicQuality = when (this) {
    AudioQualityTier.Standard -> MusicQuality.Standard
    AudioQualityTier.High -> MusicQuality.High
    AudioQualityTier.Lossless -> MusicQuality.Lossless
    AudioQualityTier.HiResolution -> MusicQuality.HiResolution
    AudioQualityTier.Immersive -> MusicQuality.ImmersiveSurround
    AudioQualityTier.Master -> MusicQuality.UltraClearMaster
}

private fun MusicQuality.toTier(): AudioQualityTier = when (this) {
    MusicQuality.Standard -> AudioQualityTier.Standard
    MusicQuality.High -> AudioQualityTier.High
    MusicQuality.Lossless -> AudioQualityTier.Lossless
    MusicQuality.HiResolution -> AudioQualityTier.HiResolution
    MusicQuality.HighDefinitionSurround,
    MusicQuality.ImmersiveSurround -> AudioQualityTier.Immersive
    MusicQuality.UltraClearMaster -> AudioQualityTier.Master
}
