package com.lladlam.melox.ui.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Cached
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.lladlam.melox.BuildConfig
import com.lladlam.melox.R
import com.lladlam.melox.core.music.model.MusicSource
import com.lladlam.melox.core.network.MeloXListenTogetherRoom
import com.lladlam.melox.core.network.MeloXMessageContact
import com.lladlam.melox.core.remoteconfig.MeloXRemoteConfigSource
import com.lladlam.melox.ui.navigation.MeloXDestination
import com.lladlam.melox.ui.navigation.MeloXNavigationPreferences
import com.lladlam.melox.ui.theme.MeloXDisplayPreferences
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsFeaturePanel(
    route: SettingsRoute,
    viewModel: SettingsFeatureViewModel,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        when (route) {
            SettingsRoute.General -> GeneralSupplement(viewModel)
            SettingsRoute.PlayerAppearance -> PlayerAppearanceSupplement(viewModel)
            SettingsRoute.Content -> ContentSettings(viewModel, state)
            SettingsRoute.ContentFeatures -> ContentFeatureSettings(viewModel, state)
            SettingsRoute.Lyrics -> LyricsSupplement(viewModel, state)
            SettingsRoute.Storage -> StorageSettings(viewModel, state)
            SettingsRoute.Recognition -> RecognitionSettings(viewModel, state)
            SettingsRoute.Messages -> MessagesSettings(viewModel, state)
            SettingsRoute.ListenTogether -> ListenTogetherSettings(viewModel, state)
            SettingsRoute.KugouLiteVip -> KugouSettings(viewModel, state)
            SettingsRoute.TabLayout -> TabLayoutSettings(viewModel)
            SettingsRoute.RearDisplay -> RearDisplaySettings()
            SettingsRoute.DailyHistory -> DailyHistorySettings(viewModel, state)
            SettingsRoute.RemoteConfig -> RemoteConfigSettings(viewModel, state)
            SettingsRoute.Legal -> LegalSettings()
            SettingsRoute.Developer -> DeveloperSettings()
            SettingsRoute.Experimental -> ExperimentalSettings(viewModel, state)
            SettingsRoute.Playback,
            SettingsRoute.Plugins,
            SettingsRoute.About,
            -> Unit
        }
    }
}

@Composable
private fun GeneralSupplement(viewModel: SettingsFeatureViewModel) {
    var chooseDefault by remember { mutableStateOf(false) }
    val defaultDestination = MeloXNavigationPreferences.defaultDestination
    FeatureSection(
        title = stringResource(R.string.settings_general_startup),
        icon = Icons.Rounded.Cached,
    ) {
        FeatureToggleRow(
            title = stringResource(R.string.settings_keep_screen_on),
            subtitle = stringResource(R.string.settings_keep_screen_on_summary),
            checked = MeloXDisplayPreferences.keepScreenOn,
            onCheckedChange = viewModel::setKeepScreenOn,
        )
        FeatureDivider()
        FeatureActionRow(
            title = stringResource(R.string.settings_default_start),
            subtitle = stringResource(R.string.settings_default_start_summary),
            value = stringResource(defaultDestination.labelRes),
            onClick = { chooseDefault = true },
        )
    }
    if (chooseDefault) {
        FeatureChoiceDialog(
            title = stringResource(R.string.settings_default_start),
            options = MeloXNavigationPreferences.enabledDestinations(),
            selected = defaultDestination,
            label = { stringResource(it.labelRes) },
            onSelect = {
                viewModel.setDefaultDestination(it)
                chooseDefault = false
            },
            onDismiss = { chooseDefault = false },
        )
    }
}

