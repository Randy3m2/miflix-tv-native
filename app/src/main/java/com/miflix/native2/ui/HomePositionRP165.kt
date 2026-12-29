package com.miflix.native2.ui

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.*
import com.miflix.native2.model.MediaSummary

/** Owned by AppState, so leaving a destination cannot discard the viewport. */
internal class HomePositionRP165 {
    /** Prepares the next rows while the remote rests, so a Down press only has to move them. */
    @OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
    val vertical=LazyListState(androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow(aheadFraction=.7f,behindFraction=.4f),0,0)
    val rails=mutableMapOf<String,LazyListState>()
    var focusKey:String?=null
    var rowKey:String?=null
    var sectionKeys:List<String> = emptyList()
    var discoveryRows:List<MediaSummary> = emptyList()
    var discoveryMood=""
    val tvShelfPages=mutableStateMapOf<String,List<MediaSummary>>()
    val tvRefilled=mutableSetOf<String>()
    val expanded=mutableStateMapOf<String,com.miflix.native2.data.HomePageRP264>()
    var tvShelfDate=""
    fun rail(key:String)=rails.getOrPut(key) {LazyListState()}
}
internal val LocalHomePositionRP165=staticCompositionLocalOf<HomePositionRP165?> {null}
@Composable internal fun homeRailStateRP165(key:String):LazyListState {
    val position=LocalHomePositionRP165.current
    val fallback=androidx.compose.foundation.lazy.rememberLazyListState()
    return position?.rail(key) ?: fallback
}

/** A cold start can insert or remove shelves between a Down press and the following Up. */
internal fun homeTargetsAboveRP264(
    keys:List<String>,current:String?,featured:Boolean,hasResume:Boolean,
):List<String> {
    val index=keys.indexOf(current)
    if(index<=0) return emptyList()
    return keys.take(index).asReversed().distinct().filter {
        (it!="brunio-featured" || featured) && (it!="continue" || hasResume)
    }
}
