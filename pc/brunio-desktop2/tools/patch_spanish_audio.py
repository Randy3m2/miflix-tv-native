"""PC-only Spanish source metadata, preferred add-on order, and audio track selection."""
from pathlib import Path
from patch_runtime import once

def apply(root: Path) -> None:
    app = root / "composeApp/src/commonMain/kotlin/com/nuvio/app"
    model = app / "features/streams/StreamModels.kt"
    once(model, '    val serverTarget: ServerPlaybackTarget? = null,\n) {',
         '''    val serverTarget: ServerPlaybackTarget? = null,
    val declaredAudioLanguages: List<String> = emptyList(),
    val languageHints: List<String> = emptyList(),
) {''')
    parser = app / "features/streams/StreamParser.kt"
    once(parser, '                streamType = normalizeStreamType(obj.string("type")),\n',
         '''                streamType = normalizeStreamType(obj.string("type")),
                declaredAudioLanguages = (obj.languageValues("audioLanguages") +
                    obj.languageValues("audioLanguage") +
                    hintsObj?.languageValues("audioLanguages").orEmpty() +
                    hintsObj?.languageValues("audioLanguage").orEmpty()).distinct(),
                languageHints = (obj.languageValues("languages") +
                    obj.languageValues("language") + hintsObj?.languageValues("languages").orEmpty()).distinct(),
''')
    once(parser, '    private fun JsonObject.string(name: String): String? =',
         '''    private fun JsonObject.languageValues(name: String): List<String> {
        val values = when (val value = this[name]) {
            is JsonArray -> value.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
            is JsonPrimitive -> listOfNotNull(value.contentOrNull)
            else -> emptyList()
        }
        return values.flatMap { it.split(Regex("[,;|/]")) }
            .map(String::trim).filter { it.isNotBlank() }.distinct()
    }

    private fun JsonObject.string(name: String): String? =''')

    for relative in ["features/streams/StreamsRepository.kt", "features/player/PlayerStreamsRepository.kt"]:
        repo = app / relative
        once(repo, 'import com.nuvio.app.features.addons.AddonRepository\n',
             'import com.nuvio.app.features.addons.AddonRepository\n'
             'import com.nuvio.app.features.brunio.isBrunioMandanguitaManifest\n'
             'import com.nuvio.app.features.brunio.prioritizeBrunioMandanguita\n'
             + ('import com.nuvio.app.features.streams.brunioPreferredSpanishTarget\n' if 'player/' in relative else ''))
        once(repo, '        val streamAddons = installedAddons\n',
             '''        val spanishPreferred = brunioPreferredSpanishTarget(playerSettings) != null
        val streamAddons = prioritizeBrunioMandanguita(installedAddons, spanishPreferred, { it.manifestUrl })
''')
        # Direct resolver groups otherwise jump ahead of the preferred bundled provider.
        once(repo, '        if (streamAddons.isEmpty() && pluginProviderGroups.isEmpty() && serverSources.isEmpty()) {',
             '''        if (spanishPreferred) {
            preferredGroupIds.addAll(streamAddons.filter {
                isBrunioMandanguitaManifest(it.manifest.transportUrl)
            }.map { it.addonId })
        }
        if (streamAddons.isEmpty() && pluginProviderGroups.isEmpty() && serverSources.isEmpty()) {''')

    screen = app / "features/streams/StreamsScreen.kt"
    once(screen, '    val filteredGroups = uiState.filteredGroups\n',
         '''    val languageSettings by remember {
        PlayerSettingsRepository.ensureLoaded()
        PlayerSettingsRepository.uiState
    }.collectAsStateWithLifecycle()
    val spanishTarget = brunioPreferredSpanishTarget(languageSettings)
    val filteredGroups = remember(uiState.filteredGroups, spanishTarget) {
        uiState.filteredGroups.map { group -> group.copy(streams = group.streams.brunioSpanishFirst(spanishTarget)) }
    }
''')
    player = app / "features/player/PlayerStreamList.kt"
    once(player, 'import com.nuvio.app.features.streams.StreamItem\n',
         'import com.nuvio.app.features.streams.StreamItem\n'
         'import com.nuvio.app.features.streams.brunioPreferredSpanishTarget\n'
         'import com.nuvio.app.features.streams.brunioSpanishFirst\n')
    once(player, '    val streams = streamsUiState.allStreams\n',
         '''    val languageSettings by remember {
        PlayerSettingsRepository.ensureLoaded()
        PlayerSettingsRepository.uiState
    }.collectAsStateWithLifecycle()
    val spanishTarget = brunioPreferredSpanishTarget(languageSettings)
    val streams = remember(streamsUiState.allStreams, spanishTarget) {
        streamsUiState.allStreams.brunioSpanishFirst(spanishTarget)
    }
''')
    card = app / "features/streams/StreamCard.kt"
    once(card, 'import com.nuvio.app.isDesktop\n',
         'import com.nuvio.app.isDesktop\n'
         'import nuvio.composeapp.generated.resources.Res\n'
         'import nuvio.composeapp.generated.resources.brunio_audio_reported\n'
         'import nuvio.composeapp.generated.resources.brunio_audio_indicated\n'
         'import nuvio.composeapp.generated.resources.brunio_spanish_castilian\n'
         'import nuvio.composeapp.generated.resources.lang_spanish\n'
         'import nuvio.composeapp.generated.resources.lang_spanish_latin_america\n'
         'import org.jetbrains.compose.resources.stringResource\n')
    once(card, '            val subtitle = stream.streamSubtitle\n',
         '''            val spanishEvidence = remember(stream) { stream.brunioSpanishEvidence() }
            if (spanishEvidence.variants.isNotEmpty()) {
                val labels = listOfNotNull(
                    if (LATIN_AMERICAN_SPANISH in spanishEvidence.variants)
                        stringResource(Res.string.lang_spanish_latin_america) else null,
                    if (CASTILIAN_SPANISH in spanishEvidence.variants)
                        stringResource(Res.string.brunio_spanish_castilian) else null,
                    if (SPANISH in spanishEvidence.variants)
                        stringResource(Res.string.lang_spanish) else null,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = stringResource(
                        if (spanishEvidence.reported) Res.string.brunio_audio_reported
                        else Res.string.brunio_audio_indicated, labels.joinToString(" / "),
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
            val subtitle = stream.streamSubtitle
''')
    # Keep the existing behavior for every other language.
    track = app / "features/player/PlayerTrackSelection.kt"
    once(track, 'import com.nuvio.app.features.addons.AddonResource\n',
         'import com.nuvio.app.features.addons.AddonResource\n'
         'import com.nuvio.app.features.streams.brunioSpanishPreference\n'
         'import com.nuvio.app.features.streams.brunioPreferredSpanishTrackIndex\n')
    once(track, '    for (language in languages) {\n        val index = tracks.indexOfFirst { languageMatchesPreference(it.language, language) }',
         '''    for (language in languages) {
        if (brunioSpanishPreference(language) != null) {
            val spanishIndex = brunioPreferredSpanishTrackIndex(tracks, language)
            if (spanishIndex >= 0) return spanishIndex
            continue
        }
        val index = tracks.indexOfFirst { languageMatchesPreference(it.language, language) }''')

    for locale, strings in [
        ("values", [
            ("brunio_audio_reported", "Reported audio: %1$s"),
            ("brunio_audio_indicated", "Language indicated: %1$s"),
            ("brunio_spanish_castilian", "Spanish (Spain)"),
        ]),
        ("values-es", [
            ("brunio_audio_reported", "Audio indicado por la fuente: %1$s"),
            ("brunio_audio_indicated", "Idioma indicado: %1$s"),
            ("brunio_spanish_castilian", "Español (España)"),
        ]),
    ]:
        path = root / "composeApp/src/commonMain/composeResources" / locale / "strings.xml"
        once(path, '</resources>', ''.join(f'    <string name="{name}">{label}</string>\n' for name, label in strings) + '</resources>')
