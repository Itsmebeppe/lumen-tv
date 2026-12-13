package com.itsmebeppe.lumentv.ui.navigation

import android.net.Uri
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector

object Routes {
    const val HOME = "home"
    const val SEARCH = "search"
    const val SUBSCRIPTIONS = "subscriptions"
    const val LIBRARY = "library"
    const val HISTORY = "history"
    const val FAVORITES = "favorites"
    const val SETTINGS = "settings"
    const val DETAILS = "details/{sourceId}/{videoId}"
    const val CHANNEL = "channel/{sourceId}/{channelId}"
    const val PLAYER = "player/{sourceId}/{videoId}"

    fun details(sourceId: String, videoId: String) = "details/${Uri.encode(sourceId)}/${Uri.encode(videoId)}"
    fun channel(sourceId: String, channelId: String) = "channel/${Uri.encode(sourceId)}/${Uri.encode(channelId)}"
    fun player(sourceId: String, videoId: String) = "player/${Uri.encode(sourceId)}/${Uri.encode(videoId)}"
}

data class TopLevelDestination(val route: String, val label: String, val icon: ImageVector)

@Suppress("DEPRECATION")
val TopLevelDestinations = listOf(
    TopLevelDestination(Routes.HOME, "Accueil", Icons.Filled.Home),
    TopLevelDestination(Routes.SEARCH, "Recherche", Icons.Filled.Search),
    TopLevelDestination(Routes.SUBSCRIPTIONS, "Abonnements", Icons.Filled.AccountBox),
    TopLevelDestination(Routes.LIBRARY, "Bibliothèque", Icons.Filled.List),
    TopLevelDestination(Routes.HISTORY, "Historique", Icons.Filled.DateRange),
    TopLevelDestination(Routes.FAVORITES, "Favoris", Icons.Filled.Favorite),
)

val SettingsDestination = TopLevelDestination(Routes.SETTINGS, "Réglages", Icons.Filled.Settings)
