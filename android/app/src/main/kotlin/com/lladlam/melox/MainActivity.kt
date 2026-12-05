package com.lladlam.melox

import android.graphics.Color
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.view.ViewTreeObserver
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lladlam.melox.core.remoteconfig.MeloXRemoteConfigConsent
import com.lladlam.melox.core.remoteconfig.MeloXRemoteConfigRuntime
import com.lladlam.melox.core.settings.MeloXSettingsPreferences
import com.lladlam.melox.platform.lyricon.MeloXLyriconBridge
import com.lladlam.melox.platform.xiaomi.HyperOsFocusBridge
import com.lladlam.melox.playback.MeloXPlaybackService
import com.lladlam.melox.ui.MeloXApp
import com.lladlam.melox.ui.navigation.MeloXNavigationPreferences
import com.lladlam.melox.ui.player.MeloXFloatingLyricsPip
import com.lladlam.melox.ui.player.MeloXFloatingLyricsPipScreen
import com.lladlam.melox.ui.player.PlayerLyricsViewModel
import com.lladlam.melox.ui.playback.PlaybackDockViewModel
import com.lladlam.melox.ui.theme.MeloXAppearance
import com.lladlam.melox.ui.theme.MeloXDisplayPreferences
import com.lladlam.melox.ui.theme.MeloXThemeMode
import com.lladlam.melox.ui.theme.MeloXTheme
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var openNowPlayingRequest by mutableIntStateOf(0)
    private var openRecognitionRequest by mutableIntStateOf(0)
    private val pipModeState = mutableStateOf(false)
    private val floatingLyricsPipHandler: (MeloXPlaybackService) -> Boolean = ::requestFloatingLyricsPip
    private val firstDraw = CompletableDeferred<Unit>()
    private var handledRemoteConfigForegroundSession = -1L

    override fun onCreate(savedInstanceState: Bundle?) {
        MeloXAppearance.initialize(applicationContext)
        val initialDark = when (MeloXAppearance.settings.themeMode) {
            MeloXThemeMode.System ->
                resources.configuration.uiMode and
                    android.content.res.Configuration.UI_MODE_NIGHT_MASK ==
                    android.content.res.Configuration.UI_MODE_NIGHT_YES
            MeloXThemeMode.Light -> false
            MeloXThemeMode.Dark -> true
        }
        setTheme(if (initialDark) R.style.Theme_MeloX_Dark else R.style.Theme_MeloX_Light)
        super.onCreate(savedInstanceState)
        consumeNavigationIntent(intent)
        MeloXNavigationPreferences.initialize(applicationContext)
        MeloXDisplayPreferences.initialize(applicationContext)
        MeloXFloatingLyricsPip.install(floatingLyricsPipHandler)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isStatusBarContrastEnforced = false
        }
        setContent {
            val playbackDockViewModel: PlaybackDockViewModel = viewModel()
            val appearance = MeloXAppearance.settings
            val darkTheme = when (appearance.themeMode) {
                MeloXThemeMode.System -> isSystemInDarkTheme()
                MeloXThemeMode.Light -> false
                MeloXThemeMode.Dark -> true
            }
            val view = LocalView.current
            val keepScreenOn = MeloXDisplayPreferences.keepScreenOn
            MeloXTheme(
                darkTheme = darkTheme,
                dynamicColor = appearance.dynamicColor,
            ) {
                val useDarkStatusBarIcons =
                    MaterialTheme.colorScheme.background.luminance() >= 0.5f
                SideEffect {
                    if (keepScreenOn) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                    WindowCompat.getInsetsController(window, view).apply {
                        isAppearanceLightStatusBars = useDarkStatusBarIcons
                        systemBarsBehavior =
                            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    }
                }
                if (pipModeState.value) {
                    MeloXFloatingLyricsPipScreen(
                        playback = playbackDockViewModel.uiState.collectAsStateWithLifecycle().value,
                        lyricsViewModel = viewModel<PlayerLyricsViewModel>(),
                    )
                } else {
                    MeloXApp(
                        playbackDockViewModel = playbackDockViewModel,
                        openNowPlayingRequest = openNowPlayingRequest,
                        openRecognitionRequest = openRecognitionRequest,
                    )
                }
            }
        }
        completeAfterFirstDraw()
        lifecycleScope.launch {
            firstDraw.await()
            delay(500L)
            runCatching { MeloXLyriconBridge.start(applicationContext) }
                .onFailure {
                    android.util.Log.w(
                        "MeloXStartup",
                        "Skipping optional Lyricon initialization",
                        it,
                    )
                }
        }
        lifecycleScope.launch {
            firstDraw.await()
            delay(500L)
            if (
                !MeloXSettingsPreferences.boolean(
                    applicationContext,
                    "hyperos_super_island_enabled",
                    false,
                )
            ) {
                return@launch
            }
            runCatching { HyperOsFocusBridge.prepareShizukuCompatibility(this@MainActivity) }
                .onFailure {
                    android.util.Log.w(
                        "MeloXStartup",
                        "Skipping optional Super Island initialization",
                        it,
                    )
                }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeNavigationIntent(intent)
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !isInPictureInPictureMode &&
            MeloXSettingsPreferences.boolean(
                applicationContext,
                "floating_lyrics_enabled",
                false,
            )
        ) {
            runCatching {
                enterPictureInPictureMode(
                    MeloXFloatingLyricsPip.params(this, isPlaying = false),
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val foregroundSession = MeloXAppVisibility.foregroundSessionId
        if (foregroundSession == handledRemoteConfigForegroundSession) return
        handledRemoteConfigForegroundSession = foregroundSession
        lifecycleScope.launch {
            firstDraw.await()
            delay(750L)
            if (!MeloXRemoteConfigConsent.enabled(applicationContext)) return@launch
            MeloXRemoteConfigRuntime.initializeAndRefresh(
                applicationContext,
                BuildConfig.VERSION_CODE,
                force = true,
            )
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration,
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        pipModeState.value = isInPictureInPictureMode
    }

    override fun onDestroy() {
        MeloXFloatingLyricsPip.uninstall(floatingLyricsPipHandler)
        super.onDestroy()
    }

    private fun consumeNavigationIntent(intent: Intent?) {
        when (intent?.action) {
            ACTION_OPEN_NOW_PLAYING -> openNowPlayingRequest += 1
            ACTION_OPEN_RECOGNITION -> openRecognitionRequest += 1
        }
    }

    private fun requestFloatingLyricsPip(service: MeloXPlaybackService): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        if (isInPictureInPictureMode) {
            moveTaskToBack(true)
            return true
        }
        return runCatching {
            enterPictureInPictureMode(
                MeloXFloatingLyricsPip.params(this, service.isPlaybackActive()),
            )
        }.isSuccess
    }

    private fun completeAfterFirstDraw() {
        val decorView = window.decorView
        val listener = object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                if (decorView.viewTreeObserver.isAlive) {
                    decorView.viewTreeObserver.removeOnPreDrawListener(this)
                }
                decorView.post { firstDraw.complete(Unit) }
                return true
            }
        }
        decorView.viewTreeObserver.addOnPreDrawListener(listener)
    }

    companion object {
        const val ACTION_OPEN_NOW_PLAYING =
            "com.lladlam.melox.action.OPEN_NOW_PLAYING"
        const val ACTION_OPEN_RECOGNITION =
            "com.lladlam.melox.action.OPEN_RECOGNITION"
    }
}
