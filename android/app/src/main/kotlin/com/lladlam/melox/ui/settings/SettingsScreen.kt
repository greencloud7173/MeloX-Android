package com.lladlam.melox.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.lladlam.melox.R
import com.lladlam.melox.core.audio.MusicQuality
import com.lladlam.melox.core.music.model.MusicSource
import com.lladlam.melox.core.music.model.SourceId
import com.lladlam.melox.core.music.provider.MusicProviderSelectionStore
import com.lladlam.melox.core.plugin.PluginManager
import com.lladlam.melox.core.provider.lxuser.LxUserSourceRecord
import com.lladlam.melox.ui.account.MeloXProviderLoginScreen
import com.lladlam.melox.ui.navigation.LocalMeloXFloatingDockClearance
import com.lladlam.melox.ui.navigation.MeloXFloatingPageTitle
import com.lladlam.melox.ui.navigation.MeloXMotion
import com.lladlam.melox.ui.theme.MeloXThemeMode
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val SettingsDestinationMenu = "settings/menu"
private const val SettingsDestinationDetail = "settings/detail"
private const val SettingsDestinationLogin = "settings/login"

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = viewModel(),
    featureViewModel: SettingsFeatureViewModel = viewModel(),
    onOverlayActiveChanged: (Boolean) -> Unit = {},
    onOpenAccount: (Long) -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    val settingsNavController = rememberNavController()
    val menuListState = rememberLazyListState()
    var search by remember { mutableStateOf("") }
    var dialog by remember { mutableStateOf<SettingsDialog?>(null) }

    NavHost(
        navController = settingsNavController,
        startDestination = SettingsDestinationMenu,
        modifier = Modifier.fillMaxSize(),
        enterTransition = { EnterTransition.None },
        exitTransition = {
            if (targetState.destination.route.orEmpty().startsWith("$SettingsDestinationDetail/")) {
                fadeOut(MeloXMotion.exitEffects(220))
            } else {
                ExitTransition.None
            }
        },
        popEnterTransition = {
            if (initialState.destination.route.orEmpty().startsWith("$SettingsDestinationDetail/")) {
                fadeIn(MeloXMotion.enterEffects(160))
            } else {
                EnterTransition.None
            }
        },
        popExitTransition = { ExitTransition.None },
    ) {
        composable(SettingsDestinationMenu) {
            SettingsMenuContent(
                state = state,
                search = search,
                listState = menuListState,
                onSearchChange = { search = it },
                onChooseSource = { dialog = SettingsDialog.Source },
                onSourceCardClick = {
                    val accountId = state.selectedAccountId?.toLongOrNull()
                    if (
                        state.selectedSourceLoggedIn &&
                        state.selectedSourceId.builtIn == MusicSource.Netease &&
                        accountId != null &&
                        accountId > 0L
                    ) {
                        onOpenAccount(accountId)
                    } else {
                        val sourceId = state.selectedSourceId.value
                        settingsNavController.navigate(
                            "$SettingsDestinationLogin/${android.net.Uri.encode(sourceId)}",
                        )
                    }
                },
                onOpenRoute = { route ->
                    focusManager.clearFocus()
                    settingsNavController.navigate("$SettingsDestinationDetail/${route.name}")
                },
            )
        }
        composable(
            route = "$SettingsDestinationDetail/{route}",
            arguments = listOf(navArgument("route") { type = NavType.StringType }),
            enterTransition = { fadeIn(MeloXMotion.enterEffects(160)) },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { fadeOut(MeloXMotion.exitEffects(220)) },
        ) { backStackEntry ->
            val route = backStackEntry.arguments
                ?.getString("route")
                ?.let { name -> SettingsRoute.entries.firstOrNull { it.name == name } }
            if (route != null) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    SettingsDetailContent(
                        route = route,
                        state = state,
                        featureViewModel = featureViewModel,
                        onBack = { settingsNavController.popBackStack() },
                        onChooseTheme = { dialog = SettingsDialog.Theme },
                        onChooseQuality = { dialog = SettingsDialog.Quality },
                        onChooseWifiQuality = { dialog = SettingsDialog.WifiQuality },
                        onChooseMobileQuality = { dialog = SettingsDialog.MobileQuality },
                        onDynamicColorChange = viewModel::setDynamicColor,
                        onNetworkQualityChange = viewModel::setNetworkQualityEnabled,
                        onShuffleChange = viewModel::setShuffleEnabled,
                        onAutoplayChange = viewModel::setAutoplayEnabled,
                        onAutoMixChange = viewModel::setAutoMixEnabled,
                        onSmartQueueChange = viewModel::setSmartQueueEnabled,
                        onPreviousRestartsChange = viewModel::setPreviousRestartsAfterFiveSeconds,
                        onAutomaticLyricSelectionChange = viewModel::setAutomaticLyricSelection,
                        onTranslationChange = viewModel::setShowLyricTranslation,
                        onRomanizationChange = viewModel::setShowLyricRomanization,
                        onSystemLyricsChange = viewModel::setSystemLyricsEnabled,
                        onInstallNativePlugin = viewModel::installNativePlugin,
                        onSetNativePluginEnabled = viewModel::setNativePluginEnabled,
                        onUninstallNativePlugin = viewModel::uninstallNativePlugin,
                        onClearNativePluginMessage = viewModel::clearNativePluginMessage,
                    )
                }
            } else {
                settingsNavController.popBackStack()
            }
        }
        composable(
            route = "$SettingsDestinationLogin/{source}",
            arguments = listOf(navArgument("source") { type = NavType.StringType }),
            enterTransition = { fadeIn(MeloXMotion.enterEffects(180)) },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { fadeOut(MeloXMotion.exitEffects(160)) },
        ) { backStackEntry ->
            DisposableEffect(backStackEntry) {
                onOverlayActiveChanged(true)
                onDispose { onOverlayActiveChanged(false) }
            }
            val sourceId = backStackEntry.arguments
                ?.getString("source")
                ?.let(SourceId::parse)
            if (sourceId != null) {
                MeloXProviderLoginScreen(
                    sourceId = sourceId,
                    onBack = { settingsNavController.popBackStack() },
                    onLoggedIn = {
                        viewModel.refresh()
                        settingsNavController.popBackStack()
                    },
                )
            } else {
                settingsNavController.popBackStack()
            }
        }
    }

    when (val active = dialog) {
        null -> Unit
        SettingsDialog.Source -> MusicServiceDialog(
            state = state,
            onSelectSource = { option ->
                viewModel.selectSource(option.id)
                dialog = null
            },
            onPreferOfficialChange = viewModel::setPreferOfficialSource,
            onAggregateSearchChange = viewModel::setAggregateSearchEnabled,
            onAggregateSourceChange = viewModel::setAggregateSourceEnabled,
            onAcceptThirdPartySources = viewModel::acceptThirdPartySources,
            onDisableThirdPartySources = viewModel::disableThirdPartySources,
            onImportLxScripts = viewModel::importLxScripts,
            onImportLxUrl = viewModel::importLxUrl,
            onRemoveLxSource = viewModel::removeLxSource,
            onClearLxImportResult = viewModel::clearLxImportResult,
            onManagePlugins = {
                dialog = null
                settingsNavController.navigate("$SettingsDestinationDetail/${SettingsRoute.Plugins.name}") {
                    launchSingleTop = true
                }
            },
            onDismiss = { dialog = null },
        )
        SettingsDialog.Theme -> SettingsChoiceDialog(
            title = stringResource(R.string.settings_theme_dialog_title),
            options = MeloXThemeMode.entries,
            selected = state.themeMode,
            label = { themeModeLabel(it) },
            onSelect = { mode ->
                viewModel.setThemeMode(mode)
                dialog = null
            },
            onDismiss = { dialog = null },
        )
        SettingsDialog.Quality -> SettingsChoiceDialog(
            title = stringResource(R.string.settings_quality_dialog_title),
            options = MusicQuality.entries,
            selected = state.quality,
            label = { qualityLabel(it) },
            onSelect = { quality ->
                viewModel.setQuality(quality)
                dialog = null
            },
            onDismiss = { dialog = null },
        )
        SettingsDialog.WifiQuality -> SettingsChoiceDialog(
            title = stringResource(R.string.settings_wifi_quality_dialog_title),
            options = MusicQuality.entries,
            selected = state.wifiQuality,
            label = { qualityLabel(it) },
            onSelect = { quality ->
                viewModel.setWifiQuality(quality)
                dialog = null
            },
            onDismiss = { dialog = null },
        )
        SettingsDialog.MobileQuality -> SettingsChoiceDialog(
            title = stringResource(R.string.settings_mobile_quality_dialog_title),
            options = MusicQuality.entries,
            selected = state.mobileQuality,
            label = { qualityLabel(it) },
            onSelect = { quality ->
                viewModel.setMobileQuality(quality)
                dialog = null
            },
            onDismiss = { dialog = null },
        )
    }
}

