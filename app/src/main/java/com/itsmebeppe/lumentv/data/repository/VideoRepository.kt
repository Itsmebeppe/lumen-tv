package com.itsmebeppe.lumentv.data.repository

import com.itsmebeppe.lumentv.core.model.ChannelPage
import com.itsmebeppe.lumentv.core.model.PlaybackInfo
import com.itsmebeppe.lumentv.core.model.Video
import com.itsmebeppe.lumentv.core.model.VideoShelf
import com.itsmebeppe.lumentv.data.source.VideoSource
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.supervisorScope

/** Point d'entrée unique vers les sources vidéo. Agrège, route par sourceId et tolère la panne d'une source. */
class VideoRepository(private val sources: List<VideoSource>) {

    private fun source(id: String): VideoSource =
        sources.firstOrNull { it.id == id } ?: error("Source inconnue : $id")

    /** Rangées de toutes les sources. Échoue seulement si toutes les sources échouent. */
    suspend fun home(): List<VideoShelf> = supervisorScope {
        val results = sources.map { s -> async { runCatching { s.home() } } }.awaitAll()
        val shelves = results.mapNotNull { it.getOrNull() }.flatten()
        if (shelves.isEmpty()) results.firstNotNullOfOrNull { it.exceptionOrNull() }?.let { throw it }
        shelves
    }

    suspend fun search(query: String, page: Int = 0): List<Video> = supervisorScope {
        val results = sources.map { s -> async { runCatching { s.search(query, page) } } }.awaitAll()
        val videos = results.mapNotNull { it.getOrNull() }.flatten()
        if (videos.isEmpty()) results.firstNotNullOfOrNull { it.exceptionOrNull() }?.let { throw it }
        videos
    }

    suspend fun suggestions(query: String): List<String> = supervisorScope {
        sources.map { s -> async { runCatching { s.suggestions(query) }.getOrDefault(emptyList()) } }
            .awaitAll().flatten().distinctBy { it.lowercase() }.take(8)
    }

    suspend fun channel(sourceId: String, channelId: String): ChannelPage = source(sourceId).channel(channelId)

    suspend fun video(sourceId: String, videoId: String): Video = source(sourceId).video(videoId)

    suspend fun playback(sourceId: String, videoId: String): PlaybackInfo = source(sourceId).playback(videoId)
}
