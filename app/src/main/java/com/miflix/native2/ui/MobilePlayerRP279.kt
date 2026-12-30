@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.miflix.native2.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.miflix.native2.data.AbsoluteEpisodeRP102
import com.miflix.native2.model.EpisodeSummary
import com.miflix.native2.model.MediaSummary
import java.util.Locale

internal object MobilePlayerFormatRP279 {
    fun time(ms:Long):String {
        val seconds=ms.coerceAtLeast(0)/1000
        return if(seconds>=3600) String.format(Locale.US,"%d:%02d:%02d",seconds/3600,seconds/60%60,seconds%60)
            else String.format(Locale.US,"%d:%02d",seconds/60,seconds%60)
    }
    /** Shows numbered as one complete series have no season to name. */
    fun code(request:PlayerRequest)=if(request.live || request.season<=0 || request.episode<=0) ""
        else if(AbsoluteEpisodeRP102.enabled(request.item.id)) "E${request.episode}" else tr("T","S")+request.season+" E"+request.episode
    fun speed(value:Float)=(if(value==value.toInt().toFloat()) value.toInt().toString() else value.toString())+"×"
    fun delay(ms:Long)=String.format(Locale.US,"%+.2f s",ms/1000.0)
    fun language(code:String?,ui:String):String {
        val tag=code.orEmpty().replace('_','-').takeIf {it.isNotBlank() && !it.startsWith("und")} ?: return ""
        val locale=Locale.forLanguageTag(ui)
        val name=Locale.forLanguageTag(tag).getDisplayLanguage(locale).ifBlank {tag}
        return name.replaceFirstChar {it.titlecase(locale)}
    }
    fun channels(count:Int)=when {count<=0->"";count==1->"Mono";count==2->tr("Estéreo","Stereo");count==6->"5.1";count==8->"7.1";else->"$count ch"}
    /** Name first, then what tells two similar tracks apart. */
    fun track(label:String?,language:String?,channels:Int,index:Int,ui:String):Pair<String,String> {
        val named=language(language,ui)
        val title=label?.trim().orEmpty().ifBlank {named}.ifBlank {tr("Pista ","Track ")+(index+1)}
        return title to listOf(named.takeIf {it.isNotBlank() && !title.contains(it,true)}.orEmpty(),channels(channels)).filter {it.isNotBlank()}.joinToString(" · ")
    }
}

/** Side panel on a phone held sideways, so the video stays in view; tall sheet when upright. */
@Composable
internal fun MobilePanelRP279(title:String,close:()->Unit,content:@Composable ColumnScope.()->Unit) {
    val style=LocalTextStyle.current.copy(fontFamily=rememberMobileFontRP274())
    val screen=LocalConfiguration.current
    val tablet=mobileTabletRP280()
    CompositionLocalProvider(LocalTextStyle provides style) {
        if(screen.screenWidthDp<=screen.screenHeightDp) MobileTallSheetRP278(title,close,content)
        else Dialog(close,properties=DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)) {
            val view=LocalView.current
            DisposableEffect(view) {
                (view.parent as? DialogWindowProvider)?.window?.setDimAmount(0f)
                onDispose { }
            }
            val reveal=remember {Animatable(0f)}
            LaunchedEffect(Unit) {reveal.animateTo(1f,tween(180))}
            BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black.copy(alpha=.35f)).pointerInput(close) {detectTapGestures {close()}},contentAlignment=Alignment.CenterEnd) {
                val shape=if(tablet) RoundedCornerShape(30.dp) else RoundedCornerShape(topStart=28.dp,bottomStart=28.dp)
                val insets=Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.End+WindowInsetsSides.Vertical))
                val wide=(maxWidth*(if(tablet) .42f else .52f)).coerceIn(320.dp,460.dp)
                // A tablet has room to float the panel over the video; on a phone it fills the side.
                Column((if(tablet) insets.padding(20.dp).width(wide) else Modifier.width(wide)).fillMaxHeight().graphicsLayer {translationX=(1f-reveal.value)*(size.width+20.dp.toPx())}
                    .clip(shape).background(Color(0xFF161619)).then(if(tablet) Modifier.border(1.dp,Color.White.copy(alpha=.09f),shape) else Modifier).pointerInput(Unit) {detectTapGestures {}}
                    .then(if(tablet) Modifier.padding(vertical=6.dp) else insets)) {
                    Row(Modifier.fillMaxWidth().padding(start=20.dp,end=9.dp,top=8.dp,bottom=2.dp),verticalAlignment=Alignment.CenterVertically) {
                        Text(title,color=Color.White,fontSize=if(tablet) 24.sp else 18.sp,lineHeight=if(tablet) 29.sp else 23.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.02).em,maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.weight(1f).semantics {heading()})
                        MobileGlyphButtonRP274("close",tr("Cerrar","Close"),click=close)
                    }
                    content()
                }
            }
        }
    }
}

