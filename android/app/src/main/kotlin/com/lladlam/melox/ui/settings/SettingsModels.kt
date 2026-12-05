package com.lladlam.melox.ui.settings

import com.lladlam.melox.core.audio.MusicQuality
import com.lladlam.melox.core.music.model.MusicSource
import com.lladlam.melox.core.music.model.SourceId
import com.lladlam.melox.core.provider.lxuser.LxUserSourceRecord
import com.lladlam.melox.ui.theme.MeloXThemeMode

data class SettingsSourceOption(
    val id: SourceId,
    val title: String,
    val isPlugin: Boolean,
)

data class SettingsUiState(
    val selectedSourceId: SourceId = SourceId.fromBuiltIn(MusicSource.Netease),
    val selectedSourceName: String = MusicSource.Netease.displayName,
    val selectedSourceLoggedIn: Boolean = false,
    val selectedAccountId: String? = null,
    val selectedAccountName: String? = null,
    val sourceOptions: List<SettingsSourceOption> = emptyList(),
    val themeMode: MeloXThemeMode = MeloXThemeMode.System,
    val dynamicColor: Boolean = true,
    val dynamicColorSupported: Boolean = true,
    val quality: MusicQuality = MusicQuality.Standard,
    val networkQualityEnabled: Boolean = false,
    val wifiQuality: MusicQuality = MusicQuality.Standard,
    val mobileQuality: MusicQuality = MusicQuality.Standard,
    val shuffleEnabled: Boolean = false,
    val autoplayEnabled: Boolean = false,
    val autoMixEnabled: Boolean = false,
    val smartQueueEnabled: Boolean = false,
    val previousRestartsAfterFiveSeconds: Boolean = true,
    val automaticLyricSelection: Boolean = true,
    val showLyricTranslation: Boolean = true,
    val showLyricRomanization: Boolean = false,
    val systemLyricsEnabled: Boolean = false,
    val thirdPartySourcesEnabled: Boolean = false,
    val preferOfficialSource: Boolean = false,
    val aggregateSearchEnabled: Boolean = false,
    val aggregateSources: Set<MusicSource> = emptySet(),
    val lxSources: List<LxUserSourceRecord> = emptyList(),
    val nativePlugins: List<com.lladlam.melox.core.plugin.PluginManager.State> = emptyList(),
    val isNativePluginBusy: Boolean = false,
    val nativePluginMessage: String? = null,
    val isLxImporting: Boolean = false,
    val lxImportedCount: Int = 0,
    val lxImportFailures: List<String> = emptyList(),
    val versionName: String = "",
    val versionCode: Int = 0,
)
