package com.lladlam.melox.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.lladlam.melox.R
import com.lladlam.melox.core.music.model.MusicPlaylistSummary
import com.lladlam.melox.core.music.model.SourceId
import com.lladlam.melox.ui.account.MeloXAccountScreen
import com.lladlam.melox.ui.account.MeloXProviderLoginScreen
import com.lladlam.melox.ui.home.HomePlaylistScreen
import com.lladlam.melox.ui.home.HomeScreen
import com.lladlam.melox.ui.library.LibraryScreen
import com.lladlam.melox.ui.navigation.MeloXDestination
import com.lladlam.melox.ui.navigation.MeloXFloatingNavigationDock
import com.lladlam.melox.ui.navigation.MeloXFloatingPageTitle
import com.lladlam.melox.ui.navigation.MeloXMotion
import com.lladlam.melox.ui.navigation.MeloXNavigationPreferences
import com.lladlam.melox.ui.navigation.LocalMeloXFloatingDockClearance
import com.lladlam.melox.ui.player.MeloXPlayerScreen
import com.lladlam.melox.ui.player.PlayerActionsViewModel
import com.lladlam.melox.ui.playback.PlaybackDockViewModel
import com.lladlam.melox.ui.search.SearchScreen
import com.lladlam.melox.ui.settings.MeloXRecognitionScreen
import com.lladlam.melox.ui.settings.SettingsScreen
import com.lladlam.melox.ui.theme.MeloXTheme

private const val PlayerRoute = "player"
private const val AccountRoute = "account"
private const val LoginRoute = "login"
private const val HomePlaylistRoute = "home-playlist"
private const val RecognitionRoute = "recognition"

