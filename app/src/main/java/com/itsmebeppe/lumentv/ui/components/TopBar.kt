package com.itsmebeppe.lumentv.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.itsmebeppe.lumentv.ui.theme.LumenColors
import com.itsmebeppe.lumentv.ui.theme.LumenDimens
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val TimeFormat = DateTimeFormatter.ofPattern("HH:mm", Locale.FRANCE)
private val DateFormat = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRANCE)

/**
 * En-tête des pages : titre (ou rien) à gauche, heure et date à droite.
 * [fixedTime] fige l'horloge (captures d'écran).
 */
@Composable
fun TopBar(title: String?, modifier: Modifier = Modifier, fixedTime: LocalDateTime? = null) {
    Row(
        modifier.fillMaxWidth().padding(
            start = LumenDimens.SafeHorizontal, end = LumenDimens.SafeHorizontal,
            top = LumenDimens.SafeVertical, bottom = 8.dp,
        ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (title != null) {
            Text(title, style = MaterialTheme.typography.headlineSmall, color = Color.White)
        }
        Spacer(Modifier.weight(1f))
        Clock(fixedTime)
    }
}

@Composable
fun Clock(fixedTime: LocalDateTime? = null) {
    val now by produceState(initialValue = fixedTime ?: LocalDateTime.now(), fixedTime) {
        if (fixedTime != null) return@produceState
        while (true) {
            value = LocalDateTime.now()
            delay(((60 - value.second) * 1000L).coerceAtLeast(1000L))
        }
    }
    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(0.dp)) {
        Text(now.format(TimeFormat), style = MaterialTheme.typography.headlineSmall, color = Color.White)
        Text(
            now.format(DateFormat).replaceFirstChar { it.titlecase(Locale.FRANCE) },
            style = MaterialTheme.typography.bodySmall,
            color = LumenColors.TextSecondary,
        )
    }
}