@Composable
private fun SettingsMenuContent(
    state: SettingsUiState,
    search: String,
    listState: LazyListState,
    onSearchChange: (String) -> Unit,
    onChooseSource: () -> Unit,
    onSourceCardClick: () -> Unit,
    onOpenRoute: (SettingsRoute) -> Unit,
) {
    val context = LocalContext.current
    val dockClearance = LocalMeloXFloatingDockClearance.current
    val normalizedSearch = search.trim()
    val sections = remember(state.selectedSourceId, normalizedSearch) {
        SettingsCatalog.sections(state.selectedSourceId).mapNotNull { section ->
            val routes = section.routes.filter { route ->
                normalizedSearch.isBlank() ||
                    context.getString(route.titleRes).contains(normalizedSearch, ignoreCase = true) ||
                    context.getString(route.subtitleRes).contains(normalizedSearch, ignoreCase = true)
            }
            routes.takeIf(List<SettingsRoute>::isNotEmpty)?.let {
                section.copy(routes = it)
            }
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 960.dp)
                .fillMaxWidth()
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                top = 16.dp,
                end = 20.dp,
                bottom = 16.dp + dockClearance,
            ),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            item(key = "page_title") {
                MeloXFloatingPageTitle(
                    title = stringResource(R.string.nav_settings),
                )
            }
            item(key = "source") {
                SourceCard(
                    state = state,
                    onClick = onSourceCardClick,
                    onChooseSource = onChooseSource,
                )
            }
            item(key = "search") {
                TextField(
                    value = search,
                    onValueChange = onSearchChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(stringResource(R.string.settings_menu_search_placeholder)) },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (search.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.settings_menu_clear_search),
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent,
                        errorIndicatorColor = Color.Transparent,
                    ),
                )
            }
            if (sections.isEmpty()) {
                item(key = "empty_search") {
                    SettingsEmptyCard(
                        icon = Icons.Rounded.Search,
                        title = stringResource(R.string.settings_menu_no_results),
                    )
                }
            } else {
                sections.forEach { section ->
                    item(key = "section_${section.titleRes}") {
                        SettingsSection(
                            title = stringResource(section.titleRes),
                            icon = sectionIcon(section.titleRes),
                        ) {
                            section.routes.forEachIndexed { index, route ->
                                SettingsMenuRow(
                                    route = route,
                                    onClick = { onOpenRoute(route) },
                                )
                                if (index < section.routes.lastIndex) GroupDivider()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsMenuRow(
    route: SettingsRoute,
    onClick: () -> Unit,
) {
    ListItem(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        leadingContent = { SettingsRowIcon(route.icon) },
        headlineContent = {
            Text(
                text = stringResource(route.titleRes),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
            )
        },
        supportingContent = {
            Text(
                text = stringResource(route.subtitleRes),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        colors = androidx.compose.material3.ListItemDefaults.colors(
            containerColor = Color.Transparent,
            leadingIconColor = MaterialTheme.colorScheme.primary,
        ),
        tonalElevation = 0.dp,
    )
}

@Composable
private fun sectionIcon(@StringRes titleRes: Int): ImageVector = when (titleRes) {
    R.string.settings_section_app_menu -> Icons.Rounded.Tune
    R.string.settings_section_extensions -> Icons.Rounded.Extension
    R.string.settings_section_history -> Icons.Rounded.History
    else -> Icons.Rounded.Info
}

@Composable
private fun SettingsDetailContent(
    route: SettingsRoute,
    state: SettingsUiState,
    featureViewModel: SettingsFeatureViewModel,
    onBack: () -> Unit,
    onChooseTheme: () -> Unit,
    onChooseQuality: () -> Unit,
    onChooseWifiQuality: () -> Unit,
    onChooseMobileQuality: () -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onNetworkQualityChange: (Boolean) -> Unit,
    onShuffleChange: (Boolean) -> Unit,
    onAutoplayChange: (Boolean) -> Unit,
    onAutoMixChange: (Boolean) -> Unit,
    onSmartQueueChange: (Boolean) -> Unit,
    onPreviousRestartsChange: (Boolean) -> Unit,
    onAutomaticLyricSelectionChange: (Boolean) -> Unit,
    onTranslationChange: (Boolean) -> Unit,
    onRomanizationChange: (Boolean) -> Unit,
    onSystemLyricsChange: (Boolean) -> Unit,
    onInstallNativePlugin: (ByteArray) -> Unit,
    onSetNativePluginEnabled: (SourceId, Boolean) -> Unit,
    onUninstallNativePlugin: (SourceId) -> Unit,
    onClearNativePluginMessage: () -> Unit,
) {
    val dockClearance = LocalMeloXFloatingDockClearance.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 960.dp)
                .fillMaxWidth()
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                top = 16.dp,
                end = 20.dp,
                bottom = 16.dp + dockClearance,
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item(key = "settings_detail_header") {
                SettingsDetailHeader(route = route, onBack = onBack)
            }
            when (route) {
                SettingsRoute.General -> item(key = "appearance") {
                    AppearanceSettingsSection(
                        state = state,
                        onChooseTheme = onChooseTheme,
                        onDynamicColorChange = onDynamicColorChange,
                    )
                }
                SettingsRoute.PlayerAppearance -> item(key = "player_appearance") {
                    SettingsFeaturePanel(route, featureViewModel)
                }
                SettingsRoute.Playback -> item(key = "playback") {
                    PlaybackSettingsSection(
                        state = state,
                        onChooseQuality = onChooseQuality,
                        onChooseWifiQuality = onChooseWifiQuality,
                        onChooseMobileQuality = onChooseMobileQuality,
                        onNetworkQualityChange = onNetworkQualityChange,
                        onShuffleChange = onShuffleChange,
                        onAutoplayChange = onAutoplayChange,
                        onAutoMixChange = onAutoMixChange,
                        onSmartQueueChange = onSmartQueueChange,
                        onPreviousRestartsChange = onPreviousRestartsChange,
                    )
                }
                SettingsRoute.Lyrics -> item(key = "lyrics") {
                    LyricsSettingsSection(
                        state = state,
                        onAutomaticLyricSelectionChange = onAutomaticLyricSelectionChange,
                        onTranslationChange = onTranslationChange,
                        onRomanizationChange = onRomanizationChange,
                        onSystemLyricsChange = onSystemLyricsChange,
                    )
                }
                SettingsRoute.Plugins -> item(key = "plugins") {
                    NativePluginsSettings(
                        state = state,
                        onInstall = onInstallNativePlugin,
                        onSetEnabled = onSetNativePluginEnabled,
                        onUninstall = onUninstallNativePlugin,
                        onClearMessage = onClearNativePluginMessage,
                    )
                }
                SettingsRoute.About -> item(key = "about") {
                    AboutSettingsSection(state = state)
                }
                else -> item(key = "feature_${route.name}") {
                    SettingsFeaturePanel(route, featureViewModel)
                }
            }
            if (route == SettingsRoute.General) {
                item(key = "general_supplement") {
                    SettingsFeaturePanel(route, featureViewModel)
                }
            }
            if (route == SettingsRoute.Lyrics) {
                item(key = "lyrics_supplement") {
                    SettingsFeaturePanel(route, featureViewModel)
                }
            }
        }
    }
}

@Composable
private fun SettingsDetailHeader(
    route: SettingsRoute,
    onBack: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.settings_back),
            )
        }
        SettingsGlyph(
            icon = route.icon,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            size = 48.dp,
            iconSize = 24.dp,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(route.titleRes),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = stringResource(route.subtitleRes),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AppearanceSettingsSection(
    state: SettingsUiState,
    onChooseTheme: () -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
) {
    SettingsSection(
        title = stringResource(R.string.settings_section_appearance),
        icon = Icons.Rounded.Palette,
    ) {
        SettingsNavigationRow(
            icon = Icons.Rounded.Palette,
            title = stringResource(R.string.settings_theme),
            subtitle = stringResource(R.string.settings_theme_summary),
            value = themeModeLabel(state.themeMode),
            onClick = onChooseTheme,
        )
        GroupDivider()
        SettingsToggleRow(
            icon = Icons.Rounded.AutoAwesome,
            title = stringResource(R.string.settings_dynamic_color),
            subtitle = if (state.dynamicColorSupported) {
                stringResource(R.string.settings_dynamic_color_summary)
            } else {
                stringResource(R.string.settings_dynamic_color_unsupported)
            },
            checked = state.dynamicColor,
            enabled = state.dynamicColorSupported,
            onCheckedChange = onDynamicColorChange,
        )
    }
}

@Composable
private fun PlaybackSettingsSection(
    state: SettingsUiState,
    onChooseQuality: () -> Unit,
    onChooseWifiQuality: () -> Unit,
    onChooseMobileQuality: () -> Unit,
    onNetworkQualityChange: (Boolean) -> Unit,
    onShuffleChange: (Boolean) -> Unit,
    onAutoplayChange: (Boolean) -> Unit,
    onAutoMixChange: (Boolean) -> Unit,
    onSmartQueueChange: (Boolean) -> Unit,
    onPreviousRestartsChange: (Boolean) -> Unit,
) {
    SettingsSection(
        title = stringResource(R.string.settings_section_playback),
        icon = Icons.Rounded.Headphones,
    ) {
        SettingsNavigationRow(
            icon = Icons.Rounded.GraphicEq,
            title = stringResource(R.string.settings_quality),
            subtitle = stringResource(R.string.settings_quality_summary),
            value = qualityLabel(state.quality),
            onClick = onChooseQuality,
        )
        GroupDivider()
        SettingsToggleRow(
            icon = Icons.Rounded.Wifi,
            title = stringResource(R.string.settings_network_quality),
            subtitle = stringResource(R.string.settings_network_quality_summary),
            checked = state.networkQualityEnabled,
            onCheckedChange = onNetworkQualityChange,
        )
        if (state.networkQualityEnabled) {
            GroupDivider()
            SettingsNavigationRow(
                icon = Icons.Rounded.Wifi,
                title = stringResource(R.string.settings_wifi_quality),
                subtitle = stringResource(R.string.settings_wifi_quality_summary),
                value = qualityLabel(state.wifiQuality),
                onClick = onChooseWifiQuality,
                contentPaddingStart = 72.dp,
            )
            GroupDivider()
            SettingsNavigationRow(
                icon = Icons.Rounded.Smartphone,
                title = stringResource(R.string.settings_mobile_quality),
                subtitle = stringResource(R.string.settings_mobile_quality_summary),
                value = qualityLabel(state.mobileQuality),
                onClick = onChooseMobileQuality,
                contentPaddingStart = 72.dp,
            )
        }
        GroupDivider()
        SettingsToggleRow(
            icon = Icons.Rounded.Shuffle,
            title = stringResource(R.string.settings_shuffle),
            subtitle = stringResource(R.string.settings_shuffle_summary),
            checked = state.shuffleEnabled,
            onCheckedChange = onShuffleChange,
        )
        GroupDivider()
        SettingsToggleRow(
            icon = Icons.Rounded.Speed,
            title = stringResource(R.string.settings_autoplay),
            subtitle = stringResource(R.string.settings_autoplay_summary),
            checked = state.autoplayEnabled,
            onCheckedChange = onAutoplayChange,
        )
        GroupDivider()
        SettingsToggleRow(
            icon = Icons.Rounded.AutoAwesome,
            title = stringResource(R.string.settings_automix),
            subtitle = stringResource(R.string.settings_automix_summary),
            checked = state.autoMixEnabled,
            onCheckedChange = onAutoMixChange,
        )
        GroupDivider()
        SettingsToggleRow(
            icon = Icons.Rounded.AutoAwesome,
            title = stringResource(R.string.settings_smart_queue),
            subtitle = if (state.autoMixEnabled) {
                stringResource(R.string.settings_smart_queue_summary)
            } else {
                stringResource(R.string.settings_smart_queue_requires_automix)
            },
            checked = state.smartQueueEnabled,
            enabled = state.autoMixEnabled,
            onCheckedChange = onSmartQueueChange,
        )
        GroupDivider()
        SettingsToggleRow(
            icon = Icons.Rounded.Replay,
            title = stringResource(R.string.settings_previous_restarts),
            subtitle = stringResource(R.string.settings_previous_restarts_summary),
            checked = state.previousRestartsAfterFiveSeconds,
            onCheckedChange = onPreviousRestartsChange,
        )
    }
}

@Composable
private fun LyricsSettingsSection(
    state: SettingsUiState,
    onAutomaticLyricSelectionChange: (Boolean) -> Unit,
    onTranslationChange: (Boolean) -> Unit,
    onRomanizationChange: (Boolean) -> Unit,
    onSystemLyricsChange: (Boolean) -> Unit,
) {
    SettingsSection(
        title = stringResource(R.string.settings_section_lyrics),
        icon = Icons.Rounded.Lyrics,
    ) {
        SettingsToggleRow(
            icon = Icons.Rounded.Lyrics,
            title = stringResource(R.string.settings_auto_lyrics),
            subtitle = stringResource(R.string.settings_auto_lyrics_summary),
            checked = state.automaticLyricSelection,
            onCheckedChange = onAutomaticLyricSelectionChange,
        )
        GroupDivider()
        SettingsToggleRow(
            icon = Icons.Rounded.Lyrics,
            title = stringResource(R.string.settings_translation),
            subtitle = stringResource(R.string.settings_translation_summary),
            checked = state.showLyricTranslation,
            onCheckedChange = onTranslationChange,
        )
        GroupDivider()
        SettingsToggleRow(
            icon = Icons.Rounded.Lyrics,
            title = stringResource(R.string.settings_romanization),
            subtitle = stringResource(R.string.settings_romanization_summary),
            checked = state.showLyricRomanization,
            onCheckedChange = onRomanizationChange,
        )
        GroupDivider()
        SettingsToggleRow(
            icon = Icons.Rounded.Smartphone,
            title = stringResource(R.string.settings_system_lyrics),
            subtitle = stringResource(R.string.settings_system_lyrics_summary),
            checked = state.systemLyricsEnabled,
            onCheckedChange = onSystemLyricsChange,
        )
    }
}

@Composable
private fun AboutSettingsSection(state: SettingsUiState) {
    SettingsSection(
        title = stringResource(R.string.settings_section_about),
        icon = Icons.Rounded.Info,
    ) {
        SettingsInfoRow(
            icon = Icons.Rounded.Info,
            title = stringResource(R.string.settings_version),
            subtitle = stringResource(
                R.string.settings_version_value,
                state.versionName,
                state.versionCode,
            ),
        )
        GroupDivider()
        SettingsInfoRow(
            icon = Icons.Rounded.GraphicEq,
            title = stringResource(R.string.settings_frontend),
            subtitle = stringResource(R.string.settings_frontend_value),
        )
    }
}

@Composable
private fun SettingsEmptyCard(
    icon: ImageVector,
    title: String,
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Row(
            modifier = Modifier.padding(22.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SettingsRowIcon(icon)
            Text(title, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun NativePluginsSettings(
    state: SettingsUiState,
    onInstall: (ByteArray) -> Unit,
    onSetEnabled: (SourceId, Boolean) -> Unit,
    onUninstall: (SourceId) -> Unit,
    onClearMessage: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingRemoval by remember { mutableStateOf<PluginManager.State?>(null) }
    var importFailure by remember { mutableStateOf<String?>(null) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val bytes = withContext(Dispatchers.IO) {
                runCatching {
                    val input = context.contentResolver.openInputStream(uri)
                        ?: error(context.getString(R.string.settings_native_plugin_unreadable))
                    input.use {
                        val output = ByteArrayOutputStream()
                        val buffer = ByteArray(8192)
                        while (true) {
                            val count = it.read(buffer)
                            if (count < 0) break
                            require(output.size() + count <= 4 * 1024 * 1024) {
                                context.getString(R.string.settings_native_plugin_too_large)
                            }
                            output.write(buffer, 0, count)
                        }
                        output.toByteArray()
                    }
                }.getOrElse {
                    importFailure = it.message ?: context.getString(R.string.settings_native_plugin_unreadable)
                    return@withContext null
                }
            }
            if (bytes != null) {
                importFailure = null
                onClearMessage()
                onInstall(bytes)
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        SettingsSection(
            title = stringResource(R.string.settings_native_plugins),
            icon = Icons.Rounded.Extension,
        ) {
            SettingsNavigationRow(
                icon = Icons.Rounded.UploadFile,
                title = stringResource(R.string.settings_native_plugin_import),
                subtitle = stringResource(R.string.settings_native_plugin_import_summary),
                value = ".melox-plugin",
                onClick = { launcher.launch(arrayOf("*/*")) },
            )
            if (state.isNativePluginBusy) {
                GroupDivider()
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text(stringResource(R.string.settings_native_plugin_working))
                }
            }
            (state.nativePluginMessage ?: importFailure)?.takeIf(String::isNotBlank)?.let { message ->
                GroupDivider()
                Text(
                    text = message,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (state.nativePlugins.isEmpty() && !state.isNativePluginBusy) {
                GroupDivider()
                ListItem(
                    leadingContent = { SettingsRowIcon(Icons.Rounded.Extension) },
                    headlineContent = { Text(stringResource(R.string.settings_native_plugin_empty)) },
                    supportingContent = {
                        Text(stringResource(R.string.settings_native_plugin_empty_summary))
                    },
                    colors = androidx.compose.material3.ListItemDefaults.colors(
                        containerColor = Color.Transparent,
                    ),
                )
            }
            state.nativePlugins.forEachIndexed { index, plugin ->
                if (index > 0) GroupDivider()
                NativePluginRow(
                    state = plugin,
                    enabled = !state.isNativePluginBusy,
                    onEnabledChange = { onSetEnabled(plugin.manifest.sourceId, it) },
                    onDelete = { pendingRemoval = plugin },
                )
            }
        }
    }

    pendingRemoval?.let { plugin ->
        AlertDialog(
            onDismissRequest = { pendingRemoval = null },
            title = { Text(stringResource(R.string.settings_native_plugin_remove_title)) },
            text = {
                Text(stringResource(R.string.settings_native_plugin_remove_body, plugin.manifest.name))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingRemoval = null
                        onUninstall(plugin.manifest.sourceId)
                    },
                ) {
                    Text(stringResource(R.string.settings_native_plugin_remove))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemoval = null }) {
                    Text(stringResource(R.string.settings_cancel))
                }
            },
        )
    }
}

@Composable
private fun LxMusicSourcesSettings(
    state: SettingsUiState,
    onAcceptConsent: () -> Unit,
    onDisable: () -> Unit,
    onImportScripts: (List<String>) -> Unit,
    onImportUrl: (String) -> Unit,
    onRemove: (String) -> Unit,
    onClearImportResult: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showConsentDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var importUrl by remember { mutableStateOf("") }
    var localImportFailures by remember { mutableStateOf(emptyList<String>()) }
    var pendingRemoval by remember { mutableStateOf<LxUserSourceRecord?>(null) }

    val fileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            val failures = mutableListOf<String>()
            val scripts = withContext(Dispatchers.IO) {
                buildList {
                    uris.forEachIndexed { index, uri ->
                        runCatching {
                            context.contentResolver.openInputStream(uri)
                                ?.bufferedReader()
                                ?.use { it.readText() }
                                ?: error("无法读取音乐源文件")
                        }.onSuccess(::add).onFailure {
                            failures += "第 ${index + 1} 个文件：${it.message ?: "读取失败"}"
                        }
                    }
                }
            }
            localImportFailures = failures
            showImportDialog = false
            if (scripts.isNotEmpty()) onImportScripts(scripts)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        SettingsSection(
            title = stringResource(R.string.settings_lx_section),
            icon = Icons.Rounded.Extension,
        ) {
            SettingsToggleRow(
                icon = Icons.Rounded.Extension,
                title = stringResource(R.string.settings_lx_enable),
                subtitle = stringResource(R.string.settings_lx_enable_summary),
                checked = state.thirdPartySourcesEnabled,
                onCheckedChange = { enabled ->
                    if (enabled) showConsentDialog = true else onDisable()
                },
            )
            if (state.thirdPartySourcesEnabled) {
                GroupDivider()
                SettingsNavigationRow(
                    icon = Icons.Rounded.Add,
                    title = stringResource(R.string.settings_lx_add),
                    subtitle = stringResource(R.string.settings_lx_add_summary),
                    value = stringResource(R.string.settings_lx_import_action),
                    onClick = {
                        localImportFailures = emptyList()
                        onClearImportResult()
                        showImportDialog = true
                    },
                )
            }
        }

        if (!state.thirdPartySourcesEnabled) {
            SettingsCategoryWarning(
                text = stringResource(R.string.settings_lx_consent_required),
            )
        } else {
            if (state.isLxImporting) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    Text(stringResource(R.string.settings_lx_importing))
                }
            }
            val allFailures = localImportFailures + state.lxImportFailures
            if (state.lxImportedCount > 0 || allFailures.isNotEmpty()) {
                LxImportResultCard(
                    imported = state.lxImportedCount,
                    failures = allFailures,
                )
            }

            SettingsSection(
                title = stringResource(R.string.settings_lx_installed),
                icon = Icons.Rounded.Storage,
            ) {
                if (state.lxSources.isEmpty()) {
                    ListItem(
                        leadingContent = { SettingsRowIcon(Icons.Rounded.Extension) },
                        headlineContent = { Text(stringResource(R.string.settings_lx_empty)) },
                        supportingContent = {
                            Text(stringResource(R.string.settings_lx_empty_summary))
                        },
                        colors = androidx.compose.material3.ListItemDefaults.colors(
                            containerColor = Color.Transparent,
                        ),
                    )
                } else {
                    state.lxSources.forEachIndexed { index, source ->
                        LxSourceRow(
                            source = source,
                            onDelete = { pendingRemoval = source },
                        )
                        if (index < state.lxSources.lastIndex) GroupDivider()
                    }
                }
            }
        }
    }

    if (showConsentDialog) {
        AlertDialog(
            onDismissRequest = { showConsentDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                )
            },
            title = { Text(stringResource(R.string.settings_lx_consent_title)) },
            text = { Text(stringResource(R.string.settings_lx_consent_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConsentDialog = false
                        onAcceptConsent()
                    },
                ) {
                    Text(stringResource(R.string.settings_lx_consent_accept))
                }
            },
            dismissButton = {
                TextButton(onClick = { showConsentDialog = false }) {
                    Text(stringResource(R.string.settings_cancel))
                }
            },
        )
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!state.isLxImporting) showImportDialog = false
            },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Extension,
                    contentDescription = null,
                )
            },
            title = { Text(stringResource(R.string.settings_lx_import_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = stringResource(R.string.settings_lx_import_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FilledTonalButton(
                        onClick = { fileLauncher.launch(arrayOf("*/*")) },
                        enabled = !state.isLxImporting,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null)
                        Spacer(Modifier.width(10.dp))
                        Text(stringResource(R.string.settings_lx_import_file))
                    }
                    OutlinedTextField(
                        value = importUrl,
                        onValueChange = { importUrl = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.settings_lx_source_url)) },
                        placeholder = { Text("https://example.com/source.js") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Link, contentDescription = null)
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    )
                    if (state.isLxImporting) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                            Text(stringResource(R.string.settings_lx_importing))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val url = importUrl.trim()
                        if (url.isNotEmpty()) {
                            showImportDialog = false
                            onImportUrl(url)
                        }
                    },
                    enabled = importUrl.isNotBlank() && !state.isLxImporting,
                ) {
                    Text(stringResource(R.string.settings_lx_import_url_action))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showImportDialog = false },
                    enabled = !state.isLxImporting,
                ) {
                    Text(stringResource(R.string.settings_cancel))
                }
            },
        )
    }

    pendingRemoval?.let { source ->
        AlertDialog(
            onDismissRequest = { pendingRemoval = null },
            title = { Text(stringResource(R.string.settings_lx_remove_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.settings_lx_remove_body,
                        source.metadata.name ?: source.id,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingRemoval = null
                        onRemove(source.id)
                    },
                ) {
                    Text(stringResource(R.string.settings_lx_remove_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemoval = null }) {
                    Text(stringResource(R.string.settings_cancel))
                }
            },
        )
    }
}

