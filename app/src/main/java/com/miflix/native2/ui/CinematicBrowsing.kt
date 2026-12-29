package com.miflix.native2.ui

import kotlinx.coroutines.ensureActive
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.animateColorAsState

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.type
import com.miflix.native2.data.SearchTextEditor
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.miflix.native2.model.MediaSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

internal fun seasonalTitle(theme: String): String = when(theme) {
    "halloween" -> tr("Halloween · noches de miedo","Halloween · Fright nights")
    "christmas" -> tr("Navidad · historias para compartir","Christmas · Home for the holidays")
    "romance" -> tr("Febrero · historias de amor","February · Love stories")
    "adventure" -> tr("Verano · una gran aventura","Summer · A great escape")
    else -> tr("Descubre algo diferente","Discover something different")
}

/** Only the active row expands. Row height stays fixed, including its synopsis. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun SpotlightRail(
    title: String,
    rows: List<MediaSummary>,
    landscape: Boolean = false,
    progressFor: (MediaSummary) -> Double? = { null },
    showTitle: Boolean = false,
    eyebrow: String? = null,
    ranked: Boolean = false,
    awardLabels: Boolean = false,
    awardYear: Int? = null,
    rankFor: ((MediaSummary) -> Int?)? = null,
    entryFocus: FocusRequester? = null,
    resetEntryFocus: Boolean = false,
    onEntryFocused: () -> Unit = {},
    onLongClick: ((MediaSummary) -> Unit)? = null,
    loadMore: (() -> Unit)? = null, loadingMore: Boolean = false,
    onClick: (MediaSummary) -> Unit
) {
    val anchored=LocalContentCarouselState.current
    if(anchored!=null && !anchored.easyModeRP79 && !anchored.kidsMode) {
        val key=LocalHomeShelfKey.current
        val paging=LocalTvPagingRP264.current?.takeIf {key in it.rows}
        val append:(()->Unit)?=if(paging!=null) {{paging.more(key)}} else loadMore
        ContentCarouselRow(anchored,key.ifBlank {title},title,rows,modifier=Modifier.padding(horizontal=tvMarginRP286(34.dp)),
            progressFor=progressFor,rankFor={item -> rankFor?.invoke(item) ?: if(ranked) rows.indexOf(item)+1 else null},
            awardFor={item -> if(awardLabels) com.miflix.native2.data.AwardSelections.label(item.id,item.type,tr("es","en")=="es",awardYear) else null},
            eyebrow=eyebrow,entryFocus=entryFocus,requestInitialFocus=resetEntryFocus,onFocused=onEntryFocused,
            onLongClick=onLongClick,loadMore=append,loadingMore=paging?.loading?.contains(key) ?: loadingMore,onClick=onClick)
        return
    }
    val simple=LocalSimpleHome.current
    val hold=onLongClick ?: LocalTitleActions.current
    val publishPreview=LocalBrowsePreview.current
    val pinned=publishPreview!=null
    val homeShelf=LocalHomeShelfPaging.current
    val more=LocalHomeShelfMore.current
    val shelfKey=LocalHomeShelfKey.current
    val cardRowHeight=if(homeShelf) LocalHomeCardRowHeight.current else 188.dp
    if(rows.isEmpty()) return
    var selectedId by rememberSaveable(title) { mutableStateOf(rows.first().cloudId) }
    val prefetchContextRP204=androidx.compose.ui.platform.LocalContext.current
    // Prewarm the next three posters only after focus settles. The shared
    // Coil cache suppresses duplicate downloads and limits concurrent work.
    LaunchedEffect(selectedId) {
        kotlinx.coroutines.delay(180)
        val index=rows.indexOfFirst {it.cloudId==selectedId}
        if(index>=0) com.miflix.native2.data.BrunioImageCacheRP204.prefetch(
            prefetchContextRP204,
            rows.drop(index+1).take(3).mapNotNull {it.poster ?: it.backdrop}
        )
    }

    var active by remember { mutableStateOf(false) }
    var settledId by remember { mutableStateOf<String?>(null) }
    val bring=remember { BringIntoViewRequester() }
    val railScroll=homeRailStateRP165("spotlight:$shelfKey:$title")
    LaunchedEffect(resetEntryFocus) {
        if(resetEntryFocus) railScroll.scrollToItem(0)
    }
    val firstCard=remember {FocusRequester()}
    val cardFocusRP61=remember {mutableMapOf<String,FocusRequester>()}
    LaunchedEffect(selectedId,active) { settledId=null;if(active && !simple) { delay(3000);settledId=selectedId } }
    LaunchedEffect(active) { if(active && !homeShelf) { delay(50); bring.bringIntoView() } }
    val infoVisibility by animateFloatAsState(if(active && settledId==selectedId) 1f else 0f,tween(150),label="railInfo")
    val horizontalAnchor=remember {com.miflix.native2.data.HorizontalFocusAnchor()}
    val horizontalSpec=remember {object: BringIntoViewSpec {
        override fun calculateScrollDistance(offset: Float,size: Float,containerSize: Float): Float =
            horizontalAnchor.distance(offset,size,containerSize,android.os.SystemClock.uptimeMillis())
    } }
    val selected=rows.firstOrNull { it.cloudId==selectedId } ?: rows.first()
    Column(Modifier.fillMaxWidth().height(if(homeShelf) cardRowHeight+(if(eyebrow==null) 40.dp else 60.dp) else if(pinned) {if(eyebrow==null) 232.dp else 252.dp} else if(eyebrow==null) 302.dp else 323.dp)
        .bringIntoViewRequester(bring).onFocusChanged { active=it.hasFocus }.focusGroup()) {
        eyebrow?.let { Text(it,color=Accent,fontSize=11.sp,fontWeight=FontWeight.Bold,
            modifier=Modifier.padding(start=40.dp,bottom=5.dp)) }
        Text(title,color=Color.White,fontSize=if(simple) 27.sp else 22.sp,lineHeight=if(simple) 32.sp else 27.sp,fontWeight=FontWeight.Bold,
            maxLines=1,overflow=TextOverflow.Ellipsis,
            modifier=Modifier.padding(start=40.dp,end=40.dp,bottom=8.dp))
        CompositionLocalProvider(LocalBringIntoViewSpec provides horizontalSpec,LocalHorizontalFocusAnchor provides horizontalAnchor) {
        LazyRow(Modifier.fillMaxWidth().height(cardRowHeight).smoothHorizontalDpad { !railScroll.isScrollInProgress }.firstCardOnDown(railScroll,firstCard,restoreIndex={rows.indexOfFirst {it.cloudId==selectedId}.coerceAtLeast(0)},restoreFocus={index -> rows.getOrNull(index)?.let {cardFocusRP61[it.cloudId]}}),state=railScroll,contentPadding=PaddingValues(horizontal=34.dp,vertical=6.dp)) {
            items(rows,key={it.cloudId},contentType={"spotlight"}) { item ->
                val firstEntry = entryFocus?.takeIf { item.cloudId == rows.first().cloudId }
                val localFocus=remember(item.cloudId) {FocusRequester()}
                val cardFocus=firstEntry ?: localFocus
                DisposableEffect(item.cloudId,cardFocus) {
                    cardFocusRP61[item.cloudId]=cardFocus
                    onDispose {if(cardFocusRP61[item.cloudId]===cardFocus) cardFocusRP61.remove(item.cloudId)}
                }
                SpotlightCard(item,expanded=active && selectedId==item.cloudId && settledId==item.cloudId,landscape=landscape,showTitle=showTitle,
                    progress=progressFor(item),rank=rankFor?.invoke(item) ?: if(ranked) rows.indexOf(item)+1 else null,
                    awardLabel=if(awardLabels) com.miflix.native2.data.AwardSelections.label(item.id,item.type,tr("es","en")=="es",awardYear) else null,modifier=Modifier.focusRequester(cardFocus).then(homeReturnFocus("media:$title:${item.cloudId}")),
                    onFocused={selectedId=item.cloudId;publishPreview?.invoke(item);if(firstEntry!=null) onEntryFocused()},onLongClick=hold?.let {action -> {action(item)}},onClick={onClick(item)})
            }
            if(loadMore!=null) item(key="load-more") {
                FocusButton(if(loadingMore) tr("Cargando…","Loading…") else tr("Cargar más","Load more"),
                    modifier=Modifier.width(160.dp).height(cardRowHeight-12.dp)) {if(!loadingMore) loadMore()}
            } else if(homeShelf && more!=null) item(key="shelf_more") {
                LoadMoreTile(modifier=Modifier.width(150.dp).height(cardRowHeight-12.dp)
                    .then(homeReturnFocus("more:$shelfKey"))) {more(shelfKey,title,rows)}
            }
        }
        }
        // Reserved space prevents neighboring rails from jumping when focus changes.
        if(!pinned) Column(Modifier.padding(start=40.dp,end=40.dp,top=4.dp).fillMaxWidth().height(72.dp)
            .graphicsLayer { alpha=infoVisibility;translationY=(1f-infoVisibility)*6.dp.toPx() }) {
            if(active && settledId==selectedId) {
                Text("${selected.title}  ·  ${selected.year}  ·  ★ ${"%.1f".format(selected.rating)}",
                    color=Color.White,fontSize=14.sp,lineHeight=18.sp,fontWeight=FontWeight.SemiBold,maxLines=1,
                    overflow=TextOverflow.Ellipsis)
                Text(selected.overview,color=Muted,fontSize=13.sp,lineHeight=17.sp,maxLines=2,
                    overflow=TextOverflow.Ellipsis,modifier=Modifier.widthIn(max=740.dp).padding(top=4.dp))
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun SpotlightCard(item: MediaSummary,expanded: Boolean,landscape: Boolean,showTitle: Boolean,progress: Double?,rank:Int?=null,awardLabel:String?=null,modifier: Modifier=Modifier,onFocused: () -> Unit,onLongClick: (() -> Unit)? = null,onClick: () -> Unit) {
    val freshness=observeCardFreshness(item)
    val simple=LocalSimpleHome.current
    var focused by remember(item.cloudId) { mutableStateOf(false) }
    // RP202: Home uses SpotlightCard, not MediaCard. Forward actual D-pad
    // focus changes to the centralized seven-second trailer scheduler.
    val notifyPosterFocusRP202=LocalPosterFocusRP200.current
    val focusInk by animateColorAsState(if(focused) TvInkRP287 else Color.Transparent,tween(120),label="posterFocusInk")
    val focusScale by animateFloatAsState(if(focused) 1.012f else 1f,tween(120),label="posterFocusScale")
    val cardBring=remember { BringIntoViewRequester() }

    // The measured slot expands with its artwork, so neighboring cards are pushed, never covered.
    val baseWidth=if(landscape) 312f else homePosterSlotWidth().value
    val slotWidth by animateFloatAsState(if(expanded) 334f else baseWidth,
        tween(if(expanded) 220 else 160),label="spotlightSlotWidth")
    LaunchedEffect(expanded) {if(expanded) {delay(230);cardBring.bringIntoView()}}
    var showBackdrop by remember(item.cloudId) { mutableStateOf(landscape) }
    LaunchedEffect(expanded,landscape) {
        if(expanded) { delay(60); showBackdrop=true } else showBackdrop=landscape
    }
    Box(modifier.width(slotWidth.dp).fillMaxHeight().padding(horizontal=6.dp)
        .bringIntoViewRequester(cardBring)
        .onFocusChanged { state ->
            val now=state.isFocused
            if(focused!=now) {
                focused=now
                notifyPosterFocusRP202?.invoke(item,now)
                if(now) onFocused()
            }
        }
        .then(if(onLongClick==null) Modifier.tvClick(onClick) else Modifier.tvPlaybackClick(onClick,onLongClick)).clickable(onClick=onClick)) {
        Box(Modifier.fillMaxSize().graphicsLayer {scaleX=focusScale;scaleY=focusScale}
        .border(if(simple) 3.dp else 2.dp,focusInk,RoundedCornerShape(18.dp))
        .padding(3.dp).clip(RoundedCornerShape(16.dp)).background(Panel)) {
        LoadingArtworkRP58(if(showBackdrop) item.backdrop ?: item.poster else item.poster ?: item.backdrop,
            item.title,Modifier.fillMaxSize(),contentScale=if(simple && !landscape && !expanded) ContentScale.Fit else ContentScale.Crop)
        if(expanded || simple || showTitle || rank!=null || awardLabel!=null) Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent,Color(0xD9050505)))))
        if(expanded || simple || showTitle) Text(item.title,color=Color.White,fontSize=if(simple) 18.sp else if(expanded) 18.sp else 12.sp,lineHeight=if(simple || expanded) 22.sp else 15.sp,
            fontWeight=FontWeight.Bold,maxLines=2,overflow=TextOverflow.Ellipsis,
            modifier=Modifier.align(Alignment.BottomStart).padding(start=10.dp,end=10.dp,top=10.dp,bottom=if(awardLabel!=null && freshness!=null) 68.dp else if(awardLabel!=null || freshness!=null) 38.dp else 10.dp))
        rank?.let {position ->
            // Draw inside the existing clipped artwork: no separate rank tile or changing focus geometry.
            Box(Modifier.align(Alignment.TopStart).size(width=86.dp,height=80.dp)
                .background(Brush.radialGradient(listOf(Color(0xA6000000),Color.Transparent))))
            Text(position.toString(),color=Color.White,fontSize=if(position==10) 46.sp else 56.sp,
                lineHeight=60.sp,fontWeight=FontWeight.Black,
                modifier=Modifier.align(Alignment.TopStart).padding(start=10.dp,top=4.dp))
        }
        awardLabel?.let {label ->
            Text(label,color=Color(0xFFFFDEA0),fontSize=10.sp,lineHeight=13.sp,fontWeight=FontWeight.Bold,
                maxLines=2,overflow=TextOverflow.Ellipsis,
                modifier=Modifier.align(Alignment.BottomStart).fillMaxWidth()
                    .background(Color(0xD90B0B10)).padding(horizontal=8.dp,vertical=7.dp))
        }
        if(freshness!=null) CardFreshnessTag(freshness,
            Modifier.align(Alignment.BottomCenter).padding(start=6.dp,end=6.dp,top=7.dp,bottom=if(awardLabel!=null) 40.dp else 7.dp).widthIn(max=150.dp))
        progress?.takeIf { it>0.0 && it<100.0 }?.let { value ->
            Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.dp).background(Color(0x88555555))) {
                Box(Modifier.fillMaxHeight().fillMaxWidth((value/100.0).toFloat().coerceIn(0f,1f)).background(Color.White))
            }
        }
        }
    }
}

/** Remote keyboard and results share one viewport; no navigation to a second page. */
@Composable
internal fun CinematicSearchScreen(state: AppState,onBack: () -> Unit,initialAi:Boolean=false) {
    val easySearchRP80=LocalEasySearchRP80.current
    val owner=state.searchHistoryOwner()+":"+state.searchVisitRP270
    var aiMode by rememberSaveable(owner) {mutableStateOf(initialAi && state.assistantEnabledRP155 && !state.kidsMode && !easySearchRP80)}
    val openGuest=LocalGuestOpenRP154.current
    LaunchedEffect(state.assistantEnabledRP155) {if(!state.assistantEnabledRP155) aiMode=false}
    var query by rememberSaveable(owner) {mutableStateOf(if(initialAi) state.assistantQueryRP156 ?: state.searchQuery else state.searchQuery)}
    var normalQueryRP160 by rememberSaveable(owner) {mutableStateOf(state.searchQuery)}
    var phoneKeyboardRP136 by remember(owner) {mutableStateOf(false)}
    var cursor by rememberSaveable(owner) {mutableIntStateOf(query.length)}
    var results by remember(owner,state.interfaceLanguage,state.kidsMode) {mutableStateOf<List<MediaSummary>>(emptyList())}
    var searching by remember {mutableStateOf(false)}
    var searchError by remember {mutableStateOf(false)}
    var voiceAlternativesRP81 by remember(owner) {mutableStateOf<List<String>>(emptyList())}
    var voiceOwnerRP81 by remember(owner) {mutableStateOf<String?>(null)}
    val keyboardFocus=remember {FocusRequester()}
    val resultsFocus=remember {FocusRequester()}
    BackHandler(onBack=onBack)
    fun apply(edit: SearchTextEditor.Edit) {query=edit.text;cursor=edit.cursor;if(!aiMode && !initialAi) {state.searchQuery=query;normalQueryRP160=query}}
    LaunchedEffect(state.remoteSearchRP167) {state.remoteSearchRP167?.let {entry->aiMode=false;query=entry.second;cursor=query.length;normalQueryRP160=query;state.searchQuery=query;state.remoteSearchRP167=null}}

    fun replace(value: String) {apply(SearchTextEditor.replace(value))}
    fun insert(value: String) {apply(SearchTextEditor.insert(query,cursor,value))}
    fun leaveAssistantRP160() {
        state.assistantQueryRP156=null
        if(initialAi) onBack() else {aiMode=false;query=normalQueryRP160;cursor=query.length;state.searchQuery=query}
    }
    fun acceptVoiceRP85(result:androidx.activity.result.ActivityResult) {
        if(result.resultCode==android.app.Activity.RESULT_OK && voiceOwnerRP81==state.searchHistoryOwner()) {
            val heard=result.data?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS).orEmpty()
                .map {it.trim().take(if(aiMode) 500 else 120)}.filter {it.isNotBlank()}
                .distinctBy {com.miflix.native2.data.SearchQueryRP81.normalize(it)}.take(5)
            voiceAlternativesRP81=heard
            heard.firstOrNull()?.let {if(aiMode) state.assistantQueryRP156=it;replace(it)}
        }
    }
    fun voiceIntentRP85(automatic:Boolean):android.content.Intent {
        val intent=android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL,android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE,com.miflix.native2.data.BilingualInputRP85.fallbackLocale(state.audioLanguage,state.interfaceLanguage))
            .putExtra(android.speech.RecognizerIntent.EXTRA_MAX_RESULTS,5)
            .putExtra(android.speech.RecognizerIntent.EXTRA_PROMPT,tr("Di un título, actor o director","Say a title, actor or director"))
        if(automatic) {
            // Literal keys avoid requiring a newer compile SDK; unsupported recognizers may ignore them.
            intent.putExtra("android.speech.extra.ENABLE_LANGUAGE_DETECTION",true)
                .putStringArrayListExtra("android.speech.extra.LANGUAGE_DETECTION_ALLOWED_LANGUAGES",ArrayList(com.miflix.native2.data.BilingualInputRP85.voiceLanguages().toList()))
            if(android.os.Build.VERSION.SDK_INT>=34) intent
                .putExtra("android.speech.extra.ENABLE_LANGUAGE_SWITCH","balanced")
                .putStringArrayListExtra("android.speech.extra.LANGUAGE_SWITCH_ALLOWED_LANGUAGES",ArrayList(com.miflix.native2.data.BilingualInputRP85.voiceLanguages().toList()))
        }
        return intent
    }
    val fallbackVoiceRP85=androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()) {result ->acceptVoiceRP85(result)}
    val voice=androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()) {result ->
        if(result.resultCode==android.app.Activity.RESULT_OK) acceptVoiceRP85(result)
        else if(voiceOwnerRP81==state.searchHistoryOwner() && result.resultCode in 1..5) {
            // One retry without switching flags for an actual recognizer error; never restart after Cancel.
            runCatching {fallbackVoiceRP85.launch(voiceIntentRP85(false))}.onFailure {
                state.error=tr("No se pudo iniciar el micrófono.","Could not start voice input.")
            }
        }
    }
    fun dictate() {
        voiceOwnerRP81=owner;voiceAlternativesRP81=emptyList()
        try {voice.launch(voiceIntentRP85(true))}
        catch(e:android.content.ActivityNotFoundException) {state.error=tr("Este Fire TV no ofrece dictado a BruniO. Usa QR y el micrófono del teclado del celular, o un teclado Bluetooth.","This TV does not provide dictation to BruniO. Use QR with your phone keyboard microphone, or a Bluetooth keyboard.")}
        catch(e:Exception) {state.error=tr("No se pudo abrir el micrófono. Puedes escribir con el teclado original o usar QR.","Could not open voice input. Use the original keyboard or QR.")}
    }
    LaunchedEffect(Unit) {withFrameNanos { };runCatching {keyboardFocus.requestFocus()}}
    LaunchedEffect(query,state.interfaceLanguage,owner,aiMode,state.kidsMode) {
        val term=query.trim()
        searchError=false
        results=emptyList()
        if(aiMode || term.length<2) {results=emptyList();searching=false;return@LaunchedEffect}
        searching=true
        try {
            delay(145)
            val batch=state.searchProgressiveRP269(term) {partial ->
                if(query.trim()==term && !aiMode) results=partial
            }
            kotlinx.coroutines.currentCoroutineContext().ensureActive()
            results=batch
        } catch(e:CancellationException) {throw e}
        catch(_:Exception) {if(query.trim()==term) searchError=true}
        finally {if(query.trim()==term) searching=false}
    }
    val suggestions=(if(state.kidsMode) state.kidsMovies+state.kidsSeries else state.seasonalItems+state.trending+state.movies+state.series).distinctBy {it.cloudId}.take(30)
    val tv=TvSkinRP287.on && !easySearchRP80 && !state.easyModeRP79
    var kind by rememberSaveable(owner) {mutableStateOf("")}
    val display=(if(query.isBlank()) suggestions else results).let {rows->if(tv && kind.isNotBlank()) rows.filter {it.type==kind} else rows}
    AppShell(state,Screen.SEARCH,{state.screen=it}) {
        Column(Modifier.fillMaxSize().onPreviewKeyEvent {event ->
            // Hardware keyboards still work without a second text field.
            val native=event.nativeKeyEvent
            if(native.keyCode==67) {
                if(event.type==KeyEventType.KeyDown) apply(SearchTextEditor.backspace(query,cursor))
                true
            } else if(event.type==KeyEventType.KeyDown && native.unicodeChar>=32 && !native.isCtrlPressed &&
                (!easySearchRP80 || com.miflix.native2.data.BilingualInputRP85.accepts(native.unicodeChar))) {
                insert(String(Character.toChars(native.unicodeChar)));true
            } else false
        }.padding(start=tvMarginRP286(34.dp),end=if(TvSkinRP287.on) 40.dp else 28.dp,top=if(TvSkinRP287.on) 2.dp else 8.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(24.dp)) {
                LazyColumn(Modifier.width(if(easySearchRP80) 270.dp else 252.dp).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(10.dp),contentPadding=PaddingValues(bottom=20.dp)) {
                    if(TvSkinRP287.on) item {
                        Column(Modifier.focusGroup(),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth().heightIn(min=44.dp).background(TvLookRP286.glass,RoundedCornerShape(22.dp)).padding(horizontal=16.dp,vertical=9.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(11.dp)) {
                                MobileGlyphRP274("search",tint=TvLookRP286.ink,size=19.dp)
                                Text(query.ifBlank {tr("Escribe o dicta tu búsqueda","Type or dictate your search")},color=if(query.isBlank()) TvSkinRP287.muted else Color.White,fontSize=15.sp,lineHeight=20.sp,fontWeight=FontWeight.Medium,maxLines=2,overflow=TextOverflow.Ellipsis)
                            }
                            SearchPhoneKeyboardRP136(state,phoneKeyboardRP136,{replace(it)})
                            // The code takes the place of the letters, so all of it is on screen.
                            if(!phoneKeyboardRP136) "abcdefghijklmnopqrstuvwxyz1234567890".chunked(6).forEachIndexed {row,letters->
                                Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                                    letters.forEachIndexed {col,letter->SearchKey(letter.toString(),Modifier.weight(1f).then(if(row==0 && col==0) Modifier.focusRequester(keyboardFocus) else Modifier)) {insert(letter.toString())}}
                                }
                            }
                            Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                                SearchKey(tr("Espacio","Space"),Modifier.weight(1f)) {insert(" ")}
                                SearchKey(tr("Borrar letra · Mantén 3 s para borrar todo","Delete letter · Hold 3s to clear all"),Modifier.weight(1f),keyIcon="backspace",onClearRP160={state.assistantQueryRP156=null;replace("")}) {apply(SearchTextEditor.backspace(query,cursor))}
                            }
                            Row(Modifier.padding(top=4.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                                SearchKey(tr("Voz","Voice"),Modifier.weight(1f),pillRP287="mic") {dictate()}
                                if(state.assistantEnabledRP155 && !state.kidsMode && !easySearchRP80) SearchKey(tr("Asistente","Assistant"),Modifier.weight(1.4f),selected=aiMode,pillRP287="spark") {
                                    if(aiMode) leaveAssistantRP160() else {normalQueryRP160=query;aiMode=true}
                                }
                                SearchKey(tr("Celular","Phone"),Modifier.weight(1.2f),selected=phoneKeyboardRP136,pillRP287="qr") {phoneKeyboardRP136=!phoneKeyboardRP136}
                            }
                        }
                    } else
                    item {
                        Column(verticalArrangement=Arrangement.spacedBy(7.dp)) {
                            Text(query.ifBlank {tr("Escribe o dicta tu búsqueda","Type or dictate your search")},color=if(query.isBlank()) Muted else Color.White,fontSize=14.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
                            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                                SearchKey(tr("Voz","Voice"),Modifier.weight(1f),microphone=true) {dictate()}
                                SearchKey("QR",Modifier.weight(1f)) {phoneKeyboardRP136=!phoneKeyboardRP136}
                            }
                            if(state.assistantEnabledRP155 && !state.kidsMode && !easySearchRP80) {
                                SearchKey(tr("✦ Asistente","✦ Assistant"),Modifier.fillMaxWidth(),selected=aiMode) {
                                    if(aiMode) leaveAssistantRP160() else {normalQueryRP160=query;aiMode=true}
                                }
                            }
                            SearchPhoneKeyboardRP136(state,phoneKeyboardRP136,{replace(it)})
                            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                                SearchKey(tr("Espacio","Space"),Modifier.weight(1f),keyIcon="space") {insert(" ")}
                                SearchKey(tr("Borrar letra · Mantén 3 s para borrar todo","Delete letter · Hold 3s to clear all"),Modifier.weight(1f),keyIcon="backspace",onClearRP160={state.assistantQueryRP156=null;replace("")}) {apply(SearchTextEditor.backspace(query,cursor))}
                            }
                            "abcdefghijklmnopqrstuvwxyz1234567890".chunked(6).forEachIndexed { row,letters ->
                                Row(horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                                    letters.forEachIndexed { col,letter -> SearchKey(letter.toString(),Modifier.weight(1f)
                                        .then(if(row==0 && col==0) Modifier.focusRequester(keyboardFocus) else Modifier)) {insert(letter.toString())} }
                                }
                            }
                        }
                    }
                }
                if(aiMode) Box(Modifier.weight(1f).fillMaxHeight()) {
                    AssistantPanelRP150(state,{leaveAssistantRP160()},{openGuest?.invoke()},sharedQuery=query,sharedReplace={replace(it)})
                } else Column(Modifier.weight(1f).fillMaxHeight()) {
                    if(tv) Row(Modifier.fillMaxWidth().padding(start=8.dp,bottom=4.dp),verticalAlignment=Alignment.CenterVertically) {
                        TvHeadingRP287(if(query.isBlank()) tr("Tendencias","Trending") else tr("Resultados para","Results for")+" “${query.trim()}”",Modifier.weight(1f))
                        TvTabStripRP287(listOf("" to tr("Todo","All"),"movie" to tr("Películas","Movies"),"series" to tr("Series","Series")),kind) {kind=it}
                    } else Text(if(query.isBlank()) tr("Tus recomendaciones de búsqueda","Your Search Recommendations") else tr("Resultados para","Results for")+" “${query.trim()}”",
                        color=Color.White,fontSize=20.sp,lineHeight=24.sp,fontWeight=FontWeight.Bold,maxLines=2,modifier=Modifier.padding(bottom=6.dp))
                    if(!state.easyModeRP79 && com.miflix.native2.data.TasteQuery.parse(query)!=null) Text(tr("Coincidencias por temas, reparto y fotografía disponibles","Matches based on available themes, cast and cinematography"),color=Muted,fontSize=12.sp)
                    if(!state.easyModeRP79 && com.miflix.native2.data.DiscoveryMood.intent(query).isNotBlank()) Text(tr("Selección por ánimo · basada en géneros y tus preferencias","Mood picks · based on genres and your preferences"),color=Muted,fontSize=12.sp)
                    if(searchError && !com.miflix.native2.data.LiteEdition.enabled) Text(tr("No pudimos completar la búsqueda.","Could not complete the search."),color=Muted,fontSize=12.sp)
                    if(!searching && !searchError && query.isNotBlank() && display.isEmpty()) Text(if(query.trim().length<2) tr("Escribe al menos 2 caracteres","Type at least 2 characters") else tr("Prueba otro título.","Try another title."),color=Muted,fontSize=14.sp)
                    Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center) {
                    if(searching && display.isEmpty()) SearchSpinnerRP116()
                    if(tv) LazyVerticalGrid(GridCells.Fixed(5),modifier=Modifier.fillMaxSize().focusRequester(resultsFocus).focusGroup().tvFadeRP287(),
                        horizontalArrangement=Arrangement.spacedBy(14.dp),verticalArrangement=Arrangement.spacedBy(16.dp),contentPadding=PaddingValues(start=8.dp,end=8.dp,top=10.dp,bottom=56.dp)) {
                        gridItems(display,key={it.cloudId}) {item -> TvPosterRP287(item) {state.rememberSearch(query);state.launch {state.open(item)}} }
                    } else LazyVerticalGrid(GridCells.Adaptive(142.dp),modifier=Modifier.fillMaxSize().focusRequester(resultsFocus).focusGroup(),
                        horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(top=4.dp,bottom=32.dp)) {
                        gridItems(display,key={it.cloudId}) {item -> MediaCard(item,compact=true,allowContextMenu=!state.easyModeRP79) {state.rememberSearch(query);state.launch {state.open(item)}} }
                    }
                    }
                }
            }
        }
    }
}

