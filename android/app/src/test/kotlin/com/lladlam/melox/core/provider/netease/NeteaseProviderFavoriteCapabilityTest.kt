package com.lladlam.melox.core.provider.netease

import com.lladlam.melox.core.music.provider.MusicCapability
import com.lladlam.melox.core.music.model.MusicResourceId
import com.lladlam.melox.core.music.model.MusicSource
import com.lladlam.melox.core.music.model.MusicTrack
import com.lladlam.melox.core.music.model.MusicArtistRef
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NeteaseProviderFavoriteCapabilityTest {
    @Test
    fun `netease provider exposes upstream favorite synchronization`() {
        val provider = NeteaseProvider(cookieProvider = { "" })

        assertTrue(MusicCapability.Favorites in provider.capabilities)
    }

    @Test
    fun `setFavorite writes through the upstream song like route`() = runBlocking {
        var requestPath = ""
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                requestPath = chain.request().url.encodedPath
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(
                        """{"code":200,"playlistId":123}"""
                            .toResponseBody("application/json".toMediaType()),
                    )
                    .build()
            }
            .build()
        val provider = NeteaseProvider(
            cookieProvider = { "MUSIC_U=test-session" },
            httpClient = client,
        )

        provider.setFavorite(
            MusicTrack(
                id = MusicResourceId(MusicSource.Netease, "2058263032"),
                title = "Favorite test",
                artists = listOf(MusicArtistRef(name = "Artist")),
            ),
            true,
        )

        assertEquals("/eapi/song/like", requestPath)
    }

    @Test
    fun `isFavorite reads the cloud liked song ids`() = runBlocking {
        val requestedPaths = mutableListOf<String>()
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val path = chain.request().url.encodedPath
                requestedPaths += path
                val body = when {
                    path.endsWith("/w/nuser/account/get") ->
                        """{"code":200,"profile":{"userId":42,"nickname":"Cloud user"}}"""
                    path.endsWith("/song/like/get") ->
                        """{"code":200,"ids":[2058263032]}"""
                    else -> """{"code":200}"""
                }
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(body.toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()
        val provider = NeteaseProvider(
            cookieProvider = { "MUSIC_U=test-session" },
            httpClient = client,
        )

        val track = MusicTrack(
            id = MusicResourceId(MusicSource.Netease, "2058263032"),
            title = "Cloud favorite",
            artists = listOf(MusicArtistRef(name = "Artist")),
        )
        val liked = provider.isFavorite(track)
        val likedAgain = provider.isFavorite(track)

        assertTrue(liked)
        assertTrue(likedAgain)
        assertEquals(1, requestedPaths.count { it.endsWith("/song/like/get") })
    }
}