@Composable
private fun NativePluginRow(
    state: PluginManager.State,
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    val status = when (state.status) {
        PluginManager.Status.Enabled -> stringResource(R.string.settings_native_plugin_enabled)
        PluginManager.Status.Disabled -> stringResource(R.string.settings_native_plugin_disabled)
        PluginManager.Status.Failed -> stringResource(R.string.settings_native_plugin_failed)
    }
    ListItem(
        leadingContent = { SettingsRowIcon(Icons.Rounded.Extension, enabled) },
        headlineContent = {
            Text(
                text = state.manifest.name,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        supportingContent = {
            Text(
                text = buildString {
                    append("v${state.manifest.version} · $status · ${state.manifest.sourceId.value}")
                    state.error?.takeIf(String::isNotBlank)?.let { append(" · $it") }
                },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Switch(
                    checked = state.status == PluginManager.Status.Enabled,
                    onCheckedChange = onEnabledChange,
                    enabled = enabled,
                )
                IconButton(
                    onClick = onDelete,
                    enabled = enabled,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.settings_native_plugin_remove),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        colors = androidx.compose.material3.ListItemDefaults.colors(
            containerColor = Color.Transparent,
        ),
    )
}

@Composable
private fun LxSourceRow(
    source: LxUserSourceRecord,
    onDelete: () -> Unit,
) {
    val details = listOfNotNull(
        source.metadata.version?.let { "v$it" },
        source.metadata.author,
        source.metadata.expirationTime?.takeIf(String::isNotBlank),
    ).joinToString(" · ")
    ListItem(
        leadingContent = { SettingsRowIcon(Icons.Rounded.Extension) },
        headlineContent = {
            Text(
                text = source.metadata.name ?: source.id,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        supportingContent = {
            Text(
                text = details.ifBlank {
                    source.metadata.description ?: source.id
                },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = {
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.settings_lx_remove_action),
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        },
        colors = androidx.compose.material3.ListItemDefaults.colors(
            containerColor = Color.Transparent,
            leadingIconColor = MaterialTheme.colorScheme.primary,
        ),
        tonalElevation = 0.dp,
    )
}

@Composable
private fun LxImportResultCard(
    imported: Int,
    failures: List<String>,
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (failures.isEmpty()) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.errorContainer
            },
        ),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (imported > 0) {
                Text(
                    text = stringResource(R.string.settings_lx_imported_count, imported),
                    style = MaterialTheme.typography.titleSmall,
                )
            }
            failures.forEach { failure ->
                Text(
                    text = failure,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        }
    }
}

@Composable
private fun SettingsCategoryWarning(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.tertiaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
        }
    }
}

@Composable
private fun MusicServiceDialog(
    state: SettingsUiState,
    onSelectSource: (SettingsSourceOption) -> Unit,
    onPreferOfficialChange: (Boolean) -> Unit,
    onAggregateSearchChange: (Boolean) -> Unit,
    onAggregateSourceChange: (MusicSource, Boolean) -> Unit,
    onAcceptThirdPartySources: () -> Unit,
    onDisableThirdPartySources: () -> Unit,
    onImportLxScripts: (List<String>) -> Unit,
    onImportLxUrl: (String) -> Unit,
    onRemoveLxSource: (String) -> Unit,
    onClearLxImportResult: () -> Unit,
    onManagePlugins: () -> Unit,
    onDismiss: () -> Unit,
) {
    var showLxManager by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_source_dialog_title)) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = stringResource(R.string.settings_source_builtin),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                )
                state.sourceOptions.forEach { option ->
                    ListItem(
                        modifier = Modifier.clickable { onSelectSource(option) },
                        leadingContent = {
                            RadioButton(
                                selected = option.id == state.selectedSourceId,
                                onClick = null,
                            )
                        },
                        headlineContent = { Text(option.title) },
                        supportingContent = {
                            Text(
                                stringResource(
                                    if (option.isPlugin) {
                                        R.string.settings_source_plugin
                                    } else {
                                        R.string.settings_source_builtin
                                    },
                                ),
                            )
                        },
                        colors = androidx.compose.material3.ListItemDefaults.colors(
                            containerColor = Color.Transparent,
                        ),
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                SettingsToggleRow(
                    icon = Icons.Rounded.Headphones,
                    title = stringResource(R.string.settings_source_prefer_official),
                    subtitle = stringResource(R.string.settings_source_prefer_official_summary),
                    checked = state.preferOfficialSource,
                    onCheckedChange = onPreferOfficialChange,
                )
                SettingsToggleRow(
                    icon = Icons.Rounded.Search,
                    title = stringResource(R.string.settings_source_aggregate),
                    subtitle = stringResource(R.string.settings_source_aggregate_summary),
                    checked = state.aggregateSearchEnabled,
                    onCheckedChange = onAggregateSearchChange,
                )
                if (state.aggregateSearchEnabled) {
                    MusicProviderSelectionStore.visibleSources().forEach { source ->
                        ListItem(
                            modifier = Modifier.toggleable(
                                value = source in state.aggregateSources,
                                role = Role.Checkbox,
                                onValueChange = { onAggregateSourceChange(source, it) },
                            ),
                            leadingContent = {
                                Checkbox(
                                    checked = source in state.aggregateSources,
                                    onCheckedChange = null,
                                )
                            },
                            headlineContent = { Text(source.displayName) },
                            colors = androidx.compose.material3.ListItemDefaults.colors(
                                containerColor = Color.Transparent,
                            ),
                        )
                    }
                }
                SettingsNavigationRow(
                    icon = Icons.Rounded.Extension,
                    title = stringResource(R.string.settings_source_lx),
                    subtitle = if (state.lxSources.isEmpty()) {
                        stringResource(R.string.settings_source_lx_empty)
                    } else {
                        stringResource(R.string.settings_source_lx_count, state.lxSources.size)
                    },
                    value = stringResource(R.string.settings_change),
                    onClick = { showLxManager = true },
                )
                SettingsNavigationRow(
                    icon = Icons.Rounded.Extension,
                    title = stringResource(R.string.settings_source_manage_plugins),
                    subtitle = stringResource(R.string.settings_source_manage_plugins_summary),
                    value = stringResource(R.string.settings_source_plugin),
                    onClick = onManagePlugins,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.settings_done))
            }
        },
    )

    if (showLxManager) {
        AlertDialog(
            onDismissRequest = { showLxManager = false },
            title = { Text(stringResource(R.string.settings_source_lx)) },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 600.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    LxMusicSourcesSettings(
                        state = state,
                        onAcceptConsent = onAcceptThirdPartySources,
                        onDisable = onDisableThirdPartySources,
                        onImportScripts = onImportLxScripts,
                        onImportUrl = onImportLxUrl,
                        onRemove = onRemoveLxSource,
                        onClearImportResult = onClearLxImportResult,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showLxManager = false }) {
                    Text(stringResource(R.string.settings_done))
                }
            },
        )
    }
}

