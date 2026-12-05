package com.lladlam.melox.ui.sharing

import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.lladlam.melox.core.account.NeteaseSessionStore
import com.lladlam.melox.core.network.MeloXMessageContact
import com.lladlam.melox.core.network.NeteaseMusicOperationsClient
import com.lladlam.melox.core.network.NeteaseSearchClient
import com.lladlam.melox.core.network.NeteaseSocialExtrasClient
import com.lladlam.melox.ui.theme.MeloXTheme
import kotlinx.coroutines.launch

private data class NeteaseShareResource(
    val type: String,
    val id: Long,
    val title: String,
    val url: String,
) {
    val supportsTimeline: Boolean
        get() = type == "song" || type == "playlist"

    fun kindTitle(): String = when (type) {
        "song" -> "歌曲"
        "playlist" -> "歌单"
        "album" -> "专辑"
        else -> "内容"
    }
}

/** Restores MeloX as a text/plain share target for NetEase resource links. */
class MeloXNeteaseResourceShareActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val resource = if (intent?.action == Intent.ACTION_SEND) {
            parseNeteaseShareText(intent?.getStringExtra(Intent.EXTRA_TEXT).orEmpty())
        } else {
            null
        }
        if (resource == null || resource.type !in setOf("song", "playlist", "album")) {
            finish()
            return
        }
        enableEdgeToEdge()
        setContent {
            MeloXTheme {
                NeteaseShareScreen(resource = resource, onClose = ::finish)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NeteaseShareScreen(
    resource: NeteaseShareResource,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val app = context.applicationContext
    val cookieProvider = remember(app) { { NeteaseSessionStore.readCookie(app) } }
    val operations = remember(app) {
        NeteaseMusicOperationsClient(cookieProvider = cookieProvider)
    }
    val social = remember(app) {
        NeteaseSocialExtrasClient(cookieProvider = cookieProvider)
    }
    val account = remember(app) {
        NeteaseSearchClient(cookieProvider = cookieProvider)
    }
    val scope = rememberCoroutineScope()
    var contacts by remember(resource.id) { mutableStateOf<List<MeloXMessageContact>>(emptyList()) }
    var loading by remember(resource.id) { mutableStateOf(true) }
    var busy by remember(resource.id) { mutableStateOf(false) }
    var message by remember(resource.id) { mutableStateOf<String?>(null) }

    LaunchedEffect(resource.id) {
        val cookie = NeteaseSessionStore.readCookie(app)
        if (!NeteaseSessionStore.containsMusicU(cookie)) {
            message = "请先登录网易云音乐"
            loading = false
            return@LaunchedEffect
        }
        runCatching {
            val profile = account.accountProfile()
            operations.messageContacts(profile.userId)
        }.onSuccess {
            contacts = it
        }.onFailure {
            message = it.message ?: "联系人加载失败"
        }
        loading = false
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    modifier = Modifier.statusBarsPadding(),
                    title = {
                        Column {
                            Text("分享${resource.kindTitle()}")
                            Text(
                                text = resource.title.ifBlank { "网易云音乐" },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onClose) {
                            Icon(Icons.Rounded.Close, contentDescription = "关闭")
                        }
                    },
                )
            },
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilledTonalButton(
                            onClick = {
                                val send = Intent(Intent.ACTION_SEND)
                                    .setType("text/plain")
                                    .putExtra(
                                        Intent.EXTRA_TEXT,
                                        "${resource.title}\n${resource.url}",
                                    )
                                context.startActivity(
                                    Intent.createChooser(send, "分享")
                                        .putExtra(
                                            Intent.EXTRA_EXCLUDE_COMPONENTS,
                                            arrayOf(
                                                ComponentName(
                                                    context,
                                                    MeloXNeteaseResourceShareActivity::class.java,
                                                ),
                                            ),
                                        ),
                                )
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null)
                            Text("系统分享", modifier = Modifier.padding(start = 8.dp))
                        }
                        if (resource.supportsTimeline) {
                            Button(
                                onClick = {
                                    if (busy) return@Button
                                    busy = true
                                    scope.launch {
                                        runCatching {
                                            social.shareResourceToTimeline(
                                                resource.type,
                                                resource.id,
                                            )
                                        }.onSuccess {
                                            message = "已分享到动态"
                                        }.onFailure {
                                            message = it.message ?: "分享失败"
                                        }
                                        busy = false
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                enabled = !busy &&
                                    NeteaseSessionStore.containsMusicU(
                                        NeteaseSessionStore.readCookie(app),
                                    ),
                            ) {
                                Text("分享到动态")
                            }
                        }
                    }
                }
                message?.let { text ->
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = MaterialTheme.shapes.large,
                        ) {
                            Text(
                                text = text,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
                if (loading) {
                    item {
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
                items(contacts, key = { "share-contact-${it.id}" }) { contact ->
                    ListItem(
                        leadingContent = {
                            AsyncImage(
                                model = contact.avatarUrl,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp),
                            )
                        },
                        headlineContent = {
                            Text(contact.name)
                        },
                        supportingContent = contact.signature
                            ?.takeIf(String::isNotBlank)
                            ?.let { signature -> { Text(signature) } },
                        trailingContent = {
                            FilledTonalButton(
                                onClick = {
                                    if (busy) return@FilledTonalButton
                                    busy = true
                                    scope.launch {
                                        runCatching {
                                            social.sendResourceToUser(
                                                resourceType = resource.type,
                                                resourceId = resource.id,
                                                userId = contact.id,
                                            )
                                        }.onSuccess {
                                            message = "已发送给 ${contact.name}"
                                        }.onFailure {
                                            message = it.message ?: "发送失败"
                                        }
                                        busy = false
                                    }
                                },
                                enabled = !busy,
                            ) {
                                Text("发送")
                            }
                        },
                    )
                }
            }
        }
    }
}

private fun parseNeteaseShareText(text: String): NeteaseShareResource? {
    if (text.length > 30_000) return null
    val candidates = listOf(
        "song" to Regex(
            "(?:song(?:/|\\?id=)|songId=)(\\d+)",
            RegexOption.IGNORE_CASE,
        ),
        "playlist" to Regex(
            "(?:playlist(?:/|\\?id=)|playlistId=)(\\d+)",
            RegexOption.IGNORE_CASE,
        ),
        "album" to Regex(
            "(?:album(?:/|\\?id=)|albumId=)(\\d+)",
            RegexOption.IGNORE_CASE,
        ),
    )
    candidates.forEach { (type, regex) ->
        val id = regex.find(text)
            ?.groupValues
            ?.getOrNull(1)
            ?.toLongOrNull()
            ?.takeIf { it > 0L }
            ?: return@forEach
        return NeteaseShareResource(
            type = type,
            id = id,
            title = text.lineSequence().firstOrNull().orEmpty(),
            url = "https://music.163.com/$type?id=$id",
        )
    }
    return null
}
