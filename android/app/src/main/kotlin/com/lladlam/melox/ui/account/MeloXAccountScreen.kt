package com.lladlam.melox.ui.account

import android.app.Application
import android.annotation.SuppressLint
import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import coil3.compose.AsyncImage
import com.lladlam.melox.R
import com.lladlam.melox.core.account.NeteaseSessionStore
import com.lladlam.melox.core.library.NeteaseLibraryClient
import com.lladlam.melox.core.library.NeteasePlaylistSummary
import com.lladlam.melox.core.music.model.MusicPlaylistSummary
import com.lladlam.melox.core.music.model.MusicResourceId
import com.lladlam.melox.core.music.model.MusicSource
import com.lladlam.melox.core.music.model.MusicTrack
import com.lladlam.melox.core.music.provider.MeloXUnifiedFavorites
import com.lladlam.melox.core.network.MeloXAccountDetail
import com.lladlam.melox.core.network.MeloXUserPlayRecord
import com.lladlam.melox.core.network.MeloXUserPlayRecordPeriod
import com.lladlam.melox.core.network.NeteaseAccountDetailsClient
import com.lladlam.melox.core.network.NeteaseSocialExtrasClient
import com.lladlam.melox.ui.navigation.LocalMeloXFloatingDockClearance
import com.lladlam.melox.ui.navigation.MeloXMotion
import com.lladlam.melox.ui.library.loadNeteasePlaylistDetailForPresentation
import com.lladlam.melox.ui.playback.MeloXQueuePlayback
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val AccountProfileRoute = "profile"
private const val AccountPlaylistRoute = "playlist/{playlistId}"
private const val AccountLevelDetailsRoute = "level-details"
internal const val NeteaseLevelDetailsUrl = "https://music.163.com/#/user/level"

/**
 * Login is completed inside this navigation graph, but individual stores are
 * intentionally not polled by every page. This tiny presentation signal lets
 * the home avatar reload immediately after a successful login.
 */
object MeloXAccountEvents {
    private val _revision = MutableStateFlow(0L)
    val revision = _revision.asStateFlow()

    fun notifyChanged() {
        _revision.update { it + 1L }
    }
}

data class MeloXAccountUiState(
    val profile: MeloXAccountDetail? = null,
    val playlists: List<NeteasePlaylistSummary> = emptyList(),
    val period: MeloXUserPlayRecordPeriod = MeloXUserPlayRecordPeriod.Week,
    val records: List<MeloXUserPlayRecord> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
)

class MeloXAccountViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val cookieProvider = { NeteaseSessionStore.readCookie(appContext) }
    private val details = NeteaseAccountDetailsClient(cookieProvider)
    private val social = NeteaseSocialExtrasClient(cookieProvider)
    private val library = NeteaseLibraryClient(cookieProvider)
    private val _uiState = MutableStateFlow(MeloXAccountUiState())
    val uiState = _uiState.asStateFlow()

    private var loadedUserId = 0L
    private var loadJob: Job? = null
    private var rankGeneration = 0

    fun load(userId: Long) {
        if (userId <= 0L) {
            _uiState.value = MeloXAccountUiState(
                isLoading = false,
                error = appContext.getString(R.string.account_profile_failed),
            )
            return
        }
        if (loadedUserId == userId && _uiState.value.profile != null) return
        loadedUserId = userId
        refresh()
    }

    fun refresh() {
        val userId = loadedUserId
        if (userId <= 0L) return
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val profile = details.userDetail(userId)
                val playlists = withContext(Dispatchers.IO) {
                    library.userPlaylistsBlocking(userId)
                }
                val records = social.userPlayRecords(userId, _uiState.value.period)
                if (loadedUserId == userId) {
                    _uiState.update {
                        it.copy(
                            profile = profile,
                            playlists = playlists,
                            records = records,
                            isLoading = false,
                            error = null,
                        )
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                if (loadedUserId == userId) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = error.message ?: appContext.getString(
                                R.string.account_profile_failed,
                            ),
                        )
                    }
                }
            }
        }
    }

    fun selectPeriod(period: MeloXUserPlayRecordPeriod) {
        if (period == _uiState.value.period) return
        val userId = loadedUserId
        val generation = ++rankGeneration
        _uiState.update { it.copy(period = period, isLoading = true, error = null) }
        viewModelScope.launch {
            try {
                val records = social.userPlayRecords(userId, period)
                if (generation == rankGeneration) {
                    _uiState.update { it.copy(records = records, isLoading = false) }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                if (generation == rankGeneration) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = error.message ?: appContext.getString(
                                R.string.account_rank_failed,
                            ),
                        )
                    }
                }
            }
        }
    }
}

