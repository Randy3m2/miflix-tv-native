package com.miflix.native2.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.*
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

internal class CatalogRowsRP270 {
    val rows=mutableListOf<HomeSection>()
    fun item(key:String="section-${rows.size}",content:@Composable ()->Unit) {
        rows.add(HomeSection(key,content))
    }
}

@OptIn(ExperimentalFoundationApi::class,androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
internal fun CatalogListRP270(state:AppState,name:String,build:CatalogRowsRP270.()->Unit) {
    // A nested Home route may not reclaim the header. Enable D-pad focus even then.
    val input=androidx.compose.ui.platform.LocalInputModeManager.current
    val mobile=LocalMobileBrunioRP133.current
    LaunchedEffect(input,mobile) {
        if(!mobile) input.requestInputMode(androidx.compose.ui.input.InputMode.Keyboard)
    }
    val rows=CatalogRowsRP270().apply(build).rows
    val owner="${state.localExtrasScope()}:${state.interfaceLanguage}:$name"
    val position=remember(owner) {state.homePositionsRP165.getOrPut(owner) {HomePositionRP165()}}
    position.sectionKeys=rows.map {it.key}
    val list=position.vertical
    val scope=rememberCoroutineScope()
    val focus=remember(owner) {mutableMapOf<String,FocusRequester>()}
    rows.forEach {focus.getOrPut(it.key) {FocusRequester()}}
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val tail=(maxHeight-64.dp).coerceAtLeast(40.dp)
        CompositionLocalProvider(LocalContentCarouselState provides state,LocalHomePositionRP165 provides position,
            LocalBringIntoViewSpec provides homeVerticalFocusSpec(true)) {
            LazyColumn(Modifier.fillMaxSize().smoothVerticalDpad {!list.isScrollInProgress}
                .onPreviewKeyEvent {event ->
                    val index=position.sectionKeys.indexOf(position.rowKey)
                    if(event.key!=Key.DirectionUp || index<=0) return@onPreviewKeyEvent false
                    if(event.type==KeyEventType.KeyDown) scope.launch {
                        for(i in index-1 downTo 0) {
                            val id=position.sectionKeys.getOrNull(i) ?: continue
                            if(list.layoutInfo.visibleItemsInfo.none {it.key==id}) list.scrollToItem(i)
                            withFrameNanos {}
                            if(runCatching {focus[id]?.requestFocus()==true}.getOrDefault(false)) break
                        }
                    }
                    true
                },state=list,contentPadding=PaddingValues(top=8.dp,bottom=tail)) {
                itemsIndexed(rows,key={_,row->row.key}) {i,row->
                    CompositionLocalProvider(LocalHomeShelfKey provides row.key) {
                        HomeShelfFrame(i,list,Modifier.fillMaxWidth().focusRequester(focus.getValue(row.key))) {
                            Column(Modifier.fillMaxWidth()) {row.content()}
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CatalogFilterRP270(label:String,selected:Boolean=false,modifier:Modifier=Modifier,click:()->Unit) {
    BruniODetailAction(label,if(selected) "check" else "browse",modifier,selected=selected,onClick=click)
}
