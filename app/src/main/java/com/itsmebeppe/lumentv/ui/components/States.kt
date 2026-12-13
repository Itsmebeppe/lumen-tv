package com.itsmebeppe.lumentv.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.itsmebeppe.lumentv.ui.theme.LumenColors
import com.itsmebeppe.lumentv.ui.theme.LumenDimens

/** Rangées squelettes animées pendant le chargement. */
@Composable
fun LoadingShelves(modifier: Modifier = Modifier, rows: Int = 3) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.35f, targetValue = 0.7f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "alpha",
    )
    Column(
        modifier.fillMaxSize().padding(horizontal = LumenDimens.SafeHorizontal, vertical = LumenDimens.SafeVertical),
        verticalArrangement = Arrangement.spacedBy(36.dp),
    ) {
        repeat(rows) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.width(220.dp).height(22.dp).clip(RoundedCornerShape(6.dp)).background(LumenColors.SurfaceHigh.copy(alpha = alpha)))
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    repeat(4) {
                        Box(
                            Modifier.width(LumenDimens.CardWidth).aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(12.dp)).background(LumenColors.Surface.copy(alpha = alpha + 0.2f))
                        )
                    }
                }
            }
        }
    }
}

/** Erreur avec bouton « Réessayer » qui prend le focus automatiquement. */
@Composable
fun ErrorState(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Text("Oups", style = MaterialTheme.typography.headlineSmall, color = LumenColors.TextPrimary)
            Text(
                message, style = MaterialTheme.typography.bodyLarge, color = LumenColors.TextSecondary,
                textAlign = TextAlign.Center, modifier = Modifier.widthIn(max = 560.dp),
            )
            Button(onClick = onRetry, modifier = Modifier.focusRequester(focus)) {
                Icon(Icons.Filled.Refresh, contentDescription = null)
                Text("  Réessayer")
            }
        }
    }
}

@Composable
fun EmptyState(title: String, message: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.headlineSmall, color = LumenColors.TextPrimary)
            Text(
                message, style = MaterialTheme.typography.bodyLarge, color = LumenColors.TextSecondary,
                textAlign = TextAlign.Center, modifier = Modifier.widthIn(max = 560.dp),
            )
        }
    }
}

@Composable
fun ScreenTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.displaySmall,
        color = Color.White,
        modifier = modifier.fillMaxWidth().padding(bottom = 8.dp),
    )
}
