package com.itsmebeppe.lumentv.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.itsmebeppe.lumentv.core.model.Video
import com.itsmebeppe.lumentv.ui.theme.LumenDimens

/** Grille de vidéos (4 colonnes en 16:9), avec un en-tête optionnel sur toute la largeur. */
@Composable
fun VideoGrid(
    videos: List<Video>,
    onVideoClick: (Video) -> Unit,
    modifier: Modifier = Modifier,
    progressFor: (Video) -> Float? = { null },
    onVideoLongClick: ((Video) -> Unit)? = null,
    onReachEnd: (() -> Unit)? = null,
    header: (LazyGridScope.() -> Unit)? = null,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        modifier = modifier,
        contentPadding = PaddingValues(
            start = LumenDimens.SafeHorizontal, end = LumenDimens.SafeHorizontal,
            top = LumenDimens.SafeVertical, bottom = 48.dp,
        ),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        header?.invoke(this)
        items(videos, key = { it.key }) { video ->
            if (onReachEnd != null && video == videos.lastOrNull()) {
                androidx.compose.runtime.LaunchedEffect(video.key) { onReachEnd() }
            }
            VideoCard(
                video = video,
                onClick = { onVideoClick(video) },
                width = null,
                progress = progressFor(video),
                onLongClick = onVideoLongClick?.let { cb -> { cb(video) } },
            )
        }
    }
}

fun LazyGridScope.fullWidthItem(key: String, content: @Composable () -> Unit) {
    item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }
}
