package com.itsmebeppe.lumentv.ui.player

import android.view.KeyEvent as AndroidKeyEvent
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.tv.material3.Icon
import androidx.tv.material3.ListItem
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.itsmebeppe.lumentv.core.model.Video
import com.itsmebeppe.lumentv.player.PlayerUiState
import com.itsmebeppe.lumentv.player.PlayerViewModel
import com.itsmebeppe.lumentv.player.TrackMenuType
import com.itsmebeppe.lumentv.player.TrackMenus
import com.itsmebeppe.lumentv.ui.components.ErrorState
import com.itsmebeppe.lumentv.ui.components.LumenIcons
import com.itsmebeppe.lumentv.ui.components.PillButton
import com.itsmebeppe.lumentv.ui.components.VideoCard
import com.itsmebeppe.lumentv.ui.components.Spinner
import com.itsmebeppe.lumentv.ui.components.formatMs
import com.itsmebeppe.lumentv.ui.navigation.appViewModel
import com.itsmebeppe.lumentv.ui.theme.LumenColors
import com.itsmebeppe.lumentv.ui.theme.LumenDimens
import kotlinx.coroutines.delay

private const val HIDE_CONTROLS_MS = 4_000L

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(sourceId: String, videoId: String, onExit: () -> Unit, onPlayVideo: (Video) -> Unit = {}) {
    val vm = appViewModel {
        PlayerViewModel(it.context, sourceId, videoId, it.okHttp, it.videos, it.library, it.settings)
    }
    val state by vm.state.collectAsStateWithLifecycle()
    val menus by vm.menus.collectAsStateWithLifecycle()
    val upNext by vm.upNext.collectAsStateWithLifecycle()
    val player = vm.player

    var controlsVisible by remember { mutableStateOf(true) }
    var menu by remember { mutableStateOf<TrackMenuType?>(null) }
    var interaction by remember { mutableIntStateOf(0) }

    // Position / état lus régulièrement pour la barre de progression.
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var buffered by remember { mutableLongStateOf(0L) }
    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(true) }
    LaunchedEffect(player) {
        while (true) {
            position = player.currentPosition
            duration = player.duration.takeIf { it != C.TIME_UNSET } ?: 0L
            buffered = player.bufferedPosition
            isPlaying = player.isPlaying
            isBuffering = player.playbackState == Player.STATE_BUFFERING
            delay(250)
        }
    }

    // Masque les contrôles après 4 s d'inactivité pendant la lecture.
    LaunchedEffect(controlsVisible, interaction, isPlaying, menu) {
        if (controlsVisible && isPlaying && menu == null) {
            delay(HIDE_CONTROLS_MS)
            controlsVisible = false
        }
    }

    // Pause et sauvegarde de la position quand l'app passe en arrière-plan.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_STOP) vm.onBackground() }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler {
        when {
            menu != null -> menu = null
            controlsVisible && isPlaying -> controlsVisible = false
            else -> onExit()
        }
    }

    val rootFocus = remember { FocusRequester() }
    val playFocus = remember { FocusRequester() }
    LaunchedEffect(controlsVisible, menu, state) {
        if (state is PlayerUiState.Error) return@LaunchedEffect
        runCatching { if (controlsVisible && menu == null) playFocus.requestFocus() else if (!controlsVisible) rootFocus.requestFocus() }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onPreviewKeyEvent { event ->
                interaction++
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val repeat = event.nativeKeyEvent.repeatCount
                // Touches média : toujours actives.
                when (event.nativeKeyEvent.keyCode) {
                    AndroidKeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> { vm.togglePlay(); controlsVisible = true; return@onPreviewKeyEvent true }
                    AndroidKeyEvent.KEYCODE_MEDIA_PLAY -> { player.play(); return@onPreviewKeyEvent true }
                    AndroidKeyEvent.KEYCODE_MEDIA_PAUSE -> { player.pause(); controlsVisible = true; return@onPreviewKeyEvent true }
                    AndroidKeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> { vm.seekBy(seekStep(repeat)); return@onPreviewKeyEvent true }
                    AndroidKeyEvent.KEYCODE_MEDIA_REWIND -> { vm.seekBy(-seekStep(repeat)); return@onPreviewKeyEvent true }
                }
                if (controlsVisible || menu != null || state is PlayerUiState.Error) return@onPreviewKeyEvent false
                // Contrôles masqués : gauche/droite = ±10 s (accélère si maintenu), OK = pause, haut/bas = contrôles.
                when (event.key) {
                    Key.DirectionLeft -> { vm.seekBy(-seekStep(repeat)); true }
                    Key.DirectionRight -> { vm.seekBy(seekStep(repeat)); true }
                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> { vm.togglePlay(); controlsVisible = true; true }
                    Key.DirectionUp, Key.DirectionDown -> { controlsVisible = true; true }
                    else -> false
                }
            }
            .focusRequester(rootFocus)
            .focusable(),
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    keepScreenOn = true
                    setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                    this.player = player
                }
            },
            onRelease = { it.player = null },
            modifier = Modifier.fillMaxSize(),
        )

        when (val s = state) {
            PlayerUiState.Loading -> Spinner(Modifier.align(Alignment.Center))
            is PlayerUiState.Error -> Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.85f))) {
                ErrorState(s.message, onRetry = vm::retry)
            }
            is PlayerUiState.Ready -> {
                if (isBuffering) Spinner(Modifier.align(Alignment.Center))

                AnimatedVisibility(visible = controlsVisible && menu == null, enter = fadeIn(), exit = fadeOut()) {
                    ControlsOverlay(
                        title = s.video.title,
                        subtitle = s.video.channel?.name,
                        description = s.video.description,
                        isPlaying = isPlaying,
                        position = position,
                        duration = duration,
                        buffered = buffered,
                        menus = menus,
                        playFocus = playFocus,
                        onTogglePlay = vm::togglePlay,
                        onSeek = { vm.seekBy(it) },
                        onOpenMenu = { menu = it },
                        upNext = upNext,
                        onPlayVideo = onPlayVideo,
                    )
                }
                AnimatedVisibility(
                    visible = menu != null,
                    enter = slideInHorizontally { it } + fadeIn(),
                    exit = slideOutHorizontally { it } + fadeOut(),
                    modifier = Modifier.align(Alignment.CenterEnd),
                ) {
                    menu?.let { type ->
                        TrackMenuPanel(
                            type = type,
                            menus = menus,
                            onSelect = { id -> vm.selectTrack(type, id); menu = null },
                        )
                    }
                }
            }
        }
    }
}

