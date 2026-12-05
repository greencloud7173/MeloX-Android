package com.lladlam.melox.ui.theme

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class MeloXThemeMode {
    System,
    Light,
    Dark,
}

data class MeloXAppearanceSettings(
    val themeMode: MeloXThemeMode = MeloXThemeMode.System,
    val dynamicColor: Boolean = true,
)

/**
 * Presentation-only appearance preferences. Playback, provider and account
 * settings continue to live in their existing stores.
 */
object MeloXAppearance {
    private const val PreferencesName = "melox_appearance"
    private const val ThemeModeKey = "theme_mode"
    private const val DynamicColorKey = "dynamic_color"

    var settings by mutableStateOf(MeloXAppearanceSettings())
        private set

    private var initialized = false

    fun initialize(context: Context) {
        if (initialized) return
        initialized = true
        val preferences = preferences(context)
        val themeMode = runCatching {
            MeloXThemeMode.valueOf(
                preferences.getString(ThemeModeKey, MeloXThemeMode.System.name)
                    ?: MeloXThemeMode.System.name,
            )
        }.getOrDefault(MeloXThemeMode.System)
        settings = MeloXAppearanceSettings(
            themeMode = themeMode,
            dynamicColor = preferences.getBoolean(DynamicColorKey, true),
        )
    }

    fun setThemeMode(context: Context, mode: MeloXThemeMode) {
        preferences(context).edit().putString(ThemeModeKey, mode.name).apply()
        settings = settings.copy(themeMode = mode)
    }

    fun setDynamicColor(context: Context, enabled: Boolean) {
        preferences(context).edit().putBoolean(DynamicColorKey, enabled).apply()
        settings = settings.copy(dynamicColor = enabled)
    }

    private fun preferences(context: Context) = context.applicationContext
        .getSharedPreferences(PreferencesName, Context.MODE_PRIVATE)
}
