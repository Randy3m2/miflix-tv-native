package com.nuvio.app.features.streams

import com.nuvio.app.features.player.AudioTrack
import com.nuvio.app.features.player.findPreferredAudioTrackIndex
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BrunioSpanishAudioTest {
    private fun parse(body: String): List<StreamItem> =
        StreamParser.parse(body, "Fixture", "addon:fixture")

    @Test fun providerMetadataSurvivesParserAndKeepsOriginalTitle() {
        val source = parse("""{"streams":[{"url":"https://media.example.test/movie.mkv","name":"1080p",
            "title":"Film","description":"Video information","audioLanguages":["spa","eng"],
            "behaviorHints":{"audioLanguages":"es-419","filename":"Film.mkv"}}]}""").single()
        assertEquals("Film", source.title)
        assertEquals(listOf("spa", "eng", "es-419"), source.declaredAudioLanguages)
        assertTrue(source.brunioSpanishEvidence().reported)
        assertTrue(LATIN_AMERICAN_SPANISH in source.brunioSpanishEvidence().variants)
    }

    @Test fun stringAndHintLanguageFieldsRecognizedWithoutClaimingAudio() {
        val source = parse("""{"streams":[{"url":"https://media.example.test/a","languages":"es-MX,eng",
            "behaviorHints":{"filename":"Sample.mkv"}}]}""").single()
        assertEquals(setOf(LATIN_AMERICAN_SPANISH), source.brunioSpanishEvidence().variants)
        assertFalse(source.brunioSpanishEvidence().reported)
    }

    @Test fun subtitlesAndMultiDoNotImplySpanishAudio() {
        for (text in listOf("English audio | subtitles Español", "Spanish subtitles", "MULTI 1080p", "Vose", "The Last Film")) {
            val source = StreamItem(name = text, url = "https://media.example.test/a", addonName = "Fixture", addonId = "a")
            assertEquals(emptySet(), source.brunioSpanishEvidence().variants, text)
        }
        assertEquals(emptySet(), brunioSpanishEvidence(emptyList(), listOf("Spanish subtitles"), emptyList()).variants)
    }

    @Test fun explicitEnglishOverridesSpanishTitleAndGenericMetadataCanRefineTrackLabel() {
        assertEquals(emptySet(), brunioSpanishEvidence(listOf("eng"), listOf("es"), listOf("Latino")).variants)
        val tracks = listOf(
            AudioTrack(0, "1", "Castellano", "spa"),
            AudioTrack(1, "2", "Español Latino 5.1", "spa"),
            AudioTrack(2, "3", "English", "eng"),
        )
        assertEquals(1, findPreferredAudioTrackIndex(tracks, listOf("es-419", "en")))
        assertEquals(0, findPreferredAudioTrackIndex(tracks, listOf("es-es", "en")))
        assertEquals(1, findPreferredAudioTrackIndex(tracks, listOf("es")))
        assertEquals(2, findPreferredAudioTrackIndex(tracks, listOf("en", "es")))
    }

    @Test fun missingLanguageCodeCanUseActualTrackLabelButEnglishCodeWins() {
        val tracks = listOf(AudioTrack(0, "1", "Spanish commentary", "eng"),
            AudioTrack(1, "2", "Español latino", "und"))
        assertEquals(1, findPreferredAudioTrackIndex(tracks, listOf("es-419")))
        assertEquals(-1, brunioPreferredSpanishTrackIndex(tracks.take(1), "es"))
    }

    @Test fun allResultsRetainedAndSpanishPreferenceSortsStable() {
        val rows = parse("""{"streams":[
            {"url":"https://media.example.test/en","audioLanguage":"eng"},
            {"url":"https://media.example.test/es","audioLanguage":"es-ES"},
            {"url":"https://media.example.test/unknown","name":"MULTI"},
            {"url":"https://media.example.test/lat","audioLanguage":"es-419"},
            {"url":"https://media.example.test/lat2","audioLanguage":"es-MX"}]}""")
        assertEquals(listOf(rows[3], rows[4], rows[1], rows[0], rows[2]), rows.brunioSpanishFirst("es-419"))
        assertEquals(rows, rows.brunioSpanishFirst(null))
        assertEquals(rows.toSet(), rows.brunioSpanishFirst("es-419").toSet())
    }

    @Test fun malformedOptionalLanguageMetadataDoesNotDiscardSource() {
        val source = parse("""{"streams":[{"url":"https://media.example.test/a",
            "audioLanguages":[{},null,42,"es-419"],"language":{"unexpected":true}}]}""").single()
        assertTrue(LATIN_AMERICAN_SPANISH in source.brunioSpanishEvidence().variants)
    }
}
