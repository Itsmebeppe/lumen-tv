package com.itsmebeppe.lumentv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.itsmebeppe.lumentv.core.model.Channel
import com.itsmebeppe.lumentv.ui.theme.LumenColors

@Composable
fun ChannelChip(channel: Channel, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(50)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = LumenColors.Surface,
            focusedContainerColor = Color.White,
            contentColor = LumenColors.TextPrimary,
            focusedContentColor = Color.Black,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.05f),
    ) {
        Row(
            Modifier.padding(start = 6.dp, end = 18.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(Modifier.size(36.dp).clip(CircleShape).background(LumenColors.SurfaceHigh), contentAlignment = Alignment.Center) {
                if (channel.avatarUrl != null) {
                    AsyncImage(channel.avatarUrl, null, contentScale = ContentScale.Crop, modifier = Modifier.size(36.dp))
                } else {
                    Text(channel.name.take(1).uppercase(), style = MaterialTheme.typography.titleSmall)
                }
            }
            Text(channel.name, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}
