package com.itsmebeppe.lumentv.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.itsmebeppe.lumentv.core.model.Video
import com.itsmebeppe.lumentv.ui.theme.LumenColors
import com.itsmebeppe.lumentv.ui.theme.LumenDimens

/** Rangée horizontale de vidéos avec titre. */
@Composable
fun Shelf(
    title: String,
    videos: List<Video>,
    onVideoClick: (Video) -> Unit,
    modifier: Modifier = Modifier,
    progressFor: (Video) -> Float? = { null },
    onVideoLongClick: ((Video) -> Unit)? = null,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = LumenColors.TextPrimary,
            modifier = Modifier.padding(start = LumenDimens.SafeHorizontal),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = LumenDimens.SafeHorizontal, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            items(videos, key = { it.key }) { video ->
                VideoCard(
                    video = video,
                    onClick = { onVideoClick(video) },
                    progress = progressFor(video),
                    onLongClick = onVideoLongClick?.let { cb -> { cb(video) } },
                )
            }
        }
    }
}
