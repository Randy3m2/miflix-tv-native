package com.miflix.native2.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.miflix.native2.R
import com.miflix.native2.data.*
import com.miflix.native2.model.Profile
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

internal object MobileSocialFormatRP278 {
    fun watching(friend:FriendActivity)=friend.online && friend.title.isNotBlank()
    fun status(friend:FriendActivity):String=when {
        !friend.online->tr("Sin conexión","Offline")
        friend.title.isNotBlank()->tr("Viendo ","Watching ")+friend.title
        else->tr("En línea","Online")
    }
    /** People watching something first, then online, then the rest; names keep the order they came in. */
    fun ordered(friends:List<FriendActivity>)=friends.sortedBy {if(watching(it)) 0 else if(it.online) 1 else 2}
    fun incoming(rows:List<Friendship>,me:String?)=rows.filter {it.status!="accepted" && it.receiver==me}
    fun code(text:String)=text.filter {it in '0'..'9'}.take(6)
    /** "482913" reads as "482 913". */
    fun room(code:String)=if(code.length==6) code.take(3)+" "+code.drop(3) else code
    private fun locale(spanish:Boolean)=if(spanish) Locale.forLanguageTag("es") else Locale.ENGLISH
    private fun capital(text:String,locale:Locale)=text.replaceFirstChar {it.titlecase(locale)}
    fun month(month:YearMonth,spanish:Boolean)=locale(spanish).let {capital(month.format(DateTimeFormatter.ofPattern("LLLL yyyy",it)),it)}
    fun day(day:LocalDate,spanish:Boolean)=locale(spanish).let {capital(day.format(DateTimeFormatter.ofPattern(if(spanish) "EEEE d 'de' MMMM" else "EEEE, MMMM d",it)),it)}
    /** Shared events come as "2026-12-29 20:30" in the phone's time. */
    fun time(local:String):String {
        val time=runCatching {java.time.LocalTime.parse(local.substringAfter(' ',""))}.getOrNull() ?: return local
        return time.format(DateTimeFormatter.ofPattern("h:mm a",Locale.ENGLISH))
    }
}

@Composable
internal fun mobileBottomRP278():Dp=WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()+MobileLookRP274.dockSpace+24.dp

/** Title row for pages reached from another page. */
@Composable
internal fun MobileHeaderRP278(state:AppState,title:String,back:()->Unit,actions:@Composable RowScope.()->Unit={}) {
    if(LocalMobilePaneRP281.current) {
        // Beside the menu of a tablet: the page is already open next to its list, so there is nothing to go back to.
        Row(Modifier.fillMaxWidth().padding(start=20.dp,end=9.dp,top=10.dp,bottom=10.dp),verticalAlignment=Alignment.CenterVertically) {
            Text(title,color=Color.White,fontSize=34.sp,lineHeight=40.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.03).em,maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.weight(1f).semantics {heading()})
            actions()
        }
        return
    }
    val tablet=mobileTabletRP280()
    Row(Modifier.fillMaxWidth().padding(start=6.dp,end=9.dp,top=if(tablet) 12.dp else 6.dp,bottom=8.dp),verticalAlignment=Alignment.CenterVertically) {
        MobileGlyphButtonRP274("back",tr("Volver","Back"),click=back)
        if(state.easyModeRP79) MobileLogoRP274(state)
        Text(title,color=Color.White,fontSize=if(tablet) 34.sp else 26.sp,lineHeight=if(tablet) 40.sp else 31.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.03).em,maxLines=2,overflow=TextOverflow.Ellipsis,
            modifier=Modifier.weight(1f).padding(horizontal=6.dp).semantics {heading()})
        actions()
    }
}

