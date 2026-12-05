package com.lladlam.melox.core.settings

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lladlam.melox.core.lyrics.LyricBindingStore

enum class MeloXSecondaryLyricMode { Auto, Translation, Romanization, NextLine, Hidden }
enum class MeloXSystemLyricTitleMode { LyricFirst, SongFirst }

/**
 * Process-visible settings required by playback and system integrations.
 *
 * UI-only appearance, navigation, animation, glass and player-shell settings
 * were removed with the legacy frontend.
 */
object MeloXSettingsRuntime {
    var showLyricTranslation by mutableStateOf(true)
        internal set
    var automaticLyricSelectionEnabled by mutableStateOf(true)
        internal set
    var lyricStrongBindingEnabled by mutableStateOf(false)
        internal set
    var showLyricRomanization by mutableStateOf(false)
        internal set
    var lyricAdvanceMs by mutableIntStateOf(0)
        internal set
    var lyricLanguage by mutableStateOf("system")
        internal set

    var systemLyricsEnabled by mutableStateOf(false)
        internal set
    var lyricNotificationsEnabled by mutableStateOf(false)
        internal set
    var systemLyricTitleMode by mutableStateOf(MeloXSystemLyricTitleMode.LyricFirst)
        internal set
    var lyricNotificationShowNextLine by mutableStateOf(false)
        internal set
    var lyricNotificationShowProgress by mutableStateOf(true)
        internal set
    var lyricNotificationShowArtwork by mutableStateOf(true)
        internal set
    var lyricNotificationBackgroundOnly by mutableStateOf(false)
        internal set
    var lyricNotificationDismissWhenPaused by mutableStateOf(true)
        internal set
    var lyricNotificationTitleTemplate by mutableStateOf("{lyric}")
        internal set
    var lyricNotificationSubtitleTemplate by mutableStateOf("{song} · {artist}")
        internal set
    var lyricNotificationFallback by mutableStateOf("{song} · {artist}")
        internal set

    var autoSyncWordLyricsEnabled by mutableStateOf(false)
        internal set
    var previousRestartsAfterFiveSeconds by mutableStateOf(true)
        internal set

    private var initialized = false

    fun initializeCritical(context: Context) = initialize(context)

    fun initialize(context: Context, force: Boolean = false) {
        if (initialized && !force) return
        initialized = true
        val app = context.applicationContext
        showLyricTranslation = MeloXSettingsPreferences.boolean(app, "lyrics_translation", true)
        automaticLyricSelectionEnabled = MeloXSettingsPreferences.boolean(app, "lyrics_auto_select", true)
        lyricStrongBindingEnabled =
            automaticLyricSelectionEnabled &&
                MeloXSettingsPreferences.boolean(app, "experimental_lyric_strong_binding", false)
        showLyricRomanization = MeloXSettingsPreferences.boolean(app, "lyrics_romanization", false)
        lyricAdvanceMs = MeloXSettingsPreferences.int(app, "lyrics_advance_ms", 0)
            .coerceIn(-5_000, 5_000)
        lyricLanguage = MeloXSettingsPreferences.string(app, "lyric_language", "system")
        systemLyricsEnabled = MeloXSettingsPreferences.boolean(app, "system_lyrics_enabled", false)
        lyricNotificationsEnabled =
            MeloXSettingsPreferences.boolean(app, "lyrics_notifications_enabled", false)
        systemLyricTitleMode = runCatching {
            MeloXSystemLyricTitleMode.valueOf(
                MeloXSettingsPreferences.string(
                    app,
                    "system_lyrics_title_mode",
                    MeloXSystemLyricTitleMode.LyricFirst.name,
                ),
            )
        }.getOrDefault(MeloXSystemLyricTitleMode.LyricFirst)
        lyricNotificationShowNextLine =
            MeloXSettingsPreferences.boolean(app, "lyrics_notification_next_line", false)
        lyricNotificationShowProgress =
            MeloXSettingsPreferences.boolean(app, "lyrics_notification_progress", true)
        lyricNotificationShowArtwork =
            MeloXSettingsPreferences.boolean(app, "lyrics_notification_artwork", true)
        lyricNotificationBackgroundOnly =
            MeloXSettingsPreferences.boolean(app, "lyrics_notification_background_only", false)
        lyricNotificationDismissWhenPaused =
            MeloXSettingsPreferences.boolean(app, "lyrics_notification_dismiss_paused", true)
        lyricNotificationTitleTemplate =
            MeloXSettingsPreferences.string(app, "lyrics_notification_title_template", "{lyric}")
        lyricNotificationSubtitleTemplate =
            MeloXSettingsPreferences.string(
                app,
                "lyrics_notification_subtitle_template",
                "{song} · {artist}",
            )
        lyricNotificationFallback =
            MeloXSettingsPreferences.string(app, "lyrics_notification_fallback", "{song} · {artist}")
        autoSyncWordLyricsEnabled =
            MeloXSettingsPreferences.boolean(app, "autosync_word_lyrics_enabled", false)
        previousRestartsAfterFiveSeconds =
            MeloXSettingsPreferences.boolean(app, "playback_previous_restarts", true)
    }
}

