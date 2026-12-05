package com.lladlam.melox.ui.settings

import android.app.Application
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import com.lladlam.melox.BuildConfig
import com.lladlam.melox.core.audio.MeloXNetworkQualityPolicy
import com.lladlam.melox.core.audio.MusicQuality
import com.lladlam.melox.core.audio.MusicQualityPreferences
import com.lladlam.melox.core.account.NeteaseSessionStore
import com.lladlam.melox.core.music.model.MusicAuthenticationState
import com.lladlam.melox.core.music.model.MusicSource
import com.lladlam.melox.core.music.provider.AuthenticationCapability
import com.lladlam.melox.core.music.provider.MeloXMusicProviders
import com.lladlam.melox.core.music.provider.MusicProviderSelectionStore
import com.lladlam.melox.core.music.provider.ThirdPartyMusicSourceConsentStore
import com.lladlam.melox.core.music.provider.UserLibraryCapability
import com.lladlam.melox.core.music.model.SourceId
import com.lladlam.melox.core.network.MeloXHttpClient
import com.lladlam.melox.core.network.NeteaseSearchClient
import com.lladlam.melox.core.plugin.MeloXPlugins
import com.lladlam.melox.core.plugin.PluginArchiveReader
import com.lladlam.melox.core.plugin.PluginManager
import com.lladlam.melox.core.provider.lxuser.LxUserSourceStore
import com.lladlam.melox.core.settings.MeloXSettingsPreferences
import com.lladlam.melox.core.settings.MeloXSettingsRuntime
import com.lladlam.melox.playback.MeloXPlaybackModePreferences
import com.lladlam.melox.ui.account.MeloXAccountEvents
import com.lladlam.melox.ui.theme.MeloXAppearance
import com.lladlam.melox.ui.theme.MeloXThemeMode
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.lifecycle.viewModelScope
import okhttp3.Request

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val pluginManager = MeloXPlugins.get(appContext)
    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState = _uiState.asStateFlow()
    private var accountJob: Job? = null

    init {
        MeloXAppearance.initialize(appContext)
        MeloXSettingsRuntime.initialize(appContext)
        MeloXPlaybackModePreferences.initialize(appContext)
        viewModelScope.launch {
            pluginManager.plugins.collect { plugins ->
                _uiState.update {
                    it.copy(nativePlugins = plugins.values.sortedBy { state -> state.manifest.name })
                }
            }
        }
        viewModelScope.launch {
            MeloXAccountEvents.revision.drop(1).collect { refresh() }
        }
        refresh()
    }

    fun refresh() {
        val selectedSourceId = MusicProviderSelectionStore.selectedSourceId(appContext)
        val sourceOptions = loadSourceOptions(selectedSourceId)
        val appearance = MeloXAppearance.settings
        val quality = MusicQualityPreferences.read(appContext)
        val current = _uiState.value
        val keepAccount = current.selectedSourceId == selectedSourceId
        val neteaseLoggedInHint = selectedSourceId.builtIn == com.lladlam.melox.core.music.model.MusicSource.Netease &&
            NeteaseSessionStore.containsMusicU(NeteaseSessionStore.readCookie(appContext))
        _uiState.value = SettingsUiState(
            selectedSourceId = selectedSourceId,
            selectedSourceName = sourceOptions.firstOrNull { it.id == selectedSourceId }?.title
                ?: selectedSourceId.displayName,
            selectedSourceLoggedIn = if (keepAccount) current.selectedSourceLoggedIn else neteaseLoggedInHint,
            selectedAccountId = if (keepAccount) current.selectedAccountId else null,
            selectedAccountName = if (keepAccount) current.selectedAccountName else null,
            sourceOptions = sourceOptions,
            themeMode = appearance.themeMode,
            dynamicColor = appearance.dynamicColor,
            dynamicColorSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
            quality = quality,
            networkQualityEnabled = MeloXNetworkQualityPolicy.isEnabled(appContext),
            wifiQuality = MeloXNetworkQualityPolicy.wifiQuality(appContext),
            mobileQuality = MeloXNetworkQualityPolicy.mobileQuality(appContext),
            shuffleEnabled = MeloXPlaybackModePreferences.shuffle(appContext),
            autoplayEnabled = MeloXPlaybackModePreferences.autoplay(appContext),
            autoMixEnabled = MeloXPlaybackModePreferences.autoMix(appContext),
            smartQueueEnabled = MeloXPlaybackModePreferences.smartQueue(appContext),
            previousRestartsAfterFiveSeconds =
                MeloXSettingsRuntime.previousRestartsAfterFiveSeconds,
            automaticLyricSelection = MeloXSettingsRuntime.automaticLyricSelectionEnabled,
            showLyricTranslation = MeloXSettingsRuntime.showLyricTranslation,
            showLyricRomanization = MeloXSettingsRuntime.showLyricRomanization,
            systemLyricsEnabled = MeloXSettingsRuntime.systemLyricsEnabled,
            thirdPartySourcesEnabled = ThirdPartyMusicSourceConsentStore.enabled(appContext),
            preferOfficialSource = ThirdPartyMusicSourceConsentStore.membershipFallbackOnly(appContext),
            aggregateSearchEnabled = MusicProviderSelectionStore.unifiedEnabled(appContext),
            aggregateSources = MusicProviderSelectionStore.unifiedSources(appContext),
            lxSources = LxUserSourceStore.list(appContext),
            nativePlugins = pluginManager.plugins.value.values.sortedBy { it.manifest.name },
            isNativePluginBusy = current.isNativePluginBusy,
            nativePluginMessage = current.nativePluginMessage,
            versionName = BuildConfig.VERSION_NAME,
            versionCode = BuildConfig.VERSION_CODE,
        )
        refreshSelectedAccount(selectedSourceId)
    }

    private fun refreshSelectedAccount(sourceId: SourceId) {
        accountJob?.cancel()
        accountJob = viewModelScope.launch {
            val account = withContext(Dispatchers.IO) { resolveSelectedAccount(sourceId) }
            if (_uiState.value.selectedSourceId != sourceId) return@launch
            _uiState.update {
                it.copy(
                    selectedSourceLoggedIn = account.loggedIn,
                    selectedAccountId = account.accountId,
                    selectedAccountName = account.accountName,
                )
            }
        }
    }

    private suspend fun resolveSelectedAccount(sourceId: SourceId): SelectedAccount {
        if (sourceId.builtIn == com.lladlam.melox.core.music.model.MusicSource.Netease) {
            val cookie = NeteaseSessionStore.readCookie(appContext)
            if (!NeteaseSessionStore.containsMusicU(cookie)) return SelectedAccount()
            val profile = runCatching {
                NeteaseSearchClient(cookieProvider = { cookie }).accountProfile()
            }.getOrNull()
            return SelectedAccount(
                loggedIn = true,
                accountId = profile?.userId?.toString(),
                accountName = profile?.nickname,
            )
        }
        val provider = MeloXMusicProviders.create(appContext)[sourceId] ?: return SelectedAccount()
        if (provider is AuthenticationCapability) {
            return when (val status = provider.authenticationStatus()) {
                is MusicAuthenticationState.SignedIn -> SelectedAccount(
                    loggedIn = true,
                    accountId = status.account.id,
                    accountName = status.account.displayName,
                )
                MusicAuthenticationState.NotRequired -> SelectedAccount(loggedIn = true)
                MusicAuthenticationState.SignedOut,
                is MusicAuthenticationState.Expired,
                -> SelectedAccount()
            }
        }
        val summary = (provider as? UserLibraryCapability)?.let { runCatching { it.accountSummary() }.getOrNull() }
            ?: return SelectedAccount()
        return SelectedAccount(
            loggedIn = true,
            accountId = summary.id,
            accountName = summary.displayName,
        )
    }

    fun selectSource(sourceId: SourceId) {
        MusicProviderSelectionStore.setSelectedSourceId(appContext, sourceId)
        refresh()
    }

    fun setThemeMode(mode: MeloXThemeMode) {
        MeloXAppearance.setThemeMode(appContext, mode)
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        MeloXAppearance.setDynamicColor(appContext, enabled)
        _uiState.update { it.copy(dynamicColor = enabled) }
    }

    fun setQuality(quality: MusicQuality) {
        MusicQualityPreferences.write(appContext, quality)
        _uiState.update { state ->
            val networkEnabled = state.networkQualityEnabled
            state.copy(
                quality = quality,
                wifiQuality = if (networkEnabled) state.wifiQuality else quality,
                mobileQuality = if (networkEnabled) state.mobileQuality else quality,
            )
        }
    }

    fun setNetworkQualityEnabled(enabled: Boolean) {
        MeloXNetworkQualityPolicy.setEnabled(appContext, enabled)
        _uiState.update {
            it.copy(
                networkQualityEnabled = enabled,
                wifiQuality = if (enabled) {
                    MeloXNetworkQualityPolicy.wifiQuality(appContext)
                } else {
                    it.quality
                },
                mobileQuality = if (enabled) {
                    MeloXNetworkQualityPolicy.mobileQuality(appContext)
                } else {
                    it.quality
                },
            )
        }
    }

    fun setWifiQuality(quality: MusicQuality) {
        MeloXNetworkQualityPolicy.setWifiQuality(appContext, quality)
        _uiState.update { it.copy(wifiQuality = quality) }
    }

    fun setMobileQuality(quality: MusicQuality) {
        MeloXNetworkQualityPolicy.setMobileQuality(appContext, quality)
        _uiState.update { it.copy(mobileQuality = quality) }
    }

    fun setShuffleEnabled(enabled: Boolean) {
        MeloXPlaybackModePreferences.setShuffle(appContext, enabled)
        _uiState.update { it.copy(shuffleEnabled = enabled) }
    }

    fun setAutoplayEnabled(enabled: Boolean) {
        MeloXPlaybackModePreferences.setAutoplay(appContext, enabled)
        _uiState.update { it.copy(autoplayEnabled = enabled) }
    }

    fun setAutoMixEnabled(enabled: Boolean) {
        MeloXPlaybackModePreferences.setAutoMix(appContext, enabled)
        _uiState.update { it.copy(autoMixEnabled = enabled) }
    }

    fun setSmartQueueEnabled(enabled: Boolean) {
        if (enabled && !_uiState.value.autoMixEnabled) return
        MeloXPlaybackModePreferences.setSmartQueue(appContext, enabled)
        _uiState.update { it.copy(smartQueueEnabled = enabled) }
    }

    fun setPreviousRestartsAfterFiveSeconds(enabled: Boolean) {
        MeloXSettingsPreferences.setBoolean(appContext, "playback_previous_restarts", enabled)
        _uiState.update { it.copy(previousRestartsAfterFiveSeconds = enabled) }
    }

    fun setAutomaticLyricSelection(enabled: Boolean) {
        MeloXSettingsPreferences.setBoolean(appContext, "lyrics_auto_select", enabled)
        _uiState.update { it.copy(automaticLyricSelection = enabled) }
    }

    fun setShowLyricTranslation(enabled: Boolean) {
        MeloXSettingsPreferences.setBoolean(appContext, "lyrics_translation", enabled)
        _uiState.update { it.copy(showLyricTranslation = enabled) }
    }

    fun setShowLyricRomanization(enabled: Boolean) {
        MeloXSettingsPreferences.setBoolean(appContext, "lyrics_romanization", enabled)
        _uiState.update { it.copy(showLyricRomanization = enabled) }
    }

    fun setSystemLyricsEnabled(enabled: Boolean) {
        MeloXSettingsPreferences.setBoolean(appContext, "system_lyrics_enabled", enabled)
        _uiState.update { it.copy(systemLyricsEnabled = enabled) }
    }

    fun setPreferOfficialSource(enabled: Boolean) {
        ThirdPartyMusicSourceConsentStore.setMembershipFallbackOnly(appContext, enabled)
        _uiState.update { it.copy(preferOfficialSource = enabled) }
    }

    fun setAggregateSearchEnabled(enabled: Boolean) {
        MusicProviderSelectionStore.setUnifiedEnabled(appContext, enabled)
        _uiState.update {
            it.copy(
                aggregateSearchEnabled = enabled,
                aggregateSources = MusicProviderSelectionStore.unifiedSources(appContext),
            )
        }
    }

    fun setAggregateSourceEnabled(source: MusicSource, enabled: Boolean) {
        val sources = MusicProviderSelectionStore.setUnifiedSourceEnabled(appContext, source, enabled)
        _uiState.update { it.copy(aggregateSources = sources) }
    }

    fun acceptThirdPartySources() {
        ThirdPartyMusicSourceConsentStore.accept(appContext)
        _uiState.update { it.copy(thirdPartySourcesEnabled = true) }
    }

    fun disableThirdPartySources() {
        ThirdPartyMusicSourceConsentStore.reject(appContext)
        _uiState.update {
            it.copy(
                thirdPartySourcesEnabled = false,
                isLxImporting = false,
                lxImportedCount = 0,
                lxImportFailures = emptyList(),
            )
        }
    }

    fun importLxScripts(scripts: List<String>) {
        if (scripts.isEmpty() || _uiState.value.isLxImporting) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLxImporting = true,
                    lxImportedCount = 0,
                    lxImportFailures = emptyList(),
                )
            }
            val failures = mutableListOf<String>()
            var imported = 0
            withContext(Dispatchers.IO) {
                require(ThirdPartyMusicSourceConsentStore.enabled(appContext)) {
                    "请先同意第三方音乐源使用说明"
                }
                scripts.forEachIndexed { index, script ->
                    runCatching { LxUserSourceStore.import(appContext, script) }
                        .onSuccess { imported++ }
                        .onFailure {
                            failures += "第 ${index + 1} 个文件：${it.message ?: "导入失败"}"
                        }
                }
            }
            _uiState.update {
                it.copy(
                    isLxImporting = false,
                    lxSources = LxUserSourceStore.list(appContext),
                    lxImportedCount = imported,
                    lxImportFailures = failures,
                )
            }
        }
    }

    fun importLxUrl(url: String) {
        if (_uiState.value.isLxImporting) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLxImporting = true,
                    lxImportedCount = 0,
                    lxImportFailures = emptyList(),
                )
            }
            val failure = withContext(Dispatchers.IO) {
                runCatching {
                    require(ThirdPartyMusicSourceConsentStore.enabled(appContext)) {
                        "请先同意第三方音乐源使用说明"
                    }
                    require(url.startsWith("https://") || url.startsWith("http://")) {
                        "请输入有效的 HTTP(S) 音乐源地址"
                    }
                    val client = MeloXHttpClient.thirdPartyAndMedia.newBuilder()
                        .callTimeout(20, TimeUnit.SECONDS)
                        .build()
                    val script = client.newCall(Request.Builder().url(url).build()).execute().use { response ->
                        if (!response.isSuccessful) error("下载失败：HTTP ${response.code}")
                        require(
                            response.body.contentLength() <= LxUserSourceStore.MaxScriptBytes &&
                                !response.body.source().request(LxUserSourceStore.MaxScriptBytes + 1),
                        ) {
                            "音乐源脚本过大（最大 9 MB）"
                        }
                        response.body.string()
                    }
                    LxUserSourceStore.import(appContext, script)
                    null
                }.getOrElse { it.message ?: "导入失败" }
            }
            _uiState.update {
                it.copy(
                    isLxImporting = false,
                    lxSources = LxUserSourceStore.list(appContext),
                    lxImportedCount = if (failure == null) 1 else 0,
                    lxImportFailures = failure?.let(::listOf).orEmpty(),
                )
            }
        }
    }

    fun removeLxSource(id: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { LxUserSourceStore.remove(appContext, id) }
            _uiState.update {
                it.copy(
                    lxSources = LxUserSourceStore.list(appContext),
                    lxImportedCount = 0,
                    lxImportFailures = emptyList(),
                )
            }
        }
    }

    fun clearLxImportResult() {
        _uiState.update {
            it.copy(
                lxImportedCount = 0,
                lxImportFailures = emptyList(),
            )
        }
    }

    fun installNativePlugin(archive: ByteArray) {
        if (archive.isEmpty() || _uiState.value.isNativePluginBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isNativePluginBusy = true, nativePluginMessage = null) }
            try {
                val parsed = withContext(Dispatchers.IO) { PluginArchiveReader.read(archive) }
                withContext(Dispatchers.IO) {
                    if (pluginManager.plugins.value.containsKey(parsed.manifest.sourceId)) {
                        pluginManager.update(parsed.manifest.sourceId, archive)
                    } else {
                        pluginManager.install(archive)
                    }
                }
                _uiState.update {
                    it.copy(
                        isNativePluginBusy = false,
                        nativePluginMessage = "${parsed.manifest.name} · ${parsed.manifest.version}",
                    )
                }
                refresh()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                _uiState.update {
                    it.copy(
                        isNativePluginBusy = false,
                        nativePluginMessage = error.message ?: error::class.java.simpleName,
                    )
                }
            }
        }
    }

    fun setNativePluginEnabled(sourceId: SourceId, enabled: Boolean) {
        if (_uiState.value.isNativePluginBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isNativePluginBusy = true, nativePluginMessage = null) }
            try {
                if (!enabled && MusicProviderSelectionStore.selectedSourceId(appContext) == sourceId) {
                    MusicProviderSelectionStore.setSelectedSourceId(
                        appContext,
                        SourceId.fromBuiltIn(MusicSource.Netease),
                    )
                }
                withContext(Dispatchers.IO) {
                    if (enabled) pluginManager.enable(sourceId) else pluginManager.disable(sourceId)
                }
                _uiState.update { it.copy(isNativePluginBusy = false) }
                refresh()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                _uiState.update {
                    it.copy(
                        isNativePluginBusy = false,
                        nativePluginMessage = error.message ?: error::class.java.simpleName,
                    )
                }
            }
        }
    }

    fun uninstallNativePlugin(sourceId: SourceId) {
        if (_uiState.value.isNativePluginBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isNativePluginBusy = true, nativePluginMessage = null) }
            try {
                if (MusicProviderSelectionStore.selectedSourceId(appContext) == sourceId) {
                    MusicProviderSelectionStore.setSelectedSourceId(
                        appContext,
                        SourceId.fromBuiltIn(MusicSource.Netease),
                    )
                }
                withContext(Dispatchers.IO) { pluginManager.uninstall(sourceId) }
                _uiState.update { it.copy(isNativePluginBusy = false) }
                refresh()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                _uiState.update {
                    it.copy(
                        isNativePluginBusy = false,
                        nativePluginMessage = error.message ?: error::class.java.simpleName,
                    )
                }
            }
        }
    }

    fun clearNativePluginMessage() {
        _uiState.update { it.copy(nativePluginMessage = null) }
    }

    private fun loadSourceOptions(selectedSourceId: SourceId): List<SettingsSourceOption> {
        val registry = MeloXMusicProviders.create(appContext)
        val visibleBuiltIns = MusicProviderSelectionStore.visibleSources().toSet()
        val options = buildList {
            registry.providers
                .filter { it.source in visibleBuiltIns }
                .forEach { provider ->
                    add(
                        SettingsSourceOption(
                            id = provider.sourceId,
                            title = provider.displayName,
                            isPlugin = false,
                        ),
                    )
                }
            registry.enabledDynamicProviders().forEach { provider ->
                add(
                    SettingsSourceOption(
                        id = provider.sourceId,
                        title = provider.displayName,
                        isPlugin = true,
                    ),
                )
            }
        }.distinctBy(SettingsSourceOption::id)
        return if (options.any { it.id == selectedSourceId }) {
            options
        } else {
            options + SettingsSourceOption(
                id = selectedSourceId,
                title = selectedSourceId.displayName,
                isPlugin = selectedSourceId.builtIn == null,
            )
        }
    }

    private data class SelectedAccount(
        val loggedIn: Boolean = false,
        val accountId: String? = null,
        val accountName: String? = null,
    )
}
