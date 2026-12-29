package com.miflix.native2.ui

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp

internal val LocalHomeShelfPaging=staticCompositionLocalOf {false}
internal val LocalHomeShelfKey=staticCompositionLocalOf {""}
internal val LocalHomeShelfMore=staticCompositionLocalOf<((String,String,List<com.miflix.native2.model.MediaSummary>)->Unit)?> {null}

internal val LocalShortcutHeightRP270=staticCompositionLocalOf {100.dp}
internal val shortcutKeysRP270=listOf("explore-shortcuts","mood-selector","genres_home")
internal fun shortcutOrderRP270(keys:List<String>):List<String> {
    val content=keys.filterNot {it in shortcutKeysRP270}.toMutableList()
    content.addAll(minOf(6,content.size),shortcutKeysRP270.filter {it in keys})
    return content
}
internal val LocalHomeCardRowHeight=staticCompositionLocalOf {188.dp}

@Composable
internal fun homePosterSlotWidth()=if(LocalSimpleHome.current) 172.dp else 130.dp

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun homeVerticalFocusSpec(keepVisible: Boolean = false):BringIntoViewSpec {
    val anchorPx=with(androidx.compose.ui.platform.LocalDensity.current) {48.dp.toPx()}
    return remember(anchorPx,keepVisible) {
        object:BringIntoViewSpec {
            override fun calculateScrollDistance(offset:Float,size:Float,containerSize:Float):Float {
                if(size<=0f || containerSize<=0f) return 0f
                if(keepVisible) return when {
                    offset<0f -> offset
                    offset+size>containerSize -> offset+size-containerSize
                    else -> 0f
                }
                val anchor=minOf(anchorPx,(containerSize-size).coerceAtLeast(0f))
                val distance=offset-anchor
                return if(kotlin.math.abs(distance)<1f) 0f else distance*.72f
            }
        }
    }
}

