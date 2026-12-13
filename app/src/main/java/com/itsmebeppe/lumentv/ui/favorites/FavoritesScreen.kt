package com.itsmebeppe.lumentv.ui.favorites

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.itsmebeppe.lumentv.core.model.Video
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

class FavoritesViewModel(private val library: LibraryStore) : ViewModel() {
    val favorites: StateFlow<List<Video>?> = library.favorites.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    fun remove(video: Video) = viewModelScope.launch { library.toggleFavorite(video) }
}

@Composable
fun FavoritesScreen(navigator: Navigator) {
    val vm = appViewModel { FavoritesViewModel(it.library) }
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val list = favorites ?: return
    if (list.isEmpty()) {
        EmptyState("Aucun favori", "Ajoute une vidéo à tes favoris depuis sa page de détails.")
        return
    }
    VideoGrid(
        videos = list,
        onVideoClick = { navigator.openVideo(it.sourceId, it.id) },
        onVideoLongClick = { vm.remove(it) },
        header = {
            fullWidthItem("title") { ScreenTitle("Favoris") }
            fullWidthItem("hint") {
                Text("Appui long sur une vidéo pour la retirer.", style = MaterialTheme.typography.bodySmall,
                    color = LumenColors.TextSecondary, modifier = Modifier.padding(bottom = 4.dp))
            }
        },
    )
}
