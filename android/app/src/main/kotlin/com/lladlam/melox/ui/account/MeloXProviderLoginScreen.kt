package com.lladlam.melox.ui.account

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.lladlam.melox.BuildConfig
import com.lladlam.melox.R
import com.lladlam.melox.core.account.NeteaseSessionStore
import com.lladlam.melox.core.music.model.MusicSource
import com.lladlam.melox.core.music.model.SourceId
import com.lladlam.melox.core.network.MeloXHttpClient
import com.lladlam.melox.core.network.NeteasePhoneAuthClient
import com.lladlam.melox.core.provider.applemusic.AppleMusicSdkBridge
import com.lladlam.melox.core.provider.applemusic.AppleMusicSessionStore
import com.lladlam.melox.core.provider.bilibili.BilibiliProvider
import com.lladlam.melox.core.provider.bilibili.BilibiliSessionStore
import com.lladlam.melox.core.provider.jellyfin.JellyfinApiClient
import com.lladlam.melox.core.provider.jellyfin.JellyfinSessionStore
import com.lladlam.melox.core.provider.kugou.KugouLiteApiClient
import com.lladlam.melox.core.provider.kugou.KugouLoginClient
import com.lladlam.melox.core.provider.kugou.KugouPlatform
import com.lladlam.melox.core.provider.kugou.KugouQrLoginSession
import com.lladlam.melox.core.provider.kugou.KugouQrLoginState
import com.lladlam.melox.core.provider.kugou.KugouSessionStore
import com.lladlam.melox.core.provider.kuwo.KuwoPhoneAuthClient
import com.lladlam.melox.core.provider.kuwo.KuwoSessionStore
import com.lladlam.melox.core.provider.qishui.QishuiApiClient
import com.lladlam.melox.core.provider.qishui.QishuiSessionStore
import com.lladlam.melox.core.provider.qqmusic.QQMusicApiClient
import com.lladlam.melox.core.provider.qqmusic.QQMusicQrLoginClient
import com.lladlam.melox.core.provider.qqmusic.QQMusicQrLoginMethod
import com.lladlam.melox.core.provider.qqmusic.QQMusicQrLoginSession
import com.lladlam.melox.core.provider.qqmusic.QQMusicQrLoginState
import com.lladlam.melox.core.provider.qqmusic.QQMusicSessionStore
import com.lladlam.melox.core.provider.spotify.SpotifyClientConfig
import com.lladlam.melox.core.provider.spotify.SpotifyOAuth
import com.lladlam.melox.core.provider.youtubemusic.YouTubeSession
import com.lladlam.melox.core.provider.youtubemusic.YouTubeSessionStore
import com.lladlam.melox.core.provider.youtubemusic.hasYouTubeAuthCookie
import com.lladlam.melox.core.provider.youtubemusic.isYouTubeMusicPage
import com.lladlam.melox.core.provider.youtubemusic.mergeYouTubeCookies
import com.lladlam.melox.core.provider.youtubemusic.normalizeYouTubeContextToken
import com.metrolist.innertube.YouTube
import java.io.IOException
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private enum class NeteaseLoginMode {
    Phone,
    Qr,
    Web,
}

@Composable
fun MeloXProviderLoginScreen(
    sourceId: SourceId,
    onBack: () -> Unit,
    onLoggedIn: (Long?) -> Unit,
) {
    val source = sourceId.builtIn
    when (source) {
        MusicSource.Netease -> NeteaseLoginScreen(onBack, onLoggedIn)
        MusicSource.QQMusic -> QQMusicLoginScreen(onBack) { onLoggedIn(null) }
        MusicSource.Kugou -> KugouLoginScreen(lite = false, onBack = onBack) { onLoggedIn(null) }
        MusicSource.KugouLite -> KugouLoginScreen(lite = true, onBack = onBack) { onLoggedIn(null) }
        MusicSource.Qishui -> QishuiLoginScreen(onBack) { onLoggedIn(null) }
        MusicSource.Kuwo -> KuwoLoginScreen(onBack) { onLoggedIn(null) }
        MusicSource.Bilibili -> BilibiliLoginScreen(onBack) { onLoggedIn(null) }
        MusicSource.Spotify -> SpotifyLoginScreen(onBack) { onLoggedIn(null) }
        MusicSource.AppleMusic -> AppleMusicLoginScreen(onBack) { onLoggedIn(null) }
        MusicSource.YouTubeMusic -> YouTubeLoginScreen(onBack) { onLoggedIn(null) }
        MusicSource.Jellyfin -> JellyfinLoginScreen(onBack) { onLoggedIn(null) }
        MusicSource.Local -> LocalSourceLoginScreen(onBack)
        null -> PluginSourceLoginScreen(sourceId, onBack)
    }
}

@Composable
private fun ProviderLoginPage(
    title: String,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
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
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(48.dp))
            }
            content()
        }
    }
}

@Composable
private fun LoginForm(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content,
    )
}

@Composable
private fun LoginTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    password: Boolean = false,
    singleLine: Boolean = true,
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        label = { Text(label) },
        singleLine = singleLine,
        shape = MaterialTheme.shapes.extraLarge,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        visualTransformation = if (password) {
            PasswordVisualTransformation()
        } else {
            androidx.compose.ui.text.input.VisualTransformation.None
        },
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
    )
}

