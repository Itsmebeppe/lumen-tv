package com.itsmebeppe.lumentv

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.runtime.remember
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import com.android.resources.ScreenOrientation
import com.itsmebeppe.lumentv.core.model.Channel
import com.itsmebeppe.lumentv.core.model.Video
import com.itsmebeppe.lumentv.core.model.VideoShelf
import com.itsmebeppe.lumentv.player.TrackMenuType
import com.itsmebeppe.lumentv.player.TrackMenus
import com.itsmebeppe.lumentv.player.TrackOption
import com.itsmebeppe.lumentv.ui.components.ScreenTitle
import com.itsmebeppe.lumentv.ui.components.VideoGrid
import com.itsmebeppe.lumentv.ui.components.fullWidthItem
import com.itsmebeppe.lumentv.ui.details.DetailsContent
import com.itsmebeppe.lumentv.ui.details.DetailsContentView
import com.itsmebeppe.lumentv.ui.home.HomeContent
import com.itsmebeppe.lumentv.ui.details.DetailsContent
import com.itsmebeppe.lumentv.ui.details.DetailsContentView
import com.itsmebeppe.lumentv.ui.home.HomeContentView
import com.itsmebeppe.lumentv.ui.navigation.DrawerScaffold
import com.itsmebeppe.lumentv.ui.navigation.Routes
import com.itsmebeppe.lumentv.ui.player.ControlsOverlay
import com.itsmebeppe.lumentv.ui.player.TrackMenuPanel
import com.itsmebeppe.lumentv.ui.theme.LumenTheme
import java.time.LocalDateTime
import org.junit.Rule
import org.junit.Test

/**
 * Captures d'écran des vrais écrans Compose, rendues sans appareil (Paparazzi), en 1080p TV.
 * Lancer : ./gradlew recordPaparazziDebug  → app/src/test/snapshots/images/
 */
class ScreenshotsTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(
            screenWidth = 1920,
            screenHeight = 1080,
            xdpi = 320,
            ydpi = 320,
            density = Density.XHIGH,
            orientation = ScreenOrientation.LANDSCAPE,
        ),
        showSystemUi = false,
        useDeviceResolution = true,
    )

    private val blender = Channel("catalog", "blender", "Blender Studio")
    private val frama = Channel("peertube", "framasoft@framatube.org", "Framasoft")

    /** Horloge figée pour des captures reproductibles. */
    private val now = LocalDateTime.of(2026, 12, 13, 21, 45)

    private fun v(id: String, title: String, d: Long, ch: Channel = blender, views: Long? = null, desc: String? = null) =
        Video(ch.sourceId, id, title, null, d, ch, views, "2026-11-28T10:00:00Z", desc)

    private val videos = listOf(
        v("1", "Tears of Steel – 4K HEVC", 734, desc = "Court-métrage libre de la Blender Foundation (CC BY 3.0). Flux DASH adaptatif jusqu'en 4K, codec HEVC."),
        v("2", "Big Buck Bunny", 596),
        v("3", "Sintel", 888),
        v("4", "Découvrir PeerTube en 5 minutes", 312, frama, 15400),
        v("5", "Le Fédivers expliqué simplement", 845, frama, 8200),
        v("6", "Bip-bop avancé (HLS fMP4)", 1800),
        v("7", "Atelier : héberger ses vidéos", 2710, frama, 3100),
        v("8", "Tears of Steel – HD", 734),
    )

    @Test
    fun home() = paparazzi.snapshot {
        LumenTheme {
            DrawerScaffold(selectedRoute = Routes.HOME, onSelect = {}) {
                HomeContentView(
                    content = HomeContent(
                        featured = videos[0],
                        shelves = listOf(
                            VideoShelf("resume", "Continuer à regarder", listOf(videos[2], videos[4], videos[6])),
                            VideoShelf("pt-trending", "Tendances", videos.shuffled(java.util.Random(1))),
                            VideoShelf("pt-latest", "Dernières vidéos", videos.reversed()),
                        ),
                        progress = mapOf(
                            videos[2].key to 0.42f, videos[4].key to 0.7f, videos[6].key to 0.15f,
                            videos[1].key to 1f, videos[7].key to 0.98f,
                        ),
                    ),
                    onOpen = {}, onPlay = {}, fixedTime = now,
                )
            }
        }
    }

    @Test
    fun details() = paparazzi.snapshot {
        LumenTheme {
            DetailsContentView(
                content = DetailsContent(
                    video = videos[0],
                    isFavorite = true,
                    isSubscribed = false,
                    resume = null,
                    related = listOf(videos[1], videos[2], videos[5], videos[7]),
                    progress = mapOf(videos[1].key to 1f, videos[2].key to 0.4f),
                ),
                onPlay = {}, onRestart = {}, onToggleFavorite = {}, onToggleSubscription = {},
                onOpenChannel = {}, onOpenVideo = {}, fixedTime = now,
            )
        }
    }

    @Test
    fun favorites() = paparazzi.snapshot {
        LumenTheme {
            DrawerScaffold(selectedRoute = Routes.FAVORITES, onSelect = {}) {
                VideoGrid(
                    videos = videos,
                    onVideoClick = {},
                    header = { fullWidthItem("t") { ScreenTitle("Favoris") } },
                )
            }
        }
    }

    @Test
    fun player() = paparazzi.snapshot {
        LumenTheme {
            ControlsOverlay(
                title = "Tears of Steel – 4K HEVC", subtitle = "Blender Studio",
                description = videos[0].description,
                upNext = listOf(videos[1], videos[2], videos[5], videos[7], videos[3]),
                isPlaying = true, position = 263_000, duration = 734_000, buffered = 340_000,
                menus = sampleMenus(), playFocus = remember { FocusRequester() },
                onTogglePlay = {}, onSeek = {}, onOpenMenu = {},
            )
        }
    }

    @Test
    fun qualityMenu() = paparazzi.snapshot {
        LumenTheme {
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.align(Alignment.CenterEnd)) {
                    TrackMenuPanel(TrackMenuType.QUALITY, sampleMenus(), onSelect = {})
                }
            }
        }
    }

    private fun sampleMenus() = TrackMenus(
        quality = listOf(
            TrackOption("auto", "Auto (2160p · 4K)", true),
            TrackOption("0:0", "2160p · 4K", false),
            TrackOption("0:1", "1440p", false),
            TrackOption("0:2", "1080p · HD", false),
            TrackOption("0:3", "720p", false),
        ),
        subtitles = listOf(TrackOption("off", "Désactivés", true), TrackOption("1:0", "Français", false)),
        audio = listOf(TrackOption("2:0", "Anglais · stéréo", true), TrackOption("2:1", "Français · 5.1", false)),
    )
}
