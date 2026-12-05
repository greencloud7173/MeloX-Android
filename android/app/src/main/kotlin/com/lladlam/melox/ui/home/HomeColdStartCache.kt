package com.lladlam.melox.ui.home

import android.content.Context
import com.lladlam.melox.core.account.NeteaseSessionStore
import com.lladlam.melox.core.music.model.MusicSource
import com.lladlam.melox.core.music.model.SourceId
import com.lladlam.melox.core.music.provider.MusicProviderSelectionStore
import com.lladlam.melox.core.settings.MeloXSettingsPreferences
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Starts restoring the last Home screen as soon as the application process is
 * created. HomeViewModel can therefore initialize from memory instead of first
 * rendering an empty loading state and waiting for its own disk read.
 */
internal object HomeColdStartCache {
    private val started = AtomicBoolean(false)
    @Volatile
    private var state: Entry? = null

    fun prewarm(context: Context) {
        if (!started.compareAndSet(false, true)) return
        val appContext = context.applicationContext
        val key = currentHomeUiCacheKey(appContext)
        val snapshot = HomeCacheStore(appContext).loadBlocking(key)
        if (snapshot != null) state = Entry(key, snapshot)
    }

    fun current(context: Context): HomeContentSnapshot? {
        val key = currentHomeUiCacheKey(context.applicationContext)
        return state?.takeIf { it.key == key }?.snapshot
    }

    fun update(cacheKey: String, snapshot: HomeContentSnapshot) {
        state = Entry(cacheKey, snapshot)
    }

    private data class Entry(
        val key: String,
        val snapshot: HomeContentSnapshot,
    )
}

internal fun currentNeteaseHomeCacheKey(context: Context): String {
    val appContext = context.applicationContext
    val cookie = NeteaseSessionStore.readCookie(appContext)
    val area = MeloXSettingsPreferences.string(appContext, "music_area", "全部")
    val podcastsEnabled = MeloXSettingsPreferences.boolean(
        appContext,
        "feature_podcasts",
        true,
    )
    return buildNeteaseHomeCacheKey(cookie, area, podcastsEnabled)
}

internal fun currentHomeUiCacheKey(context: Context): String {
    val appContext = context.applicationContext
    val selectedSource = MusicProviderSelectionStore.selectedSourceId(appContext)
    return homeUiCacheKey(appContext, selectedSource)
}

internal fun homeUiCacheKey(context: Context, selectedSource: SourceId): String {
    val sourceScope = if (selectedSource.builtIn == MusicSource.Netease) {
        currentNeteaseHomeCacheKey(context)
    } else {
        "provider"
    }
    return "${selectedSource.value}|$sourceScope"
}
