package com.miflix.native2.ui

import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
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
class TvSettingsRemoteRP277Test {
    @get:Rule val device=createAndroidComposeRule<ComponentActivity>()

    private fun press(key:Int) {
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(key)
        device.waitForIdle()
    }
    private fun focus(tag:String) {
        // The isolated harness does not include AppShell, which normally leaves
        // touch mode when the TV header claims remote focus.
        InstrumentationRegistry.getInstrumentation().setInTouchMode(false)
        device.waitForIdle()
        device.onNodeWithTag(tag).performSemanticsAction(SemanticsActions.RequestFocus)
        device.waitForIdle()
        checkFocus(tag)
    }
    private fun checkFocus(tag:String) {
        try {device.onNodeWithTag(tag).assertIsFocused()}
        catch(error:AssertionError) {
            val touch=device.runOnIdle {device.activity.window.decorView.isInTouchMode}
            val active=device.onAllNodes(isFocused()).fetchSemanticsNodes().joinToString {it.config.toString()}
            throw AssertionError("Touch mode=$touch, focused nodes: $active\n${error.message}",error)
        }
    }

    @Test fun categoryRailAndLongFormTraverseWithoutFocusJumps() {
        device.setContent {
            var category by remember {mutableStateOf("account")}
            SettingsPaneRP277(category,SettingsCategories,{category=it},"Help","Description","") {
                for(index in 0..12) item(index) {
                    SettingsTileRC103("$category option $index","Description","lists",
                        modifier=Modifier.testTag("option-$category-$index"),checked=false) {}
                }
            }
        }
        focus("settings-category-account")
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        checkFocus("settings-category-playback")
        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        checkFocus("option-playback-0")
        for(index in 1..12) {
            press(KeyEvent.KEYCODE_DPAD_DOWN)
            checkFocus("option-playback-$index")
            device.onNodeWithTag("option-playback-$index").assertIsDisplayed()
        }
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        checkFocus("option-playback-12")
        for(index in 11 downTo 0) {
            press(KeyEvent.KEYCODE_DPAD_UP)
            checkFocus("option-playback-$index")
            device.onNodeWithTag("option-playback-$index").assertIsDisplayed()
        }
        press(KeyEvent.KEYCODE_DPAD_LEFT)
        checkFocus("settings-category-playback")
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        checkFocus("settings-category-language")
        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        checkFocus("option-language-0")
        device.onNodeWithTag("option-language-0").assertIsDisplayed()
    }

    @Test fun whiteFocusUsesSameGeometryAndPlayerScopeIsExcluded() {
        var normal=false
        var mobile=false
        var header=false
        var player=false
        device.setContent {
            normal=modernTvActionRP277()
            CompositionLocalProvider(LocalMobileBrunioRP133 provides true) {mobile=modernTvActionRP277()}
            CompositionLocalProvider(LocalLegacyTvActionRP277 provides true) {header=modernTvActionRP277()}
            CompositionLocalProvider(LocalPlayerMenuSide provides true) {player=modernTvActionRP277()}
            Column(Modifier.fillMaxSize().padding(20.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                FocusButton("Primary",Modifier.width(220.dp).testTag("primary")) {}
                ModernButtonRP63("Secondary",Modifier.width(220.dp).testTag("secondary")) {}
            }
        }
        device.runOnIdle {assertTrue(normal);assertFalse(mobile);assertFalse(header);assertFalse(player)}
        focus("primary")
        val first=device.onNodeWithTag("primary")
        checkFocus("primary")
        val before=first.fetchSemanticsNode().boundsInRoot.size
        val bitmap=first.captureToImage().toPixelMap()
        val pixel=bitmap[bitmap.width/5,bitmap.height/2]
        assertTrue("Focused fill must be near white: $pixel",pixel.red>.85f && pixel.green>.85f && pixel.blue>.85f)
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        checkFocus("secondary")
        assertEquals(before,first.fetchSemanticsNode().boundsInRoot.size)
    }
}
