package com.lladlam.melox.ui.player

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lladlam.melox.core.audio.MusicQualityPreferences
import com.lladlam.melox.core.account.NeteaseSessionStore
import com.lladlam.melox.core.download.MeloXDownloadStore
import com.lladlam.melox.core.download.MeloXProviderDownloadStore
import com.lladlam.melox.core.model.SearchSong
import com.lladlam.melox.core.music.model.MusicPlaylistSummary
import com.lladlam.melox.core.music.model.MusicSource
import com.lladlam.melox.core.music.model.MusicTrack
import com.lladlam.melox.core.music.provider.FavoriteCapability
import com.lladlam.melox.core.music.provider.FavoriteStateCapability
import com.lladlam.melox.core.music.provider.MeloXMusicProviders
import com.lladlam.melox.core.music.provider.MeloXUnifiedFavorites
import com.lladlam.melox.core.music.provider.PlaylistWriteCapability
import com.lladlam.melox.core.network.MeloXMusicComment
import com.lladlam.melox.core.network.NeteaseSocialExtrasClient
import com.lladlam.melox.core.settings.MeloXSettingsPreferences
import com.lladlam.melox.playback.MeloXPlaybackService
import com.lladlam.melox.playback.toCommonTier
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PlayerActionsUiState(
    val isFavorite: Boolean = false,
    val favoriteResolved: Boolean = false,
    val isDownloaded: Boolean = false,
    val isDownloading: Boolean = false,
    val isBusy: Boolean = false,
    val playlistsLoading: Boolean = false,
    val writablePlaylists: List<MusicPlaylistSummary> = emptyList(),
    val sleepTimerEndMs: Long = 0L,
    val hotComments: List<MeloXMusicComment> = emptyList(),
    val comments: List<MeloXMusicComment> = emptyList(),
    val commentsTotal: Int = 0,
    val commentsLoading: Boolean = false,
    val commentsLoadingMore: Boolean = false,
    val commentsHasMore: Boolean = false,
    val selectedComment: MeloXMusicComment? = null,
    val replies: List<MeloXMusicComment> = emptyList(),
    val repliesTotal: Int = 0,
    val repliesLoading: Boolean = false,
    val repliesLoadingMore: Boolean = false,
    val repliesHasMore: Boolean = false,
    val message: String? = null,
)

class PlayerActionsViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val socialClient by lazy {
        NeteaseSocialExtrasClient(
            cookieProvider = { NeteaseSessionStore.readCookie(appContext) },
        )
    }
    private var commentsOffset = 0
    private var commentsBeforeTime = 0L
    private var repliesNextTime = -1L
    private var favoriteRefreshGeneration = 0L
    private var favoriteRefreshJob: Job? = null
    private var commentsJob: Job? = null
    private var commentsGeneration = 0L
    private var activeFavoriteTrackKey: String? = null
    private var resolvedFavoriteTrackKey: String? = null
    private val _uiState = MutableStateFlow(
        PlayerActionsUiState(
            sleepTimerEndMs = MeloXSettingsPreferences.long(
                appContext,
                MeloXPlaybackService.SLEEP_TIMER_END_KEY,
                0L,
            ),
        ),
    )
    val uiState = _uiState.asStateFlow()

    fun refresh(track: MusicTrack?) {
        val trackKey = track?.id?.let { "${it.sourceId.value}:${it.value}" }
        if (
            trackKey != null &&
            trackKey == activeFavoriteTrackKey &&
            (favoriteRefreshJob?.isActive == true || resolvedFavoriteTrackKey == trackKey)
        ) {
            return
        }
        favoriteRefreshJob?.cancel()
        val generation = ++favoriteRefreshGeneration
        activeFavoriteTrackKey = trackKey
        resolvedFavoriteTrackKey = null
        if (track == null) {
            _uiState.update {
                it.copy(
                    isFavorite = false,
                    favoriteResolved = false,
                    isDownloaded = false,
                )
            }
            return
        }
        _uiState.update {
            it.copy(
                isFavorite = false,
                favoriteResolved = false,
                isDownloaded = false,
            )
        }
        favoriteRefreshJob = viewModelScope.launch {
            val localFavoriteState = async(Dispatchers.IO) {
                MeloXUnifiedFavorites.contains(appContext, track)
            }
            val downloadState = async(Dispatchers.IO) { readDownloadState(track) }
            val cloudFavorite = async(Dispatchers.IO) {
                runCatching { readFavorite(track) }
                    .getOrNull()
            }
            val localFavorite = localFavoriteState.await()
            if (generation != favoriteRefreshGeneration) return@launch
            _uiState.update {
                it.copy(
                    isFavorite = localFavorite,
                    favoriteResolved = localFavorite,
                )
            }
            val resolvedDownloadState = downloadState.await()
            if (generation != favoriteRefreshGeneration) return@launch
            _uiState.update {
                it.copy(
                    isDownloaded = resolvedDownloadState.first,
                    isDownloading = resolvedDownloadState.second,
                    sleepTimerEndMs = sleepTimerEnd(),
                )
            }
            val resolvedCloudFavorite = cloudFavorite.await() ?: localFavorite
            if (generation != favoriteRefreshGeneration) return@launch
            resolvedFavoriteTrackKey = trackKey
            _uiState.update {
                it.copy(
                    isFavorite = resolvedCloudFavorite,
                    favoriteResolved = true,
                )
            }
        }
    }

    fun toggleFavorite(track: MusicTrack) {
        favoriteRefreshJob?.cancel()
        favoriteRefreshGeneration++
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, message = null) }
            try {
                val desired = !_uiState.value.isFavorite
                withContext(Dispatchers.IO) { writeFavorite(track, desired) }
                _uiState.update {
                    it.copy(
                        isFavorite = desired,
                        favoriteResolved = true,
                        isBusy = false,
                    )
                }
                resolvedFavoriteTrackKey = activeFavoriteTrackKey
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        message = error.message ?: error::class.java.simpleName,
                    )
                }
            }
        }
    }

    fun toggleDownload(track: MusicTrack) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, message = null) }
            try {
                val downloadState = withContext(Dispatchers.IO) { readDownloadState(track) }
                if (downloadState.first) {
                    withContext(Dispatchers.IO) { removeDownload(track) }
                    _uiState.update {
                        it.copy(
                            isDownloaded = false,
                            isDownloading = false,
                            isBusy = false,
                        )
                    }
                } else {
                    withContext(Dispatchers.IO) { startDownload(track) }
                    _uiState.update {
                        it.copy(
                            isDownloaded = false,
                            isDownloading = true,
                            isBusy = false,
                            message = "下载已开始",
                        )
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        message = error.message ?: error::class.java.simpleName,
                    )
                }
            }
        }
    }

    fun loadWritablePlaylists(track: MusicTrack) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    playlistsLoading = true,
                    writablePlaylists = emptyList(),
                    message = null,
                )
            }
            try {
                val provider = MeloXMusicProviders.create(appContext)[track.id.sourceId]
                    ?: error("${track.id.sourceId.displayName} 当前不可用")
                val capability = provider as? PlaylistWriteCapability
                    ?: error("${provider.displayName} 暂不支持写入歌单")
                val playlists = withContext(Dispatchers.IO) {
                    capability.writablePlaylists(page = 1, pageSize = 100).items
                }
                _uiState.update {
                    it.copy(
                        playlistsLoading = false,
                        writablePlaylists = playlists,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                _uiState.update {
                    it.copy(
                        playlistsLoading = false,
                        message = error.message ?: error::class.java.simpleName,
                    )
                }
            }
        }
    }

    fun loadComments(track: MusicTrack?) {
        commentsJob?.cancel()
        val generation = ++commentsGeneration
        val songId = neteaseSongId(track)
        if (songId == null) {
            _uiState.update {
                it.copy(
                    commentsLoading = false,
                    hotComments = emptyList(),
                    comments = emptyList(),
                    commentsTotal = 0,
                    commentsHasMore = false,
                )
            }
            return
        }
        commentsOffset = 0
        commentsBeforeTime = 0L
        _uiState.update {
            it.copy(
                commentsLoading = true,
                commentsLoadingMore = false,
                hotComments = emptyList(),
                comments = emptyList(),
                commentsTotal = 0,
                commentsHasMore = false,
                selectedComment = null,
                replies = emptyList(),
                message = null,
            )
        }
        commentsJob = viewModelScope.launch {
            try {
                val page = withContext(Dispatchers.IO) {
                    socialClient.songComments(songId = songId)
                }
                if (generation != commentsGeneration) return@launch
                commentsOffset = page.nextOffset
                commentsBeforeTime = page.beforeTime
                _uiState.update {
                    it.copy(
                        commentsLoading = false,
                        hotComments = page.hotComments,
                        comments = page.comments,
                        commentsTotal = page.totalCount,
                        commentsHasMore = page.hasMore,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                if (generation != commentsGeneration) return@launch
                _uiState.update {
                    it.copy(
                        commentsLoading = false,
                        message = error.message ?: error::class.java.simpleName,
                    )
                }
            }
        }
    }

    fun loadMoreComments(track: MusicTrack?) {
        val songId = neteaseSongId(track) ?: return
        if (_uiState.value.commentsLoading || _uiState.value.commentsLoadingMore) return
        val generation = commentsGeneration
        _uiState.update { it.copy(commentsLoadingMore = true) }
        viewModelScope.launch {
            try {
                val page = withContext(Dispatchers.IO) {
                    socialClient.songComments(
                        songId = songId,
                        offset = commentsOffset,
                        beforeTime = commentsBeforeTime,
                    )
                }
                if (generation != commentsGeneration) return@launch
                commentsOffset = page.nextOffset
                commentsBeforeTime = page.beforeTime
                _uiState.update {
                    val existing = it.comments.map(MeloXMusicComment::id).toSet()
                    it.copy(
                        commentsLoadingMore = false,
                        comments = it.comments + page.comments.filterNot { comment ->
                            comment.id in existing
                        },
                        commentsTotal = page.totalCount,
                        commentsHasMore = page.hasMore,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                if (generation != commentsGeneration) return@launch
                _uiState.update {
                    it.copy(
                        commentsLoadingMore = false,
                        message = error.message ?: error::class.java.simpleName,
                    )
                }
            }
        }
    }

    fun loadCommentReplies(
        track: MusicTrack?,
        comment: MeloXMusicComment,
    ) {
        val songId = neteaseSongId(track) ?: return
        repliesNextTime = -1L
        _uiState.update {
            it.copy(
                selectedComment = comment,
                replies = emptyList(),
                repliesTotal = comment.replyCount,
                repliesLoading = true,
                repliesLoadingMore = false,
                repliesHasMore = false,
            )
        }
        loadRepliesPage(songId = songId, parent = comment, append = false)
    }

    fun loadMoreCommentReplies(track: MusicTrack?) {
        val songId = neteaseSongId(track) ?: return
        val parent = _uiState.value.selectedComment ?: return
        if (_uiState.value.repliesLoading || _uiState.value.repliesLoadingMore) return
        _uiState.update { it.copy(repliesLoadingMore = true) }
        loadRepliesPage(songId = songId, parent = parent, append = true)
    }

    fun addToPlaylist(
        track: MusicTrack,
        playlist: MusicPlaylistSummary,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, message = null) }
            try {
                val provider = MeloXMusicProviders.create(appContext)[track.id.sourceId]
                    ?: error("${track.id.sourceId.displayName} 当前不可用")
                val capability = provider as? PlaylistWriteCapability
                    ?: error("${provider.displayName} 暂不支持写入歌单")
                withContext(Dispatchers.IO) {
                    capability.addTrackToPlaylist(track, playlist)
                }
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        message = "已添加到 ${playlist.title}",
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        message = error.message ?: error::class.java.simpleName,
                    )
                }
            }
        }
    }

    fun setSleepTimer(minutes: Int) {
        val end = System.currentTimeMillis() + minutes.coerceAtLeast(1) * 60_000L
        MeloXSettingsPreferences.setLong(
            appContext,
            MeloXPlaybackService.SLEEP_TIMER_END_KEY,
            end,
        )
        _uiState.update { it.copy(sleepTimerEndMs = end) }
    }

    fun cancelSleepTimer() {
        MeloXSettingsPreferences.setLong(
            appContext,
            MeloXPlaybackService.SLEEP_TIMER_END_KEY,
            0L,
        )
        _uiState.update { it.copy(sleepTimerEndMs = 0L) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }

    private suspend fun readFavorite(track: MusicTrack): Boolean {
        val provider = MeloXMusicProviders.create(appContext)[track.id.sourceId]
        return when (provider) {
            is FavoriteStateCapability -> provider.isFavorite(track)
            is FavoriteCapability -> MeloXUnifiedFavorites.contains(appContext, track)
            else -> MeloXUnifiedFavorites.contains(appContext, track)
        }
    }

    private suspend fun writeFavorite(track: MusicTrack, favorite: Boolean) {
        val provider = MeloXMusicProviders.create(appContext)[track.id.sourceId]
        if (provider is FavoriteCapability) {
            provider.setFavorite(track, favorite)
            MeloXUnifiedFavorites.set(appContext, track, favorite)
        } else {
            MeloXUnifiedFavorites.set(appContext, track, favorite)
        }
    }

    private fun readDownloadState(track: MusicTrack): Pair<Boolean, Boolean> {
        val legacyId = track.id.takeIf { it.sourceId.builtIn == MusicSource.Netease }
            ?.value
            ?.toLongOrNull()
        val providerDownloads = MeloXProviderDownloadStore.get(appContext)
        val legacyDownloads = MeloXDownloadStore.get(appContext)
        val downloaded = providerDownloads.recordFor(track.id) != null ||
            (legacyId != null && legacyDownloads.contains(legacyId))
        val downloading = providerDownloads.isDownloading(track.id) ||
            (legacyId != null && legacyDownloads.isDownloading(legacyId))
        return downloaded to downloading
    }

    private fun startDownload(track: MusicTrack) {
        val legacyId = track.id.takeIf { it.sourceId.builtIn == MusicSource.Netease }
            ?.value
            ?.toLongOrNull()
        if (legacyId != null) {
            MeloXDownloadStore.get(appContext).start(
                song = track.toSearchSong(legacyId),
                quality = MusicQualityPreferences.read(appContext),
            )
        } else {
            MeloXProviderDownloadStore.get(appContext).start(
                track = track,
                quality = MusicQualityPreferences.read(appContext).toCommonTier(),
            )
        }
    }

    private fun removeDownload(track: MusicTrack) {
        MeloXProviderDownloadStore.get(appContext).remove(track.id)
        track.id.takeIf { it.sourceId.builtIn == MusicSource.Netease }
            ?.value
            ?.toLongOrNull()
            ?.let { MeloXDownloadStore.get(appContext).remove(it) }
    }

    private fun sleepTimerEnd(): Long =
        MeloXSettingsPreferences.long(
            appContext,
            MeloXPlaybackService.SLEEP_TIMER_END_KEY,
            0L,
        ).takeIf { it > System.currentTimeMillis() } ?: 0L

    private fun loadRepliesPage(
        songId: Long,
        parent: MeloXMusicComment,
        append: Boolean,
    ) {
        viewModelScope.launch {
            try {
                val page = withContext(Dispatchers.IO) {
                    socialClient.songCommentReplies(
                        songId = songId,
                        parentCommentId = parent.id,
                        time = repliesNextTime,
                    )
                }
                repliesNextTime = page.nextTime
                _uiState.update {
                    val existing = if (append) it.replies.map(MeloXMusicComment::id).toSet() else emptySet()
                    it.copy(
                        repliesLoading = false,
                        repliesLoadingMore = false,
                        replies = if (append) {
                            it.replies + page.replies.filterNot { reply -> reply.id in existing }
                        } else {
                            page.replies
                        },
                        repliesTotal = page.totalCount,
                        repliesHasMore = page.hasMore,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                _uiState.update {
                    it.copy(
                        repliesLoading = false,
                        repliesLoadingMore = false,
                        message = error.message ?: error::class.java.simpleName,
                    )
                }
            }
        }
    }

    private fun neteaseSongId(track: MusicTrack?): Long? =
        track?.id
            ?.takeIf { it.sourceId.builtIn == MusicSource.Netease }
            ?.value
            ?.toLongOrNull()
            ?.takeIf { it > 0L }

    private fun MusicTrack.toSearchSong(neteaseId: Long) = SearchSong(
        id = neteaseId,
        name = title,
        artists = artistText,
        album = album?.name.orEmpty(),
        artworkUrl = artworkUrl,
        durationMs = durationMs ?: 0L,
    )
}
