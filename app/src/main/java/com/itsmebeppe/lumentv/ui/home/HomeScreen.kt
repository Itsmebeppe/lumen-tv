package com.itsmebeppe.lumentv.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Button
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.Text
import com.itsmebeppe.lumentv.core.model.Video
import com.itsmebeppe.lumentv.core.result.UiState
import com.itsmebeppe.lumentv.ui.components.EmptyState
import com.itsmebeppe.lumentv.ui.components.ErrorState
import com.itsmebeppe.lumentv.ui.components.LoadingShelves
import com.itsmebeppe.lumentv.ui.components.Shelf
import com.itsmebeppe.lumentv.ui.components.Thumbnail
import com.itsmebeppe.lumentv.ui.components.formatAgo
import com.itsmebeppe.lumentv.ui.components.formatDuration
import com.itsmebeppe.lumentv.ui.navigation.Navigator
import com.itsmebeppe.lumentv.ui.navigation.appViewModel
import com.itsmebeppe.lumentv.ui.theme.LumenColors
import com.itsmebeppe.lumentv.ui.theme.LumenDimens

@Composable
fun HomeScreen(navigator: Navigator) {
    val vm = appViewModel { HomeViewModel(it.videos, it.library, it.settings) }
    val state by vm.state.collectAsStateWithLifecycle()

    when (val s = state) {
        UiState.Loading -> LoadingShelves()
        UiState.Empty -> EmptyState("Rien à afficher", "Aucune vidéo trouvée. Change d'instance PeerTube dans les Réglages.")
        is UiState.Error -> ErrorState(s.message, onRetry = vm::refresh)
        is UiState.Success -> HomeContentView(
            content = s.data,
            onOpen = { navigator.openVideo(it.sourceId, it.id) },
            onPlay = { navigator.play(it.sourceId, it.id) },
        )
    }
}

@Composable
internal fun HomeContentView(content: HomeContent, onOpen: (Video) -> Unit, onPlay: (Video) -> Unit) {
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { firstFocus.requestFocus() } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(36.dp),
    ) {
        content.featured?.let { featured ->
            item(key = "featured") {
                FeaturedBanner(featured, onPlay = { onPlay(featured) }, onDetails = { onOpen(featured) }, playFocus = firstFocus)
            }
        }
        items(content.shelves, key = { it.id }) { shelf ->
            Shelf(
                title = shelf.title,
                videos = shelf.videos,
                // « Reprendre la lecture » lance directement le lecteur.
                onVideoClick = if (shelf.id == "resume") onPlay else onOpen,
                progressFor = { content.progress[it.key] },
                modifier = if (content.featured == null && shelf == content.shelves.first()) Modifier.padding(top = LumenDimens.SafeVertical) else Modifier,
            )
        }
    }
}

/** Bandeau vedette 16:9 avec image en fond et dégradé. */
@Composable
private fun FeaturedBanner(video: Video, onPlay: () -> Unit, onDetails: () -> Unit, playFocus: FocusRequester) {
    Box(Modifier.fillMaxWidth().height(420.dp)) {
        Thumbnail(video, Modifier.fillMaxSize())
        Box(
            Modifier.fillMaxSize().background(
                Brush.horizontalGradient(listOf(LumenColors.Background, LumenColors.Background.copy(alpha = 0.7f), Color.Transparent))
            )
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent, LumenColors.Background))
            )
        )
        Column(
            Modifier.align(Alignment.BottomStart).padding(start = LumenDimens.SafeHorizontal, bottom = 24.dp).widthIn(max = 640.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("À la une", style = MaterialTheme.typography.labelLarge, color = LumenColors.Accent)
            Text(
                video.title, style = MaterialTheme.typography.displaySmall, color = Color.White,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            val meta = listOfNotNull(video.channel?.name, formatAgo(video.publishedAt), formatDuration(video.durationSec).ifEmpty { null })
            Text(meta.joinToString(" · "), style = MaterialTheme.typography.bodyMedium, color = LumenColors.TextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 8.dp)) {
                Button(onClick = onPlay, modifier = Modifier.focusRequester(playFocus)) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Text("  Lecture")
                }
                OutlinedButton(onClick = onDetails) {
                    Icon(Icons.Filled.Info, contentDescription = null)
                    Text("  Détails")
                }
            }
        }
    }
}
