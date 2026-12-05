package com.lladlam.melox.ui.playback

import androidx.media3.common.Player
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackOrderModeTest {
    @Test
    fun `restored preferences map to the same three original modes`() {
        assertEquals(
            PlaybackOrderMode.Shuffle,
            PlaybackOrderMode.from(shuffleEnabled = true, repeatMode = Player.REPEAT_MODE_ALL),
        )
        assertEquals(
            PlaybackOrderMode.RepeatOne,
            PlaybackOrderMode.from(shuffleEnabled = false, repeatMode = Player.REPEAT_MODE_ONE),
        )
        assertEquals(
            PlaybackOrderMode.RepeatAll,
            PlaybackOrderMode.from(shuffleEnabled = false, repeatMode = Player.REPEAT_MODE_OFF),
        )
    }

    @Test
    fun `playback order follows the original cycle`() {
        assertEquals(PlaybackOrderMode.RepeatAll, PlaybackOrderMode.Shuffle.next())
        assertEquals(PlaybackOrderMode.RepeatOne, PlaybackOrderMode.RepeatAll.next())
        assertEquals(PlaybackOrderMode.Shuffle, PlaybackOrderMode.RepeatOne.next())
    }
}
