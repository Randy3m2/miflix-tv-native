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
    private fun focus(tag:String)=device.onNodeWithTag(tag).performSemanticsAction(SemanticsActions.RequestFocus)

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
        device.onNodeWithTag("settings-category-playback").assertIsFocused()
        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        device.onNodeWithTag("option-playback-0").assertIsFocused()
        for(index in 1..12) {
            press(KeyEvent.KEYCODE_DPAD_DOWN)
            device.onNodeWithTag("option-playback-$index").assertIsFocused().assertIsDisplayed()
        }
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        device.onNodeWithTag("option-playback-12").assertIsFocused()
        for(index in 11 downTo 0) {
            press(KeyEvent.KEYCODE_DPAD_UP)
            device.onNodeWithTag("option-playback-$index").assertIsFocused().assertIsDisplayed()
        }
        press(KeyEvent.KEYCODE_DPAD_LEFT)
        device.onNodeWithTag("settings-category-playback").assertIsFocused()
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        device.onNodeWithTag("settings-category-language").assertIsFocused()
        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        device.onNodeWithTag("option-language-0").assertIsFocused().assertIsDisplayed()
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
        first.assertIsFocused()
        val before=first.fetchSemanticsNode().boundsInRoot.size
        val bitmap=first.captureToImage().toPixelMap()
        val pixel=bitmap[bitmap.width/5,bitmap.height/2]
        assertTrue("Focused fill must be near white: $pixel",pixel.red>.85f && pixel.green>.85f && pixel.blue>.85f)
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        device.onNodeWithTag("secondary").assertIsFocused()
        assertEquals(before,first.fetchSemanticsNode().boundsInRoot.size)
    }
}
