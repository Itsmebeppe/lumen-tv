package com.itsmebeppe.lumentv.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.Text
import com.itsmebeppe.lumentv.core.model.Channel
import com.itsmebeppe.lumentv.core.model.Video
import com.itsmebeppe.lumentv.core.model.WatchEntry
import com.itsmebeppe.lumentv.data.local.LibraryStore
import com.itsmebeppe.lumentv.ui.components.ChannelChip
import com.itsmebeppe.lumentv.ui.components.EmptyState
import com.itsmebeppe.lumentv.ui.components.ScreenTitle
import com.itsmebeppe.lumentv.ui.components.Shelf
import com.itsmebeppe.lumentv.ui.navigation.Navigator
import com.itsmebeppe.lumentv.ui.navigation.Routes
import com.itsmebeppe.lumentv.ui.navigation.appViewModel
import com.itsmebeppe.lumentv.ui.theme.LumenColors
import com.itsmebeppe.lumentv.ui.theme.LumenDimens
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class LibraryContent(
    val history: List<WatchEntry>,
    val favorites: List<Video>,
    val subscriptions: List<Channel>,
)

class LibraryViewModel(library: LibraryStore) : ViewModel() {
    val state: StateFlow<LibraryContent?> =
        combine(library.history, library.favorites, library.subscriptions) { h, f, s -> LibraryContent(h, f, s) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@Composable
fun LibraryScreen(navigator: Navigator) {
    val vm = appViewModel { LibraryViewModel(it.library) }
    val content by vm.state.collectAsStateWithLifecycle()
    val c = content ?: return

    if (c.history.isEmpty() && c.favorites.isEmpty() && c.subscriptions.isEmpty()) {
        EmptyState("Ta bibliothèque est vide", "Les vidéos regardées, tes favoris et tes abonnements apparaîtront ici.")
        return
    }
    val progress = c.history.associate { it.video.key to it.progress }
    val resume = c.history.filter { it.isResumable }.map { it.video }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = LumenDimens.SafeVertical, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(32.dp),
    ) {
        item { ScreenTitle("Bibliothèque", Modifier.padding(horizontal = LumenDimens.SafeHorizontal)) }
        if (resume.isNotEmpty()) item("resume") {
            Shelf("Continuer à regarder", resume, onVideoClick = { navigator.play(it.sourceId, it.id) }, progressFor = { progress[it.key] })
        }
        if (c.favorites.isNotEmpty()) item("favorites") {
            Shelf("Favoris", c.favorites.take(20), onVideoClick = { navigator.openVideo(it.sourceId, it.id) })
        }
        if (c.history.isNotEmpty()) item("history") {
            Shelf("Vu récemment", c.history.take(20).map { it.video }, onVideoClick = { navigator.openVideo(it.sourceId, it.id) }, progressFor = { progress[it.key] })
        }
        if (c.subscriptions.isNotEmpty()) item("subs") {
            androidx.compose.foundation.layout.Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Chaînes suivies", style = MaterialTheme.typography.titleLarge, color = LumenColors.TextPrimary,
                    modifier = Modifier.padding(start = LumenDimens.SafeHorizontal))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = LumenDimens.SafeHorizontal, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(c.subscriptions, key = { it.key }) { ch -> ChannelChip(ch, onClick = { navigator.openChannel(ch.sourceId, ch.id) }) }
                }
            }
        }
        item("links") {
            Row(Modifier.padding(horizontal = LumenDimens.SafeHorizontal), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { navigator.openTopLevel(Routes.HISTORY) }) { Text("Tout l'historique") }
                OutlinedButton(onClick = { navigator.openTopLevel(Routes.FAVORITES) }) { Text("Tous les favoris") }
            }
        }
    }
}
