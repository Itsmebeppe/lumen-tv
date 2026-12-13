package com.itsmebeppe.lumentv.data.source.peertube

import kotlinx.serialization.Serializable

@Serializable
data class PtPage<T>(val total: Int = 0, val data: List<T> = emptyList())

@Serializable
data class PtImage(val path: String? = null, val width: Int? = null, val fileUrl: String? = null)

@Serializable
data class PtChannel(
    val id: Long = 0,
    val name: String = "",
    val displayName: String = "",
    val host: String = "",
    val description: String? = null,
    val avatars: List<PtImage> = emptyList(),
    val avatar: PtImage? = null,
)

@Serializable
data class PtVideo(
    val id: Long = 0,
    val uuid: String = "",
    val name: String = "",
    val duration: Long = 0,
    val views: Long? = null,
    val publishedAt: String? = null,
    val description: String? = null,
    val thumbnailPath: String? = null,
    val previewPath: String? = null,
    val channel: PtChannel? = null,
    val isLive: Boolean = false,
)

@Serializable
data class PtResolution(val id: Int = 0, val label: String = "")

@Serializable
data class PtFile(val resolution: PtResolution = PtResolution(), val fileUrl: String? = null)

@Serializable
data class PtStreamingPlaylist(val type: Int = 1, val playlistUrl: String? = null, val files: List<PtFile> = emptyList())

@Serializable
data class PtVideoDetails(
    val id: Long = 0,
    val uuid: String = "",
    val name: String = "",
    val duration: Long = 0,
    val views: Long? = null,
    val publishedAt: String? = null,
    val description: String? = null,
    val thumbnailPath: String? = null,
    val previewPath: String? = null,
    val channel: PtChannel? = null,
    val streamingPlaylists: List<PtStreamingPlaylist> = emptyList(),
    val files: List<PtFile> = emptyList(),
)

@Serializable
data class PtLanguage(val id: String = "", val label: String = "")

@Serializable
data class PtCaption(val language: PtLanguage = PtLanguage(), val captionPath: String? = null, val fileUrl: String? = null)