@Composable
private fun PlayerAppearanceSupplement(viewModel: SettingsFeatureViewModel) {
    FeatureSection(
        title = stringResource(R.string.settings_route_appearance),
        icon = Icons.Rounded.Album,
    ) {
        FeatureToggleRow(
            title = stringResource(R.string.settings_artwork_motion),
            subtitle = stringResource(R.string.settings_artwork_motion_summary),
            checked = MeloXDisplayPreferences.artworkMotionEnabled,
            onCheckedChange = viewModel::setArtworkMotion,
        )
        FeatureDivider()
        FeatureToggleRow(
            title = stringResource(R.string.settings_reduce_motion),
            subtitle = stringResource(R.string.settings_reduce_motion_summary),
            checked = MeloXDisplayPreferences.reduceMotion,
            onCheckedChange = viewModel::setReduceMotion,
        )
    }
}

@Composable
private fun ContentSettings(
    viewModel: SettingsFeatureViewModel,
    state: SettingsFeatureUiState,
) {
    var chooseArea by remember { mutableStateOf(false) }
    val areas = listOf("全部", "华语", "欧美", "日本", "韩国", "粤语")
    FeatureSection(
        title = stringResource(R.string.settings_content_discovery),
        icon = Icons.Rounded.Translate,
    ) {
        FeatureActionRow(
            title = stringResource(R.string.settings_music_area),
            subtitle = stringResource(R.string.settings_music_area_summary),
            value = state.musicArea,
            onClick = { chooseArea = true },
        )
        FeatureDivider()
        FeatureToggleRow(
            title = stringResource(R.string.settings_playlist_show_count),
            subtitle = stringResource(R.string.settings_playlist_show_count_summary),
            checked = state.showPlaylistPlayCount,
            onCheckedChange = viewModel::setShowPlaylistPlayCount,
        )
        FeatureDivider()
        FeatureToggleRow(
            title = stringResource(R.string.settings_download_lyrics),
            subtitle = stringResource(R.string.settings_download_lyrics_summary),
            checked = state.downloadLyrics,
            onCheckedChange = viewModel::setDownloadLyrics,
        )
    }
    if (chooseArea) {
        FeatureChoiceDialog(
            title = stringResource(R.string.settings_music_area),
            options = areas,
            selected = state.musicArea,
            label = { it },
            onSelect = {
                viewModel.setMusicArea(it)
                chooseArea = false
            },
            onDismiss = { chooseArea = false },
        )
    }
}

@Composable
private fun ContentFeatureSettings(
    viewModel: SettingsFeatureViewModel,
    state: SettingsFeatureUiState,
) {
    FeatureSection(
        title = stringResource(R.string.settings_feature_modules),
        icon = Icons.Rounded.Storage,
    ) {
        FeatureToggleRow(
            title = stringResource(R.string.settings_feature_podcasts),
            subtitle = stringResource(R.string.settings_feature_podcasts_summary),
            checked = state.podcastsEnabled,
            onCheckedChange = viewModel::setPodcastsEnabled,
        )
        FeatureDivider()
        FeatureToggleRow(
            title = stringResource(R.string.settings_feature_history),
            subtitle = stringResource(R.string.settings_feature_history_summary),
            checked = state.listeningHistoryEnabled,
            onCheckedChange = viewModel::setListeningHistoryEnabled,
        )
        FeatureDivider()
        FeatureToggleRow(
            title = stringResource(R.string.settings_feature_downloads),
            subtitle = stringResource(R.string.settings_feature_downloads_summary),
            checked = state.downloadsEnabled,
            onCheckedChange = viewModel::setDownloadsEnabled,
        )
        FeatureDivider()
        FeatureToggleRow(
            title = stringResource(R.string.settings_feature_cloud),
            subtitle = stringResource(R.string.settings_feature_cloud_summary),
            checked = state.cloudMusicEnabled,
            onCheckedChange = viewModel::setCloudMusicEnabled,
        )
    }
}