/** One option of a list; the chosen one carries a check. */
@Composable
internal fun MobileChoiceRP279(title:String,detail:String="",selected:Boolean=false,enabled:Boolean=true,icon:String?=null,click:()->Unit) {
    Row(Modifier.fillMaxWidth().alpha(if(enabled) 1f else .5f).clickable(enabled=enabled,role=Role.Button,onClick=click).semantics {this.selected=selected}
        .heightIn(min=54.dp).padding(horizontal=20.dp,vertical=9.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(16.dp)) {
        if(icon!=null) MobileGlyphRP274(icon)
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
            Text(title,color=Color.White,fontSize=16.sp,lineHeight=21.sp,fontWeight=if(selected) FontWeight.SemiBold else FontWeight.Medium,maxLines=3,overflow=TextOverflow.Ellipsis)
            if(detail.isNotBlank()) Text(detail,color=MobileLookRP274.soft,fontSize=13.sp,lineHeight=18.sp,maxLines=4,overflow=TextOverflow.Ellipsis)
        }
        if(selected) MobileGlyphRP274("check",size=20.dp)
    }
}

/** Bare icon over the video. The number inside the arrow is part of the drawing, so it keeps its size. */
@Composable
internal fun MobileTransportRP279(icon:String,label:String,size:Dp,target:Dp,number:String="",filled:Boolean=false,click:()->Unit) {
    Box(Modifier.size(target).clip(CircleShape).clickable(onClickLabel=label,role=Role.Button,onClick=click).semantics {contentDescription=label},contentAlignment=Alignment.Center) {
        MobileGlyphRP274(icon,filled=filled,size=size)
        if(number.isNotBlank()) Text(number,color=Color.White,fontSize=11.5.sp*(size/42.dp/LocalDensity.current.fontScale),fontWeight=FontWeight.SemiBold,maxLines=1,modifier=Modifier.padding(top=2.dp).clearAndSetSemantics {})
    }
}

/** Action under the time line: icon with its name where all names fit, icon alone otherwise. */
@Composable
internal fun MobileDeckActionRP279(icon:String,label:String,named:Boolean,description:String=label,click:()->Unit) {
    val tablet=mobileTabletRP280()
    Row(Modifier.heightIn(min=if(tablet) 50.dp else 46.dp).widthIn(min=if(tablet) 50.dp else 46.dp).clip(CircleShape).clickable(role=Role.Button,onClick=click).semantics {contentDescription=description}.padding(horizontal=if(named) 11.dp else 0.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp,Alignment.CenterHorizontally)) {
        MobileGlyphRP274(icon,size=if(tablet) 23.dp else 21.dp)
        if(named) Text(label,color=Color.White,fontSize=if(tablet) 16.sp else 14.sp,fontWeight=FontWeight.Medium,letterSpacing=(-.01).em,maxLines=1,modifier=Modifier.clearAndSetSemantics {})
    }
}