@Composable
private fun SourceCard(
    state: SettingsUiState,
    onClick: () -> Unit,
    onChooseSource: () -> Unit,
) {
    ElevatedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ),
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SettingsGlyph(
                icon = Icons.Rounded.GraphicEq,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                size = 56.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.settings_current_source),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f),
                )
                Text(
                    text = state.selectedSourceName,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                state.selectedAccountName?.takeIf(String::isNotBlank)?.let { accountName ->
                    Text(
                        text = stringResource(R.string.settings_source_logged_in_as, accountName),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } ?: Text(
                    text = stringResource(
                        if (state.selectedSourceLoggedIn) {
                            R.string.settings_source_logged_in
                        } else {
                            R.string.settings_source_logged_out
                        },
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.62f),
                )
            }
            TextButton(onClick = onChooseSource) {
                Text(stringResource(R.string.settings_change))
            }
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    icon: ImageVector,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SettingsGlyph(
                icon = icon,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                size = 32.dp,
                iconSize = 18.dp,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(content = content)
        }
    }
}

@Composable
private fun SettingsNavigationRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    value: String,
    onClick: () -> Unit,
    contentPaddingStart: androidx.compose.ui.unit.Dp = 16.dp,
) {
    ListItem(
        leadingContent = { SettingsRowIcon(icon) },
        headlineContent = { Text(title, fontWeight = FontWeight.Medium) },
        supportingContent = {
            Text(
                text = subtitle,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        colors = androidx.compose.material3.ListItemDefaults.colors(
            containerColor = Color.Transparent,
            leadingIconColor = MaterialTheme.colorScheme.primary,
        ),
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = contentPaddingStart - 16.dp)
            .clickable(onClick = onClick),
    )
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    ListItem(
        modifier = Modifier.toggleable(
            value = checked,
            enabled = enabled,
            role = Role.Switch,
            onValueChange = onCheckedChange,
        ),
        leadingContent = { SettingsRowIcon(icon, enabled) },
        headlineContent = {
            Text(
                text = title,
                fontWeight = FontWeight.Medium,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                },
            )
        },
        supportingContent = {
            Text(
                text = subtitle,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                },
            )
        },
        trailingContent = {
            Switch(
                checked = checked,
                onCheckedChange = null,
                enabled = enabled,
            )
        },
        colors = androidx.compose.material3.ListItemDefaults.colors(
            containerColor = Color.Transparent,
            leadingIconColor = MaterialTheme.colorScheme.primary,
        ),
        tonalElevation = 0.dp,
    )
}