internal val LocalEasySearchRP80=staticCompositionLocalOf {false}

@Composable
private fun SearchKey(label: String,modifier: Modifier=Modifier,microphone:Boolean=false,keyIcon:String?=null,selected:Boolean=false,onClearRP160:(()->Unit)?=null,pillRP287:String?=null,onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val largeRP80=LocalEasySearchRP80.current
    if(TvSkinRP287.on) {
        val ink=if(focused) TvSkinRP287.dark else Color.White
        val shape=if(pillRP287!=null) RoundedCornerShape(50) else RoundedCornerShape(10.dp)
        val touch=remember {androidx.compose.foundation.interaction.MutableInteractionSource()}
        Row(modifier.semantics {contentDescription=label}.height(if(largeRP80) 40.dp else if(pillRP287!=null) 38.dp else 36.dp).onFocusChanged {focused=it.isFocused}
            .then(if(onClearRP160!=null) Modifier.tvFocusAnchorRP163().searchDeleteHoldRP160(focused,onClick,onClearRP160).focusable() else Modifier.tvClick(onClick).clickable(touch,null,onClick=onClick))
            .background(if(focused) Color.White else Color.White.copy(alpha=if(selected) .28f else if(pillRP287!=null) .15f else .075f),shape).padding(horizontal=4.dp),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp,Alignment.CenterHorizontally)) {
            if(pillRP287!=null) MobileGlyphRP274(pillRP287,tint=ink,size=16.dp)
            if(keyIcon=="backspace") MobileGlyphRP274("eraseRP287",tint=ink,size=19.dp)
            Text(if(label.length==1) label.uppercase() else if(keyIcon=="backspace") tr("Borrar","Delete") else label,color=ink,fontSize=if(largeRP80) 18.sp else if(pillRP287!=null) 14.sp else 16.sp,lineHeight=20.sp,
                fontWeight=FontWeight.SemiBold,maxLines=1,softWrap=false)
        }
        return
    }
    Box(modifier.semantics {contentDescription=label}.height(if(largeRP80) 39.dp else 34.dp).onFocusChanged {focused=it.isFocused}.then(if(onClearRP160!=null) Modifier.tvFocusAnchorRP163().searchDeleteHoldRP160(focused,onClick,onClearRP160).focusable() else Modifier.tvClick(onClick).clickable(onClick=onClick))
        .background(GlassActionBrushRP108(focused,selected),RoundedCornerShape(6.dp))
        .border(if(focused) 2.dp else 1.dp,Color.White.copy(alpha=if(focused) .95f else .10f),RoundedCornerShape(6.dp)).padding(horizontal=4.dp),
        contentAlignment=Alignment.Center) {
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            if(microphone) androidx.compose.foundation.Canvas(Modifier.size(18.dp)) {
                val stroke=androidx.compose.ui.graphics.drawscope.Stroke(width=1.8.dp.toPx(),cap=androidx.compose.ui.graphics.StrokeCap.Round)
                drawRoundRect(Color.White,topLeft=androidx.compose.ui.geometry.Offset(size.width*.35f,size.height*.08f),
                    size=androidx.compose.ui.geometry.Size(size.width*.30f,size.height*.48f),
                    cornerRadius=androidx.compose.ui.geometry.CornerRadius(size.width*.15f),style=stroke)
                drawArc(Color.White,0f,180f,false,topLeft=androidx.compose.ui.geometry.Offset(size.width*.2f,size.height*.24f),
                    size=androidx.compose.ui.geometry.Size(size.width*.6f,size.height*.48f),style=stroke)
                drawLine(Color.White,androidx.compose.ui.geometry.Offset(size.width*.5f,size.height*.72f),androidx.compose.ui.geometry.Offset(size.width*.5f,size.height*.92f),stroke.width)
                drawLine(Color.White,androidx.compose.ui.geometry.Offset(size.width*.32f,size.height*.92f),androidx.compose.ui.geometry.Offset(size.width*.68f,size.height*.92f),stroke.width)
            }
            if(keyIcon!=null) androidx.compose.foundation.Canvas(Modifier.width(26.dp).height(18.dp)) {
                val path=androidx.compose.ui.graphics.Path()
                val w=size.width;val h=size.height
                if(keyIcon=="space") {
                    path.moveTo(w*.16f,h*.38f);path.lineTo(w*.16f,h*.7f)
                    path.lineTo(w*.84f,h*.7f);path.lineTo(w*.84f,h*.38f)
                } else {
                    path.moveTo(w*.34f,h*.14f);path.lineTo(w*.91f,h*.14f)
                    path.lineTo(w*.91f,h*.86f);path.lineTo(w*.34f,h*.86f)
                    path.lineTo(w*.08f,h*.5f);path.close()
                    path.moveTo(w*.48f,h*.32f);path.lineTo(w*.73f,h*.68f)
                    path.moveTo(w*.73f,h*.32f);path.lineTo(w*.48f,h*.68f)
                }
                drawPath(path,Color.White,style=androidx.compose.ui.graphics.drawscope.Stroke(1.8.dp.toPx(),cap=androidx.compose.ui.graphics.StrokeCap.Round,join=androidx.compose.ui.graphics.StrokeJoin.Round))
            }
            else Text(label,color=Color.White,fontSize=if(largeRP80) 18.sp else 15.sp,fontWeight=if(focused) FontWeight.Bold else FontWeight.Medium,maxLines=1,overflow=TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SearchSpinnerRP116() {
    val animation=androidx.compose.animation.core.rememberInfiniteTransition(label="search-loading")
    val rotation by animation.animateFloat(initialValue=0f,targetValue=360f,
        animationSpec=androidx.compose.animation.core.infiniteRepeatable(
            animation=androidx.compose.animation.core.tween(700,easing=androidx.compose.animation.core.LinearEasing)),label="rotation")
    androidx.compose.foundation.Canvas(Modifier.size(34.dp).graphicsLayer {rotationZ=rotation}) {
        val stroke=androidx.compose.ui.graphics.drawscope.Stroke(width=3.dp.toPx(),cap=androidx.compose.ui.graphics.StrokeCap.Round)
        drawArc(Color.White.copy(alpha=.12f),0f,360f,false,style=stroke)
        drawArc(Color.White,0f,95f,false,style=stroke)
    }
}
