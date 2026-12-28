package com.nuvio.app.features.streams

import com.nuvio.app.features.player.PlayerSettingsUiState
import kotlin.test.Test
import kotlin.test.assertEquals

class BrunioStreamAudioPreferenceTest {
    private fun link(id: String, text: String? = null) = StreamItem(
        url = "https://example.invalid/$id",
        description = text,
        addonName = "fixture",
        addonId = "fixture",
    )

    @Test fun prefersLatinoThenEnglishAndIgnoresSubtitleLabels() {
        val unknown = link("unknown", "1080p")
        val english = link("english", "Audio: English")
        val subtitles = link("subs", "Subtítulos: Español Latino")
        val spain = link("spain", "Castellano")
        val latino = link("latino", "1080p | Audio: Español Latino")
        val choices = listOf(unknown, english, subtitles, spain, latino)
        assertEquals(
            listOf(latino, english, unknown, subtitles, spain),
            rankBrunioAutoPlayByAudio(choices, listOf("es-419", "en")),
        )
    }

    @Test fun absentLanguageDoesNotRejectOrReorderPlayableLinks() {
        val choices = listOf(link("unknown"), link("x", "Audio: English"))
        assertEquals(choices, rankBrunioAutoPlayByAudio(choices, listOf("ja")))
        assertEquals(choices, rankBrunioAutoPlayByAudio(choices, emptyList()))
    }

    @Test fun genericSpanishCanMatchRegionalAudioButNotViceVersa() {
        val english = link("en", "Audio: English")
        val latino = link("lat", "Audio: es-MX")
        val spain = link("es", "Audio: Castellano")
        assertEquals(latino, rankBrunioAutoPlayByAudio(listOf(english, latino), listOf("es")).first())
        assertEquals(latino, rankBrunioAutoPlayByAudio(listOf(spain, latino), listOf("es-419")).first())
    }

    @Test fun autoplayRespectsRegexAndNeverSelectsAnUnavailableLink() {
        val english = link("en", "Allowed | Audio: English")
        val latino = link("lat", "Blocked | Audio: Latino")
        val unavailable = link("bad", "Allowed | Audio: Latino").copy(url = null)
        val choices = listOf(english, unavailable, latino)
        fun pick(mode: StreamAutoPlayMode) = StreamAutoPlaySelector.selectAutoPlayStream(
            streams = choices,
            mode = mode,
            regexPattern = "Allowed",
            source = StreamAutoPlaySource.ALL_SOURCES,
            installedAddonNames = emptySet(),
            selectedAddons = emptySet(),
            selectedPlugins = emptySet(),
            audioTargets = listOf("es-419"),
        )
        assertEquals(english, pick(StreamAutoPlayMode.REGEX_MATCH))
        assertEquals(latino, pick(StreamAutoPlayMode.FIRST_STREAM))
        assertEquals(null, pick(StreamAutoPlayMode.MANUAL))
    }

    @Test fun onlyConcreteLanguagesRankLinksAndExternalPlayerKeepsExistingOrder() {
        assertEquals(emptyList(), brunioStreamAudioTargets(PlayerSettingsUiState(preferredAudioLanguage = "device")))
        assertEquals(listOf("es-419", "en"), brunioStreamAudioTargets(
            PlayerSettingsUiState(preferredAudioLanguage = "es-419", secondaryPreferredAudioLanguage = "en"),
        ))
        assertEquals(emptyList(), brunioStreamAudioTargets(
            PlayerSettingsUiState(preferredAudioLanguage = "es-419", externalPlayerEnabled = true),
        ))
    }
}
