package com.miflix.native2.ui

import com.miflix.native2.data.FriendActivity
import com.miflix.native2.data.Friendship
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class MobileSocialRP278Test {
    private fun friend(id:String,online:Boolean,title:String="")=FriendActivity(id,id,title,0,0,null,online)

    @Test fun peopleWatchingComeFirstAndKeepTheirOrder() {
        val friends=listOf(friend("off",false,"Dune"),friend("on",true),friend("b",true,"FROM"),friend("a",true,"Dune"))
        assertEquals(listOf("b","a","on","off"),MobileSocialFormatRP278.ordered(friends).map {it.id})
        assertFalse(MobileSocialFormatRP278.watching(friends[0]))
        assertTrue("FROM" in MobileSocialFormatRP278.status(friends[2]))
        assertFalse("Dune" in MobileSocialFormatRP278.status(friends[0]))
    }

    @Test fun onlyRequestsSentToMeNeedAnAnswer() {
        val rows=listOf(Friendship("x","me","pending"),Friendship("me","y","pending"),Friendship("z","me","accepted"))
        assertEquals(listOf("x"),MobileSocialFormatRP278.incoming(rows,"me").map {it.sender})
        assertTrue(MobileSocialFormatRP278.incoming(rows,null).isEmpty())
    }

    @Test fun roomCodesKeepSixDigits() {
        assertEquals("482913",MobileSocialFormatRP278.code("48 29-13 77"))
        assertEquals("482 913",MobileSocialFormatRP278.room("482913"))
        assertEquals("48",MobileSocialFormatRP278.room("48"))
        // The server only takes 0-9, so digits from other scripts must not count as a full code.
        assertEquals("",MobileSocialFormatRP278.code("\u0661\u0662\u0663"))
    }

    @Test fun datesReadNaturally() {
        assertEquals("Diciembre 2026",MobileSocialFormatRP278.month(YearMonth.of(2026,12),true))
        assertEquals("Martes 29 de diciembre",MobileSocialFormatRP278.day(LocalDate.of(2026,12,29),true))
        assertEquals("Tuesday, December 29",MobileSocialFormatRP278.day(LocalDate.of(2026,12,29),false))
        assertEquals("8:30 PM",MobileSocialFormatRP278.time("2026-12-29 20:30"))
        assertEquals("pronto",MobileSocialFormatRP278.time("pronto"))
    }

    @Test fun settingsShowTheSavedValue() {
        assertEquals("4 GB",MobileProfileFormatRP278.size(4.0));assertEquals("1.5 GB",MobileProfileFormatRP278.size(1.5))
        assertNotEquals(MobileProfileFormatRP278.text(1.15f),MobileProfileFormatRP278.text(1.25f))
        assertTrue(MobileProfileFormatRP278.isTheme("default",""));assertFalse(MobileProfileFormatRP278.isTheme("sea",""))
        assertTrue("10" in MobileProfileFormatRP278.limit(10))
        assertEquals("loki",MobileProfileFormatRP278.pack("pack:loki:2"));assertEquals("brunio",MobileProfileFormatRP278.pack("ai:fox"))
    }
}