@Composable
private fun LyricsSupplement(
    viewModel: SettingsFeatureViewModel,
    state: SettingsFeatureUiState,
) {
    var chooseLanguage by remember { mutableStateOf(false) }
    var sliderValue by remember(state.lyricAdvanceMs) {
        mutableFloatStateOf(state.lyricAdvanceMs.toFloat())
    }
    val languages = listOf(
        "system" to stringResource(R.string.settings_lyric_language_system),
        "zh-Hans" to "简体中文",
        "zh-Hant" to "繁體中文",
        "en" to "English",
        "ja" to "日本語",
        "ko" to "한국어",
    )
    FeatureSection(
        title = stringResource(R.string.settings_lyric_timing),
        icon = Icons.Rounded.Translate,
    ) {
        Text(
            text = stringResource(R.string.settings_lyric_offset),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        Slider(
            value = sliderValue,
            onValueChange = { sliderValue = it },
            onValueChangeFinished = { viewModel.setLyricAdvanceMs(sliderValue.toInt()) },
            valueRange = -2_000f..2_000f,
            steps = 79,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Text(
            text = stringResource(R.string.settings_lyric_offset_value, sliderValue.toInt()),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        FeatureDivider()
        FeatureActionRow(
            title = stringResource(R.string.settings_lyric_language),
            value = languages.firstOrNull { it.first == state.lyricLanguage }?.second
                ?: state.lyricLanguage,
            onClick = { chooseLanguage = true },
        )
    }
    FeatureSection(
        title = stringResource(R.string.settings_lyric_notifications),
        icon = Icons.Rounded.Bedtime,
    ) {
        FeatureToggleRow(
            title = stringResource(R.string.settings_lyric_notify_enabled),
            checked = state.lyricNotificationsEnabled,
            onCheckedChange = viewModel::setLyricNotificationsEnabled,
        )
        FeatureDivider()
        FeatureToggleRow(
            title = stringResource(R.string.settings_lyric_notify_next),
            checked = state.lyricNotificationNextLine,
            onCheckedChange = viewModel::setLyricNotificationNextLine,
        )
        FeatureDivider()
        FeatureToggleRow(
            title = stringResource(R.string.settings_lyric_notify_progress),
            checked = state.lyricNotificationProgress,
            onCheckedChange = viewModel::setLyricNotificationProgress,
        )
        FeatureDivider()
        FeatureToggleRow(
            title = stringResource(R.string.settings_lyric_notify_artwork),
            checked = state.lyricNotificationArtwork,
            onCheckedChange = viewModel::setLyricNotificationArtwork,
        )
        FeatureDivider()
        FeatureToggleRow(
            title = stringResource(R.string.settings_lyric_notify_background),
            checked = state.lyricNotificationBackgroundOnly,
            onCheckedChange = viewModel::setLyricNotificationBackgroundOnly,
        )
        FeatureDivider()
        FeatureToggleRow(
            title = stringResource(R.string.settings_lyric_notify_dismiss),
            checked = state.lyricNotificationDismissWhenPaused,
            onCheckedChange = viewModel::setLyricNotificationDismissWhenPaused,
        )
    }
    if (chooseLanguage) {
        FeatureChoiceDialog(
            title = stringResource(R.string.settings_lyric_language),
            options = languages,
            selected = languages.firstOrNull { it.first == state.lyricLanguage } ?: languages.first(),
            label = { it.second },
            onSelect = {
                viewModel.setLyricLanguage(it.first)
                chooseLanguage = false
            },
            onDismiss = { chooseLanguage = false },
        )
    }
}

@Composable
private fun StorageSettings(
    viewModel: SettingsFeatureViewModel,
    state: SettingsFeatureUiState,
) {
    var confirmDelete by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { viewModel.refreshStorage() }
    FeatureSection(
        title = stringResource(R.string.settings_storage_title),
        icon = Icons.Rounded.Storage,
    ) {
        FeatureInfoRow(
            title = stringResource(R.string.settings_storage_cache),
            value = formatBytes(state.storage.cacheBytes),
        )
        FeatureDivider()
        FeatureInfoRow(
            title = stringResource(R.string.settings_storage_downloads),
            value = stringResource(
                R.string.settings_storage_download_count,
                state.storage.legacyDownloadCount + state.storage.providerDownloadCount,
                formatBytes(state.storage.legacyDownloadBytes + state.storage.providerDownloadBytes),
            ),
        )
    }
    FeatureSection(
        title = stringResource(R.string.settings_storage_title),
        icon = Icons.Rounded.Cached,
    ) {
        FeatureActionRow(
            title = stringResource(R.string.settings_storage_refresh),
            icon = Icons.Rounded.Refresh,
            onClick = viewModel::refreshStorage,
        )
        FeatureDivider()
        FeatureActionRow(
            title = stringResource(R.string.settings_storage_clear_cache),
            icon = Icons.Rounded.DeleteOutline,
            onClick = viewModel::clearCache,
        )
        FeatureDivider()
        FeatureActionRow(
            title = stringResource(R.string.settings_storage_clear_downloads),
            icon = Icons.Rounded.DeleteOutline,
            onClick = { confirmDelete = true },
        )
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.settings_storage_clear_downloads_title)) },
            text = { Text(stringResource(R.string.settings_storage_clear_downloads_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearDownloads()
                        confirmDelete = false
                    },
                ) {
                    Text(stringResource(R.string.settings_storage_clear_downloads))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(stringResource(R.string.settings_cancel))
                }
            },
        )
    }
}

