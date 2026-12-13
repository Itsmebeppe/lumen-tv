package com.itsmebeppe.lumentv.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.itsmebeppe.lumentv.core.model.Video
import com.itsmebeppe.lumentv.core.result.UiState
import com.itsmebeppe.lumentv.ui.components.EmptyState
import com.itsmebeppe.lumentv.ui.components.ErrorState
import com.itsmebeppe.lumentv.ui.components.LoadingShelves
import com.itsmebeppe.lumentv.ui.components.PillButton
import com.itsmebeppe.lumentv.ui.components.Shelf
import com.itsmebeppe.lumentv.ui.components.Thumbnail
import com.itsmebeppe.lumentv.ui.components.TopBar
import com.itsmebeppe.lumentv.ui.components.videoMeta
import com.itsmebeppe.lumentv.ui.navigation.Navigator
import com.itsmebeppe.lumentv.ui.navigation.appViewModel
import com.itsmebeppe.lumentv.ui.theme.LumenColors
import com.itsmebeppe.lumentv.ui.theme.LumenDimens
import java.time.LocalDateTime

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
internal fun HomeContentView(
    content: HomeContent,
    onOpen: (Video) -> Unit,
    onPlay: (Video) -> Unit,
    fixedTime: LocalDateTime? = null,
) {
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { firstFocus.requestFocus() } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item(key = "top") { TopBar(title = "Lumen TV", fixedTime = fixedTime) }
        content.featured?.let { featured ->
            item(key = "featured") {
                FeaturedBanner(featured, onPlay = { onPlay(featured) }, onDetails = { onOpen(featured) }, playFocus = firstFocus)
            }
        }
        items(content.shelves, key = { it.id }) { shelf ->
            Shelf(
                title = shelf.title,
                videos = shelf.videos,
                // « Continuer à regarder » lance directement le lecteur.
                onVideoClick = if (shelf.id == "resume") onPlay else onOpen,
                progressFor = { content.progress[it.key] },
            )
        }
    }
}

/** Bandeau « À la une » : grande carte arrondie, image à droite fondue dans le violet. */
@Composable
private fun FeaturedBanner(video: Video, onPlay: () -> Unit, onDetails: () -> Unit, playFocus: FocusRequester) {
    val shape = RoundedCornerShape(24.dp)
    Box(
        Modifier
            .padding(horizontal = LumenDimens.SafeHorizontal)
            .fillMaxWidth()
            .height(250.dp)
            .clip(shape)
            .background(LumenColors.Surface)
            .border(1.dp, Color.White.copy(alpha = 0.08f), shape)
    ) {
        Thumbnail(video, Modifier.align(Alignment.CenterEnd).fillMaxHeight().fillMaxWidth(0.68f), showTitle = false)
        Box(
            Modifier.fillMaxSize().background(
                Brush.horizontalGradient(
                    0f to LumenColors.Surface, 0.34f to LumenColors.Surface, 0.6f to LumenColors.Surface.copy(alpha = 0.55f),
                    1f to Color.Transparent,
                )
            )
        )
        Column(
            Modifier.align(Alignment.CenterStart).padding(start = 32.dp, end = 24.dp).widthIn(max = 520.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("À LA UNE", style = MaterialTheme.typography.labelSmall, color = LumenColors.AccentSoft)
            Text(
                video.title, style = MaterialTheme.typography.displaySmall, color = Color.White,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            val meta = videoMeta(video)
            if (meta.isNotEmpty()) Text(meta, style = MaterialTheme.typography.bodyMedium, color = LumenColors.TextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 6.dp)) {
                PillButton("Lecture", onClick = onPlay, icon = Icons.Filled.PlayArrow, primary = true, modifier = Modifier.focusRequester(playFocus))
                PillButton("Détails", onClick = onDetails, icon = Icons.Filled.Info)
            }
        }
    }
}
