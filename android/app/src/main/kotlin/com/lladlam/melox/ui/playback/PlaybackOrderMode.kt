package com.lladlam.melox.ui.playback

import androidx.media3.common.Player

enum class PlaybackOrderMode {
    Shuffle,
    RepeatAll,
    RepeatOne,
    ;

    fun next(): PlaybackOrderMode = when (this) {
        Shuffle -> RepeatAll
        RepeatAll -> RepeatOne
        RepeatOne -> Shuffle
    }

    companion object {
        fun from(shuffleEnabled: Boolean, repeatMode: Int): PlaybackOrderMode = when {
            shuffleEnabled -> Shuffle
            repeatMode == Player.REPEAT_MODE_ONE -> RepeatOne
            else -> RepeatAll
        }
    }
}
