package com.miflix.native2.ui

import androidx.compose.ui.graphics.Color
import org.junit.Assert.*
import org.junit.Test

class TvActionStyleRP277Test {
    @Test fun focusOverridesSelectionAndDestructiveColor() {
        for(selected in listOf(false,true)) {
            assertEquals(Color(0xFFF5F5F5),TvActionStyleRP277.fill(true,selected))
            for(destructive in listOf(false,true)) {
                assertEquals(Color(0xFF161616),TvActionStyleRP277.ink(true,destructive))
                assertEquals(Color(0xFFF5F5F5),TvActionStyleRP277.edge(true,selected,destructive))
            }
        }
        assertEquals(Color.Transparent,TvActionStyleRP277.fill(false))
        assertNotEquals(TvActionStyleRP277.fill(false),TvActionStyleRP277.fill(false,true))
    }

    @Test fun scrollingRevealsOnlyClippedFocusedControl() {
        assertEquals(0f,SettingsBringRP277.calculateScrollDistance(40f,60f,300f),0f)
        assertEquals(42f,SettingsBringRP277.calculateScrollDistance(270f,60f,300f),0f)
        assertEquals(-32f,SettingsBringRP277.calculateScrollDistance(-20f,60f,300f),0f)
        assertEquals(0f,SettingsBringRP277.calculateScrollDistance(-50f,500f,300f),0f)
        assertEquals(28f,SettingsBringRP277.calculateScrollDistance(40f,500f,300f),0f)
    }
}