/** What the shared text button looks like on a phone. TV never reaches this. */
@Composable
internal fun MobileFocusButtonRP279(text:String,modifier:Modifier,primary:Boolean,onFocused:((Boolean)->Unit)?,onLongClick:(()->Unit)?,horizontalPadding:Dp,destructive:Boolean,onClick:()->Unit) {
    val large=LocalSimpleHome.current
    Box(modifier.then(if(onFocused!=null) Modifier.onFocusChanged {onFocused(it.isFocused)} else Modifier).heightIn(min=46.dp)
        .clip(CircleShape).background(if(primary) Color.White else MobileLookRP274.glass)
        .then(if(onLongClick!=null) Modifier.combinedClickable(role=Role.Button,onLongClick=onLongClick,onClick=onClick) else Modifier.clickable(role=Role.Button,onClick=onClick))
        .padding(horizontal=horizontalPadding.coerceAtMost(20.dp),vertical=if(large) 14.dp else 10.dp),contentAlignment=Alignment.Center) {
        Text(text,color=if(primary) MobileLookRP274.dark else if(destructive) Color(0xFFFF9DA8) else Color.White,fontSize=if(large) 20.sp else 15.sp,lineHeight=if(large) 25.sp else 20.sp,
            fontWeight=FontWeight.SemiBold,letterSpacing=(-.01).em,textAlign=TextAlign.Center,maxLines=2,overflow=TextOverflow.Ellipsis)
    }
}

/** Short question or notice from the player: text, then its actions stacked. */
@Composable
internal fun MobilePlayerAskRP279(title:String,text:String,close:()->Unit,actions:@Composable ColumnScope.()->Unit) {
    CompositionLocalProvider(LocalTextStyle provides LocalTextStyle.current.copy(fontFamily=rememberMobileFontRP274())) {
        MobileSheetRP274(title,close) {
            Column(Modifier.fillMaxWidth().padding(horizontal=20.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                if(text.isNotBlank()) MobileNoteRP276(text)
                actions()
            }
        }
    }
}

/** Shown five seconds after pausing; a tap brings the controls back. */
@Composable
internal fun MobilePauseRP279(title:String,episode:String,overview:String,clock:String) {
    val tablet=mobileTabletRP280()
    val side=if(tablet) mobileMarginRP280() else 24.dp
    BoxWithConstraints(Modifier.fillMaxSize().arriveRP285(Unit,first=true,millis=500).background(Brush.verticalGradient(0f to Color.Black.copy(alpha=.35f),.4f to Color.Black.copy(alpha=.5f),1f to Color.Black.copy(alpha=.88f)))) {
        Column(Modifier.align(Alignment.BottomStart).padding(horizontal=side,vertical=if(tablet) 40.dp else 22.dp).widthIn(max=if(tablet) 760.dp else (maxWidth*.72f).coerceAtLeast(320.dp)),verticalArrangement=Arrangement.spacedBy(4.dp)) {
            Text(tr("Estás viendo","You're watching"),color=MobileLookRP274.soft,fontSize=14.sp)
            Text(title,color=Color.White,fontSize=if(tablet) 52.sp else 30.sp,lineHeight=if(tablet) 57.sp else 35.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.03).em,maxLines=2,overflow=TextOverflow.Ellipsis)
            if(episode.isNotBlank()) Text(episode,color=MobileLookRP274.ink,fontSize=16.sp,lineHeight=21.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
            if(overview.isNotBlank()) Text(overview,color=MobileLookRP274.soft,fontSize=15.sp,lineHeight=21.sp,maxLines=3,overflow=TextOverflow.Ellipsis,modifier=Modifier.padding(top=4.dp))
            Text(clock,color=MobileLookRP274.ink,fontSize=14.sp,lineHeight=19.sp,modifier=Modifier.padding(top=8.dp))
        }
    }
}

/** Appears near the end of an episode, above the controls. */
@Composable
internal fun MobileNextRP279(next:EpisodeSummary,art:String?,seconds:Long,autoplay:Boolean,modifier:Modifier,play:()->Unit,episodes:()->Unit,dismiss:()->Unit) {
    Column(modifier.arriveRP285(Unit,28.dp,first=true,millis=360).widthIn(max=400.dp).clip(RoundedCornerShape(24.dp)).background(Color(0xF2161619)).border(1.dp,MobileLookRP274.line,RoundedCornerShape(24.dp)).pointerInput(Unit) {detectTapGestures {}}.padding(14.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement=Arrangement.spacedBy(14.dp),verticalAlignment=Alignment.CenterVertically) {
            AsyncImage(next.still ?: art,null,Modifier.width(124.dp).aspectRatio(16f/9f).clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha=.06f)),contentScale=ContentScale.Crop)
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
                Text((if(autoplay) tr("Siguiente en ","Next in ") else tr("Termina en ","Ends in "))+MobilePlayerFormatRP279.time(seconds*1000),color=MobileLookRP274.soft,fontSize=13.sp,lineHeight=17.sp)
                Text("${next.displayEpisode}. ${next.title}",color=Color.White,fontSize=16.sp,lineHeight=20.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.01).em,maxLines=2,overflow=TextOverflow.Ellipsis)
                if(!autoplay) Text(tr("Reproducción automática desactivada","Autoplay is off"),color=MobileLookRP274.soft,fontSize=12.sp,lineHeight=16.sp)
            }
        }
        FlowRow(horizontalArrangement=Arrangement.spacedBy(2.dp),verticalArrangement=Arrangement.spacedBy(4.dp),itemVerticalAlignment=Alignment.CenterVertically) {
            MobilePillRP274(tr("Reproducir","Play"),icon="play",click=play)
            MobileRowActionRP278(tr("Episodios","Episodes"),click=episodes)
            MobileRowActionRP278(tr("Ocultar","Hide"),click=dismiss)
        }
    }
}

