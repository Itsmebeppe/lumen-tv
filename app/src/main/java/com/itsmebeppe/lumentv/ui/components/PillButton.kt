package com.itsmebeppe.lumentv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.itsmebeppe.lumentv.ui.theme.LumenColors

/**
 * Bouton « pilule » du thème : translucide au repos, violet plein au focus.
 * [primary] = le bouton principal (Lecture), légèrement plus marqué au repos.
 */
@Composable
fun PillButton(
    text: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    primary: Boolean = false,
    contentDescription: String? = null,
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        colors = ButtonDefaults.colors(
            containerColor = if (primary) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f),
            contentColor = Color.White,
            focusedContainerColor = LumenColors.Accent,
            focusedContentColor = Color.White,
            pressedContainerColor = LumenColors.Accent,
            pressedContentColor = Color.White,
        ),
        border = ButtonDefaults.border(
            border = Border(BorderStroke(1.dp, Color.White.copy(alpha = if (primary) 0.5f else 0.3f)), shape = CircleShape),
            focusedBorder = Border(BorderStroke(2.dp, LumenColors.AccentSoft), shape = CircleShape),
        ),
        scale = ButtonDefaults.scale(focusedScale = 1.06f),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = contentDescription, modifier = Modifier.size(20.dp))
            if (text != null) Spacer(Modifier.width(8.dp))
        }
        if (text != null) Text(text)
    }
}