/** One catalog group per remaining viewport. Header and artwork move as a unit in either direction. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun HomeShelfFrame(@Suppress("UNUSED_PARAMETER") index:Int,scroll:LazyListState,modifier:Modifier=Modifier,content:@Composable ()->Unit) {
    // Focus moves immediately through Compose's lazy focus search. There is no separate
    // scroll job and no focus request delayed until an animation completes.
    val position=LocalHomePositionRP165.current
    val rowKey=LocalHomeShelfKey.current
    var active by remember(rowKey) {mutableStateOf(false)}
    LaunchedEffect(active,rowKey,scroll) {
        if(!active || position==null) return@LaunchedEffect
        // Let focus search finish before aligning the whole item, including its heading.
        withFrameNanos { }
        val keys=position.sectionKeys
        val target=if(rowKey in shortcutKeysRP270) keys.indexOfFirst {it in shortcutKeysRP270} else keys.indexOf(rowKey)
        if(active && target>=0 && position.rowKey==rowKey && target<scroll.layoutInfo.totalItemsCount)
            if(scroll.firstVisibleItemIndex!=target || scroll.firstVisibleItemScrollOffset!=0) scroll.animateScrollToItem(target)
    }
    Box(modifier.tvDissolveRP286(scroll,rowKey).padding(vertical=if(rowKey in shortcutKeysRP270) 3.dp else 8.dp).onFocusChanged {
        active=it.hasFocus
        if(active) position?.rowKey=rowKey
    }.focusGroup()) {
        // A row in a vertical list has no height limit, so measuring it here always gave this same value.
        CompositionLocalProvider(LocalHomeShelfPaging provides true,LocalHomeCardRowHeight provides 188.dp) {content()}
    }
}

/** Restore horizontal focus scrolling only for Home rails inheriting its vertical no-scroll policy. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun HomeHorizontalRail(content:@Composable ()->Unit) {
    if(!LocalHomeShelfPaging.current) {
        content()
        return
    }
    val horizontalAnchor=remember {com.miflix.native2.data.HorizontalFocusAnchor()}
    val horizontalSpec=remember {object: BringIntoViewSpec {
        override fun calculateScrollDistance(offset:Float,size:Float,containerSize:Float):Float =
            horizontalAnchor.distance(offset,size,containerSize,android.os.SystemClock.uptimeMillis())
    }}
    CompositionLocalProvider(LocalBringIntoViewSpec provides horizontalSpec,LocalHorizontalFocusAnchor provides horizontalAnchor) {content()}
}

@Composable
internal fun <T> HomeShortcutRail(
    key:String, rows:List<T>, id:(T)->String,
    card:@Composable (T,Modifier)->Unit
) {
    val scroll=homeRailStateRP165(key)
    var limit by androidx.compose.runtime.saveable.rememberSaveable(key) {
        mutableIntStateOf(when(key) {"explore-shortcuts" -> 5; "mood-selector" -> 8; else -> 20})
    }
    var savedId by androidx.compose.runtime.saveable.rememberSaveable(key) {mutableStateOf<String?>(null)}
    val focus=remember(key) {mutableMapOf<String,FocusRequester>()}
    val first=remember(key) {FocusRequester()}
    HomeHorizontalRail {
        androidx.compose.foundation.lazy.LazyRow(
            modifier=Modifier.fillMaxWidth().height(LocalShortcutHeightRP270.current+12.dp)
                .smoothHorizontalDpad {!scroll.isScrollInProgress}
                .firstCardOnDown(scroll,first,
                    restoreIndex={rows.indexOfFirst {id(it)==savedId}.coerceAtLeast(0)},
                    restoreFocus={index -> rows.getOrNull(index)?.let {focus[id(it)]}}),
            state=scroll,horizontalArrangement=androidx.compose.foundation.layout.Arrangement.spacedBy(18.dp),contentPadding=androidx.compose.foundation.layout.PaddingValues(horizontal=tvMarginRP286(34.dp),vertical=6.dp)
        ) {
            items(minOf(limit,rows.size),key={id(rows[it])}) {index ->
                val row=rows[index]
                val rowId=id(row)
                val requester=if(index==0) first else remember(rowId) {FocusRequester()}
                DisposableEffect(rowId,requester) {
                    focus[rowId]=requester
                    onDispose {if(focus[rowId]===requester) focus.remove(rowId)}
                }
                card(row,Modifier.focusRequester(requester).onFocusChanged {
                    if(it.isFocused) savedId=rowId
                })
            }
            if(limit<rows.size) item(key="more:$key") {
                LoadMoreTile(Modifier.width(BrowseTileWidth).height(LocalShortcutHeightRP270.current)) {limit+=20}
            }
        }
    }
}

/** Save IDs, not FocusRequester instances, across the details destination. */
internal class HomeReturnFocus(initialKey:String?,val record:(String)->Unit) {
    var pending by mutableStateOf(initialKey)
}
internal val LocalHomeReturnFocus=staticCompositionLocalOf<HomeReturnFocus?> {null}

@Composable
internal fun homeReturnFocus(key:String):Modifier {
    val returning=LocalHomeReturnFocus.current ?: return Modifier
    val requester=remember {FocusRequester()}
    LaunchedEffect(returning.pending,key) {
        if(returning.pending==key) {
            withFrameNanos { }
            withFrameNanos { }
            if(runCatching {requester.requestFocus()}.getOrDefault(false)) returning.pending=null
        }
    }
    return Modifier.focusRequester(requester).onFocusChanged {
        if(it.isFocused && (returning.pending==null || returning.pending==key)) returning.record(key)
    }
}

@Composable
internal fun BrowseReturnScope(owner:String,content:@Composable ()->Unit) {
    var savedKey by androidx.compose.runtime.saveable.rememberSaveable(owner) {mutableStateOf<String?>(null)}
    val returning=remember(owner) {HomeReturnFocus(savedKey) {savedKey=it}}
    LaunchedEffect(returning) {kotlinx.coroutines.delay(1500);returning.pending=null}
    CompositionLocalProvider(LocalHomeReturnFocus provides returning) {content()}
}
