package com.itsmebeppe.lumentv.data.source.peertube

import com.itsmebeppe.lumentv.core.model.Channel
import com.itsmebeppe.lumentv.core.model.ChannelPage
import com.itsmebeppe.lumentv.core.model.PlaybackInfo
import com.itsmebeppe.lumentv.core.model.StreamType
import com.itsmebeppe.lumentv.core.model.Subtitle
import com.itsmebeppe.lumentv.core.model.Video
import com.itsmebeppe.lumentv.core.model.VideoShelf
import com.itsmebeppe.lumentv.data.source.VideoSource
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/**
 * Source PeerTube : vidéos publiques d'une instance (et de celles qu'elle fédère),
 * lues via l'API officielle. Les flux HLS sont servis par l'instance elle-même.
 */
class PeerTubeSource(
    private val okHttp: OkHttpClient,
    private val json: Json,
    private val instanceUrl: suspend () -> String,
) : VideoSource {

    override val id = SOURCE_ID
    override val displayName = "PeerTube"

    private var cachedBase: String? = null
    private var cachedApi: PeerTubeApi? = null

    private suspend fun api(): Pair<String, PeerTubeApi> {
        val base = instanceUrl().trimEnd('/') + "/"
        val current = cachedApi
        if (current != null && cachedBase == base) return base to current
        val api = Retrofit.Builder()
            .baseUrl(base)
            .client(okHttp)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(PeerTubeApi::class.java)
        cachedBase = base
        cachedApi = api
        return base to api
    }

    override suspend fun home(): List<VideoShelf> = coroutineScope {
        val (base, api) = api()
        val recommended = async { api.videos(sort = "-likes").data }
        val latest = async { api.videos(sort = "-publishedAt").data }
        val trending = async { api.videos(sort = "-trending").data }
        listOf(
            VideoShelf("pt-trending", "Tendances", trending.await().map { it.toVideo(base) }),
            VideoShelf("pt-recommended", "Recommandées", recommended.await().map { it.toVideo(base) }),
            VideoShelf("pt-latest", "Dernières vidéos", latest.await().map { it.toVideo(base) }),
        ).filter { it.videos.isNotEmpty() }
    }

    override suspend fun search(query: String, page: Int): List<Video> {
        val (base, api) = api()
        return api.search(query, start = page * PAGE_SIZE, count = PAGE_SIZE).data.map { it.toVideo(base) }
    }

    override suspend fun suggestions(query: String): List<String> {
        if (query.length < 2) return emptyList()
        val (_, api) = api()
        return api.search(query, count = 8).data.map { it.name }.distinct()
    }

    override suspend fun channel(channelId: String): ChannelPage = coroutineScope {
        val (base, api) = api()
        val info = async { api.channel(channelId) }
        val videos = async { api.channelVideos(channelId).data }
        val ch = info.await()
        ChannelPage(
            channel = ch.toChannel(base),
            description = ch.description,
            videos = videos.await().map { it.toVideo(base) },
        )
    }

    override suspend fun video(videoId: String): Video {
        val (base, api) = api()
        return api.video(videoId).toVideo(base)
    }

    override suspend fun playback(videoId: String): PlaybackInfo = coroutineScope {
        val (base, api) = api()
        val details = async { api.video(videoId) }
        val captions = async { runCatching { api.captions(videoId).data }.getOrDefault(emptyList()) }
        val d = details.await()
        val hls = d.streamingPlaylists.firstOrNull { !it.playlistUrl.isNullOrBlank() }?.playlistUrl
        val (url, type) = when {
            hls != null -> hls to StreamType.HLS
            else -> {
                val best = d.files.filter { !it.fileUrl.isNullOrBlank() }.maxByOrNull { it.resolution.id }
                    ?: error("Aucun flux lisible pour cette vidéo.")
                best.fileUrl!! to StreamType.PROGRESSIVE
            }
        }
        PlaybackInfo(
            video = d.toVideo(base),
            streamUrl = url,
            streamType = type,
            subtitles = captions.await().mapNotNull { c ->
                val subUrl = c.fileUrl ?: c.captionPath?.let { absolute(base, it) } ?: return@mapNotNull null
                Subtitle(url = subUrl, language = c.language.id, label = c.language.label)
            },
        )
    }

    private fun PtVideo.toVideo(base: String) = Video(
        sourceId = SOURCE_ID,
        id = uuid.ifBlank { id.toString() },
        title = name,
        thumbnailUrl = (previewPath ?: thumbnailPath)?.let { absolute(base, it) },
        durationSec = duration,
        channel = channel?.toChannel(base),
        views = views,
        publishedAt = publishedAt,
        description = description,
    )

    private fun PtVideoDetails.toVideo(base: String) = Video(
        sourceId = SOURCE_ID,
        id = uuid.ifBlank { id.toString() },
        title = name,
        thumbnailUrl = (previewPath ?: thumbnailPath)?.let { absolute(base, it) },
        durationSec = duration,
        channel = channel?.toChannel(base),
        views = views,
        publishedAt = publishedAt,
        description = description,
    )

    private fun PtChannel.toChannel(base: String): Channel {
        val avatarPath = avatars.maxByOrNull { it.width ?: 0 }?.let { it.fileUrl ?: it.path }
            ?: avatar?.let { it.fileUrl ?: it.path }
        return Channel(
            sourceId = SOURCE_ID,
            id = if (host.isNotBlank()) "$name@$host" else name,
            name = displayName.ifBlank { name },
            avatarUrl = avatarPath?.let { absolute(base, it) },
        )
    }

    private fun absolute(base: String, path: String): String =
        if (path.startsWith("http")) path else base.trimEnd('/') + "/" + path.trimStart('/')

    companion object {
        const val SOURCE_ID = "peertube"
        private const val PAGE_SIZE = 24

        /** Instances publiques proposées dans les réglages (modifiable). */
        val SUGGESTED_INSTANCES = listOf(
            "https://framatube.org",
            "https://tilvids.com",
            "https://peertube.tv",
            "https://video.blender.org",
        )
    }
}
