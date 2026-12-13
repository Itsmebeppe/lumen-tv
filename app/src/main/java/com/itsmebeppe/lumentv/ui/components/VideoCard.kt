package com.itsmebeppe.lumentv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.Glow
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.itsmebeppe.lumentv.core.model.Video
import com.itsmebeppe.lumentv.ui.theme.LumenColors
import com.itsmebeppe.lumentv.ui.theme.LumenDimens

private val CardShape = RoundedCornerShape(LumenDimens.CardRadius)

/** Au-delà de ce seuil, la vidéo est considérée comme vue. */
const val WATCHED_THRESHOLD = 0.95f

/**
 * Carte vidéo 16:9 : titre, année et durée posés sur l'image, badge « VU » et barre de reprise.
 * Au focus, elle s'agrandit avec un halo violet.
 * [width] = null pour remplir la cellule d'une grille.
 */
@Composable
fun VideoCard(
    video: Video,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp? = LumenDimens.CardWidth,
    progress: Float? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val watched = progress != null && progress >= WATCHED_THRESHOLD
    Card(
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = (if (width != null) modifier.width(width) else modifier.fillMaxWidth()).aspectRatio(16f / 9f),
        shape = CardDefaults.shape(CardShape),
        scale = CardDefaults.scale(focusedScale = 1.08f),
        border = CardDefaults.border(
            border = Border(BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)), shape = CardShape),
            focusedBorder = Border(BorderStroke(2.dp, LumenColors.AccentSoft), shape = CardShape),
        ),
        glow = CardDefaults.glow(focusedGlow = Glow(elevationColor = LumenColors.Accent.copy(alpha = 0.6f), elevation = 16.dp)),
        colors = CardDefaults.colors(containerColor = LumenColors.Surface),
    ) {
        Box(Modifier.fillMaxSize()) {
            Thumbnail(video, Modifier.fillMaxSize(), showTitle = false)
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(0f to Color.Transparent, 0.45f to Color.Transparent, 1f to Color(0xE6120E1C))
                )
            )
            if (watched) WatchedBadge(Modifier.align(Alignment.TopStart).padding(10.dp))
            Column(
                Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val meta = videoMeta(video)
                if (meta.isNotEmpty()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = LumenColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (progress != null && progress > 0f && !watched) {
                Box(
                    Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.dp)
                        .background(Color.White.copy(alpha = 0.18f))
                ) {
                    Box(Modifier.fillMaxWidth(progress).height(3.dp).background(LumenColors.Accent))
                }
            }
        }
    }
}

/** « 2026 · 12 min · Chaîne » */
fun videoMeta(video: Video, withChannel: Boolean = true): String =
    listOfNotNull(
        formatYear(video.publishedAt),
        formatRuntime(video.durationSec),
        if (withChannel) video.channel?.name else null,
    ).joinToString(" · ")

@Composable
fun WatchedBadge(modifier: Modifier = Modifier) {
    Text(
        text = "VU",
        style = MaterialTheme.typography.labelSmall,
        color = Color.White,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(LumenColors.Accent.copy(alpha = 0.85f))
            .padding(horizontal = 7.dp, vertical = 2.dp),
    )
}

/** Miniature chargée par Coil, avec un visuel de repli violet si la vidéo n'en a pas. */
@Composable
fun Thumbnail(
    video: Video,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    showTitle: Boolean = true,
) {
    if (video.thumbnailUrl.isNullOrBlank()) {
        Box(modifier.background(placeholderBrush(video.key)), contentAlignment = Alignment.Center) {
            if (showTitle) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.9f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
    } else {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current).data(video.thumbnailUrl).build(),
            contentDescription = null,
            contentScale = contentScale,
            modifier = modifier.background(LumenColors.Surface),
        )
    }
}

private val PlaceholderPalettes = listOf(
    listOf(Color(0xFF4B2E83), Color(0xFF1E1638)),
    listOf(Color(0xFF2E3F83), Color(0xFF161B38)),
    listOf(Color(0xFF7A2E6E), Color(0xFF26142E)),
    listOf(Color(0xFF2E6E7A), Color(0xFF14262E)),
    listOf(Color(0xFF5A3C9E), Color(0xFF2A1A3E)),
)

/** Dégradé de repli, stable pour une même vidéo. */
private fun placeholderBrush(key: String): Brush =
    Brush.linearGradient(PlaceholderPalettes[Math.floorMod(key.hashCode(), PlaceholderPalettes.size)])