internal class MobileEndNextRP279(val label:String,val title:String,val overview:String,val art:String?)

/** Closing page of a title: what comes next, then recommendations. */
@Composable
internal fun MobileEndRP279(item:MediaSummary,next:MobileEndNextRP279?,primary:Pair<String,()->Unit>?,others:List<Pair<String,()->Unit>>,recommendations:List<MediaSummary>,
    open:(MediaSummary)->Unit,rate:()->Unit,details:()->Unit,dismiss:()->Unit) {
    CompositionLocalProvider(LocalTextStyle provides LocalTextStyle.current.copy(fontFamily=rememberMobileFontRP274())) {
    Dialog(dismiss,properties=DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)) {
        BoxWithConstraints(Modifier.fillMaxSize().background(MobileLookRP274.ground)) {
            val wide=maxWidth/LocalDensity.current.fontScale>=560.dp
            val tablet=mobileTabletRP280()
            val side=mobileMarginRP280()
            AsyncImage(next?.art ?: item.backdrop ?: item.poster,null,Modifier.fillMaxSize().alpha(.32f).mobileFadeRP274(0f to Color.Black,1f to Color.Transparent),contentScale=ContentScale.Crop)
            Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(vertical=if(tablet) 24.dp else 14.dp),verticalArrangement=Arrangement.spacedBy(if(tablet) 26.dp else 14.dp)) {
                Row(Modifier.fillMaxWidth().padding(start=side,end=side-11.dp),verticalAlignment=Alignment.CenterVertically) {
                    Text(tr("Terminaste ","You finished ")+item.title,color=MobileLookRP274.ink,fontSize=16.sp,lineHeight=21.sp,fontWeight=FontWeight.Medium,maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.weight(1f).semantics {heading()})
                    MobileGlyphButtonRP274("close",tr("Volver a detalles","Back to details"),click=details)
                }
                if(next!=null) {
                    val picture:@Composable (Modifier)->Unit={size->if(next.art!=null) AsyncImage(next.art,null,size.aspectRatio(16f/9f).clip(RoundedCornerShape(18.dp)),contentScale=ContentScale.Crop)}
                    val words:@Composable (Modifier)->Unit={size->
                        Column(size,verticalArrangement=Arrangement.spacedBy(4.dp)) {
                            Text(next.label,color=MobileLookRP274.soft,fontSize=14.sp,lineHeight=19.sp)
                            Text(next.title,color=Color.White,fontSize=if(tablet) 38.sp else 24.sp,lineHeight=if(tablet) 43.sp else 29.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.03).em,maxLines=3,overflow=TextOverflow.Ellipsis)
                            if(next.overview.isNotBlank()) Text(next.overview,color=MobileLookRP274.soft,fontSize=15.sp,lineHeight=21.sp,maxLines=3,overflow=TextOverflow.Ellipsis)
                            FlowRow(Modifier.padding(top=10.dp),horizontalArrangement=Arrangement.spacedBy(4.dp),verticalArrangement=Arrangement.spacedBy(6.dp),itemVerticalAlignment=Alignment.CenterVertically) {
                                if(primary!=null) MobilePillRP274(primary.first,icon="play",click=primary.second)
                                others.forEach {MobileRowActionRP278(it.first,click=it.second)}
                            }
                        }
                    }
                    if(wide) Row(Modifier.fillMaxWidth().padding(horizontal=side),horizontalArrangement=Arrangement.spacedBy(if(tablet) 36.dp else 20.dp),verticalAlignment=Alignment.CenterVertically) {picture(Modifier.width(if(tablet) this@BoxWithConstraints.maxWidth*.36f else 260.dp));words(Modifier.weight(1f))}
                    else Column(Modifier.fillMaxWidth().padding(horizontal=side),verticalArrangement=Arrangement.spacedBy(16.dp)) {picture(Modifier.fillMaxWidth());words(Modifier.fillMaxWidth())}
                }
                FlowRow(Modifier.padding(horizontal=if(next==null) side else side-12.dp),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    if(next==null) {
                        MobilePillRP274(tr("Puntuar","Rate"),icon="star",click=rate)
                        MobilePillRP274(tr("Volver a detalles","Back to details"),primary=false,click=details)
                    } else {
                        MobileRowActionRP278(tr("Puntuar","Rate"),click=rate)
                        MobileRowActionRP278(tr("Volver a detalles","Back to details"),click=details)
                    }
                }
                if(recommendations.isNotEmpty()) {
                    Text(tr("También te puede gustar","You may also like"),color=Color.White,fontSize=20.sp,lineHeight=25.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.02).em,modifier=Modifier.padding(horizontal=side))
                    LazyRow(contentPadding=PaddingValues(horizontal=side),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                        items(recommendations,key={it.cloudId}) {other->
                            AsyncImage(other.poster,null,Modifier.width(if(tablet) 160.dp else 118.dp).aspectRatio(2f/3f).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha=.06f))
                                .clickable(role=Role.Button) {open(other)}.semantics {contentDescription=other.title},contentScale=ContentScale.Crop)
                        }
                    }
                }
            }
        }
    }
    }
}

