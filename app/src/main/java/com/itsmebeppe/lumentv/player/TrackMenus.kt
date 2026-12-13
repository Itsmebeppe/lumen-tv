package com.itsmebeppe.lumentv.player

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.util.UnstableApi
import java.util.Locale

/** Une option d'un menu de pistes (qualité, sous-titres ou audio). */
data class TrackOption(
    val id: String,
    val label: String,
    val selected: Boolean,
    val language: String? = null,
)

data class TrackMenus(
    val quality: List<TrackOption> = emptyList(),
    val subtitles: List<TrackOption> = emptyList(),
    val audio: List<TrackOption> = emptyList(),
)

enum class TrackMenuType(val title: String) { QUALITY("Qualité"), SUBTITLES("Sous-titres"), AUDIO("Audio") }

/** Lit les pistes disponibles dans le lecteur et applique les choix de l'utilisateur. */
@OptIn(UnstableApi::class)
object TrackSelector {
    const val AUTO = "auto"
    const val OFF = "off"

    fun menus(player: Player): TrackMenus {
        val tracks = player.currentTracks
        val params = player.trackSelectionParameters

        // Qualité vidéo : une entrée par hauteur distincte, de la plus haute à la plus basse.
        val videoOverride = params.overrides.values.firstOrNull { it.type == C.TRACK_TYPE_VIDEO }
        val qualities = mutableListOf<Pair<Int, String>>() // hauteur -> id
        tracks.groups.forEachIndexed { g, group ->
            if (group.type != C.TRACK_TYPE_VIDEO) return@forEachIndexed
            for (i in 0 until group.length) {
                if (!group.isTrackSupported(i)) continue
                val h = group.getTrackFormat(i).height
                if (h > 0 && qualities.none { it.first == h }) qualities += h to "$g:$i"
            }
        }
        val currentHeight = player.videoSize.height
        val quality = buildList {
            add(TrackOption(AUTO, if (currentHeight > 0) "Auto (${heightLabel(currentHeight)})" else "Auto", videoOverride == null))
            qualities.sortedByDescending { it.first }.forEach { (h, id) ->
                val (g, i) = id.split(":").map(String::toInt)
                val selected = videoOverride != null &&
                    videoOverride.mediaTrackGroup == tracks.groups[g].mediaTrackGroup && i in videoOverride.trackIndices
                add(TrackOption(id, heightLabel(h), selected))
            }
        }

        val textDisabled = C.TRACK_TYPE_TEXT in params.disabledTrackTypes
        val subtitles = buildList {
            var anySelected = false
            val items = mutableListOf<TrackOption>()
            tracks.groups.forEachIndexed { g, group ->
                if (group.type != C.TRACK_TYPE_TEXT) return@forEachIndexed
                for (i in 0 until group.length) {
                    if (!group.isTrackSupported(i)) continue
                    val f = group.getTrackFormat(i)
                    val sel = !textDisabled && group.isTrackSelected(i)
                    anySelected = anySelected || sel
                    items += TrackOption("$g:$i", trackLabel(f, items.size + 1), sel, f.language)
                }
            }
            add(TrackOption(OFF, "Désactivés", !anySelected))
            addAll(items)
        }

        val audio = buildList {
            tracks.groups.forEachIndexed { g, group ->
                if (group.type != C.TRACK_TYPE_AUDIO) return@forEachIndexed
                for (i in 0 until group.length) {
                    if (!group.isTrackSupported(i)) continue
                    val f = group.getTrackFormat(i)
                    val channels = when (f.channelCount) {
                        1 -> " · mono"; 2 -> " · stéréo"; 6 -> " · 5.1"; 8 -> " · 7.1"; else -> ""
                    }
                    add(TrackOption("$g:$i", trackLabel(f, size + 1) + channels, group.isTrackSelected(i), f.language))
                }
            }
        }
        return TrackMenus(quality, subtitles, audio)
    }

    fun select(player: Player, type: TrackMenuType, optionId: String) {
        val builder = player.trackSelectionParameters.buildUpon()
        val trackType = when (type) {
            TrackMenuType.QUALITY -> C.TRACK_TYPE_VIDEO
            TrackMenuType.SUBTITLES -> C.TRACK_TYPE_TEXT
            TrackMenuType.AUDIO -> C.TRACK_TYPE_AUDIO
        }
        when (optionId) {
            AUTO -> builder.clearOverridesOfType(trackType)
            OFF -> builder.clearOverridesOfType(trackType).setTrackTypeDisabled(trackType, true)
            else -> {
                val (g, i) = optionId.split(":").map(String::toInt)
                val group = player.currentTracks.groups.getOrNull(g) ?: return
                builder.setTrackTypeDisabled(trackType, false)
                    .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, i))
            }
        }
        player.trackSelectionParameters = builder.build()
    }

    private fun heightLabel(h: Int): String = when {
        h >= 2160 -> "2160p · 4K"
        h >= 1440 -> "1440p"
        h >= 1080 -> "1080p · HD"
        else -> "${h}p"
    }

    private fun trackLabel(f: Format, index: Int): String {
        f.label?.takeIf { it.isNotBlank() }?.let { return it }
        val lang = f.language?.takeIf { it.isNotBlank() && it != C.LANGUAGE_UNDETERMINED }
        if (lang != null) {
            val name = Locale.forLanguageTag(lang).getDisplayLanguage(Locale.FRENCH)
            if (name.isNotBlank()) return name.replaceFirstChar { it.titlecase(Locale.FRENCH) }
        }
        return "Piste $index"
    }
}
