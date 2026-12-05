package com.lladlam.melox.ui.player

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lladlam.melox.core.lyrics.LyricsDocument
import com.lladlam.melox.core.lyrics.MeloXProviderLyricsLoader
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PlayerLyricsUiState(
    val mediaId: String? = null,
    val isLoading: Boolean = false,
    val document: LyricsDocument = LyricsDocument(emptyList()),
    val error: String? = null,
)

class PlayerLyricsViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val _uiState = MutableStateFlow(PlayerLyricsUiState())
    val uiState = _uiState.asStateFlow()

    private var loadJob: Job? = null

    fun load(
        mediaId: String?,
        title: String,
        artist: String,
        album: String,
        artworkUrl: String?,
        durationMs: Long,
    ) {
        if (mediaId.isNullOrBlank()) {
            loadJob?.cancel()
            _uiState.value = PlayerLyricsUiState()
            return
        }
        loadJob?.cancel()
        _uiState.value = PlayerLyricsUiState(
            mediaId = mediaId,
            isLoading = true,
        )
        loadJob = viewModelScope.launch {
            runCatching {
                MeloXProviderLyricsLoader.load(
                    context = appContext,
                    mediaId = mediaId,
                    title = title,
                    artist = artist,
                    album = album,
                    artworkUrl = artworkUrl,
                    durationMs = durationMs,
                    onUpgrade = { upgraded ->
                        _uiState.update { current ->
                            if (current.mediaId == mediaId) {
                                current.copy(document = upgraded)
                            } else {
                                current
                            }
                        }
                    },
                )
            }.onSuccess { document ->
                _uiState.update { current ->
                    if (current.mediaId == mediaId) {
                        current.copy(isLoading = false, document = document, error = null)
                    } else {
                        current
                    }
                }
            }.onFailure { error ->
                _uiState.update { current ->
                    if (current.mediaId == mediaId) {
                        current.copy(
                            isLoading = false,
                            document = LyricsDocument(emptyList()),
                            error = error.message ?: error::class.java.simpleName,
                        )
                    } else {
                        current
                    }
                }
            }
        }
    }
}