/** Packaged picture behind the top of a page. An active theme already paints its own scene there. */
@Composable
internal fun MobileSceneRP278(image:Int,modifier:Modifier=Modifier,x:Float=0f) {
    if(ThemeRuntimeRP177.id.isNotBlank()) return
    Box(modifier) {
        AsyncImage(image,null,Modifier.fillMaxSize().mobileFadeRP274(0f to Color.Black,.55f to Color.Black,.8f to Color.Black.copy(alpha=.45f),1f to Color.Transparent),contentScale=ContentScale.Crop,alignment=BiasAlignment(x,0f))
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Black.copy(alpha=.55f),.3f to Color.Black.copy(alpha=.12f),.55f to Color.Black.copy(alpha=.28f),.78f to Color.Black.copy(alpha=.5f),1f to Color.Transparent)))
    }
}

/** Height left to the picture before the text starts. Short screens give it up first. */
@Composable
internal fun mobileSceneGapRP278(share:Float):Dp {
    val height=LocalConfiguration.current.screenHeightDp
    return if(height<480) 8.dp else (height*share).dp.coerceIn(24.dp,230.dp)
}

@Composable
internal fun MobileFieldRP278(value:String,change:(String)->Unit,label:String,modifier:Modifier=Modifier,password:Boolean=false,keyboard:KeyboardType=KeyboardType.Text,
    size:TextUnit=16.sp,center:Boolean=false,action:ImeAction=ImeAction.Done,done:(()->Unit)?=null) {
    val focus=LocalFocusManager.current
    BasicTextField(value,change,modifier.fillMaxWidth().semantics {contentDescription=label},
        textStyle=LocalTextStyle.current.copy(color=Color.White,fontSize=size,textAlign=if(center) TextAlign.Center else TextAlign.Start),singleLine=true,cursorBrush=SolidColor(Color.White),
        visualTransformation=if(password) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions=KeyboardOptions(keyboardType=if(password) KeyboardType.Password else keyboard,imeAction=action),
        keyboardActions=KeyboardActions(onDone={focus.clearFocus();done?.invoke()},onSend={done?.invoke()}),
        decorationBox={field->Box(Modifier.heightIn(min=52.dp).clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha=.09f)).border(1.dp,MobileLookRP274.line,RoundedCornerShape(16.dp)).padding(horizontal=16.dp,vertical=13.dp),
            contentAlignment=if(center) Alignment.Center else Alignment.CenterStart) {
            if(value.isEmpty()) Text(label,color=MobileLookRP274.soft,fontSize=16.sp,maxLines=1,overflow=TextOverflow.Ellipsis,textAlign=if(center) TextAlign.Center else TextAlign.Start,modifier=Modifier.fillMaxWidth())
            field()
        }})
}

/** Tall sheet for long lists: the content scrolls on its own. */
@Composable
internal fun MobileTallSheetRP278(title:String,close:()->Unit,content:@Composable ColumnScope.()->Unit) {
    Dialog(close,properties=DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)) {
        val rise=rememberRiseRP285()
        Box(Modifier.fillMaxSize().drawBehind {drawRect(Color.Black.copy(alpha=.6f*rise.value))}.pointerInput(close) {detectTapGestures {close()}},contentAlignment=Alignment.BottomCenter) {
            Column(Modifier.widthIn(max=560.dp).fillMaxWidth().statusBarsPadding().padding(top=24.dp).fillMaxHeight().graphicsLayer {translationY=(1f-rise.value)*size.height}.clip(RoundedCornerShape(topStart=28.dp,topEnd=28.dp)).background(Color(0xFF161619))
                .pointerInput(Unit) {detectTapGestures {}}.navigationBarsPadding().imePadding()) {
                Row(Modifier.fillMaxWidth().padding(start=20.dp,end=9.dp,top=12.dp,bottom=4.dp),verticalAlignment=Alignment.CenterVertically) {
                    Text(title,color=Color.White,fontSize=20.sp,lineHeight=25.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.02).em,maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.weight(1f).semantics {heading()})
                    MobileGlyphButtonRP274("close",tr("Cerrar","Close"),click=close)
                }
                content()
            }
        }
    }
}

