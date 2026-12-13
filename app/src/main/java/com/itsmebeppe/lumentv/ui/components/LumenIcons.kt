package com.itsmebeppe.lumentv.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** Icônes absentes de material-icons-core, dessinées ici pour éviter la grosse dépendance « extended ». */
object LumenIcons {
    val Pause: ImageVector by lazy {
        ImageVector.Builder("Pause", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(6f, 5f); lineTo(10f, 5f); lineTo(10f, 19f); lineTo(6f, 19f); close()
                moveTo(14f, 5f); lineTo(18f, 5f); lineTo(18f, 19f); lineTo(14f, 19f); close()
            }
        }.build()
    }
    val Replay10: ImageVector by lazy {
        ImageVector.Builder("Back", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(11f, 6f); lineTo(4f, 12f); lineTo(11f, 18f); close()
                moveTo(19f, 6f); lineTo(12f, 12f); lineTo(19f, 18f); close()
            }
        }.build()
    }
    val Forward10: ImageVector by lazy {
        ImageVector.Builder("Forward", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(5f, 6f); lineTo(12f, 12f); lineTo(5f, 18f); close()
                moveTo(13f, 6f); lineTo(20f, 12f); lineTo(13f, 18f); close()
            }
        }.build()
    }
}
