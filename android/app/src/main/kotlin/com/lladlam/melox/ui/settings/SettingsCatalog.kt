package com.lladlam.melox.ui.settings

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.ui.graphics.vector.ImageVector
import com.lladlam.melox.R
import com.lladlam.melox.core.music.model.MusicSource
import com.lladlam.melox.core.music.model.SourceId

enum class SettingsRoute(
    @param:StringRes val titleRes: Int,
    @param:StringRes val subtitleRes: Int,
    val icon: ImageVector,
) {
    General(R.string.settings_route_general, R.string.settings_route_general_subtitle, Icons.Rounded.Tune),
    PlayerAppearance(R.string.settings_route_appearance, R.string.settings_route_appearance_subtitle, Icons.Rounded.Palette),
    Content(R.string.settings_route_content, R.string.settings_route_content_subtitle, Icons.Rounded.Language),
    Playback(R.string.settings_route_playback, R.string.settings_route_playback_subtitle, Icons.Rounded.Headphones),
    Lyrics(R.string.settings_route_lyrics, R.string.settings_route_lyrics_subtitle, Icons.Rounded.Lyrics),
    Storage(R.string.settings_route_storage, R.string.settings_route_storage_subtitle, Icons.Rounded.Storage),
    Plugins(R.string.settings_route_plugins, R.string.settings_route_plugins_subtitle, Icons.Rounded.Extension),
    ContentFeatures(R.string.settings_route_features, R.string.settings_route_features_subtitle, Icons.Rounded.Widgets),
    Recognition(R.string.settings_route_recognition, R.string.settings_route_recognition_subtitle, Icons.Rounded.Mic),
    Messages(R.string.settings_route_messages, R.string.settings_route_messages_subtitle, Icons.Rounded.Forum),
    ListenTogether(R.string.settings_route_listen_together, R.string.settings_route_listen_together_subtitle, Icons.Rounded.Groups),
    KugouLiteVip(R.string.settings_route_kugou_vip, R.string.settings_route_kugou_vip_subtitle, Icons.Rounded.Stars),
    TabLayout(R.string.settings_route_tabs, R.string.settings_route_tabs_subtitle, Icons.Rounded.Dashboard),
    RearDisplay(R.string.settings_route_rear_display, R.string.settings_route_rear_display_subtitle, Icons.Rounded.Smartphone),
    DailyHistory(R.string.settings_route_daily_history, R.string.settings_route_daily_history_subtitle, Icons.Rounded.History),
    RemoteConfig(R.string.settings_route_remote_config, R.string.settings_route_remote_config_subtitle, Icons.Rounded.Cloud),
    About(R.string.settings_route_about, R.string.settings_route_about_subtitle, Icons.Rounded.Info),
    Legal(R.string.settings_route_legal, R.string.settings_route_legal_subtitle, Icons.Rounded.Gavel),
    Developer(R.string.settings_route_developer, R.string.settings_route_developer_subtitle, Icons.Rounded.Build),
    Experimental(R.string.settings_route_experimental, R.string.settings_route_experimental_subtitle, Icons.Rounded.Science),
}

data class SettingsMenuSection(
    @param:StringRes val titleRes: Int,
    val routes: List<SettingsRoute>,
)

object SettingsCatalog {
    fun sections(sourceId: SourceId): List<SettingsMenuSection> {
        val extensions = buildList {
            add(SettingsRoute.Plugins)
            add(SettingsRoute.ContentFeatures)
            add(SettingsRoute.Recognition)
            if (sourceId.builtIn == MusicSource.Netease) {
                add(SettingsRoute.Messages)
                add(SettingsRoute.ListenTogether)
            }
            if (sourceId.builtIn == MusicSource.KugouLite) {
                add(SettingsRoute.KugouLiteVip)
            }
            add(SettingsRoute.TabLayout)
            add(SettingsRoute.RearDisplay)
        }
        return listOf(
            SettingsMenuSection(
                titleRes = R.string.settings_section_app_menu,
                routes = listOf(
                    SettingsRoute.General,
                    SettingsRoute.PlayerAppearance,
                    SettingsRoute.Content,
                    SettingsRoute.Playback,
                    SettingsRoute.Lyrics,
                    SettingsRoute.Storage,
                ),
            ),
            SettingsMenuSection(
                titleRes = R.string.settings_section_extensions,
                routes = extensions,
            ),
            SettingsMenuSection(
                titleRes = R.string.settings_section_history,
                routes = listOf(SettingsRoute.DailyHistory),
            ),
            SettingsMenuSection(
                titleRes = R.string.settings_section_about_menu,
                routes = listOf(
                    SettingsRoute.RemoteConfig,
                    SettingsRoute.About,
                    SettingsRoute.Legal,
                    SettingsRoute.Developer,
                    SettingsRoute.Experimental,
                ),
            ),
        )
    }
}