@Composable
internal fun RecognitionSettings(
    viewModel: SettingsFeatureViewModel,
    state: SettingsFeatureUiState,
) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) viewModel.recognizeSong()
    }
    FeatureSection(
        title = stringResource(R.string.settings_route_recognition),
        icon = Icons.Rounded.Mic,
    ) {
        FeatureActionRow(
            title = if (state.recognitionBusy) {
                stringResource(R.string.settings_recognition_running)
            } else {
                stringResource(R.string.settings_recognition_start)
            },
            icon = Icons.Rounded.Mic,
            enabled = !state.recognitionBusy,
            onClick = {
                if (
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO,
                    ) == PackageManager.PERMISSION_GRANTED
                ) {
                    viewModel.recognizeSong()
                } else {
                    launcher.launch(Manifest.permission.RECORD_AUDIO)
                }
            },
        )
    }
    if (state.recognitionResults.isNotEmpty()) {
        FeatureSection(
            title = stringResource(R.string.settings_recognition_results),
            icon = Icons.Rounded.Mic,
        ) {
            state.recognitionResults.forEachIndexed { index, result ->
                if (index > 0) FeatureDivider()
                FeatureActionRow(
                    title = result.song.name,
                    subtitle = result.song.artists,
                    icon = Icons.Rounded.PlayArrow,
                    onClick = { viewModel.playRecognitionResult(result) },
                )
            }
        }
    }
}

@Composable
private fun MessagesSettings(
    viewModel: SettingsFeatureViewModel,
    state: SettingsFeatureUiState,
) {
    LaunchedEffect(Unit) {
        viewModel.loadContacts()
    }
    FeatureSection(
        title = stringResource(R.string.settings_messages_contacts),
        icon = Icons.Rounded.Person,
    ) {
        FeatureActionRow(
            title = stringResource(R.string.settings_messages_load),
            icon = Icons.Rounded.Refresh,
            enabled = !state.contactsLoading,
            onClick = viewModel::loadContacts,
        )
        if (state.contactsLoading) {
            FeatureLoadingRow()
        } else if (state.contacts.isEmpty()) {
            FeatureInfoRow(
                title = stringResource(R.string.settings_messages_empty),
                value = "",
            )
        } else {
            state.contacts.forEachIndexed { index, contact ->
                if (index > 0) FeatureDivider()
                ContactRow(contact)
            }
        }
    }
}

