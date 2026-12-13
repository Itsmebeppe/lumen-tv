package com.itsmebeppe.lumentv.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.itsmebeppe.lumentv.core.model.Channel
import com.itsmebeppe.lumentv.core.model.Video
import com.itsmebeppe.lumentv.core.model.WatchEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

private val Context.libraryDataStore: DataStore<Preferences> by preferencesDataStore(name = "library")

/**
 * Données personnelles stockées uniquement sur la TV : historique (avec position de reprise),
 * favoris, abonnements et recherches récentes. Aucune donnée n'est envoyée à un serveur.
 */
class LibraryStore(context: Context, private val json: Json) {
    private val store = context.libraryDataStore

    private val historySer = ListSerializer(WatchEntry.serializer())
    private val videosSer = ListSerializer(Video.serializer())
    private val channelsSer = ListSerializer(Channel.serializer())
    private val stringsSer = ListSerializer(String.serializer())

    val history: Flow<List<WatchEntry>> = store.data.map { decode(it[HISTORY], historySer) }
    val favorites: Flow<List<Video>> = store.data.map { decode(it[FAVORITES], videosSer) }
    val subscriptions: Flow<List<Channel>> = store.data.map { decode(it[SUBSCRIPTIONS], channelsSer) }
    val searchHistory: Flow<List<String>> = store.data.map { decode(it[SEARCHES], stringsSer) }

    suspend fun entry(videoKey: String): WatchEntry? = history.first().firstOrNull { it.video.key == videoKey }

    suspend fun savePosition(video: Video, positionMs: Long, durationMs: Long) = store.edit { p ->
        val list = decode(p[HISTORY], historySer).filterNot { it.video.key == video.key }
        val entry = WatchEntry(video, positionMs, durationMs, System.currentTimeMillis())
        p[HISTORY] = json.encodeToString(historySer, (listOf(entry) + list).take(MAX_HISTORY))
    }

    suspend fun removeFromHistory(videoKey: String) = store.edit { p ->
        p[HISTORY] = json.encodeToString(historySer, decode(p[HISTORY], historySer).filterNot { it.video.key == videoKey })
    }

    suspend fun clearHistory() = store.edit { it.remove(HISTORY) }

    suspend fun toggleFavorite(video: Video) = store.edit { p ->
        val list = decode(p[FAVORITES], videosSer)
        val updated = if (list.any { it.key == video.key }) list.filterNot { it.key == video.key } else listOf(video) + list
        p[FAVORITES] = json.encodeToString(videosSer, updated)
    }

    suspend fun toggleSubscription(channel: Channel) = store.edit { p ->
        val list = decode(p[SUBSCRIPTIONS], channelsSer)
        val updated = if (list.any { it.key == channel.key }) list.filterNot { it.key == channel.key } else list + channel
        p[SUBSCRIPTIONS] = json.encodeToString(channelsSer, updated)
    }

    suspend fun addSearch(query: String) = store.edit { p ->
        val q = query.trim()
        if (q.isEmpty()) return@edit
        val list = decode(p[SEARCHES], stringsSer).filterNot { it.equals(q, ignoreCase = true) }
        p[SEARCHES] = json.encodeToString(stringsSer, (listOf(q) + list).take(20))
    }

    private fun <T> decode(raw: String?, ser: KSerializer<List<T>>): List<T> =
        if (raw.isNullOrBlank()) emptyList() else runCatching { json.decodeFromString(ser, raw) }.getOrDefault(emptyList())

    private companion object {
        const val MAX_HISTORY = 200
        val HISTORY = stringPreferencesKey("history")
        val FAVORITES = stringPreferencesKey("favorites")
        val SUBSCRIPTIONS = stringPreferencesKey("subscriptions")
        val SEARCHES = stringPreferencesKey("searches")
    }
}
