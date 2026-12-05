package com.lladlam.melox.ui.navigation

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lladlam.melox.core.settings.MeloXSettingsPreferences

object MeloXNavigationPreferences {
    var homeEnabled by mutableStateOf(true)
        private set
    var searchEnabled by mutableStateOf(true)
        private set
    var libraryEnabled by mutableStateOf(true)
        private set
    var settingsEnabled by mutableStateOf(true)
        private set
    var defaultDestination by mutableStateOf(MeloXDestination.Home)
        private set

    fun initialize(context: Context) {
        homeEnabled = MeloXSettingsPreferences.boolean(context, "tab_home", true)
        searchEnabled = MeloXSettingsPreferences.boolean(context, "tab_search", true)
        libraryEnabled = MeloXSettingsPreferences.boolean(context, "tab_library", true)
        settingsEnabled = MeloXSettingsPreferences.boolean(context, "tab_settings", true)
        defaultDestination = MeloXDestination.entries.firstOrNull {
            it.name == MeloXSettingsPreferences.string(context, "general_default_tab", MeloXDestination.Home.name)
        }?.takeIf(::isEnabled) ?: MeloXDestination.Home
        if (enabledDestinations().isEmpty()) {
            settingsEnabled = true
        }
    }

    fun setEnabled(context: Context, destination: MeloXDestination, enabled: Boolean) {
        MeloXSettingsPreferences.setBoolean(context, key(destination), enabled)
        refresh(context)
    }

    fun setDefault(context: Context, destination: MeloXDestination) {
        if (!isEnabled(destination)) return
        MeloXSettingsPreferences.setString(context, "general_default_tab", destination.name)
        defaultDestination = destination
    }

    fun enabledDestinations(): List<MeloXDestination> = MeloXDestination.entries.filter(::isEnabled)

    fun isEnabled(destination: MeloXDestination): Boolean = when (destination) {
        MeloXDestination.Home -> homeEnabled
        MeloXDestination.Search -> searchEnabled
        MeloXDestination.Library -> libraryEnabled
        MeloXDestination.Settings -> settingsEnabled
    }

    private fun refresh(context: Context) {
        initialize(context)
        if (!isEnabled(defaultDestination)) {
            defaultDestination = enabledDestinations().firstOrNull() ?: MeloXDestination.Home
        }
    }

    private fun key(destination: MeloXDestination): String = when (destination) {
        MeloXDestination.Home -> "tab_home"
        MeloXDestination.Search -> "tab_search"
        MeloXDestination.Library -> "tab_library"
        MeloXDestination.Settings -> "tab_settings"
    }
}