private fun seekStep(repeatCount: Int): Long =
    (PlayerViewModel.SEEK_MS * (1 + repeatCount / 4)).coerceAtMost(60_000L)

@Composable
internal fun ControlsOverlay(
    title: String,
    subtitle: String?,
    isPlaying: Boolean,
    position: Long,
    duration: Long,
    buffered: Long,
    menus: TrackMenus,
    playFocus: FocusRequester,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    onOpenMenu: (TrackMenuType) -> Unit,
    description: String? = null,
    upNext: List<Video> = emptyList(),
    onPlayVideo: (Video) -> Unit = {},
) {
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color(0xD9120E1C), 0.3f to Color.Transparent, 0.45f to Color.Transparent,
                    0.75f to Color(0xCC15111F), 1f to Color(0xF215111F),
                )
            )
        )
        Column(
            Modifier.align(Alignment.TopStart).fillMaxWidth(0.62f)
                .padding(horizontal = LumenDimens.SafeHorizontal, vertical = LumenDimens.SafeVertical),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(title, style = MaterialTheme.typography.headlineSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            subtitle?.let { Text(it, style = MaterialTheme.typography.titleSmall, color = LumenColors.AccentSoft) }
            description?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = LumenColors.TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(vertical = LumenDimens.SafeVertical),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = LumenDimens.SafeHorizontal),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(formatMs(position), style = MaterialTheme.typography.labelMedium, color = Color.White)
                Box(Modifier.weight(1f)) { SeekBar(position, duration, buffered, onSeek) }
                Text(formatMs(duration), style = MaterialTheme.typography.labelMedium, color = LumenColors.TextSecondary)
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = LumenDimens.SafeHorizontal),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PillButton(
                    text = null, onClick = onTogglePlay, primary = true,
                    icon = if (isPlaying) LumenIcons.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Lecture",
                    modifier = Modifier.focusRequester(playFocus),
                )
                PillButton("10 s", onClick = { onSeek(-PlayerViewModel.SEEK_MS) }, icon = LumenIcons.Replay10)
                PillButton("10 s", onClick = { onSeek(PlayerViewModel.SEEK_MS) }, icon = LumenIcons.Forward10)
                Spacer(Modifier.weight(1f))
                if (menus.quality.size > 1) PillButton(
                    "Qualité · " + (menus.quality.firstOrNull { it.selected }?.label ?: "Auto"),
                    onClick = { onOpenMenu(TrackMenuType.QUALITY) },
                )
                if (menus.subtitles.size > 1) PillButton("Sous-titres", onClick = { onOpenMenu(TrackMenuType.SUBTITLES) })
                if (menus.audio.size > 1) PillButton("Audio", onClick = { onOpenMenu(TrackMenuType.AUDIO) })
            }
            if (upNext.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "À suivre", style = MaterialTheme.typography.titleSmall, color = Color.White,
                        modifier = Modifier.padding(horizontal = LumenDimens.SafeHorizontal),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = LumenDimens.SafeHorizontal, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        items(upNext, key = { it.key }) { video ->
                            VideoCard(video = video, onClick = { onPlayVideo(video) }, width = 176.dp)
                        }
                    }
                }
            }
        }
    }
}

