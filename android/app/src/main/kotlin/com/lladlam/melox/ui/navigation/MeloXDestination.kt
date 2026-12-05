package com.lladlam.melox.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.lladlam.melox.R

enum class MeloXDestination(
    val route: String,
    @param:StringRes val labelRes: Int,
    @param:StringRes val descriptionRes: Int,
    val icon: ImageVector,
) {
    Home(
        route = "home",
        labelRes = R.string.nav_home,
        descriptionRes = R.string.destination_home_description,
        icon = Icons.Rounded.Home,
    ),
    Search(
        route = "search",
        labelRes = R.string.nav_search,
        descriptionRes = R.string.destination_search_description,
        icon = Icons.Rounded.Search,
    ),
    Library(
        route = "library",
        labelRes = R.string.nav_library,
        descriptionRes = R.string.destination_library_description,
        icon = Icons.Rounded.LibraryMusic,
    ),
    Settings(
        route = "settings",
        labelRes = R.string.nav_settings,
        descriptionRes = R.string.destination_settings_description,
        icon = Icons.Rounded.Settings,
    ),
    ;

    companion object {
        fun fromRoute(route: String?): MeloXDestination =
            entries.firstOrNull { it.route == route } ?: Home
    }
}