@Composable
private fun ContactRow(contact: MeloXMessageContact) {
    ListItem(
        headlineContent = { Text(contact.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = contact.signature.takeIf(String::isNotBlank)?.let {
            { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        },
        leadingContent = {
            if (contact.avatarUrl.isNullOrBlank()) {
                Surface(
                    modifier = Modifier.size(40.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(contact.name.take(1).ifBlank { "?" })
                    }
                }
            } else {
                AsyncImage(
                    model = contact.avatarUrl,
                    contentDescription = null,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop,
                )
            }
        },
    )
}

@Composable
private fun ListenTogetherSettings(
    viewModel: SettingsFeatureViewModel,
    state: SettingsFeatureUiState,
) {
    var roomId by rememberSaveable { mutableStateOf("") }
    var inviterId by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(Unit) { viewModel.refreshListenTogetherRoom() }
    FeatureSection(
        title = stringResource(R.string.settings_listen_together_title),
        icon = Icons.Rounded.Person,
    ) {
        state.listenTogetherRoom?.let { room ->
            FeatureInfoRow(
                title = stringResource(
                    R.string.settings_listen_together_active,
                    room.id,
                    room.users.size,
                ),
                value = "",
            )
            FeatureDivider()
            FeatureActionRow(
                title = stringResource(R.string.settings_listen_together_end),
                icon = Icons.Rounded.DeleteOutline,
                onClick = viewModel::endListenTogetherRoom,
            )
        } ?: FeatureInfoRow(
            title = stringResource(R.string.settings_listen_together_none),
            value = "",
        )
        FeatureDivider()
        FeatureActionRow(
            title = stringResource(R.string.settings_listen_together_refresh),
            icon = Icons.Rounded.Refresh,
            onClick = viewModel::refreshListenTogetherRoom,
        )
        FeatureDivider()
        FeatureActionRow(
            title = stringResource(R.string.settings_listen_together_create),
            icon = Icons.Rounded.PlayArrow,
            onClick = viewModel::createListenTogetherRoom,
        )
    }
    FeatureSection(
        title = stringResource(R.string.settings_listen_together_join),
        icon = Icons.Rounded.Person,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TextField(
                value = roomId,
                onValueChange = { roomId = it },
                label = { Text(stringResource(R.string.settings_listen_together_room_id)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            TextField(
                value = inviterId,
                onValueChange = { inviterId = it },
                label = { Text(stringResource(R.string.settings_listen_together_inviter_id)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            FilledTonalButton(
                onClick = { viewModel.joinListenTogetherRoom(roomId, inviterId) },
                enabled = !state.listenTogetherBusy,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (state.listenTogetherBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(stringResource(R.string.settings_listen_together_join))
            }
            state.listenTogetherError?.let {
                Text(it, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun KugouSettings(
    viewModel: SettingsFeatureViewModel,
    state: SettingsFeatureUiState,
) {
    LaunchedEffect(Unit) { viewModel.refreshKugouCheckIn() }
    FeatureSection(
        title = stringResource(R.string.settings_route_kugou_vip),
        icon = Icons.Rounded.PlayArrow,
    ) {
        FeatureToggleRow(
            title = stringResource(R.string.settings_kugou_auto),
            checked = state.kugouState.autoEnabled,
            onCheckedChange = viewModel::setKugouAutoCheckIn,
        )
        FeatureDivider()
        FeatureInfoRow(
            title = stringResource(
                R.string.settings_kugou_state,
                state.kugouState.successDay ?: stringResource(R.string.settings_kugou_not_run),
                state.kugouState.upgradedDay ?: stringResource(R.string.settings_kugou_not_run),
            ),
            value = "",
        )
        FeatureDivider()
        FeatureActionRow(
            title = stringResource(R.string.settings_kugou_run),
            icon = Icons.Rounded.Refresh,
            enabled = !state.kugouBusy,
            onClick = viewModel::runKugouCheckIn,
        )
        state.kugouMessage?.let {
            Text(
                text = it,
                modifier = Modifier.padding(16.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TabLayoutSettings(viewModel: SettingsFeatureViewModel) {
    var chooseDefault by remember { mutableStateOf(false) }
    val destinations = MeloXDestination.entries
    FeatureSection(
        title = stringResource(R.string.settings_tabs_visible),
        icon = Icons.Rounded.Storage,
    ) {
        destinations.forEachIndexed { index, destination ->
            if (index > 0) FeatureDivider()
            FeatureToggleRow(
                title = stringResource(destination.labelRes),
                checked = MeloXNavigationPreferences.isEnabled(destination),
                onCheckedChange = { viewModel.setNavigationEnabled(destination, it) },
            )
        }
        FeatureDivider()
        FeatureActionRow(
            title = stringResource(R.string.settings_tabs_default),
            value = stringResource(MeloXNavigationPreferences.defaultDestination.labelRes),
            onClick = { chooseDefault = true },
        )
    }
    if (chooseDefault) {
        FeatureChoiceDialog(
            title = stringResource(R.string.settings_tabs_default),
            options = MeloXNavigationPreferences.enabledDestinations(),
            selected = MeloXNavigationPreferences.defaultDestination,
            label = { stringResource(it.labelRes) },
            onSelect = {
                viewModel.setDefaultDestination(it)
                chooseDefault = false
            },
            onDismiss = { chooseDefault = false },
        )
    }
}

@Composable
private fun RearDisplaySettings() {
    val context = LocalContext.current
    FeatureSection(
        title = stringResource(R.string.settings_route_rear_display),
        icon = Icons.Rounded.Download,
    ) {
        FeatureActionRow(
            title = stringResource(R.string.settings_rear_download),
            icon = Icons.Rounded.Download,
            onClick = {
                openUrl(
                    context,
                    "https://github.com/lladlam/YTRear/releases/download/melox-rear-v0.1.0/MeloX-Rear-0.1.0-debug.apk",
                )
            },
        )
        FeatureDivider()
        FeatureActionRow(
            title = stringResource(R.string.settings_rear_releases),
            icon = Icons.Rounded.Download,
            onClick = { openUrl(context, "https://github.com/lladlam/YTRear/releases") },
        )
    }
}

@Composable
private fun DailyHistorySettings(
    viewModel: SettingsFeatureViewModel,
    state: SettingsFeatureUiState,
) {
    LaunchedEffect(Unit) { viewModel.loadDailyHistory() }
    FeatureSection(
        title = stringResource(R.string.settings_route_daily_history),
        icon = Icons.Rounded.History,
    ) {
        FeatureActionRow(
            title = stringResource(R.string.settings_daily_load),
            icon = Icons.Rounded.Refresh,
            enabled = !state.dailyHistoryLoading,
            onClick = viewModel::loadDailyHistory,
        )
        if (state.dailyHistoryLoading) {
            FeatureLoadingRow()
        } else if (state.dailyHistoryDates.isEmpty()) {
            FeatureInfoRow(
                title = stringResource(R.string.settings_daily_empty),
                value = "",
            )
        } else {
            state.dailyHistoryDates.forEach { date ->
                FeatureDivider()
                FeatureActionRow(
                    title = date,
                    icon = Icons.Rounded.History,
                    selected = state.selectedDailyHistory?.date == date,
                    onClick = { viewModel.selectDailyHistory(date) },
                )
            }
        }
        state.selectedDailyHistory?.let { entry ->
            FeatureDivider()
            FeatureInfoRow(
                title = stringResource(R.string.settings_daily_tracks, entry.date),
                value = entry.songs.size.toString(),
            )
            entry.songs.take(30).forEach { song ->
                FeatureDivider()
                FeatureActionRow(
                    title = song.name,
                    subtitle = song.artists,
                    icon = Icons.Rounded.PlayArrow,
                    onClick = { viewModel.playDailyHistory(entry, song.id) },
                )
            }
        }
    }
}

@Composable
private fun RemoteConfigSettings(
    viewModel: SettingsFeatureViewModel,
    state: SettingsFeatureUiState,
) {
    val source = when (state.remoteConfigStatus.source) {
        MeloXRemoteConfigSource.BuiltIn -> stringResource(R.string.settings_remote_builtin)
        MeloXRemoteConfigSource.VerifiedRemote -> stringResource(R.string.settings_remote_verified)
        MeloXRemoteConfigSource.VersionInapplicable ->
            stringResource(R.string.settings_remote_inapplicable)
    }
    val lastCheck = state.remoteConfigStatus.lastCheckedAtEpochMs
        .takeIf { it > 0L }
        ?.let { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(it)) }
        .orEmpty()
    FeatureSection(
        title = stringResource(R.string.settings_remote_title),
        icon = Icons.Rounded.Refresh,
    ) {
        FeatureToggleRow(
            title = stringResource(R.string.settings_remote_enable),
            checked = state.remoteConfigConsent,
            onCheckedChange = viewModel::setRemoteConfigConsent,
        )
        FeatureDivider()
        FeatureInfoRow(
            title = stringResource(R.string.settings_remote_status, source, lastCheck),
            value = state.remoteConfigStatus.error.orEmpty(),
        )
        FeatureDivider()
        FeatureActionRow(
            title = stringResource(R.string.settings_remote_refresh),
            icon = Icons.Rounded.Refresh,
            enabled = !state.remoteConfigStatus.refreshing,
            onClick = viewModel::refreshRemoteConfig,
        )
        FeatureDivider()
        FeatureActionRow(
            title = stringResource(R.string.settings_remote_clear),
            icon = Icons.Rounded.DeleteOutline,
            onClick = viewModel::clearRemoteConfig,
        )
    }
}

@Composable
private fun LegalSettings() {
    val context = LocalContext.current
    var selected by remember { mutableStateOf<LegalDocument?>(null) }
    FeatureSection(
        title = stringResource(R.string.settings_legal_documents),
        icon = Icons.Rounded.Storage,
    ) {
        FeatureInfoRow(
            title = stringResource(R.string.settings_legal_version, LegalVersion),
            value = "",
        )
        listOf(
            LegalDocument(R.string.settings_legal_privacy, "legal/privacy-policy-zh-CN.md"),
            LegalDocument(R.string.settings_legal_disclaimer, "legal/disclaimer-zh-CN.md"),
            LegalDocument(R.string.settings_legal_cloud, "legal/cloud-control-privacy-zh-CN.md"),
            LegalDocument(
                R.string.settings_legal_third_party,
                "legal/third-party-music-sources-zh-CN.md",
            ),
        ).forEach { document ->
            FeatureDivider()
            FeatureActionRow(
                title = stringResource(document.titleRes),
                icon = Icons.Rounded.ChevronRight,
                onClick = { selected = document },
            )
        }
    }
    selected?.let { document ->
        val text = remember(document.asset) {
            runCatching {
                context.assets.open(document.asset).bufferedReader().use { it.readText() }
            }.getOrDefault("")
        }
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text(stringResource(document.titleRes)) },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 480.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    Text(text = text)
                }
            },
            confirmButton = {
                TextButton(onClick = { selected = null }) {
                    Text(stringResource(R.string.player_action_close))
                }
            },
        )
    }
}

@Composable
private fun DeveloperSettings() {
    val context = LocalContext.current
    val diagnostics = buildString {
        appendLine("MeloX ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        appendLine("Android ${android.os.Build.VERSION.RELEASE}")
        appendLine("SDK ${android.os.Build.VERSION.SDK_INT}")
        appendLine("ABI ${android.os.Build.SUPPORTED_ABIS.joinToString()}")
        appendLine("Debug ${BuildConfig.DEBUG}")
        appendLine("Remote ${remoteSourceLabel(context)}")
    }
    FeatureSection(
        title = stringResource(R.string.settings_route_developer),
        icon = Icons.Rounded.Storage,
    ) {
        FeatureInfoRow(
            title = "MeloX ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
            value = "Android ${android.os.Build.VERSION.RELEASE} · SDK ${android.os.Build.VERSION.SDK_INT}",
        )
        FeatureDivider()
        FeatureActionRow(
            title = stringResource(R.string.settings_developer_share),
            icon = Icons.Rounded.ChevronRight,
            onClick = { shareText(context, diagnostics) },
        )
    }
}

@Composable
private fun ExperimentalSettings(
    viewModel: SettingsFeatureViewModel,
    state: SettingsFeatureUiState,
) {
    FeatureSection(
        title = stringResource(R.string.settings_route_experimental),
        icon = Icons.Rounded.Bedtime,
    ) {
        FeatureToggleRow(
            title = stringResource(R.string.settings_experimental_autosync),
            subtitle = stringResource(R.string.settings_experimental_autosync_summary),
            checked = state.autoSyncWordLyricsEnabled,
            onCheckedChange = viewModel::setAutoSyncWordLyrics,
        )
        FeatureDivider()
        FeatureToggleRow(
            title = stringResource(R.string.settings_experimental_binding),
            subtitle = stringResource(R.string.settings_experimental_binding_summary),
            checked = state.lyricStrongBindingEnabled,
            enabled = state.autoSyncWordLyricsEnabled,
            onCheckedChange = viewModel::setLyricStrongBinding,
        )
    }
}

@Composable
private fun FeatureSection(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit,
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = androidx.compose.material3.CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.padding(10.dp),
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            content()
        }
    }
}

@Composable
private fun FeatureToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = subtitle?.let { { Text(it) } },
        trailingContent = {
            Switch(
                checked = checked,
                enabled = enabled,
                onCheckedChange = onCheckedChange,
            )
        },
        colors = ListItemDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    )
}

@Composable
private fun FeatureActionRow(
    title: String,
    subtitle: String? = null,
    value: String? = null,
    icon: ImageVector = Icons.Rounded.ChevronRight,
    enabled: Boolean = true,
    selected: Boolean = false,
    onClick: () -> Unit,
) {
    ListItem(
        headlineContent = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = subtitle?.let { { Text(it) } },
        leadingContent = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                value?.takeIf(String::isNotBlank)?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (enabled) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                }
            }
        },
        modifier = Modifier.then(
            if (enabled) Modifier.clickableCompat(onClick) else Modifier,
        ),
        colors = ListItemDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    )
}

@Composable
private fun FeatureInfoRow(title: String, value: String) {
    ListItem(
        headlineContent = { Text(title) },
        trailingContent = value.takeIf(String::isNotBlank)?.let {
            { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        },
        colors = ListItemDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    )
}

@Composable
private fun FeatureLoadingRow() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CircularProgressIndicator(modifier = Modifier.size(22.dp))
        Text(stringResource(R.string.home_loading))
    }
}

@Composable
private fun FeatureDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

@Composable
private fun <T> FeatureChoiceDialog(
    title: String,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                options.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickableCompat { onSelect(option) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = option == selected,
                            onClick = { onSelect(option) },
                        )
                        Text(label(option))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.settings_cancel))
            }
        },
    )
}

private fun Modifier.clickableCompat(onClick: () -> Unit): Modifier =
    this.clickable(onClick = onClick)

private fun openUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

private fun shareText(context: Context, text: String) {
    val intent = Intent.createChooser(
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        },
        context.getString(R.string.settings_developer_share),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
}

private fun formatBytes(bytes: Long): String {
    if (bytes < 1_024L) return "$bytes B"
    val units = arrayOf("KB", "MB", "GB")
    var value = bytes.toDouble()
    var unit = -1
    while (value >= 1_024.0 && unit < units.lastIndex) {
        value /= 1_024.0
        unit++
    }
    return String.format(Locale.ROOT, "%.1f %s", value, units[unit.coerceAtLeast(0)])
}

private fun remoteSourceLabel(context: Context): String = when (
    com.lladlam.melox.core.remoteconfig.MeloXRemoteConfigRuntime.status.value.source
) {
    MeloXRemoteConfigSource.BuiltIn -> context.getString(R.string.settings_remote_builtin)
    MeloXRemoteConfigSource.VerifiedRemote -> context.getString(R.string.settings_remote_verified)
    MeloXRemoteConfigSource.VersionInapplicable ->
        context.getString(R.string.settings_remote_inapplicable)
}

private data class LegalDocument(
    @param:StringRes val titleRes: Int,
    val asset: String,
)

private const val LegalVersion = "1.3-2026-10-25"