/** Barre de progression focalisable : gauche/droite pour avancer ou reculer. */
@Composable
private fun SeekBar(position: Long, duration: Long, buffered: Long, onSeek: (Long) -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val height = if (focused) 8.dp else 4.dp
    Box(
        Modifier
            .fillMaxWidth()
            .height(20.dp)
            .onFocusChanged { focused = it.isFocused }
            .onKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown) return@onKeyEvent false
                when (e.key) {
                    Key.DirectionLeft -> { onSeek(-seekStep(e.nativeKeyEvent.repeatCount)); true }
                    Key.DirectionRight -> { onSeek(seekStep(e.nativeKeyEvent.repeatCount)); true }
                    else -> false
                }
            }
            .focusable(),
        contentAlignment = Alignment.CenterStart,
    ) {
        val total = duration.coerceAtLeast(1L).toFloat()
        Box(Modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(4.dp)).background(Color.White.copy(alpha = 0.2f)))
        Box(Modifier.fillMaxWidth((buffered / total).coerceIn(0f, 1f)).height(height).clip(RoundedCornerShape(4.dp)).background(Color.White.copy(alpha = 0.35f)))
        Box(Modifier.fillMaxWidth((position / total).coerceIn(0f, 1f)).height(height).clip(RoundedCornerShape(4.dp)).background(LumenColors.Accent))
        if (focused) {
            Box(
                Modifier.fillMaxWidth((position / total).coerceIn(0f, 1f)).height(20.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Box(Modifier.width(20.dp).height(20.dp).clip(RoundedCornerShape(10.dp)).background(Color.White)
                    .border(BorderStroke(2.dp, LumenColors.Accent), RoundedCornerShape(10.dp)))
            }
        }
    }
}

@Composable
internal fun TrackMenuPanel(type: TrackMenuType, menus: TrackMenus, onSelect: (String) -> Unit) {
    val options = when (type) {
        TrackMenuType.QUALITY -> menus.quality
        TrackMenuType.SUBTITLES -> menus.subtitles
        TrackMenuType.AUDIO -> menus.audio
    }
    val selectedFocus = remember { FocusRequester() }
    LaunchedEffect(type) { runCatching { selectedFocus.requestFocus() } }
    val selectedIndex = options.indexOfFirst { it.selected }.coerceAtLeast(0)

    Column(
        Modifier.fillMaxHeight().width(420.dp).background(LumenColors.Surface.copy(alpha = 0.97f))
            .padding(horizontal = 24.dp, vertical = 40.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(type.title, style = MaterialTheme.typography.headlineSmall, color = Color.White)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items(options.size) { index ->
                val option = options[index]
                ListItem(
                    selected = option.selected,
                    onClick = { onSelect(option.id) },
                    headlineContent = { Text(option.label) },
                    trailingContent = { if (option.selected) Icon(Icons.Filled.Check, null) },
                    modifier = if (index == selectedIndex) Modifier.focusRequester(selectedFocus) else Modifier,
                )
            }
        }
    }
}