@Composable
fun MeloXApp(
    playbackDockViewModel: PlaybackDockViewModel = viewModel(),
    openNowPlayingRequest: Int = 0,
    openRecognitionRequest: Int = 0,
) {
    val playerActionsViewModel: PlayerActionsViewModel = viewModel()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val currentDestination = MeloXDestination.fromRoute(currentRoute)
    val isOverlayRoute = currentRoute == PlayerRoute ||
        currentRoute == HomePlaylistRoute ||
        currentRoute == RecognitionRoute ||
        currentRoute.orEmpty().startsWith("$AccountRoute/") ||
        currentRoute.orEmpty().startsWith("$LoginRoute/")
    val playback by playbackDockViewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(openNowPlayingRequest) {
        if (openNowPlayingRequest > 0) {
            navController.navigate(PlayerRoute) { launchSingleTop = true }
        }
    }
    LaunchedEffect(openRecognitionRequest) {
        if (openRecognitionRequest > 0) {
            navController.navigate(RecognitionRoute) { launchSingleTop = true }
        }
    }
    LaunchedEffect(playback.currentTrack?.id, playback.mediaId) {
        playerActionsViewModel.refresh(playback.currentTrack)
    }
    var settingsOverlayActive by remember { mutableStateOf(false) }
    val destinations = MeloXNavigationPreferences.enabledDestinations()
        .ifEmpty { listOf(MeloXDestination.Home) }
    val startDestination = MeloXNavigationPreferences.defaultDestination
        .takeIf(destinations::contains)
        ?: destinations.first()
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp
            if (useNavigationRail && !isOverlayRoute && !settingsOverlayActive) {
                Row(modifier = Modifier.fillMaxSize()) {
                    MeloXNavigationRail(
                        destinations = destinations,
                        currentDestination = currentDestination,
                        onDestinationSelected = { navController.navigateToTopLevel(it) },
                    )
                    MeloXScaffold(
                        navController = navController,
                        destinations = destinations,
                        startDestination = startDestination,
                        currentDestination = currentDestination,
                        isOverlayRoute = isOverlayRoute,
                        showBottomBar = false,
                        reserveBottomBar = false,
                        playback = playback,
                        playerActionsViewModel = playerActionsViewModel,
                        onSettingsOverlayChanged = { settingsOverlayActive = it },
                        onOpenPlayer = { navController.navigate(PlayerRoute) },
                        onTogglePlayback = playbackDockViewModel::togglePlayback,
                        onPrevious = playbackDockViewModel::skipPrevious,
                        onSkipNext = playbackDockViewModel::skipNext,
                        onSeek = playbackDockViewModel::seekTo,
                        onCyclePlaybackOrder = playbackDockViewModel::cyclePlaybackOrder,
                        onPlayNext = playbackDockViewModel::playCurrentNext,
                        onAddToQueue = playbackDockViewModel::addCurrentToQueue,
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                MeloXScaffold(
                    navController = navController,
                    destinations = destinations,
                    startDestination = startDestination,
                    currentDestination = currentDestination,
                    isOverlayRoute = isOverlayRoute,
                    showBottomBar = (!isOverlayRoute || currentRoute == HomePlaylistRoute) &&
                        !settingsOverlayActive,
                    reserveBottomBar = !settingsOverlayActive,
                    playback = playback,
                    playerActionsViewModel = playerActionsViewModel,
                    onSettingsOverlayChanged = { settingsOverlayActive = it },
                    onOpenPlayer = {
                        navController.navigate(PlayerRoute) { launchSingleTop = true }
                    },
                    onTogglePlayback = playbackDockViewModel::togglePlayback,
                    onPrevious = playbackDockViewModel::skipPrevious,
                    onSkipNext = playbackDockViewModel::skipNext,
                    onSeek = playbackDockViewModel::seekTo,
                    onCyclePlaybackOrder = playbackDockViewModel::cyclePlaybackOrder,
                    onPlayNext = playbackDockViewModel::playCurrentNext,
                    onAddToQueue = playbackDockViewModel::addCurrentToQueue,
                )
            }
    }
}

@Composable
private fun MeloXScaffold(
    navController: NavHostController,
    destinations: List<MeloXDestination>,
    startDestination: MeloXDestination,
    currentDestination: MeloXDestination,
    isOverlayRoute: Boolean,
    showBottomBar: Boolean,
    reserveBottomBar: Boolean,
    playback: com.lladlam.melox.ui.playback.PlaybackDockUiState,
    playerActionsViewModel: PlayerActionsViewModel,
    onSettingsOverlayChanged: (Boolean) -> Unit,
    onOpenPlayer: () -> Unit,
    onTogglePlayback: () -> Unit,
    onPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onCyclePlaybackOrder: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedHomePlaylist by remember { mutableStateOf<MusicPlaylistSummary?>(null) }
    val dockClearance = when {
        !reserveBottomBar -> 0.dp
        playback.isActive -> 210.dp
        else -> 126.dp
    }
    CompositionLocalProvider(LocalMeloXFloatingDockClearance provides dockClearance) {
        Box(
            modifier = modifier.fillMaxSize(),
        ) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    MeloXTopLevelPages(
                        currentDestination = currentDestination,
                        playback = playback,
                        onSettingsOverlayChanged = onSettingsOverlayChanged,
                        onOpenAccount = { userId ->
                            navController.navigate("$AccountRoute/$userId") {
                                launchSingleTop = true
                            }
                        },
                        onOpenLogin = {
                            navController.navigate("$LoginRoute/netease") {
                                launchSingleTop = true
                            }
                        },
                        onOpenPlaylist = { playlist ->
                            selectedHomePlaylist = playlist
                            navController.navigate(HomePlaylistRoute) {
                                launchSingleTop = true
                            }
                        },
                    )
                    MeloXNavHost(
                        navController = navController,
                        destinations = destinations,
                        startDestination = startDestination,
                        playback = playback,
                        playerActionsViewModel = playerActionsViewModel,
                        homePlaylist = selectedHomePlaylist,
                        onCloseHomePlaylist = {
                            selectedHomePlaylist = null
                            navController.popBackStack()
                        },
                        onTogglePlayback = onTogglePlayback,
                        onPrevious = onPrevious,
                        onSkipNext = onSkipNext,
                        onSeek = onSeek,
                        onCyclePlaybackOrder = onCyclePlaybackOrder,
                        onPlayNext = onPlayNext,
                        onAddToQueue = onAddToQueue,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            if (showBottomBar) {
                MeloXFloatingNavigationDock(
                    currentDestination = currentDestination,
                    destinations = destinations,
                    playback = playback,
                    onDestinationSelected = { navController.navigateToTopLevel(it) },
                    onOpenPlayer = onOpenPlayer,
                    onTogglePlayback = onTogglePlayback,
                    onSkipNext = onSkipNext,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
    }
}

@Composable
private fun MeloXNavigationRail(
    destinations: List<MeloXDestination>,
    currentDestination: MeloXDestination,
    onDestinationSelected: (MeloXDestination) -> Unit,
) {
    NavigationRail(
        modifier = Modifier.fillMaxHeight(),
        header = {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = stringResource(R.string.app_name),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(10.dp),
                )
            }
        },
    ) {
        Spacer(Modifier.height(12.dp))
        destinations.forEach { destination ->
            val selected = destination == currentDestination
            NavigationRailItem(
                selected = selected,
                onClick = { onDestinationSelected(destination) },
                icon = {
                    Icon(
                        imageVector = destination.icon,
                        contentDescription = null,
                    )
                },
                label = { Text(stringResource(destination.labelRes)) },
                alwaysShowLabel = true,
            )
        }
    }
}

@Composable
private fun MeloXTopLevelPages(
    currentDestination: MeloXDestination,
    playback: com.lladlam.melox.ui.playback.PlaybackDockUiState,
    onOpenAccount: (Long) -> Unit,
    onOpenLogin: () -> Unit,
    onOpenPlaylist: (MusicPlaylistSummary) -> Unit,
    onSettingsOverlayChanged: (Boolean) -> Unit,
) {
    val stateHolder = rememberSaveableStateHolder()
    AnimatedContent(
        targetState = currentDestination,
        modifier = Modifier.fillMaxSize(),
        transitionSpec = {
            fadeIn(MeloXMotion.contentEnter()) togetherWith
                fadeOut(MeloXMotion.contentExit())
        },
        contentKey = MeloXDestination::route,
        label = "top-level-pages",
    ) { destination ->
        stateHolder.SaveableStateProvider(destination.route) {
            when (destination) {
                MeloXDestination.Home -> HomeScreen(
                    onOpenAccount = onOpenAccount,
                    onOpenLogin = onOpenLogin,
                    onOpenPlaylist = onOpenPlaylist,
                )
                MeloXDestination.Search -> SearchScreen(playback = playback)
                MeloXDestination.Library -> LibraryScreen(playback = playback)
                MeloXDestination.Settings -> SettingsScreen(
                    onOverlayActiveChanged = onSettingsOverlayChanged,
                    onOpenAccount = onOpenAccount,
                )
            }
        }
    }
}

@Composable
private fun MeloXNavHost(
    navController: NavHostController,
    destinations: List<MeloXDestination>,
    startDestination: MeloXDestination,
    playback: com.lladlam.melox.ui.playback.PlaybackDockUiState,
    playerActionsViewModel: PlayerActionsViewModel,
    homePlaylist: MusicPlaylistSummary?,
    onCloseHomePlaylist: () -> Unit,
    onTogglePlayback: () -> Unit,
    onPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onCyclePlaybackOrder: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = startDestination.route,
        modifier = modifier,
        enterTransition = { EnterTransition.None },
        exitTransition = {
            if (
                targetState.destination.route == PlayerRoute ||
                targetState.destination.route == HomePlaylistRoute ||
                targetState.destination.route == RecognitionRoute ||
                targetState.destination.route.orEmpty().startsWith("$AccountRoute/") ||
                targetState.destination.route.orEmpty().startsWith("$LoginRoute/")
            ) {
                fadeOut(MeloXMotion.exitEffects(220))
            } else {
                ExitTransition.None
            }
        },
        popEnterTransition = {
            when {
                initialState.destination.route == PlayerRoute ||
                    initialState.destination.route == HomePlaylistRoute ||
                    initialState.destination.route == RecognitionRoute ||
                    initialState.destination.route.orEmpty().startsWith("$AccountRoute/") ||
                    initialState.destination.route.orEmpty().startsWith("$LoginRoute/") ->
                    fadeIn(MeloXMotion.enterEffects(160))
                else -> EnterTransition.None
            }
        },
        popExitTransition = { ExitTransition.None },
    ) {
        composable(MeloXDestination.Home.route) {}
        composable(MeloXDestination.Search.route) {}
        composable(MeloXDestination.Library.route) {}
        composable(MeloXDestination.Settings.route) {}
        composable(
            route = PlayerRoute,
            enterTransition = {
                slideInVertically(MeloXMotion.enterSpatial(390)) { it } +
                    fadeIn(MeloXMotion.enterEffects(160))
            },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = {
                slideOutVertically(MeloXMotion.exitSpatial(360)) { it } +
                    fadeOut(MeloXMotion.exitSpatial(360))
            },
        ) {
            MeloXPlayerScreen(
                playback = playback,
                actionsViewModel = playerActionsViewModel,
                onBack = { navController.popBackStack() },
                onTogglePlayback = onTogglePlayback,
                onPrevious = onPrevious,
                onNext = onSkipNext,
                onSeek = onSeek,
                onCyclePlaybackOrder = onCyclePlaybackOrder,
                onPlayNext = onPlayNext,
                onAddToQueue = onAddToQueue,
            )
        }
        composable(
            route = HomePlaylistRoute,
            enterTransition = { fadeIn(MeloXMotion.enterEffects(200)) },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { fadeOut(MeloXMotion.exitEffects(180)) },
        ) {
            val playlist = homePlaylist
            if (playlist != null) {
                HomePlaylistScreen(
                    playlist = playlist,
                    playback = playback,
                    onBack = onCloseHomePlaylist,
                )
            } else {
                navController.popBackStack()
            }
        }
        composable(
            route = RecognitionRoute,
            enterTransition = { fadeIn(MeloXMotion.enterEffects(180)) },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { fadeOut(MeloXMotion.exitEffects(160)) },
        ) {
            MeloXRecognitionScreen(onBack = { navController.popBackStack() })
        }
        composable(
            route = "$LoginRoute/{source}",
            arguments = listOf(navArgument("source") { type = NavType.StringType }),
            enterTransition = { fadeIn(MeloXMotion.enterEffects(200)) },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { fadeOut(MeloXMotion.exitEffects(180)) },
        ) { backStackEntry ->
            val sourceId = backStackEntry.arguments
                ?.getString("source")
                ?.let(SourceId::parse)
            if (sourceId != null) {
                MeloXProviderLoginScreen(
                    sourceId = sourceId,
                    onBack = { navController.popBackStack() },
                    onLoggedIn = { userId ->
                        navController.popBackStack()
                        if (userId != null && userId > 0L) {
                            navController.navigate("$AccountRoute/$userId") {
                                launchSingleTop = true
                            }
                        }
                    },
                )
            } else {
                navController.popBackStack()
            }
        }
        composable(
            route = "$AccountRoute/{userId}",
            arguments = listOf(navArgument("userId") { type = NavType.LongType }),
            enterTransition = { fadeIn(MeloXMotion.enterEffects(200)) },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { fadeOut(MeloXMotion.exitEffects(180)) },
        ) { backStackEntry ->
            val userId = backStackEntry.arguments?.getLong("userId") ?: 0L
            if (userId > 0L) {
                MeloXAccountScreen(
                    userId = userId,
                    onBack = { navController.popBackStack() },
                )
            } else {
                navController.popBackStack()
            }
        }
        MeloXDestination.entries
            .filterNot {
                it == MeloXDestination.Home ||
                    it == MeloXDestination.Search ||
                    it == MeloXDestination.Library ||
                    it == MeloXDestination.Settings
            }
            .forEach { destination ->
            composable(destination.route) {
                MeloXDestinationPlaceholder(destination = destination)
            }
        }
    }
}

@Composable
private fun MeloXDestinationPlaceholder(
    destination: MeloXDestination,
    modifier: Modifier = Modifier,
) {
    val dockClearance = LocalMeloXFloatingDockClearance.current
    val listState = rememberLazyListState()
    val foundationItems = listOf(
        FoundationItem(
            title = R.string.foundation_entry_title,
            body = R.string.foundation_entry_body,
        ),
        FoundationItem(
            title = R.string.foundation_theme_title,
            body = R.string.foundation_theme_body,
        ),
        FoundationItem(
            title = R.string.foundation_navigation_title,
            body = R.string.foundation_navigation_body,
        ),
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 1040.dp)
                .fillMaxWidth()
                .fillMaxHeight(),
            contentPadding = PaddingValues(
                start = 20.dp,
                top = 16.dp,
                end = 20.dp,
                bottom = 16.dp + dockClearance,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
        item(key = "page_title") {
            MeloXFloatingPageTitle(
                title = stringResource(destination.labelRes),
            )
        }
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                ),
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                        ) {
                            Icon(
                                imageVector = destination.icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                        Spacer(Modifier.size(16.dp))
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                        ) {
                            Text(
                                text = stringResource(R.string.foundation_badge),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    Spacer(Modifier.height(28.dp))
                    Text(
                        text = stringResource(destination.descriptionRes),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }

        item {
            Text(
                text = stringResource(R.string.foundation_section_title),
                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                style = MaterialTheme.typography.titleLarge,
            )
        }

        items(foundationItems) { item ->
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            ) {
                ListItem(
                    headlineContent = { Text(stringResource(item.title)) },
                    supportingContent = { Text(stringResource(item.body)) },
                    trailingContent = {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    },
                )
            }
        }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                Text(
                    text = stringResource(R.string.foundation_next_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.foundation_next_body),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private data class FoundationItem(
    @param:StringRes
    val title: Int,
    @param:StringRes
    val body: Int,
)

private fun NavHostController.navigateToTopLevel(destination: MeloXDestination) {
    if (currentDestination?.route == destination.route) return
    navigate(destination.route) {
        popUpTo(MeloXDestination.Home.route) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun MeloXAppPreview() {
    MeloXTheme(dynamicColor = false) {
        MeloXApp()
    }
}
