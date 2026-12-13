package com.itsmebeppe.lumentv.ui.subscriptions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.itsmebeppe.lumentv.core.model.Channel
import com.itsmebeppe.lumentv.core.model.Video
import com.itsmebeppe.lumentv.core.result.UiState
import com.itsmebeppe.lumentv.core.result.toUserMessage
import com.itsmebeppe.lumentv.data.local.LibraryStore
import com.itsmebeppe.lumentv.data.repository.VideoRepository
import com.itsmebeppe.lumentv.ui.components.ChannelChip
import com.itsmebeppe.lumentv.ui.components.EmptyState
import com.itsmebeppe.lumentv.ui.components.ErrorState
import com.itsmebeppe.lumentv.ui.components.LoadingShelves
import com.itsmebeppe.lumentv.ui.components.ScreenTitle
import com.itsmebeppe.lumentv.ui.components.VideoGrid
import com.itsmebeppe.lumentv.ui.components.fullWidthItem
import com.itsmebeppe.lumentv.ui.navigation.Navigator
import com.itsmebeppe.lumentv.ui.navigation.appViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

data class SubscriptionFeed(val channels: List<Channel>, val videos: List<Video>)

@OptIn(ExperimentalCoroutinesApi::class)
class SubscriptionsViewModel(private val repo: VideoRepository, library: LibraryStore) : ViewModel() {
    private val reload = MutableStateFlow(0)

    /** Dernières vidéos de toutes les chaînes suivies, de la plus récente à la plus ancienne. */
    val state: StateFlow<UiState<SubscriptionFeed>> =
        combine(library.subscriptions.distinctUntilChanged(), reload) { subs, _ -> subs }
            .flatMapLatest { subs ->
                flow<UiState<SubscriptionFeed>> {
                    if (subs.isEmpty()) { emit(UiState.Empty); return@flow }
                    emit(UiState.Loading)
                    val result = runCatching {
                        coroutineScope {
                            subs.map { c -> async { runCatching { repo.channel(c.sourceId, c.id).videos.take(12) }.getOrDefault(emptyList()) } }
                                .awaitAll().flatten()
                        }
                    }
                    emit(result.fold(
                        onSuccess = { videos ->
                            UiState.Success(SubscriptionFeed(subs, videos.sortedByDescending { it.publishedAt.orEmpty() }.distinctBy { it.key }))
                        },
                        onFailure = { UiState.Error(it.toUserMessage()) },
                    ))
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    fun refresh() { reload.value++ }
}

@Composable
fun SubscriptionsScreen(navigator: Navigator) {
    val vm = appViewModel { SubscriptionsViewModel(it.videos, it.library) }
    val state by vm.state.collectAsStateWithLifecycle()

    when (val s = state) {
        UiState.Loading -> LoadingShelves()
        UiState.Empty -> EmptyState(
            "Aucun abonnement",
            "Ouvre une vidéo puis choisis « S'abonner » pour retrouver ici les nouveautés de ses chaînes. Les abonnements restent sur ta TV.",
        )
        is UiState.Error -> ErrorState(s.message, onRetry = vm::refresh)
        is UiState.Success -> VideoGrid(
            videos = s.data.videos,
            onVideoClick = { navigator.openVideo(it.sourceId, it.id) },
            header = {
                fullWidthItem("title") { ScreenTitle("Abonnements") }
                fullWidthItem("channels") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(vertical = 8.dp),
                        modifier = Modifier.padding(bottom = 8.dp),
                    ) {
                        items(s.data.channels, key = { it.key }) { c ->
                            ChannelChip(c, onClick = { navigator.openChannel(c.sourceId, c.id) })
                        }
                    }
                }
            },
        )
    }
}
