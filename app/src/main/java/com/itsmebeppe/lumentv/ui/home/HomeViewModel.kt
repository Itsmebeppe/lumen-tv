package com.itsmebeppe.lumentv.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itsmebeppe.lumentv.core.model.Video
import com.itsmebeppe.lumentv.core.model.VideoShelf
import com.itsmebeppe.lumentv.core.result.UiState
import com.itsmebeppe.lumentv.core.result.toUserMessage
import com.itsmebeppe.lumentv.data.local.LibraryStore
import com.itsmebeppe.lumentv.data.prefs.SettingsStore
import com.itsmebeppe.lumentv.data.repository.VideoRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeContent(
    val featured: Video?,
    val shelves: List<VideoShelf>,
    val progress: Map<String, Float>,
)

class HomeViewModel(
    private val repo: VideoRepository,
    library: LibraryStore,
    settings: SettingsStore,
) : ViewModel() {

    private val remote = MutableStateFlow<UiState<List<VideoShelf>>>(UiState.Loading)
    private var loadJob: Job? = null

    val state: StateFlow<UiState<HomeContent>> = combine(remote, library.history) { r, history ->
        val progress = history.associate { it.video.key to it.progress }
        val resume = history.filter { it.isResumable }.map { it.video }.take(20)
        when (r) {
            is UiState.Success -> {
                val resumeShelf = if (resume.isNotEmpty()) listOf(VideoShelf("resume", "Continuer à regarder", resume)) else emptyList()
                val featured = r.data.firstOrNull { it.id == "pt-trending" }?.videos?.firstOrNull()
                    ?: r.data.firstOrNull()?.videos?.firstOrNull()
                UiState.Success(HomeContent(featured, resumeShelf + r.data, progress))
            }
            is UiState.Error -> if (resume.isNotEmpty()) {
                // Hors ligne : on garde au moins « Continuer à regarder ».
                UiState.Success(HomeContent(null, listOf(VideoShelf("resume", "Continuer à regarder", resume)), progress))
            } else r
            UiState.Empty -> UiState.Empty
            UiState.Loading -> UiState.Loading
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    init {
        // Recharge automatiquement quand l'instance PeerTube ou le catalogue changent.
        viewModelScope.launch {
            settings.settings.map { it.peertubeInstance to it.catalogUrl }.distinctUntilChanged().collect { refresh() }
        }
    }

    fun refresh() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            if (remote.value !is UiState.Success) remote.value = UiState.Loading
            remote.value = runCatching { repo.home() }.fold(
                onSuccess = { if (it.isEmpty()) UiState.Empty else UiState.Success(it) },
                onFailure = { UiState.Error(it.toUserMessage()) },
            )
        }
    }
}