@Composable
internal fun MobileFaceRP278(id:String,name:String,avatar:String?,size:Dp,online:Boolean=false) {
    Box(Modifier.size(size)) {
        ProfileAvatar(Profile(id,name,avatar),Modifier.fillMaxSize(),cornerRadius=size/2)
        if(online) Box(Modifier.align(Alignment.BottomEnd).size(15.dp).background(MobileLookRP274.dark,CircleShape).padding(2.5.dp).background(Color(0xFF3ECF8E),CircleShape))
    }
}

/** Text action at the end of a row, with a full touch target. */
@Composable
internal fun MobileRowActionRP278(label:String,enabled:Boolean=true,glass:Boolean=false,click:()->Unit) {
    Box(Modifier.heightIn(min=if(glass) 46.dp else 44.dp).clip(CircleShape).then(if(glass) Modifier.background(Color.White.copy(alpha=.12f)) else Modifier).clickable(enabled=enabled,role=Role.Button,onClick=click).padding(horizontal=if(glass) 20.dp else 12.dp),contentAlignment=Alignment.Center) {
        Text(label,color=if(enabled) Color.White else MobileLookRP274.soft,fontSize=15.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.01).em,maxLines=1)
    }
}

@Composable
internal fun MobileFriendRowRP278(friend:FriendActivity,action:String?,icon:String,actionEnabled:Boolean=true,act:()->Unit,open:()->Unit) {
    // Small phones and large text: the action becomes an icon so names keep their room.
    val narrow=LocalConfiguration.current.screenWidthDp/androidx.compose.ui.platform.LocalDensity.current.fontScale<330
    val tablet=mobileTabletRP280()
    Row(Modifier.fillMaxWidth().clickable(onClickLabel=tr("Ver opciones","See options"),role=Role.Button,onClick=open).heightIn(min=if(tablet) 82.dp else 72.dp).padding(start=20.dp,end=if(tablet) 20.dp else 8.dp,top=10.dp,bottom=10.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
        MobileFaceRP278(friend.id,friend.nickname,friend.avatar,if(tablet) 54.dp else 50.dp,friend.online)
        Column(Modifier.weight(1f)) {
            Text(friend.nickname,color=Color.White,fontSize=16.sp,lineHeight=21.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.015).em,maxLines=2,overflow=TextOverflow.Ellipsis)
            Text(MobileSocialFormatRP278.status(friend),color=MobileLookRP274.soft,fontSize=14.sp,lineHeight=19.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
        }
        if(action!=null) {if(narrow) MobileGlyphButtonRP274(icon,action,filled=icon=="play") {if(actionEnabled) act()} else MobileRowActionRP278(action,actionEnabled,glass=tablet,click=act)}
    }
}

/** Large title over the scene, with the page's main actions. */
@Composable
internal fun MobilePartyHeroRP278(title:String,text:String,status:String,actions:@Composable ()->Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal=20.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
        val tablet=mobileTabletRP280()
        Text(title,color=Color.White,fontSize=if(tablet) 58.sp else 32.sp,lineHeight=if(tablet) 62.sp else 38.sp,fontWeight=FontWeight.SemiBold,letterSpacing=if(tablet) (-.045).em else (-.03).em,modifier=Modifier.semantics {heading()})
        Text(text,color=MobileLookRP274.ink,fontSize=if(tablet) 19.sp else 16.sp,lineHeight=if(tablet) 26.sp else 22.sp,modifier=if(tablet) Modifier.padding(top=6.dp) else Modifier)
        if(status.isNotBlank()) Text(status,color=MobileLookRP274.soft,fontSize=14.sp,lineHeight=19.sp)
        MobilePairRP278(Modifier.padding(top=14.dp),actions)
    }
}

