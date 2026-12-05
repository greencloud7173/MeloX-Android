package com.lladlam.melox.ui.home

import android.content.Context
import com.lladlam.melox.core.music.model.MeloXTrackJson
import com.lladlam.melox.core.music.model.MusicPlaylistSummary
import com.lladlam.melox.core.music.model.MusicResourceId
import com.lladlam.melox.core.music.model.MusicTrack
import com.lladlam.melox.core.music.model.SourceId
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

internal data class HomeContentSnapshot(
    val sourceName: String,
    val recommendations: List<MusicTrack>,
    val dailyRecommendations: List<MusicTrack>,
    val tailoredRecommendations: List<MusicTrack>,
    val roamingRecommendations: List<MusicTrack>,
    val regionalRecommendations: List<MusicTrack>,
    val trendingRecommendations: List<MusicTrack>,
    val similarRecommendations: List<MusicTrack>,
    val recentlyPlayed: List<MusicTrack>,
    val newReleases: List<MusicTrack>,
    val playlists: List<MusicPlaylistSummary>,
    val radarPlaylists: List<MusicPlaylistSummary>,
    val chartPlaylists: List<MusicPlaylistSummary>,
    val personalPlaylists: List<MusicPlaylistSummary>,
    val showPlaylistPlayCount: Boolean,
)

internal fun HomeContentSnapshot.toHomeUiState(
    showPlaylistPlayCount: Boolean = this.showPlaylistPlayCount,
): HomeUiState = HomeUiState(
    isLoading = false,
    sourceName = sourceName,
    recommendations = recommendations,
    dailyRecommendations = dailyRecommendations,
    tailoredRecommendations = tailoredRecommendations,
    roamingRecommendations = roamingRecommendations,
    regionalRecommendations = regionalRecommendations,
    trendingRecommendations = trendingRecommendations,
    similarRecommendations = similarRecommendations,
    recentlyPlayed = recentlyPlayed,
    newReleases = newReleases,
    playlists = playlists,
    radarPlaylists = radarPlaylists,
    chartPlaylists = chartPlaylists,
    personalPlaylists = personalPlaylists,
    showPlaylistPlayCount = showPlaylistPlayCount,
)

/**
 * Presentation-level cold-start snapshot for the complete Home screen.
 *
 * NeteaseLibraryCache keeps the upstream Home blocks. This store additionally
 * keeps the merged rows that are assembled by HomeViewModel, so a cold launch
 * can restore the exact previous screen before any provider request runs.
 */
internal class HomeCacheStore internal constructor(
    private val directory: File,
) {
    constructor(context: Context) : this(
        File(context.applicationContext.filesDir, "melox_home_cache"),
    )

    suspend fun load(cacheKey: String): HomeContentSnapshot? = withContext(Dispatchers.IO) {
        loadBlocking(cacheKey)
    }

    internal fun loadBlocking(cacheKey: String): HomeContentSnapshot? =
        runCatching {
            val file = cacheFile(cacheKey)
            if (!file.isFile) return@runCatching null
            if (System.currentTimeMillis() - file.lastModified() > MAX_CACHE_AGE_MS) {
                file.delete()
                return@runCatching null
            }
            JSONObject(file.readText()).toHomeContentSnapshot()
        }.getOrNull()

    suspend fun save(cacheKey: String, snapshot: HomeContentSnapshot) = withContext(Dispatchers.IO) {
        directory.mkdirs()
        val file = cacheFile(cacheKey)
        val temporary = File.createTempFile("${file.name}.", ".tmp", directory)
        try {
            temporary.writeText(snapshot.toJson().toString())
            if (!temporary.renameTo(file)) {
                file.writeText(temporary.readText())
            }
        } finally {
            temporary.delete()
        }
    }

    private fun cacheFile(cacheKey: String): File =
        File(directory, "home_${cacheKey.sha256()}.json")

    private companion object {
        const val MAX_CACHE_AGE_MS = 30L * 24L * 60L * 60L * 1_000L
    }
}

private fun HomeContentSnapshot.toJson(): JSONObject = JSONObject()
    .put("version", 1)
    .put("sourceName", sourceName)
    .put("recommendations", encodeTracks(recommendations))
    .put("dailyRecommendations", encodeTracks(dailyRecommendations))
    .put("tailoredRecommendations", encodeTracks(tailoredRecommendations))
    .put("roamingRecommendations", encodeTracks(roamingRecommendations))
    .put("regionalRecommendations", encodeTracks(regionalRecommendations))
    .put("trendingRecommendations", encodeTracks(trendingRecommendations))
    .put("similarRecommendations", encodeTracks(similarRecommendations))
    .put("recentlyPlayed", encodeTracks(recentlyPlayed))
    .put("newReleases", encodeTracks(newReleases))
    .put("playlists", encodePlaylists(playlists))
    .put("radarPlaylists", encodePlaylists(radarPlaylists))
    .put("chartPlaylists", encodePlaylists(chartPlaylists))
    .put("personalPlaylists", encodePlaylists(personalPlaylists))
    .put("showPlaylistPlayCount", showPlaylistPlayCount)