/** Label over value; two per line where they fit. */
@Composable
internal fun MobileFactsRP279(facts:List<Pair<String,String>>) {
    FlowRow(Modifier.fillMaxWidth().padding(horizontal=20.dp),maxItemsInEachRow=2,horizontalArrangement=Arrangement.spacedBy(16.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
        facts.forEach {(label,value)->Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(1.dp)) {
            Text(label,color=MobileLookRP274.soft,fontSize=13.sp,lineHeight=17.sp)
            Text(value,color=Color.White,fontSize=15.sp,lineHeight=20.sp,fontWeight=FontWeight.Medium)
        }}
        if(facts.size%2==1) Spacer(Modifier.weight(1f))
    }
}

@Composable
internal fun MobileGroupRP279(title:String) {
    Text(title,color=Color.White,fontSize=17.sp,lineHeight=22.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.02).em,modifier=Modifier.padding(start=20.dp,end=20.dp,top=16.dp,bottom=6.dp).semantics {heading()})
}

@Composable
internal fun MobileTimingRP279(draft:Long,change:(Long)->Unit,apply:()->Unit,close:()->Unit) {
    MobilePanelRP279(tr("Sincronizar subtítulos","Subtitle timing"),close) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal=20.dp).padding(bottom=18.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text(MobilePlayerFormatRP279.delay(draft),color=Color.White,fontSize=40.sp,lineHeight=48.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.03).em)
            val large=LocalDensity.current.fontScale>1.25f
            FlowRow(Modifier.fillMaxWidth(),maxItemsInEachRow=if(large) 2 else 4,horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                listOf("−5" to -5000L,"−1" to -1000L,"−0.10" to -100L,"+0.10" to 100L,"+1" to 1000L,"+5" to 5000L).forEach {(label,step)->
                    Box(Modifier.weight(1f).heightIn(min=50.dp).clip(CircleShape).background(MobileLookRP274.glass).clickable(role=Role.Button) {change((draft+step).coerceIn(-120000,120000))}.semantics {contentDescription="$label s"},contentAlignment=Alignment.Center) {
                        Text(label,color=Color.White,fontSize=15.sp,fontWeight=FontWeight.SemiBold,maxLines=1)
                    }
                }
            }
            MobileNoteRP276(tr("En segundos. Negativo: aparecen antes. Positivo: aparecen después. Se aplica a este contenido.","In seconds. Negative: show earlier. Positive: show later. Applies to this playback."))
            MobilePairRP278 {
                MobilePillRP274(tr("Aplicar","Apply"),click=apply)
                MobilePillRP274(tr("Restablecer","Reset"),primary=false) {change(0)}
            }
        }
    }
}