object MeloXSettingsPreferences {
    private const val NAME = "melox_app_settings"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    fun initialize(context: Context) = MeloXSettingsRuntime.initialize(context)

    fun initializeCritical(context: Context) = MeloXSettingsRuntime.initializeCritical(context)

    fun boolean(context: Context, key: String, default: Boolean = false): Boolean =
        prefs(context).getBoolean(key, default)

    fun string(context: Context, key: String, default: String = ""): String =
        prefs(context).getString(key, default) ?: default

    fun int(context: Context, key: String, default: Int = 0): Int =
        prefs(context).getInt(key, default)

    fun long(context: Context, key: String, default: Long = 0L): Long =
        prefs(context).getLong(key, default)

    fun number(context: Context, key: String, default: Float = 0f): Float =
        when (val value = prefs(context).all[key]) {
            is Float -> value
            is Int -> value.toFloat()
            is Long -> value.toFloat()
            is Double -> value.toFloat()
            else -> default
        }

    fun setBoolean(context: Context, key: String, value: Boolean) {
        val store = prefs(context)
        store.edit().putBoolean(key, value).apply()
        when (key) {
            "lyrics_auto_select" -> {
                MeloXSettingsRuntime.automaticLyricSelectionEnabled = value
                if (!value) {
                    store.edit().putBoolean("experimental_lyric_strong_binding", false).apply()
                    MeloXSettingsRuntime.lyricStrongBindingEnabled = false
                    LyricBindingStore.clear(context)
                }
            }
            "experimental_lyric_strong_binding" -> {
                MeloXSettingsRuntime.lyricStrongBindingEnabled = value
                if (!value) LyricBindingStore.clear(context)
            }
            "lyrics_translation" -> MeloXSettingsRuntime.showLyricTranslation = value
            "lyrics_romanization" -> MeloXSettingsRuntime.showLyricRomanization = value
            "system_lyrics_enabled" -> MeloXSettingsRuntime.systemLyricsEnabled = value
            "lyrics_notifications_enabled" -> MeloXSettingsRuntime.lyricNotificationsEnabled = value
            "lyrics_notification_next_line" ->
                MeloXSettingsRuntime.lyricNotificationShowNextLine = value
            "lyrics_notification_progress" ->
                MeloXSettingsRuntime.lyricNotificationShowProgress = value
            "lyrics_notification_artwork" ->
                MeloXSettingsRuntime.lyricNotificationShowArtwork = value
            "lyrics_notification_background_only" ->
                MeloXSettingsRuntime.lyricNotificationBackgroundOnly = value
            "lyrics_notification_dismiss_paused" ->
                MeloXSettingsRuntime.lyricNotificationDismissWhenPaused = value
            "autosync_word_lyrics_enabled" ->
                MeloXSettingsRuntime.autoSyncWordLyricsEnabled = value
            "playback_previous_restarts" ->
                MeloXSettingsRuntime.previousRestartsAfterFiveSeconds = value
        }
    }

    fun setInt(context: Context, key: String, value: Int) {
        prefs(context).edit().putInt(key, value).apply()
        when (key) {
            "lyrics_advance_ms" -> MeloXSettingsRuntime.lyricAdvanceMs = value.coerceIn(-5_000, 5_000)
        }
    }

    fun setString(context: Context, key: String, value: String) {
        prefs(context).edit().putString(key, value).apply()
        when (key) {
            "lyric_language" -> MeloXSettingsRuntime.lyricLanguage = value
            "system_lyrics_title_mode" -> {
                MeloXSettingsRuntime.systemLyricTitleMode = runCatching {
                    MeloXSystemLyricTitleMode.valueOf(value)
                }.getOrDefault(MeloXSystemLyricTitleMode.LyricFirst)
            }
            "lyrics_notification_title_template" ->
                MeloXSettingsRuntime.lyricNotificationTitleTemplate = value
            "lyrics_notification_subtitle_template" ->
                MeloXSettingsRuntime.lyricNotificationSubtitleTemplate = value
            "lyrics_notification_fallback" ->
                MeloXSettingsRuntime.lyricNotificationFallback = value
        }
    }

    fun setLong(context: Context, key: String, value: Long) {
        prefs(context).edit().putLong(key, value).apply()
    }
}