data class MeloXAccountPlaylistUiState(
    val playlist: MusicPlaylistSummary? = null,
    val tracks: List<MusicTrack> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
)

class MeloXAccountPlaylistViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val _uiState = MutableStateFlow(MeloXAccountPlaylistUiState())
    val uiState = _uiState.asStateFlow()
    private var loadedId: Long = 0L

    fun load(playlistId: Long, force: Boolean = false) {
        if (playlistId <= 0L) return
        if (
            !force &&
            loadedId == playlistId &&
            (_uiState.value.isLoading || _uiState.value.playlist != null)
        ) {
            return
        }
        loadedId = playlistId
        viewModelScope.launch {
            _uiState.value = MeloXAccountPlaylistUiState(isLoading = true)
            try {
                val detail = loadNeteasePlaylistDetailForPresentation(
                    context = appContext,
                    playlistId = playlistId,
                    force = force,
                )
                _uiState.value = MeloXAccountPlaylistUiState(
                    playlist = detail.summary,
                    tracks = detail.tracks,
                    isLoading = false,
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                _uiState.value = MeloXAccountPlaylistUiState(
                    isLoading = false,
                    error = error.message ?: appContext.getString(R.string.account_playlist_failed),
                )
            }
        }
    }

    fun play(startTrackId: MusicResourceId? = null) {
        val tracks = _uiState.value.tracks
        if (tracks.isEmpty()) return
        val playlistId = _uiState.value.playlist?.id?.value?.toLongOrNull()
        if (startTrackId == null) {
            MeloXQueuePlayback.playAll(appContext, tracks, playlistId = playlistId)
        } else {
            MeloXQueuePlayback.playQueue(
                context = appContext,
                tracks = tracks,
                selectedTrackId = startTrackId,
                playlistId = playlistId,
            )
        }
    }

    fun playShuffled() {
        val tracks = _uiState.value.tracks
        if (tracks.isNotEmpty()) {
            MeloXQueuePlayback.playAll(
                context = appContext,
                tracks = tracks,
                shuffle = true,
                playlistId = _uiState.value.playlist?.id?.value?.toLongOrNull(),
            )
        }
    }
}