@Composable
private fun LoginMessage(message: String?, error: Boolean = false) {
    message ?: return
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = if (error) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        },
    ) {
        Text(
            text = message,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            color = if (error) {
                MaterialTheme.colorScheme.onErrorContainer
            } else {
                MaterialTheme.colorScheme.onSecondaryContainer
            },
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun QrCodeImage(content: String, description: String, modifier: Modifier = Modifier) {
    val bitmap = remember(content) { createQrBitmap(content) }
    Surface(
        modifier = modifier.size(248.dp),
        shape = MaterialTheme.shapes.extraLarge,
        color = Color.White,
    ) {
        Box(
            modifier = Modifier.padding(14.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (bitmap == null) {
                Text(
                    text = description,
                    color = Color.Black,
                    textAlign = TextAlign.Center,
                )
            } else {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = description,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

private fun createQrBitmap(content: String): Bitmap? = runCatching {
    val size = 720
    val matrix = QRCodeWriter().encode(
        content,
        BarcodeFormat.QR_CODE,
        size,
        size,
        mapOf(
            EncodeHintType.MARGIN to 1,
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.CHARACTER_SET to "UTF-8",
        ),
    )
    val pixels = IntArray(size * size)
    for (y in 0 until size) {
        for (x in 0 until size) {
            pixels[y * size + x] = if (matrix[x, y]) {
                android.graphics.Color.BLACK
            } else {
                android.graphics.Color.WHITE
            }
        }
    }
    Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
}.getOrNull()

@Composable
private fun NeteaseLoginScreen(
    onBack: () -> Unit,
    onLoggedIn: (Long?) -> Unit,
) {
    val context = LocalContext.current.applicationContext
    val phoneEnabled = remember {
        com.lladlam.melox.core.remoteconfig.MeloXRemoteConfigPolicy.capabilityEnabled(
            context,
            "netease_phone_login",
        )
    }
    var mode by remember {
        mutableStateOf(if (phoneEnabled) NeteaseLoginMode.Phone else NeteaseLoginMode.Web)
    }
    ProviderLoginPage(
        title = stringResource(R.string.account_login_netease),
        onBack = onBack,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (phoneEnabled) {
                FilterChip(
                    selected = mode == NeteaseLoginMode.Phone,
                    onClick = { mode = NeteaseLoginMode.Phone },
                    label = { Text(stringResource(R.string.account_login_phone)) },
                )
            }
            FilterChip(
                selected = mode == NeteaseLoginMode.Qr,
                onClick = { mode = NeteaseLoginMode.Qr },
                label = { Text(stringResource(R.string.account_login_qr)) },
            )
            FilterChip(
                selected = mode == NeteaseLoginMode.Web,
                onClick = { mode = NeteaseLoginMode.Web },
                label = { Text(stringResource(R.string.account_login_web)) },
            )
        }
        when (mode) {
            NeteaseLoginMode.Phone -> NeteasePhoneLogin(onLoggedIn)
            NeteaseLoginMode.Qr -> NeteaseQrLogin(onLoggedIn, onUseWeb = {
                mode = NeteaseLoginMode.Web
            })
            NeteaseLoginMode.Web -> NeteaseWebLogin(onLoggedIn)
        }
    }
}

@Composable
private fun NeteasePhoneLogin(onLoggedIn: (Long?) -> Unit) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val client = remember { NeteasePhoneAuthClient() }
    val session = remember { NeteaseSessionStore(context) }
    var countryCode by remember { mutableStateOf("86") }
    var phone by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var submitting by remember { mutableStateOf(false) }
    var countdown by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val currentOnLoggedIn by rememberUpdatedState(onLoggedIn)

    LaunchedEffect(countdown) {
        if (countdown > 0) {
            delay(1_000)
            countdown -= 1
        }
    }

    LoginForm {
        Text(
            text = stringResource(R.string.account_netease_phone_desc),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LoginTextField(
                value = countryCode,
                onValueChange = { countryCode = it.filter(Char::isDigit).take(4) },
                label = stringResource(R.string.account_country_code),
                modifier = Modifier.width(104.dp),
                keyboardType = KeyboardType.Number,
            )
            LoginTextField(
                value = phone,
                onValueChange = { phone = it.filter(Char::isDigit).take(20) },
                label = stringResource(R.string.account_phone_number),
                modifier = Modifier.weight(1f),
                keyboardType = KeyboardType.Phone,
            )
        }
        LoginTextField(
            value = code,
            onValueChange = { code = it.filter(Char::isDigit).take(8) },
            label = stringResource(R.string.account_verification_code),
            modifier = Modifier.fillMaxWidth(),
            keyboardType = KeyboardType.NumberPassword,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = {
                    if (sending || phone.isBlank()) return@OutlinedButton
                    sending = true
                    message = null
                    error = null
                    scope.launch {
                        runCatching { client.sendCode(countryCode, phone) }
                            .onSuccess {
                                countdown = 60
                                message = context.getString(R.string.account_code_sent)
                            }
                            .onFailure {
                                error = it.message ?: context.getString(R.string.account_code_failed)
                            }
                        sending = false
                    }
                },
                modifier = Modifier.weight(1f),
                enabled = !sending && phone.isNotBlank() && countdown == 0,
            ) {
                Text(
                    if (countdown > 0) {
                        stringResource(R.string.account_code_retry_after, countdown)
                    } else {
                        stringResource(R.string.account_send_code)
                    },
                )
            }
            Button(
                onClick = {
                    if (submitting || code.isBlank()) return@Button
                    submitting = true
                    message = null
                    error = null
                    scope.launch {
                        runCatching {
                            val cookie = client.login(countryCode, phone, code)
                            session.acceptAuthenticatedCookie(cookie).getOrThrow()
                        }.onSuccess { profile ->
                            MeloXAccountEvents.notifyChanged()
                            message = context.getString(R.string.account_login_success)
                            currentOnLoggedIn(profile.userId)
                        }.onFailure {
                            error = it.message ?: context.getString(R.string.account_login_failed)
                        }
                        submitting = false
                    }
                },
                modifier = Modifier.weight(1f),
                enabled = !submitting && phone.isNotBlank() && code.isNotBlank(),
            ) {
                if (submitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text(stringResource(R.string.account_sign_in))
                }
            }
        }
        LoginMessage(message)
        LoginMessage(error, error = true)
        Text(
            text = stringResource(R.string.account_credentials_local),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

private data class NeteaseQrSnapshot(
    val unikey: String,
    val code: Int,
    val stage: String,
    val error: String,
)

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun NeteaseQrLogin(
    onLoggedIn: (Long?) -> Unit,
    onUseWeb: () -> Unit,
) {
    val context = LocalContext.current.applicationContext
    val session = remember { NeteaseSessionStore(context) }
    val scope = rememberCoroutineScope()
    val currentOnLoggedIn by rememberUpdatedState(onLoggedIn)
    var snapshot by remember { mutableStateOf<NeteaseQrSnapshot?>(null) }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var verifying by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var reloadToken by remember { mutableIntStateOf(0) }
    val qrContent = snapshot?.unikey
        ?.takeIf(String::isNotBlank)
        ?.let { NeteaseQrBridge.QR_CONTENT_PREFIX + it }

    LaunchedEffect(snapshot?.code) {
        if (snapshot?.code != 803 || verifying) return@LaunchedEffect
        verifying = true
        runCatching {
            CookieManager.getInstance().flush()
            val cookie = collectNeteaseCookieHeader()
            check(NeteaseSessionStore.containsMusicU(cookie)) {
                context.getString(R.string.account_login_verify_failed)
            }
            session.acceptAuthenticatedCookie(cookie).getOrThrow()
        }.onSuccess { profile ->
            MeloXAccountEvents.notifyChanged()
            currentOnLoggedIn(profile.userId)
        }.onFailure {
            error = it.message ?: context.getString(R.string.account_login_failed)
        }
        verifying = false
    }

    LoginForm {
        if (qrContent == null) {
            Box(
                modifier = Modifier.size(248.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        } else {
            QrCodeImage(
                content = qrContent,
                description = stringResource(R.string.account_netease_qr),
            )
        }
        Text(
            text = when (snapshot?.code) {
                800 -> stringResource(R.string.account_qr_expired)
                803 -> stringResource(R.string.account_qr_confirmed)
                else -> stringResource(R.string.account_netease_qr_waiting)
            },
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        snapshot?.error?.takeIf(String::isNotBlank)?.let {
            LoginMessage(it, error = true)
        }
        LoginMessage(error, error = true)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilledTonalButton(
                onClick = {
                    snapshot = null
                    error = null
                    webView?.reload()
                    reloadToken += 1
                },
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.account_refresh_qr))
            }
            TextButton(onClick = onUseWeb) {
                Text(stringResource(R.string.account_use_web_login))
            }
        }
        if (verifying) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                Text(stringResource(R.string.account_verifying_login))
            }
        }
    }

    AndroidView(
        modifier = Modifier
            .size(1.dp)
            .graphicsLayer { alpha = 0f },
        factory = { viewContext ->
            WebView(viewContext).apply {
                webView = this
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.databaseEnabled = true
                settings.userAgentString =
                    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) " +
                        "AppleWebKit/537.36 (KHTML, like Gecko) " +
                        "Chrome/124.0.0.0 Safari/537.36"
                CookieManager.getInstance().let { cookies ->
                    cookies.setAcceptCookie(true)
                    cookies.setAcceptThirdPartyCookies(this, true)
                }
                webChromeClient = object : WebChromeClient() {
                    override fun onReceivedTitle(view: WebView?, title: String?) {
                        val payload = title
                            ?.takeIf { it.startsWith(NeteaseQrBridge.REPORT_PREFIX) }
                            ?.removePrefix(NeteaseQrBridge.REPORT_PREFIX)
                            ?: return
                        runCatching { JSONObject(payload) }.getOrNull()?.let { json ->
                            snapshot = NeteaseQrSnapshot(
                                unikey = json.optString("unikey"),
                                code = json.optInt("code"),
                                stage = json.optString("stage"),
                                error = json.optString("error"),
                            )
                        }
                    }
                }
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        view?.evaluateJavascript(NeteaseQrBridge.BOOTSTRAP_JS, null)
                    }
                }
                loadUrl(NeteaseQrBridge.PAGE_URL)
            }
        },
        onRelease = { view ->
            if (webView === view) webView = null
            view.stopLoading()
            view.destroy()
        },
    )
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun NeteaseWebLogin(onLoggedIn: (Long?) -> Unit) {
    val context = LocalContext.current.applicationContext
    val session = remember { NeteaseSessionStore(context) }
    val currentOnLoggedIn by rememberUpdatedState(onLoggedIn)
    var webView by remember { mutableStateOf<WebView?>(null) }
    var loading by remember { mutableStateOf(true) }
    var verifying by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var handledCookie by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(webView) {
        val view = webView ?: return@LaunchedEffect
        while (isActive) {
            CookieManager.getInstance().flush()
            val cookie = collectNeteaseCookieHeader()
            if (
                cookie.isNotBlank() &&
                cookie != handledCookie &&
                NeteaseSessionStore.containsMusicU(cookie) &&
                !verifying
            ) {
                handledCookie = cookie
                verifying = true
                runCatching {
                    session.acceptAuthenticatedCookie(cookie).getOrThrow()
                }.onSuccess { profile ->
                    MeloXAccountEvents.notifyChanged()
                    currentOnLoggedIn(profile.userId)
                }.onFailure {
                    error = it.message ?: context.getString(R.string.account_login_failed)
                    handledCookie = null
                }
                verifying = false
            }
            delay(500)
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            webView?.stopLoading()
            webView?.destroy()
        }
    }

    Column(Modifier.fillMaxSize()) {
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        Box(Modifier.weight(1f)) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { viewContext ->
                    WebView(viewContext).apply {
                        webView = this
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.databaseEnabled = true
                        settings.useWideViewPort = true
                        settings.loadWithOverviewMode = true
                        settings.userAgentString =
                            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 " +
                                "(KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
                        CookieManager.getInstance().let { cookies ->
                            cookies.setAcceptCookie(true)
                            cookies.setAcceptThirdPartyCookies(this, true)
                        }
                        webChromeClient = WebChromeClient()
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                loading = false
                            }
                        }
                        loadUrl(NeteaseQrBridge.PAGE_URL)
                    }
                },
            )
            if (verifying) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.48f),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator()
                            Text(
                                text = stringResource(R.string.account_verifying_login),
                                color = Color.White,
                            )
                        }
                    }
                }
            }
            error?.let {
                Text(
                    text = it,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

private fun collectNeteaseCookieHeader(): String {
    val manager = CookieManager.getInstance()
    val values = linkedMapOf<String, String>()
    listOf(
        "https://music.163.com/",
        "https://interface.music.163.com/",
    ).forEach { url ->
        manager.getCookie(url)?.split(';')?.forEach { item ->
            val parts = item.trim().split('=', limit = 2)
            if (parts.size == 2 && parts[0].isNotBlank()) {
                values[parts[0].trim()] = parts[1].trim()
            }
        }
    }
    return values.toSortedMap().entries.joinToString("; ") { "${it.key}=${it.value}" }
}

@Composable
private fun QQMusicLoginScreen(
    onBack: () -> Unit,
    onLoggedIn: () -> Unit,
) {
    val context = LocalContext.current.applicationContext
    val client = remember { QQMusicQrLoginClient() }
    val currentOnLoggedIn by rememberUpdatedState(onLoggedIn)
    var method by remember { mutableStateOf(QQMusicQrLoginMethod.QQ) }
    var session by remember { mutableStateOf<QQMusicQrLoginSession?>(null) }
    var status by remember { mutableStateOf(context.getString(R.string.account_qr_loading, "QQ")) }
    var error by remember { mutableStateOf<String?>(null) }
    var refreshToken by remember { mutableIntStateOf(0) }

    LaunchedEffect(method, refreshToken) {
        session = null
        error = null
        status = context.getString(R.string.account_qr_loading, method.label)
        try {
            val created = client.createSession(method)
            session = created
            status = context.getString(R.string.account_qr_waiting, method.label)
            while (isActive) {
                delay(1_100)
                when (val result = client.checkSession(created)) {
                    QQMusicQrLoginState.Waiting ->
                        status = context.getString(R.string.account_qr_waiting, method.label)
                    QQMusicQrLoginState.Scanned ->
                        status = context.getString(R.string.account_qr_scanned, method.label)
                    QQMusicQrLoginState.Expired -> {
                        status = context.getString(R.string.account_qr_expired)
                        return@LaunchedEffect
                    }
                    QQMusicQrLoginState.Rejected -> {
                        status = context.getString(R.string.account_auth_cancelled)
                        return@LaunchedEffect
                    }
                    is QQMusicQrLoginState.Authorized -> {
                        status = context.getString(R.string.account_verifying_login)
                        val parsed = QQMusicSessionStore.parse(result.cookie)
                        withContext(Dispatchers.IO) {
                            QQMusicApiClient(sessionProvider = { parsed }).accountProfile(parsed)
                        }
                        QQMusicSessionStore.write(context, result.cookie)
                        currentOnLoggedIn()
                        return@LaunchedEffect
                    }
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Throwable) {
            error = failure.message ?: context.getString(R.string.account_login_failed)
        }
    }

    ProviderLoginPage(
        title = stringResource(R.string.account_login_qq),
        onBack = onBack,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            QQMusicQrLoginMethod.entries.forEach { item ->
                FilterChip(
                    selected = method == item,
                    onClick = { method = item },
                    label = { Text(item.label) },
                )
            }
        }
        LoginForm {
            session?.let {
                val bitmap = remember(it) {
                    BitmapFactory.decodeByteArray(it.imageBytes, 0, it.imageBytes.size)
                }
                if (bitmap != null) {
                    Surface(
                        modifier = Modifier.size(248.dp),
                        shape = MaterialTheme.shapes.extraLarge,
                        color = Color.White,
                    ) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = stringResource(R.string.account_login_qr),
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            } ?: Box(
                modifier = Modifier.size(248.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
            Text(
                text = status,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            LoginMessage(error, error = true)
            FilledTonalButton(onClick = { refreshToken += 1 }) {
                Icon(Icons.Rounded.Refresh, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.account_refresh_qr))
            }
            Text(
                text = stringResource(R.string.account_credentials_local),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private val QQMusicQrLoginMethod.label: String
    get() = if (this == QQMusicQrLoginMethod.QQ) "QQ" else "微信"

@Composable
private fun KugouLoginScreen(
    lite: Boolean,
    onBack: () -> Unit,
    onLoggedIn: () -> Unit,
) {
    val context = LocalContext.current.applicationContext
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val currentOnLoggedIn by rememberUpdatedState(onLoggedIn)
    val client = remember(lite) {
        KugouLoginClient(
            sessionProvider = {
                if (lite) KugouSessionStore.readLite(context) else KugouSessionStore.read(context)
            },
            platform = if (lite) KugouPlatform.Lite else KugouPlatform.Standard,
        )
    }
    var resumed by remember {
        mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    var session by remember { mutableStateOf<KugouQrLoginSession?>(null) }
    var status by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var refreshToken by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, _ ->
            resumed = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(refreshToken, resumed) {
        if (!resumed) return@LaunchedEffect
        session = null
        error = null
        status = context.getString(R.string.account_qr_loading, if (lite) "酷狗概念版" else "酷狗音乐")
        try {
            val created = client.createQrSession()
            session = created
            status = context.getString(R.string.account_qr_waiting, if (lite) "酷狗概念版" else "酷狗音乐")
            while (isActive) {
                delay(1_500)
                when (val state = client.checkQrSession(created.key)) {
                    KugouQrLoginState.Waiting ->
                        status = context.getString(R.string.account_qr_waiting, if (lite) "酷狗概念版" else "酷狗音乐")
                    KugouQrLoginState.Scanned ->
                        status = context.getString(R.string.account_qr_scanned, if (lite) "酷狗概念版" else "酷狗音乐")
                    KugouQrLoginState.Expired -> {
                        status = context.getString(R.string.account_qr_expired)
                        return@LaunchedEffect
                    }
                    is KugouQrLoginState.Authorized -> {
                        if (lite) {
                            KugouSessionStore.updateLiteLogin(
                                context = context,
                                token = state.token,
                                userId = state.userId,
                                vipToken = state.vipToken,
                                vipType = state.vipType,
                            )
                            runCatching {
                                KugouLiteApiClient(
                                    sessionProvider = { KugouSessionStore.readLite(context) },
                                    persistAuth = { auth ->
                                        KugouSessionStore.updateLiteEntitlements(context, auth = auth)
                                    },
                                    persistVip = { vip ->
                                        KugouSessionStore.updateLiteEntitlements(
                                            context = context,
                                            vipType = vip.vipType,
                                            vipExpiresAtEpochSeconds = vip.expiresAtEpochSeconds,
                                            superVip = vip.superVip,
                                            vipActive = vip.isVip,
                                            freeListenEligible = vip.freeListen,
                                        )
                                    },
                                ).vipStatus(force = true)
                            }
                        } else {
                            KugouSessionStore.updateLogin(
                                context = context,
                                token = state.token,
                                userId = state.userId,
                                vipToken = state.vipToken,
                                vipType = state.vipType,
                            )
                        }
                        currentOnLoggedIn()
                        return@LaunchedEffect
                    }
                    is KugouQrLoginState.Unknown -> status = "登录状态：${state.status}"
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Throwable) {
            error = failure.message ?: context.getString(R.string.account_login_failed)
        }
    }

    ProviderLoginPage(
        title = if (lite) "酷狗概念版登录" else stringResource(R.string.account_login_kugou),
        onBack = onBack,
    ) {
        LoginForm {
            session?.let {
                QrCodeImage(
                    content = it.qrContentUrl,
                    description = stringResource(R.string.account_login_qr),
                )
            } ?: Box(
                modifier = Modifier.size(248.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
            Text(
                text = status,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            LoginMessage(error, error = true)
            FilledTonalButton(onClick = { refreshToken += 1 }) {
                Icon(Icons.Rounded.Refresh, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.account_refresh_qr))
            }
        }
    }
}

@Composable
private fun QishuiLoginScreen(
    onBack: () -> Unit,
    onLoggedIn: () -> Unit,
) {
    val context = LocalContext.current.applicationContext
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val currentOnLoggedIn by rememberUpdatedState(onLoggedIn)
    val api = remember {
        QishuiApiClient({ QishuiSessionStore.read(context) })
    }
    var resumed by remember {
        mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    var refreshToken by remember { mutableIntStateOf(0) }
    var qr by remember { mutableStateOf<QishuiApiClient.Qr?>(null) }
    var status by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, _ ->
            resumed = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(refreshToken, resumed) {
        if (!resumed) return@LaunchedEffect
        qr = null
        error = null
        status = context.getString(R.string.account_qr_loading, "汽水音乐")
        try {
            val created = api.createQr()
            qr = created
            status = context.getString(R.string.account_qr_waiting, "汽水音乐")
            repeat(100) {
                delay(2_000)
                val state = api.pollQr(created.token)
                if (state.sessionId.isNotBlank()) {
                    val temporary = QishuiSessionStore.read(context).copy(
                        sessionId = state.sessionId,
                        cookie = state.cookie,
                    )
                    val profile = QishuiApiClient({ temporary }).profile()
                        ?: error("汽水音乐没有返回账号信息")
                    QishuiSessionStore.save(
                        context,
                        state.sessionId,
                        state.cookie,
                        profile.id,
                        profile.displayName,
                    )
                    currentOnLoggedIn()
                    return@LaunchedEffect
                }
                when (state.status.lowercase()) {
                    "expired", "cancelled", "canceled", "refused" -> {
                        status = context.getString(R.string.account_qr_expired)
                        return@LaunchedEffect
                    }
                    "scanned", "scaned" ->
                        status = context.getString(R.string.account_qr_scanned, "汽水音乐")
                    "confirmed" ->
                        status = context.getString(R.string.account_qr_confirmed)
                }
            }
            status = context.getString(R.string.account_qr_timeout)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Throwable) {
            error = failure.message ?: context.getString(R.string.account_login_failed)
        }
    }

    ProviderLoginPage(
        title = "汽水音乐登录",
        onBack = onBack,
    ) {
        LoginForm {
            val qrValue = remember(qr) {
                qr?.let { value ->
                    when {
                        value.image.startsWith("data:image/") -> null
                        value.link.isNotBlank() -> value.link
                        else -> value.image.takeIf(String::isNotBlank)
                    }
                }
            }
            if (qrValue != null) {
                QrCodeImage(qrValue, stringResource(R.string.account_login_qr))
            } else {
                qr?.image
                    ?.takeIf { it.startsWith("data:image/") }
                    ?.let { encoded ->
                        val bitmap = remember(encoded) {
                            val bytes = Base64.decode(encoded.substringAfter(','), Base64.DEFAULT)
                            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        }
                        if (bitmap != null) {
                            Surface(
                                modifier = Modifier.size(248.dp),
                                shape = MaterialTheme.shapes.extraLarge,
                                color = Color.White,
                            ) {
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = stringResource(R.string.account_login_qr),
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }
                    }
                    ?: Box(
                        modifier = Modifier.size(248.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
            }
            Text(
                text = status,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            LoginMessage(error, error = true)
            FilledTonalButton(onClick = { refreshToken += 1 }) {
                Icon(Icons.Rounded.Refresh, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.account_refresh_qr))
            }
        }
    }
}

@Composable
private fun KuwoLoginScreen(
    onBack: () -> Unit,
    onLoggedIn: () -> Unit,
) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val client = remember { KuwoPhoneAuthClient() }
    val currentOnLoggedIn by rememberUpdatedState(onLoggedIn)
    var phone by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var submitting by remember { mutableStateOf(false) }
    var countdown by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(countdown) {
        if (countdown > 0) {
            delay(1_000)
            countdown -= 1
        }
    }
    ProviderLoginPage(
        title = stringResource(R.string.account_login_kuwo),
        onBack = onBack,
    ) {
        LoginForm {
            Text(
                text = stringResource(R.string.account_kuwo_phone_desc),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            LoginTextField(
                value = phone,
                onValueChange = { phone = it.filter(Char::isDigit).take(15) },
                label = stringResource(R.string.account_phone_number),
                modifier = Modifier.fillMaxWidth(),
                keyboardType = KeyboardType.Phone,
            )
            LoginTextField(
                value = code,
                onValueChange = { code = it.filter(Char::isDigit).take(8) },
                label = stringResource(R.string.account_verification_code),
                modifier = Modifier.fillMaxWidth(),
                keyboardType = KeyboardType.NumberPassword,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        sending = true
                        error = null
                        scope.launch {
                            runCatching { client.sendCode(phone) }
                                .onSuccess {
                                    countdown = 60
                                    message = context.getString(R.string.account_code_sent)
                                }
                                .onFailure {
                                    error = it.message
                                        ?: context.getString(R.string.account_code_failed)
                                }
                            sending = false
                        }
                    },
                    modifier = Modifier.weight(1f),
                    enabled = phone.isNotBlank() && countdown == 0 && !sending,
                ) {
                    Text(
                        if (countdown > 0) {
                            stringResource(R.string.account_code_retry_after, countdown)
                        } else {
                            stringResource(R.string.account_send_code)
                        },
                    )
                }
                Button(
                    onClick = {
                        submitting = true
                        error = null
                        scope.launch {
                            runCatching {
                                val session = client.login(phone, code)
                                KuwoSessionStore.write(context, session)
                            }.onSuccess {
                                currentOnLoggedIn()
                            }.onFailure {
                                error = it.message
                                    ?: context.getString(R.string.account_login_failed)
                            }
                            submitting = false
                        }
                    },
                    modifier = Modifier.weight(1f),
                    enabled = phone.isNotBlank() && code.isNotBlank() && !submitting,
                ) {
                    Text(stringResource(R.string.account_sign_in))
                }
            }
            LoginMessage(message)
            LoginMessage(error, error = true)
        }
    }
}

@Composable
private fun BilibiliLoginScreen(
    onBack: () -> Unit,
    onLoggedIn: () -> Unit,
) {
    val context = LocalContext.current.applicationContext
    val currentOnLoggedIn by rememberUpdatedState(onLoggedIn)
    var loading by remember { mutableStateOf(true) }
    var webView by remember { mutableStateOf<WebView?>(null) }
    LaunchedEffect(webView) {
        val view = webView ?: return@LaunchedEffect
        while (isActive) {
            CookieManager.getInstance().flush()
            val cookie = collectCookies(
                "https://www.bilibili.com/",
                "https://passport.bilibili.com/",
                "https://api.bilibili.com/",
            )
            if (BilibiliSessionStore.hasRequiredCookies(cookie)) {
                BilibiliSessionStore.write(context, cookie)
                currentOnLoggedIn()
                return@LaunchedEffect
            }
            delay(600)
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            webView?.stopLoading()
            webView?.destroy()
        }
    }
    ProviderLoginPage(
        title = stringResource(R.string.account_login_bilibili),
        onBack = onBack,
    ) {
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        WebLoginView(
            url = "https://passport.bilibili.com/login",
            userAgent = BilibiliProvider.UserAgent,
            onCreated = { webView = it },
            onFinished = { loading = false },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun SpotifyLoginScreen(
    onBack: () -> Unit,
    onLoggedIn: () -> Unit,
) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val currentOnLoggedIn by rememberUpdatedState(onLoggedIn)
    var clientId by remember { mutableStateOf(SpotifyClientConfig.read(context)) }
    var configured by remember { mutableStateOf(SpotifyClientConfig.isConfigured(context)) }
    var authorizing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    ProviderLoginPage(
        title = stringResource(R.string.account_login_spotify),
        onBack = onBack,
    ) {
        LoginForm {
            Text(
                text = stringResource(R.string.account_spotify_hint),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (!configured) {
                LoginTextField(
                    value = clientId,
                    onValueChange = { clientId = it.trim() },
                    label = stringResource(R.string.account_spotify_client_placeholder),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedButton(
                    onClick = {
                        SpotifyClientConfig.write(context, clientId)
                        configured = clientId.isNotBlank()
                    },
                    enabled = clientId.isNotBlank(),
                ) {
                    Text(stringResource(R.string.account_save_client_id))
                }
            }
            Button(
                onClick = {
                    if (authorizing) return@Button
                    authorizing = true
                    error = null
                    scope.launch {
                        runCatching {
                            SpotifyOAuth(
                                context,
                                SpotifyClientConfig.effective(context),
                                MeloXHttpClient.shared,
                            ).authorize(context.getString(R.string.account_spotify_return))
                        }.onSuccess {
                            currentOnLoggedIn()
                        }.onFailure {
                            error = it.message
                                ?: context.getString(R.string.account_spotify_auth_failed)
                        }
                        authorizing = false
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = configured && !authorizing,
            ) {
                Text(
                    if (authorizing) {
                        stringResource(R.string.account_spotify_waiting)
                    } else {
                        stringResource(R.string.account_spotify_browser)
                    },
                )
            }
            LoginMessage(error, error = true)
        }
    }
}

@Composable
private fun AppleMusicLoginScreen(
    onBack: () -> Unit,
    onLoggedIn: () -> Unit,
) {
    val activityContext = LocalContext.current
    val context = activityContext.applicationContext
    val initial = remember { AppleMusicSessionStore.read(context) }
    val currentOnLoggedIn by rememberUpdatedState(onLoggedIn)
    var developerToken by remember { mutableStateOf(initial.developerToken) }
    var musicUserToken by remember { mutableStateOf(initial.musicUserToken) }
    var storefront by remember { mutableStateOf(initial.storefront) }
    var error by remember { mutableStateOf<String?>(null) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val token = AppleMusicSdkBridge.extractMusicUserToken(result.data)
        if (token.isNullOrBlank()) {
            error = activityContext.getString(R.string.account_apple_no_token)
        } else {
            AppleMusicSessionStore.write(context, developerToken, token, storefront)
            currentOnLoggedIn()
        }
    }
    ProviderLoginPage(
        title = stringResource(R.string.account_configure_apple),
        onBack = onBack,
    ) {
        LoginForm {
            Text(
                text = stringResource(R.string.account_apple_hint),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LoginTextField(
                value = developerToken,
                onValueChange = { developerToken = it.trim() },
                label = "Developer Token",
                modifier = Modifier.fillMaxWidth(),
            )
            LoginTextField(
                value = musicUserToken,
                onValueChange = { musicUserToken = it.trim() },
                label = stringResource(R.string.account_music_user_token),
                modifier = Modifier.fillMaxWidth(),
            )
            LoginTextField(
                value = storefront,
                onValueChange = { storefront = it.filter(Char::isLetter).take(8) },
                label = stringResource(R.string.account_storefront),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    val intent = developerToken
                        .takeIf(String::isNotBlank)
                        ?.let { AppleMusicSdkBridge.createAuthenticationIntent(context, it) }
                    if (intent == null) {
                        error = if (developerToken.isBlank()) {
                            activityContext.getString(R.string.account_developer_token_required)
                        } else {
                            activityContext.getString(R.string.account_apple_sdk_missing)
                        }
                    } else {
                        launcher.launch(intent)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.account_apple_sign_in))
            }
            OutlinedButton(
                onClick = {
                    if (developerToken.isBlank()) {
                        error = activityContext.getString(
                            R.string.account_developer_token_required,
                        )
                    } else {
                        AppleMusicSessionStore.write(
                            context,
                            developerToken,
                            musicUserToken,
                            storefront,
                        )
                        currentOnLoggedIn()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.account_save_api_only))
            }
            LoginMessage(error, error = true)
        }
    }
}

@Composable
private fun JellyfinLoginScreen(
    onBack: () -> Unit,
    onLoggedIn: () -> Unit,
) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val currentOnLoggedIn by rememberUpdatedState(onLoggedIn)
    val initial = remember { JellyfinSessionStore.read(context) }
    var serverUrl by remember { mutableStateOf(initial.serverUrl) }
    var username by remember { mutableStateOf(initial.userName) }
    var password by remember { mutableStateOf("") }
    var trustHttp by remember { mutableStateOf(initial.trustUserServer) }
    var submitting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    ProviderLoginPage(
        title = "Jellyfin 登录",
        onBack = onBack,
    ) {
        LoginForm {
            LoginTextField(
                value = serverUrl,
                onValueChange = { serverUrl = it.trim() },
                label = stringResource(R.string.account_jellyfin_server),
                modifier = Modifier.fillMaxWidth(),
                keyboardType = KeyboardType.Uri,
            )
            LoginTextField(
                value = username,
                onValueChange = { username = it },
                label = stringResource(R.string.account_jellyfin_username),
                modifier = Modifier.fillMaxWidth(),
            )
            LoginTextField(
                value = password,
                onValueChange = { password = it },
                label = stringResource(R.string.account_jellyfin_password),
                modifier = Modifier.fillMaxWidth(),
                password = true,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.account_jellyfin_trust_http),
                    modifier = Modifier.weight(1f),
                )
                Switch(checked = trustHttp, onCheckedChange = { trustHttp = it })
            }
            Button(
                onClick = {
                    submitting = true
                    error = null
                    scope.launch {
                        runCatching {
                            withContext(Dispatchers.IO) {
                                JellyfinApiClient(
                                    MeloXHttpClient.shared,
                                    trustUserServer = trustHttp,
                                ).authenticate(serverUrl, username, password)
                            }
                        }.onSuccess { session ->
                            JellyfinSessionStore.write(context, session)
                            currentOnLoggedIn()
                        }.onFailure {
                            error = it.message ?: context.getString(R.string.account_login_failed)
                        }
                        submitting = false
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = serverUrl.isNotBlank() && username.isNotBlank() && !submitting,
            ) {
                Text(stringResource(R.string.account_sign_in))
            }
            LoginMessage(error, error = true)
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun YouTubeLoginScreen(
    onBack: () -> Unit,
    onLoggedIn: () -> Unit,
) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val currentOnLoggedIn by rememberUpdatedState(onLoggedIn)
    var completing by remember { mutableStateOf(false) }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var loginError by remember { mutableStateOf<String?>(null) }

    fun complete(abandonIfMissing: Boolean) {
        if (completing) return
        val view = webView
        if (view == null || !isYouTubeMusicPage(runCatching { view.url }.getOrNull())) {
            if (abandonIfMissing) onBack()
            return
        }
        completing = true
        scope.launch {
            try {
                val pair = suspendCancellableCoroutine<Triple<String, String, String>?> { cont ->
                    view.evaluateJavascript(YOUTUBE_CONFIG_SCRIPT) { value ->
                        if (cont.isActive) cont.resume(decodeYouTubeConfig(value))
                    }
                }
                if (!isYouTubeMusicPage(runCatching { view.url }.getOrNull())) {
                    return@launch
                }
                val cookie = youtubeSessionCookie()
                if (!hasYouTubeAuthCookie(cookie)) {
                    if (abandonIfMissing) onBack()
                    return@launch
                }
                val visitorData = normalizeYouTubeContextToken(pair?.first)
                val dataSyncId = normalizeYouTubeContextToken(pair?.second).substringBefore("||")
                val authUser = pair?.third
                    ?.takeIf { it.isNotEmpty() && it.all(Char::isDigit) }
                    ?: "0"
                YouTube.cookie = cookie
                YouTube.visitorData = visitorData.takeIf(String::isNotBlank)
                YouTube.dataSyncId = dataSyncId.takeIf(String::isNotBlank)
                YouTube.pageId = null
                YouTube.authUser = authUser
                val name = YouTube.accountInfo().getOrThrow().name
                view.stopLoading()
                view.clearHistory()
                YouTubeSessionStore.write(
                    context,
                    YouTubeSession(
                        cookie = cookie,
                        visitorData = visitorData,
                        dataSyncId = dataSyncId,
                        accountName = name,
                        authUser = authUser,
                    ),
                )
                currentOnLoggedIn()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Throwable) {
                loginError = context.getString(
                    R.string.youtube_login_validation_failed,
                    failure.message.orEmpty().take(500),
                )
                YouTubeSessionStore.apply(context, force = true)
            } finally {
                completing = false
            }
        }
    }

    LaunchedEffect(webView) {
        val view = webView ?: return@LaunchedEffect
        while (isActive) {
            val currentUrl = runCatching { view.url }.getOrNull()
            if (
                !completing &&
                loginError == null &&
                isYouTubeMusicPage(currentUrl) &&
                hasYouTubeAuthCookie(youtubeSessionCookie())
            ) {
                complete(abandonIfMissing = false)
            }
            delay(600)
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            webView?.stopLoading()
            webView?.loadUrl("about:blank")
            webView?.destroy()
        }
    }

    ProviderLoginPage(
        title = stringResource(R.string.account_login_youtube),
        onBack = {
            val view = webView
            if (runCatching { view?.canGoBack() == true }.getOrDefault(false)) {
                view?.goBack()
            } else {
                complete(abandonIfMissing = true)
            }
        },
    ) {
        loginError?.let {
            Text(
                text = it,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                color = MaterialTheme.colorScheme.error,
            )
            OutlinedButton(
                onClick = { webView?.reload() },
                modifier = Modifier.padding(horizontal = 16.dp),
            ) {
                Text(stringResource(R.string.youtube_login_retry))
            }
        }
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            factory = { viewContext ->
                if (BuildConfig.DEBUG) WebView.setWebContentsDebuggingEnabled(true)
                WebView(viewContext).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.loadsImagesAutomatically = true
                    settings.useWideViewPort = true
                    settings.loadWithOverviewMode = true
                    CookieManager.getInstance().let { cookies ->
                        cookies.setAcceptCookie(true)
                        cookies.setAcceptThirdPartyCookies(this, true)
                    }
                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(
                            view: WebView,
                            url: String?,
                            favicon: android.graphics.Bitmap?,
                        ) {
                            loginError = null
                        }

                        override fun onPageFinished(view: WebView, url: String?) {
                            if (isYouTubeMusicPage(url)) {
                                loginError = null
                                complete(abandonIfMissing = false)
                            }
                        }

                        override fun onReceivedError(
                            view: WebView,
                            request: WebResourceRequest,
                            error: WebResourceError,
                        ) {
                            if (request.isForMainFrame) {
                                loginError = view.context.getString(
                                    R.string.youtube_login_network_error,
                                    error.errorCode,
                                    error.description?.toString().orEmpty(),
                                )
                            }
                        }

                        override fun onReceivedHttpError(
                            view: WebView,
                            request: WebResourceRequest,
                            errorResponse: WebResourceResponse,
                        ) {
                            if (request.isForMainFrame && errorResponse.statusCode >= 400) {
                                loginError = view.context.getString(
                                    R.string.youtube_login_http_error,
                                    errorResponse.statusCode,
                                )
                            }
                        }
                    }
                    webView = this
                    loadUrl(YOUTUBE_SIGN_IN_URL)
                }
            },
            onRelease = { released ->
                if (webView === released) webView = null
                released.stopLoading()
                released.loadUrl("about:blank")
                released.destroy()
            },
        )
    }
}

@Composable
private fun WebLoginView(
    url: String,
    userAgent: String,
    onCreated: (WebView) -> Unit,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AndroidView(
        modifier = modifier.fillMaxWidth(),
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.databaseEnabled = true
                settings.useWideViewPort = true
                settings.loadWithOverviewMode = true
                settings.userAgentString = userAgent
                CookieManager.getInstance().let { cookies ->
                    cookies.setAcceptCookie(true)
                    cookies.setAcceptThirdPartyCookies(this, true)
                }
                webChromeClient = WebChromeClient()
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        onFinished()
                    }
                }
                onCreated(this)
                loadUrl(url)
            }
        },
    )
}

private fun collectCookies(vararg urls: String): String {
    val manager = CookieManager.getInstance()
    val values = linkedMapOf<String, String>()
    urls.forEach { url ->
        manager.getCookie(url)?.split(';')?.forEach { item ->
            val parts = item.trim().split('=', limit = 2)
            if (parts.size == 2 && parts[0].isNotBlank()) {
                values[parts[0]] = parts[1]
            }
        }
    }
    return values.toSortedMap().entries.joinToString("; ") { "${it.key}=${it.value}" }
}

internal fun youtubeSessionCookie(): String {
    val manager = CookieManager.getInstance()
    manager.flush()
    return mergeYouTubeCookies(YOUTUBE_COOKIE_URLS.map { manager.getCookie(it).orEmpty() })
}

private fun decodeYouTubeConfig(value: String?): Triple<String, String, String>? {
    val raw = value?.takeIf { it.isNotBlank() && it != "null" } ?: return null
    val decoded = runCatching { JSONArray("[$raw]").getString(0) }.getOrElse { raw.trim('"') }
    if (decoded.isBlank() || decoded == "null") return null
    val parts = decoded.split('\u001f', limit = 3)
    return Triple(
        parts.getOrElse(0) { "" },
        parts.getOrElse(1) { "" },
        parts.getOrElse(2) { "0" },
    )
}

private val YOUTUBE_COOKIE_URLS = listOf(
    "https://music.youtube.com",
    "https://www.youtube.com",
    "https://youtube.com",
)

private const val YOUTUBE_CONFIG_SCRIPT =
    "(function(){var c=window.yt&&window.yt.config_;if(!c)return '';" +
        "return (c.VISITOR_DATA||'')+'\\u001f'+(c.DATASYNC_ID||'')+'\\u001f'" +
        "+(c.SESSION_INDEX||'0');})()"

private const val YOUTUBE_SIGN_IN_URL =
    "https://accounts.google.com/ServiceLogin?ltmpl=music&service=youtube&passive=true&" +
        "continue=https%3A%2F%2Fwww.youtube.com%2Fsignin%3Faction_handle_signin%3Dtrue" +
        "%26next%3Dhttps%253A%252F%252Fmusic.youtube.com%252F"

@Composable
private fun LocalSourceLoginScreen(onBack: () -> Unit) {
    ProviderLoginPage(
        title = stringResource(R.string.account_login_local),
        onBack = onBack,
    ) {
        LoginForm {
            Text(
                text = stringResource(R.string.account_local_no_login),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun PluginSourceLoginScreen(sourceId: SourceId, onBack: () -> Unit) {
    ProviderLoginPage(
        title = sourceId.displayName,
        onBack = onBack,
    ) {
        LoginForm {
            Text(
                text = stringResource(R.string.account_plugin_no_login),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
        }
    }
}
