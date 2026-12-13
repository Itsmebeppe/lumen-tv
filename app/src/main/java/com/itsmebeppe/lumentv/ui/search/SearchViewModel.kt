package com.itsmebeppe.lumentv.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itsmebeppe.lumentv.core.model.Video
import com.itsmebeppe.lumentv.core.result.UiState
import com.itsmebeppe.lumentv.core.result.toUserMessage
import com.itsmebeppe.lumentv.data.local.LibraryStore
import com.itsmebeppe.lumentv.data.repository.VideoRepository
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SearchResults(val query: String, val videos: List<Video>, val canLoadMore: Boolean)

@OptIn(FlowPreview::class, kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class SearchViewModel(
    private val repo: VideoRepository,
    private val library: LibraryStore,
) : ViewModel() {

    val query = MutableStateFlow("")

    /** Suggestions : recherches récentes si le champ est vide, sinon suggestions des sources (après 300 ms). */
    val suggestions: StateFlow<List<String>> = combine(
        query.debounce(300).distinctUntilChanged(),
        library.searchHistory,
    ) { q, history -> q to history }
        .mapLatest { (q, history) ->
            if (q.isBlank()) history.take(8)
            else {
                val local = history.filter { it.contains(q, ignoreCase = true) }
                (local + runCatching { repo.suggestions(q) }.getOrDefault(emptyList()))
                    .distinctBy { it.lowercase() }.filterNot { it.equals(q, ignoreCase = true) }.take(8)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _results = MutableStateFlow<UiState<SearchResults>?>(null)
    val results: StateFlow<UiState<SearchResults>?> = _results

    private var searchJob: Job? = null
    private var page = 0
    private var loadingMore = false

    fun onQueryChange(value: String) { query.value = value }

    fun submit(text: String = query.value) {
        val q = text.trim()
        if (q.isEmpty()) return
        query.value = q
        page = 0
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            library.addSearch(q)
            _results.value = UiState.Loading
            _results.value = runCatching { repo.search(q, 0) }.fold(
                onSuccess = { if (it.isEmpty()) UiState.Empty else UiState.Success(SearchResults(q, it, it.size >= 12)) },
                onFailure = { UiState.Error(it.toUserMessage()) },
            )
        }
    }

    fun loadMore() {
        val current = (_results.value as? UiState.Success)?.data ?: return
        if (!current.canLoadMore || loadingMore) return
        loadingMore = true
        viewModelScope.launch {
            val next = runCatching { repo.search(current.query, page + 1) }.getOrDefault(emptyList())
            page++
            val merged = (current.videos + next).distinctBy { it.key }
            _results.value = UiState.Success(current.copy(videos = merged, canLoadMore = next.isNotEmpty()))
            loadingMore = false
        }
    }
}
