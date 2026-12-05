package com.lladlam.melox.ui.search

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object SearchHistoryStore {
    private const val PreferencesName = "melox_search_history"
    private const val KeyItems = "items"
    private const val MaxItems = 15

    fun read(context: Context): List<SearchHistoryItem> {
        val raw = preferences(context).getString(KeyItems, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val values = JSONArray(raw)
            buildList {
                for (index in 0 until values.length()) {
                    val value = values.optJSONObject(index) ?: continue
                    val query = value.optString("query").trim()
                    if (query.isBlank()) continue
                    val timestamp = value.optLong("timestamp", 0L)
                    add(
                        SearchHistoryItem(
                            id = value.optLong("id", timestamp).takeIf { it > 0L },
                            query = query,
                            timestamp = timestamp,
                        ),
                    )
                }
            }
                .distinctBy { it.query.lowercase() }
                .sortedByDescending(SearchHistoryItem::timestamp)
                .take(MaxItems)
        }.getOrDefault(emptyList())
    }

    fun add(
        context: Context,
        query: String,
        timestamp: Long = System.currentTimeMillis(),
    ): List<SearchHistoryItem> {
        val updated = mergeSearchHistory(read(context), query, timestamp, MaxItems)
        write(context, updated)
        return updated
    }

    fun remove(context: Context, query: String): List<SearchHistoryItem> {
        val updated = read(context).filterNot { it.query.equals(query, ignoreCase = true) }
        write(context, updated)
        return updated
    }

    fun clear(context: Context): List<SearchHistoryItem> {
        write(context, emptyList())
        return emptyList()
    }

    private fun preferences(context: Context) =
        context.applicationContext.getSharedPreferences(PreferencesName, Context.MODE_PRIVATE)

    private fun write(context: Context, values: List<SearchHistoryItem>) {
        val payload = JSONArray()
        values.take(MaxItems).forEach { item ->
            payload.put(
                JSONObject()
                    .put("id", item.id ?: item.timestamp)
                    .put("query", item.query)
                    .put("timestamp", item.timestamp),
            )
        }
        preferences(context).edit().putString(KeyItems, payload.toString()).apply()
    }
}

internal fun mergeSearchHistory(
    current: List<SearchHistoryItem>,
    query: String,
    timestamp: Long,
    limit: Int = 15,
): List<SearchHistoryItem> {
    val normalized = query.trim()
    if (normalized.isBlank() || limit <= 0) return current.take(limit.coerceAtLeast(0))
    return buildList {
        add(
            SearchHistoryItem(
                id = timestamp,
                query = normalized,
                timestamp = timestamp,
            ),
        )
        current
            .filterNot { it.query.equals(normalized, ignoreCase = true) }
            .forEach(::add)
    }
        .sortedByDescending(SearchHistoryItem::timestamp)
        .take(limit)
}
