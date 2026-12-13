package com.itsmebeppe.lumentv.ui.search

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Button
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.itsmebeppe.lumentv.core.result.UiState
import com.itsmebeppe.lumentv.ui.components.EmptyState
import com.itsmebeppe.lumentv.ui.components.ErrorState
import com.itsmebeppe.lumentv.ui.components.Spinner
import com.itsmebeppe.lumentv.ui.components.VideoGrid
import com.itsmebeppe.lumentv.ui.navigation.Navigator
import com.itsmebeppe.lumentv.ui.navigation.appViewModel
import com.itsmebeppe.lumentv.ui.theme.LumenColors
import com.itsmebeppe.lumentv.ui.theme.LumenDimens

@Composable
fun SearchScreen(navigator: Navigator) {
    val vm = appViewModel { SearchViewModel(it.videos, it.library) }
    val query by vm.query.collectAsStateWithLifecycle()
    val suggestions by vm.suggestions.collectAsStateWithLifecycle()
    val results by vm.results.collectAsStateWithLifecycle()
    val keyboard = LocalSoftwareKeyboardController.current

    // Recherche vocale via le micro de la télécommande (reconnaissance vocale du système).
    val voice = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) {
            r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { vm.submit(it) }
        }
    }

    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.padding(start = LumenDimens.SafeHorizontal, end = LumenDimens.SafeHorizontal, top = LumenDimens.SafeVertical),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                SearchField(
                    value = query,
                    onValueChange = vm::onQueryChange,
                    onSearch = { vm.submit(); keyboard?.hide() },
                    modifier = Modifier.weight(1f),
                )
                Button(onClick = {
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        .putExtra(RecognizerIntent.EXTRA_PROMPT, "Que veux-tu regarder ?")
                    runCatching { voice.launch(intent) }
                }) { Text("Voix") }
            }
            if (suggestions.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 4.dp)) {
                    items(suggestions, key = { it }) { s ->
                        Surface(
                            onClick = { vm.submit(s) },
                            shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(50)),
                            colors = ClickableSurfaceDefaults.colors(
                                containerColor = LumenColors.SurfaceHigh,
                                focusedContainerColor = Color.White,
                                contentColor = LumenColors.TextPrimary,
                                focusedContentColor = Color.Black,
                            ),
                            scale = ClickableSurfaceDefaults.scale(focusedScale = 1.05f),
                        ) {
                            Text(s, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp))
                        }
                    }
                }
            }
        }

        Box(Modifier.fillMaxSize()) {
            when (val r = results) {
                null -> EmptyState("Recherche", "Tape un mot-clé avec le clavier de la télécommande ou utilise la recherche vocale.")
                UiState.Loading -> Spinner(Modifier.align(Alignment.Center))
                UiState.Empty -> EmptyState("Aucun résultat", "Essaie d'autres mots-clés.")
                is UiState.Error -> ErrorState(r.message, onRetry = { vm.submit() })
                is UiState.Success -> VideoGrid(
                    videos = r.data.videos,
                    onVideoClick = { navigator.openVideo(it.sourceId, it.id) },
                    onReachEnd = vm::loadMore,
                )
            }
        }
    }
}

/**
 * Champ de recherche adapté à la télécommande : OK ouvre le clavier Android TV,
 * la touche « Rechercher » du clavier lance la recherche.
 */
@Composable
private fun SearchField(value: String, onValueChange: (String) -> Unit, onSearch: () -> Unit, modifier: Modifier = Modifier) {
    var focused by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.titleLarge.copy(color = Color.White),
        cursorBrush = SolidColor(LumenColors.Accent),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
        modifier = modifier
            .focusRequester(focus)
            .onFocusChanged { focused = it.isFocused },
        decorationBox = { inner ->
            Row(
                Modifier.fillMaxWidth().height(60.dp)
                    .background(if (focused) LumenColors.SurfaceHigh else LumenColors.Surface, RoundedCornerShape(30.dp))
                    .border(BorderStroke(2.dp, if (focused) Color.White else Color.Transparent), RoundedCornerShape(30.dp))
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(Icons.Filled.Search, contentDescription = null, tint = LumenColors.TextSecondary)
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) Text("Rechercher des vidéos", style = MaterialTheme.typography.titleLarge, color = LumenColors.TextSecondary)
                    inner()
                }
            }
        },
    )
}
