package com.itsmebeppe.lumentv.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.tv.material3.Button
import androidx.tv.material3.Icon
import androidx.tv.material3.ListItem
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.itsmebeppe.lumentv.data.prefs.Settings
import com.itsmebeppe.lumentv.data.prefs.SettingsStore
import com.itsmebeppe.lumentv.data.source.peertube.PeerTubeSource
import com.itsmebeppe.lumentv.ui.components.ScreenTitle
import com.itsmebeppe.lumentv.ui.navigation.appViewModel
import com.itsmebeppe.lumentv.ui.theme.LumenColors
import com.itsmebeppe.lumentv.ui.theme.LumenDimens
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(private val store: SettingsStore) : ViewModel() {
    val settings: StateFlow<Settings?> = store.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    fun setInstance(url: String) = viewModelScope.launch { if (url.isNotBlank()) store.setInstance(url) }
    fun setCatalog(url: String) = viewModelScope.launch { store.setCatalogUrl(url) }
    fun setSubtitles(code: String) = viewModelScope.launch { store.setSubtitleLanguage(code) }
    fun setAudio(code: String) = viewModelScope.launch { store.setAudioLanguage(code) }
}

private val SubtitleChoices = listOf("off" to "Désactivés", "fr" to "Français", "en" to "Anglais")
private val AudioChoices = listOf("" to "Langue d'origine", "fr" to "Français", "en" to "Anglais")

@Composable
fun SettingsScreen() {
    val vm = appViewModel { SettingsViewModel(it.settings) }
    val settings by vm.settings.collectAsStateWithLifecycle()
    val s = settings ?: return

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = LumenDimens.SafeHorizontal, vertical = LumenDimens.SafeVertical),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { ScreenTitle("Réglages") }

        item { Section("Instance PeerTube", "Serveur PeerTube utilisé pour l'accueil, la recherche et les chaînes.") }
        PeerTubeSource.SUGGESTED_INSTANCES.forEach { url ->
            item(key = url) { Choice(url.removePrefix("https://"), selected = s.peertubeInstance == url) { vm.setInstance(url) } }
        }
        item { TextSetting("Autre instance (ex. : peertube.example.org)", initial = "", onSubmit = { vm.setInstance(it) }) }
        item {
            Text("Instance actuelle : ${s.peertubeInstance}", style = MaterialTheme.typography.bodySmall, color = LumenColors.TextSecondary)
        }

        item { Section("Catalogue personnel", "URL d'un fichier catalog.json (tes vidéos HLS/DASH/MP4). Vide = catalogue de démonstration intégré.") }
        item { TextSetting("https://mon-serveur/catalog.json", initial = s.catalogUrl, onSubmit = { vm.setCatalog(it) }) }

        item { Section("Sous-titres par défaut", null) }
        SubtitleChoices.forEach { (code, label) ->
            item(key = "sub-$code") { Choice(label, selected = s.subtitleLanguage == code) { vm.setSubtitles(code) } }
        }

        item { Section("Langue audio préférée", null) }
        AudioChoices.forEach { (code, label) ->
            item(key = "audio-$code") { Choice(label, selected = s.audioLanguage == code) { vm.setAudio(code) } }
        }

        item {
            Text(
                "Lumen TV · version 0.1.0 · sans publicité. Ton historique, tes favoris et tes abonnements restent sur cet appareil.",
                style = MaterialTheme.typography.bodySmall, color = LumenColors.TextSecondary,
                modifier = Modifier.padding(top = 24.dp),
            )
        }
    }
}

@Composable
private fun Section(title: String, description: String?) {
    Column(Modifier.padding(top = 24.dp, bottom = 4.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = Color.White)
        description?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = LumenColors.TextSecondary) }
    }
}

@Composable
private fun Choice(label: String, selected: Boolean, onClick: () -> Unit) {
    ListItem(
        selected = selected,
        onClick = onClick,
        headlineContent = { Text(label) },
        trailingContent = { if (selected) Icon(Icons.Filled.Check, null) },
        modifier = Modifier.width(640.dp),
    )
}

@Composable
private fun TextSetting(placeholder: String, initial: String, onSubmit: (String) -> Unit) {
    var value by remember(initial) { mutableStateOf(initial) }
    var focused by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        BasicTextField(
            value = value,
            onValueChange = { value = it },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color.White),
            cursorBrush = SolidColor(LumenColors.Accent),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onSubmit(value); keyboard?.hide() }),
            modifier = Modifier.width(520.dp).onFocusChanged { focused = it.isFocused },
            decorationBox = { inner ->
                Box(
                    Modifier.height(52.dp)
                        .background(if (focused) LumenColors.SurfaceHigh else LumenColors.Surface, RoundedCornerShape(12.dp))
                        .border(BorderStroke(2.dp, if (focused) Color.White else Color.Transparent), RoundedCornerShape(12.dp))
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (value.isEmpty()) Text(placeholder, style = MaterialTheme.typography.bodyLarge, color = LumenColors.TextSecondary)
                    inner()
                }
            },
        )
        Button(onClick = { onSubmit(value); keyboard?.hide() }) { Text("Valider") }
    }
}
