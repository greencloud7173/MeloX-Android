package com.lladlam.melox.ui.sharing

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lladlam.melox.core.music.model.MusicArtistRef
import com.lladlam.melox.core.music.model.MusicTrack
import com.lladlam.melox.core.music.provider.MeloXMusicProviders
import com.lladlam.melox.core.music.provider.MusicCapability
import com.lladlam.melox.core.plugin.PluginTrackLink
import com.lladlam.melox.ui.playback.MeloXQueuePlayback
import com.lladlam.melox.ui.theme.MeloXTheme

/** Opens a validated plugin track link; links never install or enable a source. */
class PluginTrackLinkActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val track = runCatching {
            PluginTrackLink.parse(intent?.dataString.orEmpty())
        }.getOrNull()
        if (track == null) {
            finish()
            return
        }
        enableEdgeToEdge()
        val registry = MeloXMusicProviders.create(applicationContext)
        setContent {
            MeloXTheme {
                val generation by registry.changes.collectAsState()
                val provider = remember(generation) { registry[track.id.sourceId] }
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    Scaffold { padding ->
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(padding)
                                .statusBarsPadding()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                        ) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.headlineSmall,
                            )
                            Text(
                                text = provider?.displayName ?: "来源缺失或已禁用",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "${track.id.sourceId.value}\n${track.id.value}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Button(
                                onClick = {
                                    val music = MusicTrack(
                                        id = track.id,
                                        title = track.title,
                                        artists = listOf(MusicArtistRef(name = "未知歌手")),
                                    )
                                    MeloXQueuePlayback.playQueue(
                                        context = this@PluginTrackLinkActivity,
                                        tracks = listOf(music),
                                        selectedTrackId = music.id,
                                    )
                                    finish()
                                },
                                enabled = provider?.supports(MusicCapability.Playback) == true,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Text(
                                    text = "使用已安装音源播放",
                                    modifier = Modifier.padding(start = 8.dp),
                                )
                            }
                            TextButton(
                                onClick = ::finish,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("关闭")
                            }
                        }
                    }
                }
            }
        }
    }
}