@Composable
fun MeloXAccountScreen(
    userId: Long,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val appContext = LocalContext.current.applicationContext
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        NavHost(
            navController = navController,
            startDestination = AccountProfileRoute,
            modifier = Modifier.fillMaxSize(),
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None },
        ) {
            composable(AccountProfileRoute) {
                AccountProfileScreen(
                    userId = userId,
                    onBack = onBack,
                    onLogout = {
                        NeteaseSessionStore(appContext).clear()
                        MeloXAccountEvents.notifyChanged()
                        onBack()
                    },
                    onOpenPlaylist = { playlistId ->
                        navController.navigate("playlist/$playlistId")
                    },
                    onOpenLevelDetails = {
                        navController.navigate(AccountLevelDetailsRoute) {
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable(
                route = AccountPlaylistRoute,
                arguments = listOf(navArgument("playlistId") { type = NavType.LongType }),
                enterTransition = { fadeIn(MeloXMotion.enterEffects(180)) },
                popExitTransition = { fadeOut(MeloXMotion.exitEffects(160)) },
            ) { entry ->
                val playlistId = entry.arguments?.getLong("playlistId") ?: 0L
                AccountPlaylistDetailScreen(
                    playlistId = playlistId,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(
                route = AccountLevelDetailsRoute,
                enterTransition = { fadeIn(MeloXMotion.enterEffects(180)) },
                exitTransition = { ExitTransition.None },
                popEnterTransition = { EnterTransition.None },
                popExitTransition = { fadeOut(MeloXMotion.exitEffects(160)) },
            ) {
                AccountLevelDetailsWebScreen(
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}

@Composable
private fun AccountProfileScreen(
    userId: Long,
    onBack: () -> Unit,
    onLogout: () -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onOpenLevelDetails: () -> Unit,
) {
    val viewModel: MeloXAccountViewModel = viewModel(key = "account-profile-$userId")
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val dockClearance = LocalMeloXFloatingDockClearance.current
    val context = androidx.compose.ui.platform.LocalContext.current
    var confirmLogout by remember { mutableStateOf(false) }
    LaunchedEffect(userId) { viewModel.load(userId) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 20.dp,
            top = 12.dp,
            end = 20.dp,
            bottom = 28.dp + dockClearance,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "account-header") {
            AccountHeader(
                title = stringResource(R.string.account_profile_title),
                onBack = onBack,
                onRefresh = state.profile?.let { viewModel::refresh },
            )
        }

        state.profile?.let { profile ->
            item(key = "account-hero") {
                AccountHero(
                    profile = profile,
                    playlistCount = state.playlists.size,
                    onOpenLevelDetails = onOpenLevelDetails,
                )
            }
        }

        if (state.isLoading && state.profile == null) {
            item(key = "account-loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 72.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
        }

        state.error?.let { message ->
            item(key = "account-error") {
                ErrorSurface(
                    message = message,
                    onRetry = state.profile?.let { viewModel::refresh },
                )
            }
        }

        if (state.profile != null) {
            item(key = "rank-header") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.account_listening_rank),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = state.period == MeloXUserPlayRecordPeriod.Week,
                            onClick = {
                                viewModel.selectPeriod(MeloXUserPlayRecordPeriod.Week)
                            },
                            label = { Text(stringResource(R.string.player_rank_week)) },
                        )
                        FilterChip(
                            selected = state.period == MeloXUserPlayRecordPeriod.AllTime,
                            onClick = {
                                viewModel.selectPeriod(MeloXUserPlayRecordPeriod.AllTime)
                            },
                            label = { Text(stringResource(R.string.player_rank_all_time)) },
                        )
                    }
                }
            }

            if (state.isLoading && state.records.isEmpty()) {
                item(key = "rank-loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(26.dp))
                    }
                }
            } else if (state.records.isEmpty()) {
                item(key = "rank-empty") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Text(
                            text = stringResource(R.string.account_rank_empty),
                            modifier = Modifier.padding(20.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                itemsIndexed(
                    items = state.records.take(100),
                    key = { _, record -> "${state.period.name}:${record.song.id}" },
                ) { index, record ->
                    AccountRankRow(
                        index = index,
                        record = record,
                        onClick = {
                            val tracks = state.records.map {
                                MeloXUnifiedFavorites.fromNetease(it.song)
                            }
                            MeloXQueuePlayback.playQueue(
                                context = context,
                                tracks = tracks,
                                selectedTrackId = tracks[index].id,
                            )
                        },
                    )
                }
            }

            item(key = "playlist-header") {
                Text(
                    text = stringResource(R.string.account_playlists_count, state.playlists.size),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            if (state.playlists.isEmpty()) {
                item(key = "playlist-empty") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Text(
                            text = stringResource(R.string.account_playlists_empty),
                            modifier = Modifier.padding(20.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                itemsIndexed(
                    items = state.playlists,
                    key = { _, playlist -> playlist.id },
                ) { _, playlist ->
                    AccountPlaylistRow(
                        playlist = playlist,
                        onClick = { onOpenPlaylist(playlist.id) },
                    )
                }
            }

            item(key = "account-logout") {
                OutlinedButton(
                    onClick = { confirmLogout = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.account_logout))
                }
            }
        }
    }

    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            title = { Text(stringResource(R.string.account_logout_title)) },
            text = { Text(stringResource(R.string.account_logout_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmLogout = false
                        onLogout()
                    },
                ) {
                    Text(stringResource(R.string.account_logout))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmLogout = false }) {
                    Text(stringResource(R.string.settings_cancel))
                }
            },
        )
    }
}

@Composable
private fun AccountHeader(
    title: String,
    onBack: () -> Unit,
    onRefresh: (() -> Unit)?,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.player_back),
            )
        }
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
        )
        if (onRefresh != null) {
            IconButton(onClick = onRefresh) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.account_retry),
                )
            }
        }
    }
}