@Composable
private fun SettingsInfoRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    ListItem(
        leadingContent = { SettingsRowIcon(icon) },
        headlineContent = { Text(title, fontWeight = FontWeight.Medium) },
        supportingContent = { Text(subtitle) },
        colors = androidx.compose.material3.ListItemDefaults.colors(
            containerColor = Color.Transparent,
            leadingIconColor = MaterialTheme.colorScheme.primary,
        ),
        tonalElevation = 0.dp,
    )
}

@Composable
private fun SettingsRowIcon(
    icon: ImageVector,
    enabled: Boolean = true,
) {
    SettingsGlyph(
        icon = icon,
        containerColor = if (enabled) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        },
        contentColor = if (enabled) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        },
        size = 40.dp,
        iconSize = 21.dp,
    )
}

@Composable
private fun SettingsGlyph(
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    size: androidx.compose.ui.unit.Dp,
    iconSize: androidx.compose.ui.unit.Dp = 24.dp,
) {
    Surface(
        modifier = Modifier.size(size),
        shape = CircleShape,
        color = containerColor,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

@Composable
private fun GroupDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 72.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
    )
}

@Composable
private fun <T> SettingsChoiceDialog(
    title: String,
    options: List<T>,
    selected: T?,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    supportingLabel: (@Composable (T) -> String)? = null,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                options.forEach { option ->
                    val isSelected = option == selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(option) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = { onSelect(option) },
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = label(option),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            supportingLabel?.let {
                                Text(
                                    text = it(option),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.settings_cancel))
            }
        },
    )
}

