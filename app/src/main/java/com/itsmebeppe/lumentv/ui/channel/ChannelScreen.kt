package com.itsmebeppe.lumentv.ui.channel

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.tv.material3.Button
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.itsmebeppe.lumentv.core.model.ChannelPage
import com.itsmebeppe.lumentv.core.result.UiState
import com.itsmebeppe.lumentv.core.result.toUserMessage
import com.itsmebeppe.lumentv.data.local.LibraryStore
import com.itsmebeppe.lumentv.data.repository.VideoRepository
import com.itsmebeppe.lumentv.ui.components.ErrorState
import com.itsmebeppe.lumentv.ui.components.LoadingShelves
import com.itsmebeppe.lumentv.ui.components.VideoGrid
import com.itsmebeppe.lumentv.ui.components.fullWidthItem
import com.itsmebeppe.lumentv.ui.navigation.Navigator
import com.itsmebeppe.lumentv.ui.navigation.appViewModel
import com.itsmebeppe.lumentv.ui.theme.LumenColors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ChannelViewModel(
    private val sourceId: String,
    private val channelId: String,
    private val repo: VideoRepository,
    private val library: LibraryStore,
) : ViewModel() {
    val state = MutableStateFlow<UiState<ChannelPage>>(UiState.Loading)
    val isSubscribed = library.subscriptions.map { subs -> subs.any { it.sourceId == sourceId && it.id == channelId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    init { load() }

    fun load() = viewModelScope.launch {
        state.value = UiState.Loading
        state.value = runCatching { repo.channel(sourceId, channelId) }
            .fold({ UiState.Success(it) }, { UiState.Error(it.toUserMessage()) })
    }

    fun toggleSubscription(page: ChannelPage) = viewModelScope.launch { library.toggleSubscription(page.channel) }
}

@Composable
fun ChannelScreen(sourceId: String, channelId: String, navigator: Navigator) {
    val vm = appViewModel { ChannelViewModel(sourceId, channelId, it.videos, it.library) }
    val state by vm.state.collectAsStateWithLifecycle()
    val subscribed by vm.isSubscribed.collectAsStateWithLifecycle()

    when (val s = state) {
        UiState.Loading, UiState.Empty -> LoadingShelves()
        is UiState.Error -> ErrorState(s.message, onRetry = { vm.load() })
        is UiState.Success -> {
            val page = s.data
            VideoGrid(
                videos = page.videos,
                onVideoClick = { navigator.openVideo(it.sourceId, it.id) },
                header = {
                    fullWidthItem("channel-header") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                            modifier = Modifier.padding(bottom = 16.dp),
                        ) {
                            Box(Modifier.size(96.dp).clip(CircleShape).background(LumenColors.SurfaceHigh)) {
                                page.channel.avatarUrl?.let {
                                    AsyncImage(model = it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(96.dp))
                                }
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(page.channel.name, style = MaterialTheme.typography.displaySmall)
                                page.description?.takeIf { it.isNotBlank() }?.let {
                                    Text(
                                        it, style = MaterialTheme.typography.bodyMedium, color = LumenColors.TextSecondary,
                                        maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 900.dp),
                                    )
                                }
                            }
                            Button(onClick = { vm.toggleSubscription(page) }) {
                                Icon(if (subscribed) Icons.Filled.Check else Icons.Filled.Add, null)
                                Text(if (subscribed) "  Abonné" else "  S'abonner")
                            }
                        }
                    }
                },
            )
        }
    }
}
