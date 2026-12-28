"""Keep app locale separate from audio and wire native audio into desktop AutoPlay."""
from pathlib import Path
from patch_runtime import once


def apply(root: Path) -> None:
    src = root / "composeApp/src"
    common = src / "commonMain/kotlin/com/nuvio/app/features"
    desktop = src / "desktopMain/kotlin/com/nuvio/app/features"
    once(desktop / "settings/ThemeSettingsStorage.desktop.kt",
         "private val deviceLocale = Locale.getDefault()",
         "internal val deviceLocale = Locale.getDefault()")
    once(desktop / "player/PlayerLanguagePreferences.desktop.kt",
         "import java.util.Locale", "import com.nuvio.app.features.settings.ThemeSettingsStorage")
    once(desktop / "player/PlayerLanguagePreferences.desktop.kt",
         "Locale.getDefault()", "ThemeSettingsStorage.deviceLocale")
    selector = common / "streams/StreamAutoPlaySelector.kt"
    once(selector, "    ): StreamItem? =",
         "        audioTargets: List<String> = emptyList(),\n    ): StreamItem? =")
    once(selector, "            activeResolverProviderId = activeResolverProviderId,",
         "            activeResolverProviderId = activeResolverProviderId,\n            audioTargets = audioTargets,")
    once(selector, "    ): StreamAutoPlayEvaluation {",
         "        audioTargets: List<String> = emptyList(),\n    ): StreamAutoPlayEvaluation {")
    once(selector, """                .forEach(::add)
        }
        val selected = readyStreams.firstOrNull()""", """                .forEach(::add)
        }.let { rankBrunioAutoPlayByAudio(it, audioTargets) }
        val selected = readyStreams.firstOrNull()""")
    streams = common / "streams/StreamsRepository.kt"
    once(streams, "            var timeoutElapsed = false",
         "            var timeoutElapsed = false\n            val audioTargets = brunioStreamAudioTargets(playerSettings)")
    once(streams, """                    bingeGroupOnly = bingeGroupOnly,
                    debridEnabled""", """                    bingeGroupOnly = bingeGroupOnly,
                    audioTargets = audioTargets,
                    debridEnabled""")
    once(streams, "if (persistedBingeGroup != null && !timeoutElapsed)",
         "if (persistedBingeGroup != null && !timeoutElapsed && audioTargets.isEmpty())")
    once(streams, "persistedBingeGroup != null -> evaluateAutoPlay(bingeGroupOnly = true)",
         "persistedBingeGroup != null && audioTargets.isEmpty() -> evaluateAutoPlay(bingeGroupOnly = true)")
    next_episode = common / "player/PlayerNextEpisodeAutoPlay.kt"
    once(next_episode, "import com.nuvio.app.features.streams.StreamAutoPlaySelector",
         "import com.nuvio.app.features.streams.StreamAutoPlaySelector\n"
         "import com.nuvio.app.features.streams.brunioStreamAudioTargets")
    once(next_episode, "        fun trySelectStream(streams: List<StreamItem>): StreamItem? =",
         "        val audioTargets = brunioStreamAudioTargets(settings)\n\n"
         "        fun trySelectStream(streams: List<StreamItem>): StreamItem? =")
    once(next_episode, "                bingeGroupOnly = bingeGroupOnlyManualMode,",
         "                bingeGroupOnly = bingeGroupOnlyManualMode,\n                audioTargets = audioTargets,")
    once(next_episode, """            if (preferredBingeGroup == null || !settings.streamAutoPlayPreferBingeGroup) return null""",
         """            if (preferredBingeGroup == null || !settings.streamAutoPlayPreferBingeGroup ||
                (audioTargets.isNotEmpty() && !bingeGroupOnlyManualMode)
            ) return null""")
    direct = common / "debrid/DirectDebridStreamPreparer.kt"
    once(direct, "import com.nuvio.app.features.streams.StreamAutoPlaySelector",
         "import com.nuvio.app.features.streams.StreamAutoPlaySelector\n"
         "import com.nuvio.app.features.streams.brunioStreamAudioTargets")
    once(direct, "            selectedPlugins = playerSettings.streamAutoPlaySelectedPlugins,",
         "            selectedPlugins = playerSettings.streamAutoPlaySelectedPlugins,\n"
         "            audioTargets = brunioStreamAudioTargets(playerSettings),")
    settings = common / "settings"
    once(settings / "PlaybackSettingsPage.kt",
         "SettingsPage.PlaybackStreamSelection -> PlaybackStreamSettings(isTablet, settings)",
         "SettingsPage.PlaybackStreamSelection -> PlaybackStreamSettings(isTablet, settings) {\n"
         "                onPageChange(SettingsPage.PlaybackAudio)\n"
         "            }")
    playback = settings / "PlaybackStreamSettings.kt"
    once(playback, "import com.nuvio.app.features.player.PlayerSettingsRepository",
         "import com.nuvio.app.features.player.PlayerSettingsRepository\n"
         "import com.nuvio.app.features.player.languageLabelForCode")
    once(playback, "    settings: PlayerSettingsUiState,\n) {",
         "    settings: PlayerSettingsUiState,\n    onOpenAudioSettings: (() -> Unit)? = null,\n) {")
    once(playback, "                if (settings.streamAutoPlayMode == StreamAutoPlayMode.REGEX_MATCH) {",
         """                if (onOpenAudioSettings != null) {
                    SettingsGroupDivider(isTablet = isTablet)
                    SettingsNavigationRow(
                        title = stringResource(Res.string.settings_playback_preferred_audio_language),
                        description = languageLabelForCode(settings.preferredAudioLanguage),
                        isTablet = isTablet,
                        onClick = onOpenAudioSettings,
                    )
                }
                if (settings.streamAutoPlayMode == StreamAutoPlayMode.REGEX_MATCH) {""")