/** Two actions side by side; stacked at full width when the names would not fit. */
@Composable
internal fun MobilePairRP278(modifier:Modifier=Modifier,actions:@Composable ()->Unit) {
    BoxWithConstraints(modifier.widthIn(max=460.dp).fillMaxWidth()) {
        val wide=maxWidth/androidx.compose.ui.platform.LocalDensity.current.fontScale>=330.dp
        androidx.compose.ui.layout.Layout(content=actions) {items,limits->
            val gap=10.dp.roundToPx();val count=items.size.coerceAtLeast(1)
            val width=if(wide) (limits.maxWidth-gap*(count-1))/count else limits.maxWidth
            val placed=items.map {it.measure(androidx.compose.ui.unit.Constraints.fixedWidth(width))}
            val height=if(wide) placed.maxOfOrNull {it.height} ?: 0 else placed.sumOf {it.height}+gap*(count-1)
            layout(limits.maxWidth,height) {
                var at=0
                placed.forEach {if(wide) {it.placeRelative(at,0);at+=it.width+gap} else {it.placeRelative(0,at);at+=it.height+gap}}
            }
        }
    }
}

@Composable
internal fun MobileMessageRP278(name:String,person:SocialPerson?,text:String,mine:Boolean,follows:Boolean) {
    Row(Modifier.fillMaxWidth().padding(horizontal=20.dp).padding(top=if(follows) 4.dp else 14.dp),horizontalArrangement=if(mine) Arrangement.End else Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.Bottom) {
        if(!mine) {if(follows) Spacer(Modifier.size(30.dp)) else MobileFaceRP278(person?.id.orEmpty(),name,person?.avatar,30.dp)}
        Column(Modifier.weight(1f,fill=false).padding(start=if(mine) 56.dp else 0.dp,end=if(mine) 0.dp else 40.dp)) {
            if(!mine && !follows && name.isNotBlank()) Text(name,color=MobileLookRP274.soft,fontSize=13.sp,modifier=Modifier.padding(start=4.dp,bottom=4.dp))
            Text(text,color=if(mine) MobileLookRP274.dark else Color.White,fontSize=15.sp,lineHeight=20.sp,
                modifier=Modifier.clip(RoundedCornerShape(18.dp)).background(if(mine) Color.White else MobileLookRP274.glass).padding(horizontal=14.dp,vertical=9.dp))
        }
    }
}

@Composable
internal fun MobileCalendarDayRP278(number:Int,selected:Boolean,today:Boolean,label:String,logos:List<String>,shared:Boolean,modifier:Modifier,choose:()->Unit) {
    Column(modifier.clip(RoundedCornerShape(14.dp)).clickable(role=Role.Button,onClick=choose).semantics {contentDescription=label;this.selected=selected}.padding(vertical=4.dp),
        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(3.dp)) {
        Box(Modifier.size(34.dp).clip(CircleShape).background(if(selected) Color.White else Color.Transparent)
            .then(if(today && !selected) Modifier.border(1.dp,Color.White.copy(alpha=.5f),CircleShape) else Modifier),contentAlignment=Alignment.Center) {
            Text(number.toString(),color=if(selected) MobileLookRP274.dark else Color.White,fontSize=(15.sp*(1f/androidx.compose.ui.platform.LocalDensity.current.fontScale.coerceAtLeast(1f))),fontWeight=if(selected || today) FontWeight.SemiBold else FontWeight.Normal,maxLines=1)
        }
        Row(Modifier.height(15.dp),horizontalArrangement=Arrangement.spacedBy(2.dp),verticalAlignment=Alignment.CenterVertically) {
            if(shared) Box(Modifier.size(5.dp).background(MobileLookRP274.progress,CircleShape))
            logos.take(if(shared) 1 else 2).forEach {EventLogoRP120(it,"",Modifier.size(15.dp))}
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun mobileKeyboardRP278():Boolean=WindowInsets.isImeVisible

internal fun Modifier.describeRP278(label:String)=semantics {contentDescription=label}

internal fun Modifier.toggleRP278(on:Boolean,click:()->Unit)=toggleable(on,role=Role.Switch) {click()}
