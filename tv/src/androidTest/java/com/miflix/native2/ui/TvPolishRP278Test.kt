package com.miflix.native2.ui

import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TvPolishRP278Test {
    @get:Rule val device=createAndroidComposeRule<ComponentActivity>()

    private fun press(key:Int) {
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(key)
        device.waitForIdle()
    }
    private fun keyboardMode() {
        InstrumentationRegistry.getInstrumentation().setInTouchMode(false)
        device.waitForIdle()
    }
    private fun state()=device.runOnIdle {
        AppState(device.activity.applicationContext).apply {
            tmdb.token=""
            saveTasteSetupPrompt(false)
            UiLanguage.code="es"
            screen=Screen.MY_LIST
        }
    }
    private fun assertFocus(node:SemanticsNodeInteraction) {
        try {node.assertIsFocused()} catch(e:AssertionError) {
            val focused=device.onAllNodes(isFocused()).fetchSemanticsNodes().joinToString {it.config.toString()}
            throw AssertionError("Actual focus: $focused\n${e.message}",e)
        }
    }

    @Test fun standardChoiceGridAndAndroidTvHomeUseConsistentSettingsCards() {
        val app=state()
        device.setContent {
            var option by remember {mutableStateOf("es")}
            Column(Modifier.fillMaxSize().padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                SettingsSectionCard {
                    SettingsHeadingRC103("Layout","Choose")
                    SettingsChoiceGridRP278(listOf("es" to "First language","en" to "Second language"),option,"Language","language",columns=2) {option=it}
                }
                TvHomeSettingsRP167(app)
            }
        }
        keyboardMode()
        val first=device.onNodeWithText("First language")
        val second=device.onNodeWithText("Second language")
        first.performSemanticsAction(SemanticsActions.RequestFocus)
        assertFocus(first)
        first.assertIsSelected()
        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        assertFocus(second)
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        second.assertIsSelected()
        first.assertIsNotSelected()
        device.onNodeWithText("Inicio de Android TV").assertExists()
        if(com.miflix.native2.data.TvHomeRP167.supported(device.activity)) {
            device.onNodeWithText("Filas de BruniO").assertExists()
            device.onNodeWithText("Actualizar filas").assertExists()
        } else device.onNodeWithText("No disponible en este launcher").assertExists()
    }

    @Test fun myListEntersSeriesFirstEvenWithMoviesEarlierInFavorites() {
        val app=state()
        device.runOnIdle {app.favorites.clear();app.favorites.addAll(listOf("tmdb:movie:701","tmdb:series:702","tmdb:series:703"))}
        device.setContent {ModernMyListScreenRP63(app) {}}
        keyboardMode()
        device.waitUntil(6000L) {app.myListRows(app.myListKey).any {it.cloudId=="tmdb:series:702"}}
        val title=app.myListRows(app.myListKey).first {it.cloudId=="tmdb:series:702"}.title
        device.waitUntil(6000L) {device.onAllNodesWithContentDescription(title).fetchSemanticsNodes().isNotEmpty()}
        device.waitForIdle()
        assertFocus(device.onNodeWithContentDescription(title))
        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        val second=app.myListRows(app.myListKey).first {it.cloudId=="tmdb:series:703"}.title
        assertFocus(device.onNodeWithContentDescription(second))
    }

    @Test fun aLateSeriesDoesNotStealFocusFromMovieOnlyEntry() {
        val app=state()
        device.runOnIdle {app.favorites.clear();app.favorites.add("tmdb:movie:701")}
        device.setContent {ModernMyListScreenRP63(app) {}}
        keyboardMode()
        device.waitUntil(6000L) {app.myListRows(app.myListKey).any {it.cloudId=="tmdb:movie:701"}}
        val title=app.myListRows(app.myListKey).first {it.cloudId=="tmdb:movie:701"}.title
        device.waitUntil(6000L) {device.onAllNodesWithContentDescription(title).fetchSemanticsNodes().isNotEmpty()}
        device.waitForIdle()
        assertFocus(device.onNodeWithContentDescription(title))
        device.runOnIdle {app.favorites.add(0,"tmdb:series:702")}
        device.waitUntil(6000L) {app.myListRows(app.myListKey).any {it.cloudId=="tmdb:series:702"}}
        device.waitForIdle()
        assertFocus(device.onNodeWithContentDescription(title))
    }
}