private fun JSONObject.toHomeContentSnapshot(): HomeContentSnapshot = HomeContentSnapshot(
    sourceName = optString("sourceName"),
    recommendations = decodeTracks(optJSONArray("recommendations")),
    dailyRecommendations = decodeTracks(optJSONArray("dailyRecommendations")),
    tailoredRecommendations = decodeTracks(optJSONArray("tailoredRecommendations")),
    roamingRecommendations = decodeTracks(optJSONArray("roamingRecommendations")),
    regionalRecommendations = decodeTracks(optJSONArray("regionalRecommendations")),
    trendingRecommendations = decodeTracks(optJSONArray("trendingRecommendations")),
    similarRecommendations = decodeTracks(optJSONArray("similarRecommendations")),
    recentlyPlayed = decodeTracks(optJSONArray("recentlyPlayed")),
    newReleases = decodeTracks(optJSONArray("newReleases")),
    playlists = decodePlaylists(optJSONArray("playlists")),
    radarPlaylists = decodePlaylists(optJSONArray("radarPlaylists")),
    chartPlaylists = decodePlaylists(optJSONArray("chartPlaylists")),
    personalPlaylists = decodePlaylists(optJSONArray("personalPlaylists")),
    showPlaylistPlayCount = optBoolean("showPlaylistPlayCount", true),
)

private fun encodeTracks(tracks: List<MusicTrack>): JSONArray = JSONArray().apply {
    tracks.forEach { track -> put(MeloXTrackJson.encode(track)) }
}

private fun decodeTracks(values: JSONArray?): List<MusicTrack> = buildList {
    if (values == null) return@buildList
    for (index in 0 until values.length()) {
        values.optJSONObject(index)?.let(MeloXTrackJson::decode)?.let(::add)
    }
}

private fun encodePlaylists(playlists: List<MusicPlaylistSummary>): JSONArray = JSONArray().apply {
    playlists.forEach { playlist ->
        put(
            JSONObject()
                .put("source", playlist.id.sourceId.value)
                .put("id", playlist.id.value)
                .put("title", playlist.title)
                .put("artworkUrl", playlist.artworkUrl ?: JSONObject.NULL)
                .put("creatorName", playlist.creatorName ?: JSONObject.NULL)
                .put("description", playlist.description ?: JSONObject.NULL)
                .put("trackCount", playlist.trackCount ?: JSONObject.NULL)
                .put("playCount", playlist.playCount ?: JSONObject.NULL)
                .put("isEditable", playlist.isEditable ?: JSONObject.NULL),
        )
    }
}

private fun decodePlaylists(values: JSONArray?): List<MusicPlaylistSummary> = buildList {
    if (values == null) return@buildList
    for (index in 0 until values.length()) {
        val value = values.optJSONObject(index) ?: continue
        val source = SourceId.parse(value.optString("source")) ?: continue
        val id = value.optString("id").takeIf(String::isNotBlank) ?: continue
        val title = value.optString("title").takeIf(String::isNotBlank) ?: continue
        add(
            MusicPlaylistSummary(
                id = MusicResourceId(source, id),
                title = title,
                artworkUrl = value.optNullableString("artworkUrl"),
                creatorName = value.optNullableString("creatorName"),
                description = value.optNullableString("description"),
                trackCount = value.optNullableInt("trackCount"),
                playCount = value.optNullableLong("playCount"),
                isEditable = value.optNullableBoolean("isEditable"),
            ),
        )
    }
}

private fun String.sha256(): String =
    MessageDigest.getInstance("SHA-256")
        .digest(toByteArray())
        .joinToString("") { "%02x".format(it) }

private fun JSONObject.optNullableString(name: String): String? =
    if (isNull(name)) null else optString(name).takeIf(String::isNotBlank)

private fun JSONObject.optNullableInt(name: String): Int? =
    if (isNull(name) || !has(name)) null else optInt(name)

private fun JSONObject.optNullableLong(name: String): Long? =
    if (isNull(name) || !has(name)) null else optLong(name)

private fun JSONObject.optNullableBoolean(name: String): Boolean? =
    if (isNull(name) || !has(name)) null else optBoolean(name)
