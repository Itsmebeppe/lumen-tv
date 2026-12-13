package com.itsmebeppe.lumentv.ui.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itsmebeppe.lumentv.core.model.Video
import com.itsmebeppe.lumentv.core.model.WatchEntry
import com.itsmebeppe.lumentv.core.result.UiState
import com.itsmebeppe.lumentv.core.result.toUserMessage
import com.itsmebeppe.lumentv.data.local.LibraryStore
import com.itsmebeppe.lumentv.data.repository.VideoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DetailsContent(
    val video: Video,
    val isFavorite: Boolean,
    val isSubscribed: Boolean,
    val resume: WatchEntry?,
    /** Autres vidéos de la même chaîne (« Plus de … »). */
    val related: List<Video> = emptyList(),
    val progress: Map<String, Float> = emptyMap(),
)

class DetailsViewModel(
    private val sourceId: String,
    private val videoId: String,
    private val repo: VideoRepository,
    private val library: LibraryStore,
) : ViewModel() {

    private val video = MutableStateFlow<UiState<Video>>(UiState.Loading)
    private val related = MutableStateFlow<List<Video>>(emptyList())

    val state: StateFlow<UiState<DetailsContent>> =
        combine(video, library.favorites, library.subscriptions, library.history, related) { v, favs, subs, history, rel ->
            when (v) {
                is UiState.Success -> {
                    val key = v.data.key
                    UiState.Success(
                        DetailsContent(
                            video = v.data,
                            isFavorite = favs.any { it.key == key },
                            isSubscribed = v.data.channel?.let { c -> subs.any { it.key == c.key } } ?: false,
                            resume = history.firstOrNull { it.video.key == key }?.takeIf { it.isResumable },
                            related = rel.filter { it.key != key }.take(20),
                            progress = history.associate { it.video.key to it.progress },
                        )
                    )
                }
                is UiState.Error -> v
                UiState.Empty -> UiState.Empty
                UiState.Loading -> UiState.Loading
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    init { load() }

    fun load() {
        viewModelScope.launch {
            video.value = UiState.Loading
            val result = runCatching { repo.video(sourceId, videoId) }
            video.value = result.fold({ UiState.Success(it) }, { UiState.Error(it.toUserMessage()) })
            // Facultatif : si la chaîne ne répond pas, la page reste utilisable sans cette rangée.
            result.getOrNull()?.channel?.let { ch ->
                related.value = runCatching { repo.channel(ch.sourceId, ch.id).videos }.getOrDefault(emptyList())
            }
        }
    }

    fun toggleFavorite(v: Video) = viewModelScope.launch { library.toggleFavorite(v) }
    fun toggleSubscription(v: Video) = viewModelScope.launch { v.channel?.let { library.toggleSubscription(it) } }
}
