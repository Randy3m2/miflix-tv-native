package com.miflix.native2.ui

import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.miflix.native2.model.MediaSummary
import com.miflix.native2.model.PlaybackProgress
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

    @Test fun moodOpensItsOwnPageWithUniqueSelections() {
        val state=newState()
        device.runOnIdle {
            state.forYou.addAll((1..80).map {film(it).copy(year=(2000+it%24).toString())})
            state.openMoodRP269("")
            assertEquals(Screen.PLATFORM_DETAIL,state.screen)
        }
        device.setContent { PlatformScreen(state) {} }
        device.waitUntil(5000L) {state.moodHubRP269!!.shelves.count {it.titles.isNotEmpty()}>=3}
        device.runOnIdle {
            val ids=state.moodHubRP269!!.shelves.flatMap {it.titles}.map {it.cloudId}
            assertEquals(ids.size,ids.distinct().size)
            assertEquals(80,ids.size)
        }
        device.onNodeWithContentDescription("Pelicula 1").checkFocus()
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        device.onNodeWithContentDescription("Pelicula 21").checkFocus()
    }

    @Test fun searchKeepsAcceptingLettersDuringResults() {
        val state=newState()
        device.runOnIdle {
            state.screen=Screen.SEARCH
            state.movies.add(film(9).copy(title="Zombie Land"))
        }
        device.setContent { CinematicSearchScreen(state,{}) }
        for(letter in "zombie") device.onNodeWithContentDescription(letter.toString()).performClick()
        device.waitUntil(5000L) {state.searchQuery=="zombie"}
        device.onNodeWithText("zombie").assertIsDisplayed()
        device.waitUntil(5000L) {device.onAllNodesWithText("Zombie Land").fetchSemanticsNodes().isNotEmpty()}
        device.onNodeWithText("Zombie Land").assertIsDisplayed()
        device.onNodeWithContentDescription("s").performClick()
        device.onNodeWithText("zombies").assertIsDisplayed()
        device.runOnIdle {
            state.screen=Screen.HOME
            state.screen=Screen.SEARCH
            assertEquals("",state.searchQuery)
        }
        device.onNodeWithText("zombies").assertDoesNotExist()
    }

    @Test fun tvEpisodeStartsAtSavedPositionAndKeepsMovingAfterSourceSwitch() {
        val state=newState()
        device.setContent {}
        val first=device.activity.cacheDir.resolve("episode273a.mp4")
        val second=device.activity.cacheDir.resolve("episode273b.mp4")
        InstrumentationRegistry.getInstrumentation().context.assets.open("party-rp265.mp4").use {src->
            first.outputStream().use {src.copyTo(it)}
        }
        first.copyTo(second,overwrite=true)
        try {
            var at=21_000L
            for(file in listOf(first,second)) {
                val stream=com.miflix.native2.model.StreamChoice("Torrentio TB",android.net.Uri.fromFile(file).toString(),"Synthetic")
                val request=PlayerRequest(film(73).copy(type="series"),stream,2,8,at)
                val player=device.runOnIdle {
                    createPlaybackPlayerRP91(device.activity,state,request,com.miflix.native2.player.SubtitleTiming()).also {it.volume=0f}
                }
                try {
                    device.waitUntil(15_000L) {device.runOnIdle {player.isPlaying && player.currentPosition>=at+3500L}}
                    at=device.runOnIdle {
                        assertNull(player.playerError)
                        assertTrue(player.playWhenReady)
                        player.currentPosition
                    }
                } finally {device.runOnIdle {player.release()}}
            }
        } finally {first.delete();second.delete()}
    }

    @Test fun reloadRetainsTheSameMovieAndPosition() {
        device.setContent { }
        val context=InstrumentationRegistry.getInstrumentation().context
        val clip=device.activity.cacheDir.resolve("vod-rp269.mp4")
        context.assets.open("party-rp265.mp4").use {src->clip.outputStream().use {src.copyTo(it)}}
        val movie=androidx.media3.common.MediaItem.fromUri(android.net.Uri.fromFile(clip))
        val player=device.runOnIdle {androidx.media3.exoplayer.ExoPlayer.Builder(device.activity).build()}
        try {
            device.runOnIdle {
                player.volume=0f
                player.setMediaItem(movie,21_000L)
                player.prepare()
                player.play()
                assertEquals(androidx.media3.common.Player.STATE_BUFFERING,player.playbackState)
                player.reloadVodRP269()
                assertEquals(movie,player.currentMediaItem)
                assertTrue(player.playWhenReady)
                assertEquals(21_000L,player.currentPosition)
            }
            device.waitUntil(12000L) {device.runOnIdle {player.isPlaying && player.currentPosition>21_300L}}
            device.runOnIdle {
                val guard=com.miflix.native2.player.IntroSeekRP270()
                val before=player.currentPosition
                assertTrue(guard.begin(before,42_000,player.duration,player.isCurrentMediaItemSeekable))
                player.seekTo(42_000)
                assertNull(guard.sample(0,true,42_000,false,false))
                val rollback=guard.sample(10_000,true,42_000,false,false)
                assertEquals(before,rollback)
                player.stop()
                player.seekTo(rollback!!)
                player.prepare()
                assertEquals(movie,player.currentMediaItem)
            }
            device.waitUntil(12_000L) {device.runOnIdle {player.isPlaying && player.currentPosition in 21_300L..40_000L}}
        } finally {
            device.runOnIdle {player.release()}
            clip.delete()
        }
    }

    @Test fun openListReflectsSyncedMovieAndSeriesWithoutReentry() {
        val state=newState()
        device.runOnIdle {state.screen=Screen.MY_LIST}
        device.setContent {ModernMyListScreenRP63(state) {}}
        val movie="tmdb:movie:701"
        val series="tmdb:series:702"
        device.runOnIdle {state.favorites.add(0,movie)}
        device.waitUntil(5000L) {state.myListRows(state.myListKey).any {it.cloudId==movie}}
        device.runOnIdle {state.favorites.add(0,series)}
        device.waitUntil(5000L) {state.myListRows(state.myListKey).map {it.cloudId}.containsAll(listOf(movie,series))}
        device.runOnIdle {state.favorites.remove(movie)}
        device.waitUntil(5000L) {state.myListRows(state.myListKey).none {it.cloudId==movie}}
        device.runOnIdle {assertTrue(state.myListRows(state.myListKey).any {it.cloudId==series})}
    }

    @Test fun shortcutGroupIsContiguousAndStable() {
        val keys=listOf("continue","streaming","explore-shortcuts","mood-selector","a","b","genres_home","c","d","e")
        val order=shortcutOrderRP270(keys)
        assertEquals(keys.toSet(),order.toSet())
        assertEquals(shortcutKeysRP270,order.subList(6,9))
        assertEquals(order,shortcutOrderRP270(order))
    }

    @Test fun collectionFiltersNavigateToCarouselAndBack() {
        val state=newState()
        device.setContent {
            AppShell(state,Screen.COLLECTIONS,{}) {
                CatalogListRP270(state,"test") {
                    item("filter") {CatalogFilterRP270("Filtro",true) {}}
                    item("test-films") {SpotlightRail("Catálogo",listOf(film(1),film(2)),onClick={})}
                }
            }
        }
        device.onNodeWithText("Inicio").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.RequestFocus)
        device.onNodeWithText("Inicio").checkFocus()
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        device.onNodeWithText("Filtro").checkFocus()
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        device.onNodeWithContentDescription("Pelicula 1").checkFocus()
        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        device.onNodeWithContentDescription("Pelicula 2").checkFocus()
        press(KeyEvent.KEYCODE_DPAD_UP)
        device.onNodeWithText("Filtro").checkFocus()
    }

    /** The bar sits in the middle now: Up must not depend on what happens to be above the content. */
    @Test fun upFromEitherSideOfAPageReachesItsOwnTab() {
        val state=newState()
        device.runOnIdle {state.activeProfile=state.activeProfile.copy(id="own-tab")}
        HeaderNavigationRP108.policy.navigate("own-tab",Screen.LIVE_TV.name)
        device.setContent {
            AppShell(state,Screen.LIVE_TV,{}) {
                androidx.compose.foundation.layout.Row(androidx.compose.ui.Modifier.fillMaxWidth(),
                    horizontalArrangement=androidx.compose.foundation.layout.Arrangement.SpaceBetween) {
                    FocusButton("Izquierda") {}
                    FocusButton("Derecha") {}
                }
            }
        }
        val tab=device.onNodeWithText("En vivo")
        tab.checkFocus()
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        device.onNodeWithText("Izquierda").checkFocus()
        press(KeyEvent.KEYCODE_DPAD_UP)
        tab.checkFocus()
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        device.onNodeWithText("Derecha").checkFocus()
        press(KeyEvent.KEYCODE_DPAD_UP)
        tab.checkFocus()
        // Left and Right never fall out of the bar into the page.
        repeat(6) {press(KeyEvent.KEYCODE_DPAD_LEFT)}
        device.onNodeWithText("Inicio").checkFocus()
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

    private fun seedResume(state:AppState,compact:Boolean,count:Int)=device.runOnIdle {
        state.activeProfile=state.activeProfile.copy(id="resume-$compact")
        state.setCompactCardsRP264(compact)
        state.trending.add(film(0))
        for(n in 1..count) {
            val movie=film(n)
            state.progress[movie.cloudId]=PlaybackProgress(25.0,10_000,40_000,100L-n)
            state.continueWatching.add(movie)
        }
    }

    @Test fun removingFromContinueRealignsSidePostersAndReturnsToHeaderWhenEmpty() =
        checkRemovalFocus(withHero=false)

    @Test fun removingFromContinueReturnsToTheHeroWhenPresent() =
        checkRemovalFocus(withHero=true)

    private fun checkRemovalFocus(withHero:Boolean) {
        val state=newState()
        seedResume(state,false,4)
        if(withHero) device.runOnIdle {
            state.activeProfile=state.activeProfile.copy(id="resume-hero")
            state.trending[0]=film(90)
        }
        device.setContent {
            CompositionLocalProvider(LocalContentCarouselState provides state) {HomeScreen(state) {}}
            state.contextTitle?.let {title ->
                TitleActionsDialog(state,title,state.contextContinue) {state.contextTitle=null}
            }
        }
        fun remove(n:Int) {
            device.runOnIdle {state.titleActions(film(n),true)}
            device.onNodeWithText("Quitar de Seguir viendo").performClick()
            device.waitForIdle()
            device.runOnIdle {assertEquals(10_000L,state.progress[film(n).cloudId]?.position)}
        }
        device.onNodeWithText("Inicio").checkFocus()
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        if(withHero) {
            device.onNodeWithText("Reproducir").checkFocus()
            press(KeyEvent.KEYCODE_DPAD_DOWN)
        }
        device.onNodeWithContentDescription("Pelicula 1").checkFocus()
        device.runOnIdle {
            val pos=state.homePositionsRP165.values.last()
            // An empty hero remains a zero-height lazy item at the same offset.
            val current=pos.vertical.layoutInfo.visibleItemsInfo.single {it.key=="continue"}
            assertTrue("Continue offset ${current.offset}",kotlin.math.abs(current.offset)<5)
            assertTrue(current.size>0)
        }
        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        device.onNodeWithContentDescription("Pelicula 2").checkFocus()
        remove(2)
        device.onNodeWithContentDescription("Pelicula 3").checkFocus()
        device.onNodeWithTag("resume-side:tmdb:movie:3").assertIsNotDisplayed()
        device.onNodeWithTag("resume-side:tmdb:movie:4").assertIsDisplayed()
        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        device.onNodeWithContentDescription("Pelicula 4").checkFocus()
        remove(4)
        device.onNodeWithContentDescription("Pelicula 3").checkFocus()
        remove(3)
        device.onNodeWithContentDescription("Pelicula 1").checkFocus()
        remove(1)
        val expected=if(withHero) "Reproducir" else "Inicio"
        device.waitUntil(timeoutMillis=3000) {
            device.onAllNodes(hasText(expected) and isFocused()).fetchSemanticsNodes().isNotEmpty()
        }
        device.onNodeWithText(expected).checkFocus()
        if(withHero) press(KeyEvent.KEYCODE_DPAD_UP)
        device.onNodeWithText("Inicio").checkFocus()
    }

    @Test fun compactContinueRetainsTheRestOfAPageAfterRemoval() {
        val state=newState()
        seedResume(state,true,23)
        var shown=emptyList<Int>()
        device.setContent {
            val position=remember {HomePositionRP165()}
            val base=mapOf("continue" to state.continueWatching.take(3))
            val paging=rememberTvPagingRP264(state,position,base,base)
            val movies=paging.rows.getValue("continue")
            androidx.compose.runtime.SideEffect {shown=movies.map {it.id}}
            CompositionLocalProvider(LocalTvPagingRP264 provides paging,LocalContentCarouselState provides state,
                LocalHomeShelfKey provides "continue",LocalContentTrailerAllowed provides false) {
                SpotlightRail("Seguir viendo",movies,resetEntryFocus=true,onClick={})
            }
        }
        repeat(3) {press(KeyEvent.KEYCODE_DPAD_RIGHT)}
        device.onNodeWithContentDescription("Cargar más").checkFocus()
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        device.runOnIdle {
            assertEquals((1..23).toList(),shown)
            state.removeContinue(film(4))
        }
        device.onNodeWithContentDescription("Pelicula 5").checkFocus()
        device.runOnIdle {
            assertEquals((1..23).toList()-4,shown)
            state.removeContinue(film(1))
        }
        device.runOnIdle {assertEquals((1..23).toList()-4-1,shown)}
        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        device.onNodeWithContentDescription("Pelicula 6").checkFocus()
    }
}
