package com.itsmebeppe.lumentv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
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
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.itsmebeppe.lumentv.core.model.Video
import com.itsmebeppe.lumentv.ui.theme.LumenColors

private val CardShape = RoundedCornerShape(12.dp)

/**
 * Carte vidéo 16:9 : s'agrandit légèrement au focus avec un contour lumineux.
 * [width] = null pour remplir la cellule d'une grille.
 */
@Composable
fun VideoCard(
    video: Video,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp? = 300.dp,
    progress: Float? = null,
    onLongClick: (() -> Unit)? = null,
) {
    var focused by remember { mutableStateOf(false) }
    Column(
        modifier = (if (width != null) modifier.width(width) else modifier.fillMaxWidth()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Card(
            onClick = onClick,
            onLongClick = onLongClick,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .onFocusChanged { focused = it.hasFocus || it.isFocused },
            shape = CardDefaults.shape(CardShape),
            scale = CardDefaults.scale(focusedScale = 1.06f),
            border = CardDefaults.border(
                focusedBorder = Border(BorderStroke(3.dp, Color.White), shape = CardShape),
            ),
            colors = CardDefaults.colors(containerColor = LumenColors.Surface),
        ) {
            Box(Modifier.fillMaxSize()) {
                Thumbnail(video, Modifier.fillMaxSize())
                val d = formatDuration(video.durationSec)
                if (d.isNotEmpty()) {
                    Text(
                        text = d,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.Black.copy(alpha = 0.75f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                if (progress != null && progress > 0f) {
                    Box(
                        Modifier.align(Alignment.BottomStart).fillMaxWidth().height(4.dp)
                            .background(Color.White.copy(alpha = 0.25f))
                    ) {
                        Box(Modifier.fillMaxWidth(progress).height(4.dp).background(LumenColors.Accent))
                    }
                }
            }
        }
        Column(Modifier.padding(horizontal = 2.dp)) {
            Text(
                text = video.title,
                style = MaterialTheme.typography.titleSmall,
                color = if (focused) Color.White else LumenColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val meta = listOfNotNull(video.channel?.name, formatViews(video.views), formatAgo(video.publishedAt))
            if (meta.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = meta.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = LumenColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Miniature chargée par Coil, avec un visuel de repli élégant si la vidéo n'en a pas. */
@Composable
fun Thumbnail(video: Video, modifier: Modifier = Modifier, contentScale: ContentScale = ContentScale.Crop) {
    if (video.thumbnailUrl.isNullOrBlank()) {
        Box(
            modifier.background(
                Brush.linearGradient(listOf(Color(0xFF26264A), Color(0xFF0F2B3A), Color(0xFF14141C)))
            ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = video.title,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White.copy(alpha = 0.9f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(16.dp),
            )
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
