package com.itsmebeppe.lumentv.data.source.catalog

import android.content.Context
import com.itsmebeppe.lumentv.core.model.Channel
import com.itsmebeppe.lumentv.core.model.ChannelPage
import com.itsmebeppe.lumentv.core.model.PlaybackInfo
import com.itsmebeppe.lumentv.core.model.StreamType
import com.itsmebeppe.lumentv.core.model.Subtitle
import com.itsmebeppe.lumentv.core.model.Video
import com.itsmebeppe.lumentv.core.model.VideoShelf
import com.itsmebeppe.lumentv.data.source.VideoSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Catalogue personnel décrit en JSON : tes propres vidéos (HLS, DASH ou MP4) ou des vidéos sous licence libre.
 * Par défaut, lit assets/catalog.json ; si une URL est définie dans les réglages, lit le catalogue distant.
 */
class CatalogSource(
    private val context: Context,
    private val okHttp: OkHttpClient,
    private val json: Json,
    private val catalogUrl: suspend () -> String?,
) : VideoSource {

    override val id = SOURCE_ID
    override val displayName = "Catalogue"

    private val mutex = Mutex()
    private var loadedFrom: String? = null
    private var catalog: CatalogDto? = null

    private suspend fun load(): CatalogDto = mutex.withLock {
        val url = catalogUrl()?.takeIf { it.isNotBlank() }
        val key = url ?: "assets"
        catalog?.takeIf { loadedFrom == key }?.let { return it }
        val text = withContext(Dispatchers.IO) {
            if (url == null) {
                context.assets.open("catalog.json").bufferedReader().use { it.readText() }
            } else {
                okHttp.newCall(Request.Builder().url(url).build()).execute().use { resp ->
                    if (!resp.isSuccessful) throw java.io.IOException("Catalogue indisponible (${resp.code})")
                    resp.body?.string() ?: throw java.io.IOException("Catalogue vide")
                }
            }
        }
        json.decodeFromString(CatalogDto.serializer(), text).also {
            catalog = it
            loadedFrom = key
        }
    }

    override suspend fun home(): List<VideoShelf> {
        val c = load()
        val byId = c.videos.associateBy { it.id }
        val shelves = c.shelves.map { s ->
            VideoShelf("cat-${s.id}", s.title, s.videoIds.mapNotNull { byId[it]?.toVideo(c) })
        }.filter { it.videos.isNotEmpty() }
        return shelves.ifEmpty { listOf(VideoShelf("cat-all", c.name, c.videos.map { it.toVideo(c) })) }
    }

    override suspend fun search(query: String, page: Int): List<Video> {
        if (page > 0) return emptyList()
        val c = load()
        val q = query.trim().lowercase()
        return c.videos.filter {
            it.title.lowercase().contains(q) || (it.description?.lowercase()?.contains(q) == true)
        }.map { it.toVideo(c) }
    }

    override suspend fun suggestions(query: String): List<String> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        return load().videos.map { it.title }.filter { it.lowercase().contains(q) }.take(5)
    }

    override suspend fun channel(channelId: String): ChannelPage {
        val c = load()
        val ch = c.channels.firstOrNull { it.id == channelId } ?: error("Chaîne introuvable")
        return ChannelPage(
            channel = ch.toChannel(),
            description = ch.description,
            videos = c.videos.filter { it.channelId == channelId }.map { it.toVideo(c) },
        )
    }

    override suspend fun video(videoId: String): Video {
        val c = load()
        return c.videos.firstOrNull { it.id == videoId }?.toVideo(c) ?: error("Vidéo introuvable")
    }

    override suspend fun playback(videoId: String): PlaybackInfo {
        val c = load()
        val v = c.videos.firstOrNull { it.id == videoId } ?: error("Vidéo introuvable")
        val type = runCatching { StreamType.valueOf(v.type.uppercase()) }.getOrElse {
            when {
                v.streamUrl.contains(".m3u8") -> StreamType.HLS
                v.streamUrl.contains(".mpd") -> StreamType.DASH
                else -> StreamType.PROGRESSIVE
            }
        }
        return PlaybackInfo(
            video = v.toVideo(c),
            streamUrl = v.streamUrl,
            streamType = type,
            subtitles = v.subtitles.map { Subtitle(it.url, it.language, it.label, it.mimeType) },
        )
    }

    private fun CatalogVideoDto.toVideo(c: CatalogDto) = Video(
        sourceId = SOURCE_ID,
        id = id,
        title = title,
        thumbnailUrl = thumbnailUrl,
        durationSec = durationSec,
        channel = c.channels.firstOrNull { it.id == channelId }?.toChannel(),
        publishedAt = publishedAt,
        description = description,
    )

    private fun CatalogChannelDto.toChannel() = Channel(SOURCE_ID, id, name, avatarUrl)

    companion object {
        const val SOURCE_ID = "catalog"
    }
}

@Serializable
data class CatalogDto(
    val name: String = "Catalogue",
    val channels: List<CatalogChannelDto> = emptyList(),
    val shelves: List<CatalogShelfDto> = emptyList(),
    val videos: List<CatalogVideoDto> = emptyList(),
)

@Serializable
data class CatalogChannelDto(
    val id: String,
    val name: String,
    val avatarUrl: String? = null,
    val description: String? = null,
)

@Serializable
data class CatalogShelfDto(val id: String, val title: String, val videoIds: List<String> = emptyList())

@Serializable
data class CatalogVideoDto(
    val id: String,
    val title: String,
    val streamUrl: String,
    val type: String = "",
    val description: String? = null,
    val thumbnailUrl: String? = null,
    val durationSec: Long = 0,
    val channelId: String? = null,
    val publishedAt: String? = null,
    val subtitles: List<CatalogSubtitleDto> = emptyList(),
)

@Serializable
data class CatalogSubtitleDto(
    val url: String,
    val language: String,
    val label: String,
    val mimeType: String = "text/vtt",
)