@Composable
internal fun MobileChatRP279(state:AppState,draft:String,change:(String)->Unit,sending:Boolean,send:()->Unit,qr:()->Unit,close:()->Unit) {
    val messages=state.partyMessages.filter {it.kind=="chat"}
    val list=rememberLazyListState()
    val room=state.watchParty?.roomCode
    LaunchedEffect(messages.lastOrNull()?.id) {if(messages.isNotEmpty()) list.scrollToItem(messages.lastIndex)}
    MobilePanelRP279(if(room==null) "Chat" else "Chat · "+MobileSocialFormatRP278.room(room),close) {
        LazyColumn(Modifier.weight(1f),state=list,contentPadding=PaddingValues(bottom=10.dp)) {
            if(messages.isEmpty()) item {MobileNoteRP276(if(room==null) tr("Únete a una sala para conversar.","Join a Party to chat.") else tr("Aún no hay mensajes.","No messages yet."),Modifier.padding(horizontal=20.dp))}
            itemsIndexed(messages,key={_,it->it.id}) {index,message->
                val person=state.partyMembers.firstOrNull {it.id==message.userId}
                MobileMessageRP278(person?.nickname ?: state.friendPeople[message.userId].orEmpty(),person,message.body,message.userId==state.socialIdentityId,messages.getOrNull(index-1)?.userId==message.userId)
            }
        }
        state.error?.let {MobileNoteRP276(it,Modifier.padding(horizontal=20.dp))}
        if(room!=null) Row(Modifier.fillMaxWidth().padding(start=20.dp,end=9.dp,top=6.dp,bottom=12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            val ready=draft.isNotBlank() && !sending
            MobileFieldRP278(draft,change,tr("Mensaje","Message"),Modifier.weight(1f),action=ImeAction.Send) {if(ready) send()}
            Box(Modifier.size(50.dp).clip(CircleShape).background(if(ready) Color.White else MobileLookRP274.glass).clickable(enabled=ready,onClickLabel=tr("Enviar","Send"),role=Role.Button,onClick=send),contentAlignment=Alignment.Center) {
                MobileGlyphRP274("up",Modifier.describeRP278(tr("Enviar","Send")),tint=if(ready) MobileLookRP274.dark else MobileLookRP274.soft)
            }
            MobileGlyphButtonRP274("qr",tr("Chat por QR","Chat QR"),click=qr)
        }
    }
}