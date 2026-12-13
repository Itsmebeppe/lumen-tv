package com.itsmebeppe.lumentv.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Typography
import androidx.tv.material3.darkColorScheme

object LumenColors {
    val Background = Color(0xFF0B0B0F)
    val Surface = Color(0xFF16161D)
    val SurfaceHigh = Color(0xFF22222C)
    val Accent = Color(0xFF7C9CFF)
    val TextPrimary = Color(0xDEFFFFFF)
    val TextSecondary = Color(0x99FFFFFF)
    val Error = Color(0xFFFF6B6B)
}

/** Marges de sécurité TV (overscan). */
object LumenDimens {
    val SafeHorizontal = 48.dp
    val SafeVertical = 27.dp
    val CardWidth = 300.dp
}

private val LumenTypography = Typography(
    displaySmall = TextStyle(fontSize = 40.sp, fontWeight = FontWeight.SemiBold, lineHeight = 48.sp),
    headlineSmall = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.SemiBold, lineHeight = 32.sp),
    titleLarge = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Medium, lineHeight = 28.sp),
    titleMedium = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Medium, lineHeight = 22.sp),
    titleSmall = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontSize = 17.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 15.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium),
)

@Composable
fun LumenTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = LumenColors.Accent,
            onPrimary = Color(0xFF0B0B0F),
            background = LumenColors.Background,
            onBackground = LumenColors.TextPrimary,
            surface = LumenColors.Surface,
            onSurface = LumenColors.TextPrimary,
            surfaceVariant = LumenColors.SurfaceHigh,
            onSurfaceVariant = LumenColors.TextSecondary,
            error = LumenColors.Error,
        ),
        typography = LumenTypography,
    ) {
        Box(Modifier.fillMaxSize().background(LumenColors.Background)) { content() }
    }
}
