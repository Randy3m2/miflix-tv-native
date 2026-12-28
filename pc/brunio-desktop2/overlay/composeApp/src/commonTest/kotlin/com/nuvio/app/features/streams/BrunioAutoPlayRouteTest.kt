package com.nuvio.app.features.streams

import com.nuvio.app.features.player.PlayerSettingsUiState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class BrunioAutoPlayRouteTest {
    @Test
    fun resolvedMovieRequestSettlesOnTheOriginalRoute() {
        val type = "brunio-autoplay-test"
        val route = "tmdb:movie:424242"
        StreamsRepository.clear()
        try {
            // Unsupported synthetic type: no real provider request or playback.
            StreamsRepository.load(type, "tt1234567", routeVideoId = route)
            val state = StreamsRepository.uiState.value
            val expected = StreamsRepository.requestToken(type, route)
            assertEquals(expected, state.requestToken)
            assertFalse(state.shouldShowAutoPlayLoading(expected, firstStreamSettings, false))
        } finally {
            StreamsRepository.clear()
        }
    }

    @Test
    fun reloadingKeepsEpisodeAndManualSelectionInTheRouteToken() {
        val type = "brunio-autoplay-test"
        val route = "tmdb:series:424242:2:7"
        StreamsRepository.clear()
        try {
            StreamsRepository.reload(
                type = type,
                videoId = "tt1234567:2:7",
                season = 2,
                episode = 7,
                manualSelection = true,
                routeVideoId = route,
            )
            assertEquals(
                StreamsRepository.requestToken(type, route, 2, 7, true),
                StreamsRepository.uiState.value.requestToken,
            )
        } finally {
            StreamsRepository.clear()
        }
    }

    private val firstStreamSettings =
        PlayerSettingsUiState(streamAutoPlayMode = StreamAutoPlayMode.FIRST_STREAM)
}
