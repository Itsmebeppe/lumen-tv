package com.itsmebeppe.lumentv.core.model

import kotlinx.serialization.Serializable

/** Vidéo, commune à toutes les sources. [sourceId] + [id] identifient la vidéo de façon unique. */
@Serializable
data class Video(
    val sourceId: String,
    val id: String,
    val title: String,
    val thumbnailUrl: String? = null,
    val durationSec: Long = 0,
    val channel: Channel? = null,
    val views: Long? = null,
    val publishedAt: String? = null,
    val description: String? = null,
) {
    val key: String get() = "$sourceId:$id"
}

@Serializable
data class Channel(
    val sourceId: String,
    val id: String,
    val name: String,
    val avatarUrl: String? = null,
) {
    val key: String get() = "$sourceId:$id"
}

/** Rangée de vidéos affichée sur l'accueil. */
data class VideoShelf(
    val id: String,
    val title: String,
    val videos: List<Video>,
)

data class ChannelPage(
    val channel: Channel,
    val description: String? = null,
    val videos: List<Video>,
)

data class Subtitle(
    val url: String,
    val language: String,
    val label: String,
    val mimeType: String = "text/vtt",
)

/** Tout ce dont le lecteur a besoin pour lire une vidéo. */
data class PlaybackInfo(
    val video: Video,
    val streamUrl: String,
    val streamType: StreamType,
    val subtitles: List<Subtitle> = emptyList(),
)

enum class StreamType { HLS, DASH, PROGRESSIVE }

/** Entrée d'historique avec position de reprise. */
@Serializable
data class WatchEntry(
    val video: Video,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long,
) {
    val progress: Float get() = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    val isResumable: Boolean get() = progress in 0.02f..0.95f
}
