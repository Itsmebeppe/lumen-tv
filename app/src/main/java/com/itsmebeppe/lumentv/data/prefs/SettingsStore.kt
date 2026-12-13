package com.itsmebeppe.lumentv.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

data class Settings(
    val peertubeInstance: String = DEFAULT_INSTANCE,
    val catalogUrl: String = "",
    /** Code langue des sous-titres préférés ("off" = désactivés). */
    val subtitleLanguage: String = "off",
    /** Code langue audio préféré ("" = celui du flux). */
    val audioLanguage: String = "",
) {
    companion object {
        const val DEFAULT_INSTANCE = "https://framatube.org"
    }
}

class SettingsStore(context: Context) {
    private val store = context.settingsDataStore

    val settings: Flow<Settings> = store.data.map { p ->
        Settings(
            peertubeInstance = p[INSTANCE] ?: Settings.DEFAULT_INSTANCE,
            catalogUrl = p[CATALOG] ?: "",
            subtitleLanguage = p[SUBTITLES] ?: "off",
            audioLanguage = p[AUDIO] ?: "",
        )
    }

    suspend fun current(): Settings = settings.first()

    suspend fun setInstance(url: String) = store.edit { it[INSTANCE] = normalizeUrl(url) }
    suspend fun setCatalogUrl(url: String) = store.edit { it[CATALOG] = url.trim() }
    suspend fun setSubtitleLanguage(code: String) = store.edit { it[SUBTITLES] = code }
    suspend fun setAudioLanguage(code: String) = store.edit { it[AUDIO] = code }

    private fun normalizeUrl(url: String): String {
        val u = url.trim().trimEnd('/')
        return if (u.startsWith("http://") || u.startsWith("https://")) u else "https://$u"
    }

    private companion object {
        val INSTANCE = stringPreferencesKey("peertube_instance")
        val CATALOG = stringPreferencesKey("catalog_url")
        val SUBTITLES = stringPreferencesKey("subtitle_language")
        val AUDIO = stringPreferencesKey("audio_language")
    }
}