@Composable
private fun themeModeLabel(mode: MeloXThemeMode): String = when (mode) {
    MeloXThemeMode.System -> stringResource(R.string.settings_theme_system)
    MeloXThemeMode.Light -> stringResource(R.string.settings_theme_light)
    MeloXThemeMode.Dark -> stringResource(R.string.settings_theme_dark)
}

@Composable
private fun qualityLabel(quality: MusicQuality): String = when (quality) {
    MusicQuality.Standard -> stringResource(R.string.settings_quality_standard)
    MusicQuality.High -> stringResource(R.string.settings_quality_high)
    MusicQuality.Lossless -> stringResource(R.string.settings_quality_lossless)
    MusicQuality.HiResolution -> stringResource(R.string.settings_quality_hires)
    MusicQuality.HighDefinitionSurround -> stringResource(R.string.settings_quality_surround)
    MusicQuality.ImmersiveSurround -> stringResource(R.string.settings_quality_immersive)
    MusicQuality.UltraClearMaster -> stringResource(R.string.settings_quality_master)
}

private sealed interface SettingsDialog {
    data object Source : SettingsDialog
    data object Theme : SettingsDialog
    data object Quality : SettingsDialog
    data object WifiQuality : SettingsDialog
    data object MobileQuality : SettingsDialog
}
