package com.itsmebeppe.lumentv.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Typography
import androidx.tv.material3.darkColorScheme

/** Palette violette sombre, pensée pour un salon peu éclairé. */
object LumenColors {
    val Background = Color(0xFF15111F)
    val BackgroundTop = Color(0xFF2A2140)
    val Surface = Color(0xFF231C33)
    val SurfaceHigh = Color(0xFF30274A)
    val Accent = Color(0xFF9B7BFF)
    val AccentSoft = Color(0xFFC9B8FF)
    val TextPrimary = Color(0xE6FFFFFF)
    val TextSecondary = Color(0x99E9E2FF)
    val Error = Color(0xFFFF6B6B)

    /** Fond de toutes les pages : halo violet en haut à gauche qui se fond dans le noir-violet. */
    val Backdrop: Brush = Brush.linearGradient(
        0f to BackgroundTop,
        0.45f to Color(0xFF1C162B),
        1f to Background,
        start = Offset(0f, 0f),
        end = Offset(1400f, 1800f),
    )
}

/** Marges de sécurité TV (overscan). */
object LumenDimens {
    val SafeHorizontal = 48.dp
    val SafeVertical = 27.dp
    val CardWidth = 232.dp
    val CardRadius = 14.dp
}

private val LumenTypography = Typography(
    displaySmall = TextStyle(fontSize = 40.sp, fontWeight = FontWeight.SemiBold, lineHeight = 48.sp),
    headlineSmall = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.SemiBold, lineHeight = 32.sp),
    titleLarge = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Medium, lineHeight = 28.sp),
    titleMedium = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Medium, lineHeight = 22.sp),
    titleSmall = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontSize = 17.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 15.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp),
)

@Composable
fun LumenTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = LumenColors.Accent,
            onPrimary = Color.White,
            background = LumenColors.Background,
            onBackground = LumenColors.TextPrimary,
            surface = LumenColors.Surface,
            onSurface = LumenColors.TextPrimary,
            surfaceVariant = LumenColors.SurfaceHigh,
            secondaryContainer = LumenColors.SurfaceHigh,
            onSecondaryContainer = Color.White,
            inverseSurface = Color.White,
            inverseOnSurface = LumenColors.Background,
            onSurfaceVariant = LumenColors.TextSecondary,
            error = LumenColors.Error,
        ),
        typography = LumenTypography,
    ) {
        Box(Modifier.fillMaxSize().background(LumenColors.Backdrop)) { content() }
    }
}
