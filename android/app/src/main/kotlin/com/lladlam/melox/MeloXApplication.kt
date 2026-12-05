package com.lladlam.melox

import android.app.Activity
import android.app.Application
import android.os.Bundle
import com.lladlam.melox.core.diagnostics.MeloXCrashStore
import com.lladlam.melox.core.network.MeloXHttpClient
import com.lladlam.melox.core.audio.MusicQualityPreferences
import com.lladlam.melox.core.audio.MusicQualityRuntime
import com.lladlam.melox.core.diagnostics.MeloXCrashRecorder
import com.lladlam.melox.core.settings.MeloXSettingsPreferences

class MeloXApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Isolated plugin workers must not initialize app accounts, caches or diagnostics.
        if (android.os.Process.myUid() != applicationInfo.uid) return
        // Install crash recording before any long-lived service or plugin worker starts.
        MeloXCrashRecorder.install(this)
        // 上游 0.6.2（806a23b）：持久化上次崩溃。
        // ⚠ 同一提交里的 `ShizukuXmsfNetworkHelper.installHiddenApiExemptions()` 未合：
        //    它随小米超级岛那批（b67a94c）一起改，与本地播放器 UI 冲突太大，单独摘会
        //    缺方法定义。需要小米适配时再连同 b67a94c 一起合。
        MeloXCrashStore.install(this)
        MeloXSettingsPreferences.initializeCritical(this)
        MeloXSettingsPreferences.initialize(this)
        com.lladlam.melox.ui.home.HomeColdStartCache.prewarm(this)
        MusicQualityRuntime.selected = MusicQualityPreferences.read(this)
        MeloXHttpClient.initialize(this)
        coil3.SingletonImageLoader.setSafe { context -> coil3.ImageLoader.Builder(context).components {
            add(com.lladlam.melox.core.plugin.PluginArtworkFetcher.Guard(context))
            add(com.lladlam.melox.core.plugin.PluginArtworkFetcher.Factory(context))
        }.build() }
        com.lladlam.melox.core.plugin.MeloXPlugins.start(this)
        registerActivityLifecycleCallbacks(MeloXAppVisibility)
        // Opt-in local MCP endpoint; loopback only and disabled by default.
        runCatching { com.lladlam.melox.platform.mcp.MeloXMcpRuntime.startIfEnabled(this) }
            .onFailure { android.util.Log.w("MeloXStartup", "Skipping local MCP server", it) }
        runCatching { com.lladlam.melox.playback.MeloXNetworkQualityMonitor.start(this) }
            .onFailure { android.util.Log.w("MeloXStartup", "Skipping network quality monitor", it) }
    }
}

object MeloXAppVisibility : Application.ActivityLifecycleCallbacks {
    @Volatile
    private var startedActivities = 0
    @Volatile
    private var foregroundSession = 0L
    @Volatile
    private var foreground = false
    val isForeground: Boolean get() = foreground
    val foregroundSessionId: Long get() = foregroundSession

    override fun onActivityStarted(activity: Activity) {
        traceActivity(activity, "started")
        val enteredForeground = startedActivities == 0
        if (enteredForeground) foregroundSession++
        startedActivities++
        foreground = startedActivities > 0
    }
    override fun onActivityStopped(activity: Activity) {
        traceActivity(activity, "stopped")
        startedActivities = (startedActivities - 1).coerceAtLeast(0)
        foreground = startedActivities > 0
    }
    private fun traceActivity(activity: Activity, event: String) {
        if (!BuildConfig.DEBUG) return
        android.util.Log.i(
            "MeloXLifecycle",
            "${activity.javaClass.simpleName}@${System.identityHashCode(activity)} " +
                "$event task=${activity.taskId} finishing=${activity.isFinishing} " +
                "changingConfig=${activity.isChangingConfigurations}",
        )
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
        traceActivity(activity, "created restored=${savedInstanceState != null}")
    }
    override fun onActivityResumed(activity: Activity) = Unit
    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {
        traceActivity(activity, "saved")
    }
    override fun onActivityDestroyed(activity: Activity) {
        traceActivity(activity, "destroyed")
    }
}
