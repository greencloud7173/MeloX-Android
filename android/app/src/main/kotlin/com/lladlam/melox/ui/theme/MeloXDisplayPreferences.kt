package com.lladlam.melox.ui.theme

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lladlam.melox.core.settings.MeloXSettingsPreferences

object MeloXDisplayPreferences {
    var keepScreenOn by mutableStateOf(false)
        private set
    var artworkMotionEnabled by mutableStateOf(true)
        private set
    var reduceMotion by mutableStateOf(false)
        private set

    fun initialize(context: Context) {
        keepScreenOn = MeloXSettingsPreferences.boolean(context, "keep_screen_on", false)
        artworkMotionEnabled = MeloXSettingsPreferences.boolean(context, "artwork_motion", true)
        reduceMotion = MeloXSettingsPreferences.boolean(context, "reduce_motion", false)
    }

    fun setKeepScreenOn(context: Context, enabled: Boolean) {
        keepScreenOn = enabled
        MeloXSettingsPreferences.setBoolean(context, "keep_screen_on", enabled)
    }

    fun setArtworkMotion(context: Context, enabled: Boolean) {
        artworkMotionEnabled = enabled
        MeloXSettingsPreferences.setBoolean(context, "artwork_motion", enabled)
    }

    fun setReduceMotion(context: Context, enabled: Boolean) {
        reduceMotion = enabled
        MeloXSettingsPreferences.setBoolean(context, "reduce_motion", enabled)
    }
}