@Composable
private fun AccountHero(
    profile: MeloXAccountDetail,
    playlistCount: Int,
    onOpenLevelDetails: () -> Unit,
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = androidx.compose.material3.CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (profile.avatarUrl.isNullOrBlank()) {
                Surface(
                    modifier = Modifier.size(104.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        modifier = Modifier.padding(24.dp),
                        tint = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            } else {
                AsyncImage(
                    model = profile.avatarUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(104.dp)
                        .clip(CircleShape),
                )
            }
            Text(
                text = profile.nickname,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            profile.signature?.takeIf(String::isNotBlank)?.let { signature ->
                Text(
                    text = signature,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            TextButton(
                onClick = onOpenLevelDetails,
            ) {
                Text(
                    text = stringResource(
                        R.string.account_level_listens,
                        profile.level,
                        profile.listenSongs,
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = stringResource(R.string.account_level_details),
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                )
            }
            Text(
                text = stringResource(R.string.account_user_id, profile.userId),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.58f),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
            ) {
                AccountMetric(
                    value = profile.follows,
                    label = stringResource(R.string.account_following),
                    modifier = Modifier.weight(1f),
                )
                AccountMetric(
                    value = profile.followers,
                    label = stringResource(R.string.account_followers),
                    modifier = Modifier.weight(1f),
                )
                AccountMetric(
                    value = profile.playlistCount.takeIf { it > 0 } ?: playlistCount,
                    label = stringResource(R.string.account_playlists),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun AccountLevelDetailsWebScreen(onBack: () -> Unit) {
    var webView by remember { mutableStateOf<WebView?>(null) }
    var loading by remember { mutableStateOf(true) }
    var canGoBack by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = canGoBack) {
        webView?.goBack()
    }
    DisposableEffect(Unit) {
        onDispose {
            webView?.stopLoading()
            webView?.destroy()
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = {
                        if (canGoBack) webView?.goBack() else onBack()
                    },
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.player_back),
                    )
                }
                Text(
                    text = stringResource(R.string.account_level_details_title),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                IconButton(onClick = { webView?.reload() }) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.account_retry),
                    )
                }
            }
            if (loading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            Box(modifier = Modifier.weight(1f)) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { context ->
                        WebView(context).apply {
                            webView = this
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.loadsImagesAutomatically = true
                            settings.useWideViewPort = true
                            settings.loadWithOverviewMode = true
                            settings.userAgentString =
                                "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 " +
                                    "(KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
                            CookieManager.getInstance().let { cookies ->
                                cookies.setAcceptCookie(true)
                                cookies.setAcceptThirdPartyCookies(this, true)
                            }
                            seedNeteaseWebCookies(context)
                            webChromeClient = WebChromeClient()
                            webViewClient = object : WebViewClient() {
                                override fun onPageStarted(
                                    view: WebView?,
                                    url: String?,
                                    favicon: android.graphics.Bitmap?,
                                ) {
                                    loading = true
                                    error = null
                                    canGoBack = view?.canGoBack() == true
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    loading = false
                                    canGoBack = view?.canGoBack() == true
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    webError: WebResourceError?,
                                ) {
                                    if (request?.isForMainFrame == true) {
                                        loading = false
                                        error = webError?.description?.toString()
                                            ?: context.getString(R.string.account_level_details_failed)
                                    }
                                }
                            }
                            loadUrl(NeteaseLevelDetailsUrl)
                        }
                    },
                    onRelease = { released ->
                        if (webView === released) webView = null
                        released.stopLoading()
                        released.destroy()
                    },
                )
                error?.let { message ->
                    Surface(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.errorContainer,
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                textAlign = TextAlign.Center,
                            )
                            TextButton(onClick = { webView?.reload() }) {
                                Text(stringResource(R.string.account_retry))
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun seedNeteaseWebCookies(context: Context) {
    val cookieHeader = NeteaseSessionStore.readCookie(context)
    if (cookieHeader.isBlank()) return
    val cookies = NeteaseSessionStore.parseCookie(cookieHeader)
    if (cookies.isEmpty()) return
    val manager = CookieManager.getInstance()
    listOf(
        "https://music.163.com",
        "https://interface.music.163.com",
        "https://y.music.163.com",
    ).forEach { domain ->
        cookies.forEach { (name, value) ->
            manager.setCookie(domain, "$name=$value; Path=/; Secure; SameSite=Lax")
        }
    }
    manager.flush()
}

@Composable
private fun AccountMetric(value: Int, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
        )
    }
}

@Composable
private fun AccountRankRow(
    index: Int,
    record: MeloXUserPlayRecord,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = (index + 1).toString(),
                modifier = Modifier.width(30.dp),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = if (index < 3) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
            AsyncImage(
                model = record.song.artworkUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp)),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
            ) {
                Text(
                    text = record.song.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = record.song.artists,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = stringResource(R.string.player_play_count, record.playCount),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AccountPlaylistRow(playlist: NeteasePlaylistSummary, onClick: () -> Unit) {
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = {
            AsyncImage(
                model = playlist.coverUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(14.dp)),
            )
        },
        headlineContent = {
            Text(
                text = playlist.name,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        supportingContent = {
            Text(
                text = stringResource(R.string.player_track_count, playlist.trackCount),
                maxLines = 1,
            )
        },
    )
}

@Composable
private fun AccountPlaylistDetailScreen(playlistId: Long, onBack: () -> Unit) {
    val viewModel: MeloXAccountPlaylistViewModel =
        viewModel(key = "account-playlist-$playlistId")
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = androidx.compose.ui.platform.LocalContext.current
    val dockClearance = LocalMeloXFloatingDockClearance.current
    LaunchedEffect(playlistId) { viewModel.load(playlistId) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 20.dp,
            top = 12.dp,
            end = 20.dp,
            bottom = 28.dp + dockClearance,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "playlist-header") {
            AccountHeader(
                title = state.playlist?.title ?: stringResource(R.string.account_playlists),
                onBack = onBack,
                onRefresh = null,
            )
        }
        state.playlist?.let { playlist ->
            item(key = "playlist-hero") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsyncImage(
                        model = playlist.artworkUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(112.dp)
                            .clip(MaterialTheme.shapes.extraLarge),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = playlist.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        playlist.creatorName?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        playlist.trackCount?.let {
                            Text(
                                text = stringResource(R.string.player_track_count, it),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            item(key = "playlist-actions") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { viewModel.play() },
                        modifier = Modifier.weight(1f),
                        enabled = state.tracks.isNotEmpty(),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.account_play_all))
                    }
                    FilledTonalButton(
                        onClick = viewModel::playShuffled,
                        modifier = Modifier.weight(1f),
                        enabled = state.tracks.isNotEmpty(),
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.account_play_shuffle))
                    }
                }
            }
        }
        if (state.isLoading) {
            item(key = "playlist-loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
        }
        state.error?.let { message ->
            item(key = "playlist-error") {
                ErrorSurface(
                    message = message,
                    onRetry = { viewModel.load(playlistId, force = true) },
                )
            }
        }
        itemsIndexed(
            items = state.tracks,
            key = { _, track -> track.id.value },
        ) { index, track ->
            ListItem(
                modifier = Modifier.clickable {
                    MeloXQueuePlayback.playQueue(
                        context = context,
                        tracks = state.tracks,
                        selectedTrackId = track.id,
                        playlistId = state.playlist?.id?.value?.toLongOrNull(),
                    )
                },
                leadingContent = {
                    Text(
                        text = (index + 1).toString(),
                        modifier = Modifier.width(26.dp),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                headlineContent = {
                    Text(
                        text = track.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                supportingContent = {
                    Text(
                        text = track.artistText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                trailingContent = {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.account_play_all),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                },
            )
        }
    }
}

@Composable
private fun ErrorSurface(message: String, onRetry: (() -> Unit)?) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.errorContainer,
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = message,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            if (onRetry != null) {
                FilledTonalButton(onClick = onRetry) {
                    Text(stringResource(R.string.account_retry))
                }
            }
        }
    }
}
