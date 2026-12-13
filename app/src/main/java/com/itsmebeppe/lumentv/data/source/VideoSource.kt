package com.itsmebeppe.lumentv.data.source

import com.itsmebeppe.lumentv.core.model.ChannelPage
import com.itsmebeppe.lumentv.core.model.PlaybackInfo
import com.itsmebeppe.lumentv.core.model.Video
import com.itsmebeppe.lumentv.core.model.VideoShelf

/**
 * Contrat commun à toutes les sources vidéo (PeerTube, catalogue perso, ...).
 * L'interface et le lecteur ne connaissent que ce contrat : ajouter une source
 * revient à écrire une nouvelle implémentation et à l'enregistrer dans AppContainer.
 */
interface VideoSource {
    val id: String
    val displayName: String

    /** Rangées de l'accueil : recommandées, dernières, tendances... */
    suspend fun home(): List<VideoShelf>

    suspend fun search(query: String, page: Int = 0): List<Video>

    suspend fun suggestions(query: String): List<String> = emptyList()

    suspend fun channel(channelId: String): ChannelPage

    suspend fun video(videoId: String): Video

    suspend fun playback(videoId: String): PlaybackInfo
}
