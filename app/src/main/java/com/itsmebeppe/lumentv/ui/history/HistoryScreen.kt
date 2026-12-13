package com.itsmebeppe.lumentv.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.Text
import com.itsmebeppe.lumentv.core.model.WatchEntry
import com.itsmebeppe.lumentv.data.local.LibraryStore
import com.itsmebeppe.lumentv.ui.components.EmptyState
import com.itsmebeppe.lumentv.ui.components.ScreenTitle
import com.itsmebeppe.lumentv.ui.components.VideoGrid
import com.itsmebeppe.lumentv.ui.components.fullWidthItem
import com.itsmebeppe.lumentv.ui.navigation.Navigator
import com.itsmebeppe.lumentv.ui.navigation.appViewModel
import com.itsmebeppe.lumentv.ui.theme.LumenColors
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HistoryViewModel(private val library: LibraryStore) : ViewModel() {
    val history: StateFlow<List<WatchEntry>?> = library.history.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    fun remove(key: String) = viewModelScope.launch { library.removeFromHistory(key) }
    fun clear() = viewModelScope.launch { library.clearHistory() }
}

@Composable
fun HistoryScreen(navigator: Navigator) {
    val vm = appViewModel { HistoryViewModel(it.library) }
    val history by vm.history.collectAsStateWithLifecycle()
    val list = history ?: return
    if (list.isEmpty()) {
        EmptyState("Aucun historique", "Les vidéos que tu regardes apparaîtront ici, avec leur progression.")
        return
    }
    val progress = list.associate { it.video.key to it.progress }
    VideoGrid(
        videos = list.map { it.video },
        onVideoClick = { navigator.openVideo(it.sourceId, it.id) },
        onVideoLongClick = { vm.remove(it.key) },
        progressFor = { progress[it.key] },
        header = {
            fullWidthItem("header") {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    ScreenTitle("Historique", Modifier.weight(1f))
                    OutlinedButton(onClick = { vm.clear() }) {
                        Icon(Icons.Filled.Delete, null); Text("  Tout effacer")
                    }
                }
            }
            fullWidthItem("hint") {
                Text("Appui long sur une vidéo pour la retirer.", style = MaterialTheme.typography.bodySmall,
                    color = LumenColors.TextSecondary, modifier = Modifier.padding(bottom = 4.dp))
            }
        },
    )
}
