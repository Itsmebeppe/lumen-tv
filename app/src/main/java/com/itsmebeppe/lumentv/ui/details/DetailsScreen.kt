package com.itsmebeppe.lumentv.ui.details

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.itsmebeppe.lumentv.core.model.Channel
import com.itsmebeppe.lumentv.core.model.Video
import com.itsmebeppe.lumentv.core.result.UiState
import com.itsmebeppe.lumentv.ui.components.ErrorState
import com.itsmebeppe.lumentv.ui.components.LoadingShelves
import com.itsmebeppe.lumentv.ui.components.PillButton
import com.itsmebeppe.lumentv.ui.components.Shelf
import com.itsmebeppe.lumentv.ui.components.Thumbnail
import com.itsmebeppe.lumentv.ui.components.TopBar
import com.itsmebeppe.lumentv.ui.components.formatMs
import com.itsmebeppe.lumentv.ui.components.formatViews
import com.itsmebeppe.lumentv.ui.components.videoMeta
import com.itsmebeppe.lumentv.ui.navigation.Navigator
import com.itsmebeppe.lumentv.ui.navigation.appViewModel
import com.itsmebeppe.lumentv.ui.theme.LumenColors
import com.itsmebeppe.lumentv.ui.theme.LumenDimens
import java.time.LocalDateTime

@Composable
fun DetailsScreen(sourceId: String, videoId: String, navigator: Navigator) {
    val vm = appViewModel { DetailsViewModel(sourceId, videoId, it.videos, it.library) }
    val state by vm.state.collectAsStateWithLifecycle()

    when (val s = state) {
        UiState.Loading, UiState.Empty -> LoadingShelves(rows = 1)
        is UiState.Error -> ErrorState(s.message, onRetry = vm::load)
        is UiState.Success -> {
            val v = s.data.video
            DetailsContentView(
                content = s.data,
                onPlay = { navigator.play(v.sourceId, v.id) },
                onRestart = { navigator.play(v.sourceId, v.id + RESTART_SUFFIX) },
                onToggleFavorite = { vm.toggleFavorite(v) },
                onToggleSubscription = { vm.toggleSubscription(v) },
                onOpenChannel = { ch -> navigator.openChannel(ch.sourceId, ch.id) },
                onOpenVideo = { navigator.openVideo(it.sourceId, it.id) },
            )
        }
    }
}

/** Page vidéo : visuel arrondi à gauche, infos et actions à droite, puis « Plus de [chaîne] ». */
@Composable
internal fun DetailsContentView(
    content: DetailsContent,
    onPlay: () -> Unit,
    onRestart: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleSubscription: () -> Unit,
    onOpenChannel: (Channel) -> Unit,
    onOpenVideo: (Video) -> Unit,
    fixedTime: LocalDateTime? = null,
) {
    val v = content.video
    val focus = remember { FocusRequester() }
    LaunchedEffect(v.key) { runCatching { focus.requestFocus() } }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(key = "top") { TopBar(title = null, fixedTime = fixedTime) }
        item(key = "header") {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = LumenDimens.SafeHorizontal),
                horizontalArrangement = Arrangement.spacedBy(32.dp),
            ) {
                Box(
                    Modifier.width(340.dp).aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
                ) {
                    Thumbnail(v, Modifier.fillMaxSize())
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(v.title, style = MaterialTheme.typography.displaySmall, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    val meta = listOfNotNull(videoMeta(v, withChannel = false).ifEmpty { null }, formatViews(v.views))
                    if (meta.isNotEmpty()) {
                        Text(meta.joinToString(" · "), style = MaterialTheme.typography.bodyLarge, color = LumenColors.TextSecondary)
                    }
                    v.description?.takeIf { it.isNotBlank() }?.let {
                        Text(
                            it, style = MaterialTheme.typography.bodyMedium, color = LumenColors.TextPrimary.copy(alpha = 0.8f),
                            maxLines = 4, overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 6.dp)) {
                        PillButton(
                            text = if (content.resume != null) "Reprendre à ${formatMs(content.resume.positionMs)}" else "Lecture",
                            onClick = onPlay, icon = Icons.Filled.PlayArrow, primary = true,
                            modifier = Modifier.focusRequester(focus),
                        )
                        if (content.resume != null) {
                            PillButton("Depuis le début", onClick = onRestart, icon = Icons.Filled.Refresh)
                        }
                        PillButton(
                            text = if (content.isFavorite) "Dans les favoris" else "Favori",
                            onClick = onToggleFavorite,
                            icon = if (content.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        )
                    }
                    v.channel?.let { ch ->
                        ChannelRow(ch, content.isSubscribed, onToggleSubscription, onOpen = { onOpenChannel(ch) })
                    }
                }
            }
        }
        if (content.related.isNotEmpty()) {
            item(key = "related") {
                Shelf(
                    title = "Plus de ${v.channel?.name ?: "cette chaîne"}",
                    videos = content.related,
                    onVideoClick = onOpenVideo,
                    progressFor = { content.progress[it.key] },
                )
            }
        }
    }
}

/** Avatar rond de la chaîne (comme les portraits du casting), avec S'abonner. */
@Composable
private fun ChannelRow(channel: Channel, subscribed: Boolean, onToggleSubscription: () -> Unit, onOpen: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.padding(top = 8.dp),
    ) {
        Card(
            onClick = onOpen,
            modifier = Modifier.size(52.dp),
            shape = CardDefaults.shape(CircleShape),
            colors = CardDefaults.colors(containerColor = LumenColors.SurfaceHigh),
            border = CardDefaults.border(
                focusedBorder = androidx.tv.material3.Border(BorderStroke(2.dp, LumenColors.AccentSoft), shape = CircleShape),
            ),
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (channel.avatarUrl.isNullOrBlank()) {
                    Text(
                        channel.name.take(1).uppercase(),
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                    )
                } else {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current).data(channel.avatarUrl).build(),
                        contentDescription = channel.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().background(LumenColors.SurfaceHigh),
                    )
                }
            }
        }
        Column(Modifier.weight(1f, fill = false)) {
            Text(channel.name, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("Chaîne", style = MaterialTheme.typography.bodySmall, color = LumenColors.TextSecondary)
        }
        PillButton(
            text = if (subscribed) "Abonné" else "S'abonner",
            onClick = onToggleSubscription,
            icon = if (subscribed) Icons.Filled.Check else Icons.Filled.AccountBox,
        )
    }
}

/** Ajouté à l'identifiant pour demander au lecteur de repartir de zéro. */
const val RESTART_SUFFIX = "#restart"
