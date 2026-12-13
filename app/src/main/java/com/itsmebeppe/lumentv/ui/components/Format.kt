package com.itsmebeppe.lumentv.ui.components

import java.time.Duration
import java.time.OffsetDateTime
import java.util.Locale

fun formatDuration(seconds: Long): String {
    if (seconds <= 0) return ""
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) String.format(Locale.FRANCE, "%d:%02d:%02d", h, m, s)
    else String.format(Locale.FRANCE, "%d:%02d", m, s)
}

fun formatMs(ms: Long): String = formatDuration((ms / 1000).coerceAtLeast(0)).ifEmpty { "0:00" }

fun formatViews(views: Long?): String? = when {
    views == null -> null
    views >= 1_000_000 -> String.format(Locale.FRANCE, "%.1f M de vues", views / 1_000_000.0)
    views >= 1_000 -> String.format(Locale.FRANCE, "%.1f k vues", views / 1_000.0)
    views <= 1 -> "$views vue"
    else -> "$views vues"
}

fun formatAgo(iso: String?): String? {
    if (iso.isNullOrBlank()) return null
    return runCatching {
        val d = Duration.between(OffsetDateTime.parse(iso), OffsetDateTime.now())
        val days = d.toDays()
        when {
            d.toMinutes() < 60 -> "il y a ${d.toMinutes().coerceAtLeast(1)} min"
            d.toHours() < 24 -> "il y a ${d.toHours()} h"
            days < 30 -> "il y a $days j"
            days < 365 -> "il y a ${days / 30} mois"
            else -> "il y a ${days / 365} an" + if (days / 365 > 1) "s" else ""
        }
    }.getOrNull()
}

/** Durée lisible pour les cartes : « 12 min », « 1 h 35 ». */
fun formatRuntime(seconds: Long): String? {
    if (seconds <= 0) return null
    val totalMin = (seconds + 30) / 60
    val h = totalMin / 60
    val m = totalMin % 60
    return when {
        h == 0L -> "${totalMin.coerceAtLeast(1)} min"
        m == 0L -> "$h h"
        else -> String.format(Locale.FRANCE, "%d h %02d", h, m)
    }
}

/** Année de publication (« 2026 ») à partir d'une date ISO-8601. */
fun formatYear(iso: String?): String? = iso?.takeIf { it.length >= 4 }?.take(4)?.takeIf { y -> y.all { it.isDigit() } }
