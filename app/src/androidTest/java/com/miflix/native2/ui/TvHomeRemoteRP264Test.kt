package com.miflix.native2.ui

import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.miflix.native2.model.MediaSummary
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TvHomeRemoteRP264Test {
    @get:Rule val device=createAndroidComposeRule<ComponentActivity>()

    private fun film(n:Int)=MediaSummary(n,"movie","Pelicula $n","",null,null,8.0,"2020")
    private fun press(code:Int) {
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(code)
        device.waitForIdle()
    }
    private fun SemanticsNodeInteraction.checkFocus() {
        try {
            assertIsFocused()
        } catch (e:AssertionError) {
            val touch=device.runOnIdle {device.activity.window.decorView.isInTouchMode}
            val active=device.onAllNodes(isFocused()).fetchSemanticsNodes().joinToString {it.config.toString()}
            throw AssertionError("Touch mode=$touch, focused nodes: $active\n${e.message}",e)
        }
    }
    private fun newState()=device.runOnIdle {
        AppState(device.activity.applicationContext).apply {
            tmdb.token=""
            saveTasteSetupPrompt(false)
            UiLanguage.code="es"
        }
    }

    @Test fun coldStartUpWithEmptyHistoryBeforeAndAfterLateHero() {
        val state=newState()
        // Avoid network discovery while holding the hero empty, as on the first frame of startup.
        device.runOnIdle {state.trending.add(film(0))}
        device.setContent {
            CompositionLocalProvider(LocalContentCarouselState provides state) {HomeScreen(state) {}}
        }
        val header=device.onNodeWithText("Inicio")
        header.checkFocus()
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        header.assertIsNotFocused()
        press(KeyEvent.KEYCODE_DPAD_UP)
        header.checkFocus()
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        header.assertIsNotFocused()
        device.runOnIdle {state.trending[0]=film(1)}
        device.waitForIdle()
        press(KeyEvent.KEYCODE_DPAD_UP)
        press(KeyEvent.KEYCODE_DPAD_UP)
        header.checkFocus()
    }

    @Test fun bothLayoutsAppendTwentyAndKeepDpadFocus() {
        val state=newState()
        device.runOnIdle {state.setCompactCardsRP264(false)}
        val raw=mapOf("movies" to (1..43).map(::film))
        val initial=mapOf("movies" to raw.getValue("movies").take(3))
        var count=0
        device.setContent {
            val position=remember {HomePositionRP165()}
            val paging=rememberTvPagingRP264(state,position,initial,raw)
            val movies=paging.rows.getValue("movies")
            androidx.compose.runtime.SideEffect {count=movies.size}
            CompositionLocalProvider(LocalTvPagingRP264 provides paging,LocalContentCarouselState provides state,
                LocalHomeShelfKey provides "movies",LocalContentTrailerAllowed provides false) {
                SpotlightRail("Películas",movies,resetEntryFocus=true,onClick={})
            }
        }
        device.onNodeWithContentDescription("Pelicula 1").checkFocus()
        repeat(3) {press(KeyEvent.KEYCODE_DPAD_RIGHT)}
        device.onNodeWithContentDescription("Cargar más").checkFocus()
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        device.runOnIdle {
            assertEquals(23,count)
            state.setCompactCardsRP264(true)
            assertTrue(state.compactCardsRP264)
        }
        device.waitForIdle()
        device.onNodeWithContentDescription("Pelicula 4").checkFocus()
        repeat(20) {press(KeyEvent.KEYCODE_DPAD_RIGHT)}
        device.onNodeWithContentDescription("Cargar más").checkFocus()
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        device.runOnIdle {assertEquals(43,count)}
        device.onNodeWithContentDescription("Pelicula 24").checkFocus()
    }
}
