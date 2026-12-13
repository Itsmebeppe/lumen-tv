package com.itsmebeppe.lumentv.ui.navigation

import android.net.Uri
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.tv.material3.Icon
import androidx.tv.material3.NavigationDrawer
import androidx.tv.material3.NavigationDrawerItem
import androidx.tv.material3.Text
import com.itsmebeppe.lumentv.ui.channel.ChannelScreen
import com.itsmebeppe.lumentv.ui.details.DetailsScreen
import com.itsmebeppe.lumentv.ui.favorites.FavoritesScreen
import com.itsmebeppe.lumentv.ui.history.HistoryScreen
import com.itsmebeppe.lumentv.ui.home.HomeScreen
import com.itsmebeppe.lumentv.ui.library.LibraryScreen
import com.itsmebeppe.lumentv.ui.player.PlayerScreen
import com.itsmebeppe.lumentv.ui.search.SearchScreen
import com.itsmebeppe.lumentv.ui.settings.SettingsScreen
import com.itsmebeppe.lumentv.ui.subscriptions.SubscriptionsScreen
import com.itsmebeppe.lumentv.ui.theme.LumenColors

/** Actions de navigation partagées par tous les écrans. */
class Navigator(private val nav: NavHostController) {
    fun openVideo(sourceId: String, videoId: String) = nav.navigate(Routes.details(sourceId, videoId))
    fun play(sourceId: String, videoId: String) = nav.navigate(Routes.player(sourceId, videoId))
    fun openChannel(sourceId: String, channelId: String) = nav.navigate(Routes.channel(sourceId, channelId))
    fun openTopLevel(route: String) = nav.navigate(route) {
        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
    /** Enchaîne sur une autre vidéo sans empiler les lecteurs. */
    fun replacePlayer(sourceId: String, videoId: String) = nav.navigate(Routes.player(sourceId, videoId)) {
        popUpTo(Routes.PLAYER) { inclusive = true }
    }
    fun back() = nav.popBackStack()
}

@Composable
fun LumenNavHost() {
    val nav = rememberNavController()
    val navigator = Navigator(nav)

    NavHost(
        navController = nav,
        startDestination = Routes.HOME,
        enterTransition = { fadeIn(tween(200)) },
        exitTransition = { fadeOut(tween(200)) },
        popEnterTransition = { fadeIn(tween(200)) },
        popExitTransition = { fadeOut(tween(200)) },
    ) {
        topLevel(Routes.HOME, navigator) { HomeScreen(navigator) }
        topLevel(Routes.SEARCH, navigator) { SearchScreen(navigator) }
        topLevel(Routes.SUBSCRIPTIONS, navigator) { SubscriptionsScreen(navigator) }
        topLevel(Routes.LIBRARY, navigator) { LibraryScreen(navigator) }
        topLevel(Routes.HISTORY, navigator) { HistoryScreen(navigator) }
        topLevel(Routes.FAVORITES, navigator) { FavoritesScreen(navigator) }
        topLevel(Routes.SETTINGS, navigator) { SettingsScreen() }

        composable(Routes.DETAILS) { entry ->
            DetailsScreen(entry.arg("sourceId"), entry.arg("videoId"), navigator)
        }
        composable(Routes.CHANNEL) { entry ->
            ChannelScreen(entry.arg("sourceId"), entry.arg("channelId"), navigator)
        }
        composable(Routes.PLAYER) { entry ->
            PlayerScreen(
                entry.arg("sourceId"), entry.arg("videoId"),
                onExit = { navigator.back() },
                onPlayVideo = { navigator.replacePlayer(it.sourceId, it.id) },
            )
        }
    }
}

private fun NavBackStackEntry.arg(name: String): String = Uri.decode(arguments?.getString(name).orEmpty())

private fun androidx.navigation.NavGraphBuilder.topLevel(
    route: String,
    navigator: Navigator,
    content: @Composable () -> Unit,
) {
    composable(route) {
        DrawerScaffold(selectedRoute = route, onSelect = navigator::openTopLevel) { content() }
    }
}

/** Barre latérale TV : réduite aux icônes, elle s'ouvre quand le focus y entre (flèche gauche). */
@Composable
fun DrawerScaffold(selectedRoute: String, onSelect: (String) -> Unit, content: @Composable () -> Unit) {
    NavigationDrawer(
        drawerContent = {
            Column(
                Modifier
                    .fillMaxHeight()
                    .background(Brush.horizontalGradient(listOf(Color(0xF215111F), Color(0xD91C162B))))
                    .padding(horizontal = 12.dp, vertical = 24.dp)
                    .selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TopLevelDestinations.forEach { dest ->
                    NavigationDrawerItem(
                        selected = dest.route == selectedRoute,
                        onClick = { if (dest.route != selectedRoute) onSelect(dest.route) },
                        leadingContent = { Icon(dest.icon, contentDescription = null) },
                    ) { Text(dest.label) }
                }
                Spacer(Modifier.weight(1f))
                NavigationDrawerItem(
                    selected = selectedRoute == SettingsDestination.route,
                    onClick = { if (selectedRoute != SettingsDestination.route) onSelect(SettingsDestination.route) },
                    leadingContent = { Icon(SettingsDestination.icon, contentDescription = null) },
                ) { Text(SettingsDestination.label) }
            }
        },
    ) {
        Box(Modifier.fillMaxSize().background(LumenColors.Backdrop)) { content() }
    }
}
