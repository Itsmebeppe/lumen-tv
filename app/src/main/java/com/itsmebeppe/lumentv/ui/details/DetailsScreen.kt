package com.itsmebeppe.lumentv.ui.details

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import com.itsmebeppe.lumentv.core.result.UiState
import com.itsmebeppe.lumentv.ui.components.ErrorState
import com.itsmebeppe.lumentv.ui.components.LoadingShelves
import com.itsmebeppe.lumentv.ui.components.Thumbnail
import com.itsmebeppe.lumentv.ui.components.formatAgo
import com.itsmebeppe.lumentv.ui.components.formatDuration
import com.itsmebeppe.lumentv.ui.components.formatMs
import com.itsmebeppe.lumentv.ui.components.formatViews
import com.itsmebeppe.lumentv.ui.navigation.Navigator
import com.itsmebeppe.lumentv.ui.navigation.appViewModel
import com.itsmebeppe.lumentv.ui.theme.LumenColors
import com.itsmebeppe.lumentv.ui.theme.LumenDimens

@Composable
fun DetailsScreen(sourceId: String, videoId: String, navigator: Navigator) {
    val vm = appViewModel { DetailsViewModel(sourceId, videoId, it.videos, it.library) }
    val state by vm.state.collectAsStateWithLifecycle()

    when (val s = state) {
        UiState.Loading, UiState.Empty -> LoadingShelves(rows = 1)
        is UiState.Error -> ErrorState(s.message, onRetry = vm::load)
        is UiState.Success -> {
            val c = s.data
            val v = c.video
            val focus = remember { FocusRequester() }
            LaunchedEffect(v.key) { runCatching { focus.requestFocus() } }

            Box(Modifier.fillMaxSize()) {
                Thumbnail(v, Modifier.fillMaxSize())
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.horizontalGradient(
                            0f to LumenColors.Background, 0.45f to LumenColors.Background.copy(alpha = 0.92f),
                            1f to LumenColors.Background.copy(alpha = 0.25f),
                        )
                    )
                )
                Column(
                    Modifier.fillMaxHeight().width(720.dp)
                        .padding(start = LumenDimens.SafeHorizontal, top = 64.dp, bottom = LumenDimens.SafeVertical),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(v.title, style = MaterialTheme.typography.displaySmall, color = Color.White, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    val meta = listOfNotNull(
                        v.channel?.name, formatViews(v.views), formatAgo(v.publishedAt), formatDuration(v.durationSec).ifEmpty { null },
                    )
                    Text(meta.joinToString(" · "), style = MaterialTheme.typography.bodyLarge, color = LumenColors.TextSecondary)

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                        if (c.resume != null) {
                            Button(onClick = { navigator.play(v.sourceId, v.id) }, modifier = Modifier.focusRequester(focus)) {
                                Icon(Icons.Filled.PlayArrow, null)
                                Text("  Reprendre à ${formatMs(c.resume.positionMs)}")
                            }
                        } else {
                            Button(onClick = { navigator.play(v.sourceId, v.id) }, modifier = Modifier.focusRequester(focus)) {
                                Icon(Icons.Filled.PlayArrow, null)
                                Text("  Lecture")
                            }
                        }
                        OutlinedButton(onClick = { vm.toggleFavorite(v) }) {
                            Icon(if (c.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, null)
                            Text(if (c.isFavorite) "  Dans les favoris" else "  Favori")
                        }
                        if (v.channel != null) {
                            OutlinedButton(onClick = { vm.toggleSubscription(v) }) {
                                Icon(if (c.isSubscribed) Icons.Filled.Check else Icons.Filled.AccountBox, null)
                                Text(if (c.isSubscribed) "  Abonné" else "  S'abonner")
                            }
                            OutlinedButton(onClick = { navigator.openChannel(v.channel.sourceId, v.channel.id) }) {
                                Text("Voir la chaîne")
                            }
                        }
                    }
                    if (c.resume != null) {
                        OutlinedButton(onClick = { navigator.play(v.sourceId, v.id + RESTART_SUFFIX) }) {
                            Icon(Icons.Filled.Refresh, null)
                            Text("  Recommencer depuis le début")
                        }
                    }
                    v.description?.takeIf { it.isNotBlank() }?.let {
                        Text(
                            it, style = MaterialTheme.typography.bodyMedium, color = LumenColors.TextSecondary,
                            maxLines = 8, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

/** Ajouté à l'identifiant pour demander au lecteur de repartir de zéro. */
const val RESTART_SUFFIX = "#restart"
