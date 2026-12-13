package com.itsmebeppe.lumentv.player

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import com.itsmebeppe.lumentv.core.model.PlaybackInfo
import com.itsmebeppe.lumentv.core.model.StreamType
import com.itsmebeppe.lumentv.core.model.Video
import com.itsmebeppe.lumentv.core.result.toUserMessage
import com.itsmebeppe.lumentv.data.local.LibraryStore
import com.itsmebeppe.lumentv.data.prefs.SettingsStore
import com.itsmebeppe.lumentv.data.repository.VideoRepository
import com.itsmebeppe.lumentv.ui.details.RESTART_SUFFIX
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.util.UUID

sealed interface PlayerUiState {
    data object Loading : PlayerUiState
    data class Ready(val video: Video) : PlayerUiState
    data class Error(val message: String, val video: Video? = null) : PlayerUiState
}

@OptIn(UnstableApi::class)
class PlayerViewModel(
    context: Context,
    private val sourceId: String,
    rawVideoId: String,
    okHttp: OkHttpClient,
    private val repo: VideoRepository,
    private val library: LibraryStore,
    private val settings: SettingsStore,
) : ViewModel() {

    private val restartFromBeginning = rawVideoId.endsWith(RESTART_SUFFIX)
    private val videoId = rawVideoId.removeSuffix(RESTART_SUFFIX)

    val player: ExoPlayer = ExoPlayer.Builder(context)
        .setMediaSourceFactory(DefaultMediaSourceFactory(OkHttpDataSource.Factory(okHttp)))
        .setLoadControl(
            // Démarrage rapide : 1,5 s de tampon suffit pour lancer la lecture.
            DefaultLoadControl.Builder().setBufferDurationsMs(15_000, 60_000, 1_500, 3_000).build()
        )
        .setSeekBackIncrementMs(SEEK_MS)
        .setSeekForwardIncrementMs(SEEK_MS)
        .setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(), true)
        .setHandleAudioBecomingNoisy(true)
        .build()

    /** Session média : touches lecture/pause de la télécommande et contrôles système. */
    private val session: MediaSession = MediaSession.Builder(context, player).setId(UUID.randomUUID().toString()).build()

    private val _state = MutableStateFlow<PlayerUiState>(PlayerUiState.Loading)
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private val _upNext = MutableStateFlow<List<Video>>(emptyList())
    /** Vidéos proposées dans la bande « À suivre » (même chaîne). */
    val upNext: StateFlow<List<Video>> = _upNext.asStateFlow()

    private val _menus = MutableStateFlow(TrackMenus())
    val menus: StateFlow<TrackMenus> = _menus.asStateFlow()

    private var info: PlaybackInfo? = null
    private var networkRetries = 0
    private var saveJob: Job? = null

    private val listener = object : Player.Listener {
        override fun onTracksChanged(tracks: Tracks) { refreshMenus() }
        override fun onVideoSizeChanged(videoSize: androidx.media3.common.VideoSize) { refreshMenus() }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (!isPlaying) savePosition()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_READY) networkRetries = 0
            if (playbackState == Player.STATE_ENDED) savePosition(ended = true)
        }

        override fun onPlayerError(error: PlaybackException) {
            val isNetwork = error.errorCode in PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED..PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ||
                error.errorCode == PlaybackException.ERROR_CODE_IO_UNSPECIFIED
            if (isNetwork && networkRetries < MAX_RETRIES) {
                networkRetries++
                viewModelScope.launch {
                    delay(2_000L * networkRetries)
                    player.prepare()
                    player.play()
                }
                return
            }
            _state.value = PlayerUiState.Error(errorMessage(error), info?.video)
        }
    }

    init {
        player.addListener(listener)
        load()
        saveJob = viewModelScope.launch {
            while (isActive) {
                delay(10_000)
                if (player.isPlaying) savePosition()
            }
        }
    }

    fun load() {
        viewModelScope.launch {
            _state.value = PlayerUiState.Loading
            val prefs = settings.current()
            val playback = runCatching { repo.playback(sourceId, videoId) }.getOrElse {
                _state.value = PlayerUiState.Error(it.toUserMessage())
                return@launch
            }
            info = playback

            player.trackSelectionParameters = player.trackSelectionParameters.buildUpon().apply {
                if (prefs.subtitleLanguage == "off") setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                else setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false).setPreferredTextLanguage(prefs.subtitleLanguage)
                if (prefs.audioLanguage.isNotBlank()) setPreferredAudioLanguage(prefs.audioLanguage)
            }.build()

            val resumeAt = if (restartFromBeginning) 0L
            else library.entry(playback.video.key)?.takeIf { it.isResumable }?.positionMs ?: 0L

            player.setMediaItem(playback.toMediaItem(), resumeAt)
            player.prepare()
            player.playWhenReady = true
            _state.value = PlayerUiState.Ready(playback.video)
            loadUpNext(playback.video)
        }
    }

    private fun loadUpNext(video: Video) {
        val channel = video.channel ?: return
        viewModelScope.launch {
            _upNext.value = runCatching { repo.channel(channel.sourceId, channel.id).videos }
                .getOrDefault(emptyList())
                .filter { it.key != video.key }
                .take(15)
        }
    }

    fun retry() {
        networkRetries = 0
        if (info == null) load() else {
            _state.value = PlayerUiState.Ready(info!!.video)
            player.prepare()
            player.play()
        }
    }

    fun togglePlay() {
        if (player.playbackState == Player.STATE_ENDED) player.seekTo(0)
        if (player.isPlaying) player.pause() else player.play()
    }

    fun seekBy(deltaMs: Long) {
        val duration = player.duration.takeIf { it != C.TIME_UNSET } ?: Long.MAX_VALUE
        player.seekTo((player.currentPosition + deltaMs).coerceIn(0, duration))
    }

    fun selectTrack(type: TrackMenuType, optionId: String) {
        TrackSelector.select(player, type, optionId)
        // Mémorise la langue de sous-titres / audio choisie pour les prochaines vidéos.
        val option = when (type) {
            TrackMenuType.SUBTITLES -> _menus.value.subtitles.firstOrNull { it.id == optionId }
            TrackMenuType.AUDIO -> _menus.value.audio.firstOrNull { it.id == optionId }
            TrackMenuType.QUALITY -> null
        }
        viewModelScope.launch {
            when (type) {
                TrackMenuType.SUBTITLES -> settings.setSubtitleLanguage(if (optionId == TrackSelector.OFF) "off" else option?.language ?: "off")
                TrackMenuType.AUDIO -> option?.language?.let { settings.setAudioLanguage(it) }
                TrackMenuType.QUALITY -> Unit
            }
        }
        refreshMenus()
    }

    fun onBackground() {
        player.pause()
        savePosition()
    }

    private fun refreshMenus() { _menus.value = TrackSelector.menus(player) }

    private fun savePosition(ended: Boolean = false) {
        val video = info?.video ?: return
        val duration = player.duration.takeIf { it != C.TIME_UNSET && it > 0 } ?: return
        val position = if (ended) duration else player.currentPosition
        // Écrit hors du viewModelScope pour survivre à la fermeture de l'écran.
        persistScope.launch { library.savePosition(video, position, duration) }
    }

    override fun onCleared() {
        savePosition()
        saveJob?.cancel()
        player.removeListener(listener)
        session.release()
        player.release()
    }

    private fun PlaybackInfo.toMediaItem(): MediaItem {
        val mime = when (streamType) {
            StreamType.HLS -> MimeTypes.APPLICATION_M3U8
            StreamType.DASH -> MimeTypes.APPLICATION_MPD
            StreamType.PROGRESSIVE -> null
        }
        return MediaItem.Builder()
            .setUri(streamUrl)
            .setMimeType(mime)
            .setMediaId(video.key)
            .setSubtitleConfigurations(subtitles.map {
                MediaItem.SubtitleConfiguration.Builder(Uri.parse(it.url))
                    .setMimeType(if (it.mimeType == "text/vtt") MimeTypes.TEXT_VTT else it.mimeType)
                    .setLanguage(it.language)
                    .setLabel(it.label)
                    .build()
            })
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(video.title)
                    .setArtist(video.channel?.name)
                    .setArtworkUri(video.thumbnailUrl?.let(Uri::parse))
                    .build()
            )
            .build()
    }

    private fun errorMessage(e: PlaybackException): String = when (e.errorCode) {
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT -> "Connexion perdue. Vérifie le réseau puis réessaie."
        PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
        PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND -> "Cette vidéo n'est plus disponible sur le serveur."
        PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
        PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED -> "Format vidéo non pris en charge par cet appareil."
        else -> "Lecture impossible (${e.errorCodeName})."
    }

    companion object {
        const val SEEK_MS = 10_000L
        private const val MAX_RETRIES = 3
        private val persistScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}
