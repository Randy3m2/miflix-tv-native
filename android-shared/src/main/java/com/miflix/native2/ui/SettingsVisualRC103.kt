@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.miflix.native2.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.Text

internal data class SettingsHelpRC103(val title:String,val description:String,val icon:String,val value:String)
internal val LocalSettingsHelpRC103=staticCompositionLocalOf<((SettingsHelpRC103)->Unit)?> {null}

private val SettingsAccentRC103=Accent

/** Code-drawn icons: sharp on TV, no downloads or additional dependency. */
@Composable
internal fun SettingsIconRC103(kind:String,focused:Boolean=false) {
    val modern=modernTvActionRP277()
    Box(Modifier.size(if(modern) 34.dp else 44.dp).background(if(focused) Color(0x14000000) else SettingsAccentRC103.copy(alpha=0.12f),RoundedCornerShape(14.dp)),contentAlignment=Alignment.Center) {
        Canvas(Modifier.size(if(modern) 22.dp else 26.dp)) {
            val c=if(focused && modern) TvActionStyleRP277.focusInk else if(focused) Color.White else SettingsAccentRC103;val w=size.width;val h=size.height;val sw=2.dp.toPx()
            fun line(x:Float,y:Float,x2:Float,y2:Float)=drawLine(c,Offset(w*x,h*y),Offset(w*x2,h*y2),sw)
            when(kind) {
                "sleep" -> {drawCircle(c,w*0.34f,center,style=Stroke(sw));line(.5f,.5f,.5f,.25f);line(.5f,.5f,.7f,.6f)}
                "still" -> {drawCircle(c,w*.38f,center,style=Stroke(sw));line(.4f,.32f,.4f,.68f);line(.6f,.32f,.6f,.68f)}
                "hide" -> {drawOval(c,Offset(w*.08f,h*.27f),Size(w*.84f,h*.46f),style=Stroke(sw));drawCircle(c,w*.1f,center);line(.12f,.88f,.88f,.12f)}
                "filters" -> {line(.1f,.25f,.9f,.25f);line(.25f,.5f,.75f,.5f);line(.4f,.75f,.6f,.75f)}
                "tracks" -> {line(.18f,.4f,.35f,.4f);line(.18f,.6f,.35f,.6f);line(.18f,.4f,.18f,.6f);line(.35f,.4f,.55f,.2f);line(.35f,.6f,.55f,.8f);line(.55f,.2f,.55f,.8f);drawArc(c,-55f,110f,false,Offset(w*.4f,h*.2f),Size(w*.5f,h*.6f),style=Stroke(sw))}
                "technical","stats" -> {line(.2f,.8f,.2f,.48f);line(.5f,.8f,.5f,.2f);line(.8f,.8f,.8f,.36f)}
                "backup" -> {line(.15f,.72f,.15f,.87f);line(.15f,.87f,.85f,.87f);line(.85f,.87f,.85f,.72f);line(.5f,.12f,.5f,.66f);line(.28f,.44f,.5f,.66f);line(.72f,.44f,.5f,.66f)}
                "previous" -> {line(.2f,.5f,.8f,.5f);line(.2f,.5f,.46f,.24f);line(.2f,.5f,.46f,.76f);line(.8f,.5f,.8f,.8f)}
                "links" -> {drawRoundRect(c,Offset(w*.08f,h*.3f),Size(w*.5f,h*.4f),androidx.compose.ui.geometry.CornerRadius(w*.15f),style=Stroke(sw));drawRoundRect(c,Offset(w*.42f,h*.3f),Size(w*.5f,h*.4f),androidx.compose.ui.geometry.CornerRadius(w*.15f),style=Stroke(sw))}
                "tv" -> {drawRoundRect(c,Offset(w*.08f,h*.13f),Size(w*.84f,h*.57f),androidx.compose.ui.geometry.CornerRadius(w*.08f),style=Stroke(sw));line(.5f,.72f,.5f,.86f);line(.3f,.86f,.7f,.86f)}
                "refresh" -> {drawArc(c,-65f,280f,false,Offset(w*.17f,h*.17f),Size(w*.66f,h*.66f),style=Stroke(sw));line(.8f,.14f,.8f,.43f);line(.8f,.43f,.52f,.43f)}
                "account","friends" -> {drawCircle(c,w*.18f,Offset(w*.5f,h*.28f),style=Stroke(sw));drawArc(c,190f,160f,false,Offset(w*.17f,h*.48f),Size(w*.66f,h*.6f),style=Stroke(sw))}
                "language" -> {drawCircle(c,w*.38f,center,style=Stroke(sw));drawOval(c,Offset(w*.32f,h*.12f),Size(w*.36f,h*.76f),style=Stroke(sw));line(.14f,.5f,.86f,.5f)}
                "play" -> {line(.32f,.16f,.32f,.84f);line(.32f,.16f,.82f,.5f);line(.82f,.5f,.32f,.84f)}
                "palette" -> {drawCircle(c,w*.37f,center,style=Stroke(sw));for(x in listOf(.34f,.5f,.66f)) drawCircle(c,w*.055f,Offset(w*x,h*.36f));drawCircle(c,w*.07f,Offset(w*.5f,h*.65f))}
                "storage" -> {drawRoundRect(c,Offset(w*.13f,h*.2f),Size(w*.74f,h*.6f),androidx.compose.ui.geometry.CornerRadius(w*.07f),style=Stroke(sw));line(.15f,.58f,.85f,.58f);drawCircle(c,w*.055f,Offset(w*.7f,h*.69f))}
                "qr" -> {for((x,y) in listOf(.1f to .1f,.6f to .1f,.1f to .6f)) {drawRect(c,Offset(w*x,h*y),Size(w*.3f,h*.3f),style=Stroke(sw));drawRect(c,Offset(w*(x+.1f),h*(y+.1f)),Size(w*.1f,h*.1f))};line(.6f,.65f,.9f,.65f);line(.75f,.65f,.75f,.9f)}
                "info" -> {drawCircle(c,w*.38f,center,style=Stroke(sw));drawCircle(c,w*.055f,Offset(w*.5f,h*.31f));line(.5f,.44f,.5f,.69f)}
                "audio" -> {line(.15f,.39f,.35f,.39f);line(.35f,.39f,.53f,.2f);line(.53f,.2f,.53f,.8f);line(.53f,.8f,.35f,.61f);line(.35f,.61f,.15f,.61f);line(.15f,.61f,.15f,.39f);drawArc(c,-65f,130f,false,Offset(w*.42f,h*.23f),Size(w*.44f,h*.54f),style=Stroke(sw))}
                "logout" -> {line(.47f,.17f,.15f,.17f);line(.15f,.17f,.15f,.83f);line(.15f,.83f,.47f,.83f);line(.42f,.5f,.9f,.5f);line(.7f,.3f,.9f,.5f);line(.9f,.5f,.7f,.7f)}
                "home" -> {line(.1f,.45f,.5f,.1f);line(.5f,.1f,.9f,.45f);line(.25f,.4f,.25f,.85f);line(.25f,.85f,.75f,.85f);line(.75f,.85f,.75f,.4f)}
                "taste" -> {line(.5f,.08f,.5f,.92f);line(.08f,.5f,.92f,.5f);line(.22f,.22f,.78f,.78f);line(.22f,.78f,.78f,.22f);drawCircle(c,w*.14f,center)}
                else -> {for(i in 0..2) {val y=.25f+i*.25f;drawCircle(c,w*.035f,Offset(w*.15f,h*y));line(.32f,y,.85f,y)}}
            }
        }
    }
}

@Composable
internal fun SettingsHeadingRC103(title:String,subtitle:String) {
    Column(Modifier.fillMaxWidth().padding(top=10.dp,bottom=4.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
        Text(title,color=Color.White,fontSize=21.sp,fontWeight=FontWeight.Bold)
        Text(subtitle,color=Muted,fontSize=13.sp,lineHeight=18.sp)
    }
}

/** Context for compact choices inside the settings dialog. */
@Composable
internal fun Modifier.settingsHelpRC103(title:String,description:String,icon:String,value:String):Modifier {
    var focused by remember {mutableStateOf(false)}
    val hoverSource=remember {MutableInteractionSource()}
    val hovered by hoverSource.collectIsHoveredAsState()
    val help by rememberUpdatedState(LocalSettingsHelpRC103.current)
    LaunchedEffect(focused,hovered,title,description,value) {if(focused || hovered) help?.invoke(SettingsHelpRC103(title,description,icon,value))}
    return onFocusChanged {focused=it.isFocused}.hoverable(hoverSource)
}

/** One focus target for the entire card. Toggle semantics expose its state to accessibility. */
@Composable
internal fun SettingsTileRC103(title:String,description:String,icon:String,modifier:Modifier=Modifier,checked:Boolean?=null,onClick:()->Unit) {
    var focused by remember {mutableStateOf(false)}
    val hoverSource=remember {MutableInteractionSource()}
    val hovered by hoverSource.collectIsHoveredAsState()
    val active=focused || hovered
    val filled=actionFocusVisibleRP64(focused)
    val modern=modernTvActionRP277()
    val help by rememberUpdatedState(LocalSettingsHelpRC103.current)
    val value=if(checked==null) tr("Abrir opciones","Open options") else if(checked) tr("Activado","On") else tr("Desactivado","Off")
    LaunchedEffect(active,title,description,checked,icon) {if(active) help?.invoke(SettingsHelpRC103(title,description,icon,value))}
    val edge by animateColorAsState(if(modern) TvActionStyleRP277.edge(filled,checked==true) else if(active) Color.White else if(checked==true) SettingsAccentRC103.copy(alpha=.45f) else PanelBorder,label="settingsEdge")
    val track by animateColorAsState(if(filled) Color(0xFF353535) else if(checked==true) SettingsAccentRC103 else Color(0xFF454545),label="settingsTrack")
    val position by animateFloatAsState(if(checked==true) 1f else 0f,label="settingsThumb")
    val shape=if(modern) TvActionStyleRP277.cardShape else RoundedCornerShape(18.dp)
    val interaction=if(checked==null) Modifier.clickable(role=Role.Button,onClick=onClick) else Modifier
        .semantics {stateDescription=if(checked) tr("Activado","On") else tr("Desactivado","Off")}
        .toggleable(value=checked,role=Role.Switch,onValueChange={onClick()})
    Row(modifier.fillMaxWidth().clip(shape)
        .then(if(modern) Modifier.background(TvActionStyleRP277.fill(filled,checked==true)) else Modifier.background(GlassActionBrushRP108(filled)))
        .border(if(active && !modern) 2.dp else 1.dp,edge,shape).onFocusChanged {focused=it.isFocused}.hoverable(hoverSource).tvFocusAnchorRP163().then(interaction)
        .padding(horizontal=if(modern) 14.dp else 16.dp,vertical=if(modern) 12.dp else 16.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(if(modern) 12.dp else 16.dp)) {
        SettingsIconRC103(icon,filled)
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)) {
            Text(title,color=if(modern) TvActionStyleRP277.ink(filled) else Color.White,fontSize=17.sp,lineHeight=22.sp,fontWeight=FontWeight.SemiBold)
            Text(description,color=if(filled && modern) TvActionStyleRP277.focusMuted else if(filled) Color.White else Muted,fontSize=13.sp,lineHeight=18.sp)
        }
        if(checked!=null) Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(5.dp)) {
            Canvas(Modifier.size(44.dp,26.dp)) {
                drawRoundRect(track,cornerRadius=androidx.compose.ui.geometry.CornerRadius(size.height/2))
                val radius=size.height/2-3.dp.toPx()
                drawCircle(if(checked) Color.White else Color.White,radius,Offset(size.height/2+(size.width-size.height)*position,size.height/2))
            }
            Text(if(checked) tr("ACTIVO","ON") else tr("INACTIVO","OFF"),color=if(filled && modern) TvActionStyleRP277.focusInk else if(filled) Color.White else if(checked) SettingsAccentRC103 else Muted,fontSize=10.sp,fontWeight=FontWeight.Bold)
        } else Text("›",color=if(filled && modern) TvActionStyleRP277.focusInk else if(filled) Color.White else SettingsAccentRC103,fontSize=30.sp)
    }
}

@Composable
private fun SettingsHelpPanelRC103(help:SettingsHelpRC103,modifier:Modifier=Modifier) {
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(Panel).border(1.dp,PanelBorder,RoundedCornerShape(18.dp)).padding(18.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
        SettingsIconRC103(help.icon)
        Text(tr("ASÍ FUNCIONA","HOW IT WORKS"),color=SettingsAccentRC103,fontSize=11.sp,fontWeight=FontWeight.Bold)
        Text(help.title,color=Color.White,fontSize=21.sp,lineHeight=26.sp,fontWeight=FontWeight.Bold)
        Text(help.description,color=Muted,fontSize=14.sp,lineHeight=21.sp)
        if(help.value.isNotBlank()) Text(help.value,color=SettingsAccentRC103,fontSize=14.sp,fontWeight=FontWeight.SemiBold)
    }
}

@Composable
internal fun SettingsDialogRC103(title:String,subtitle:String,close:()->Unit,content:@Composable ColumnScope.()->Unit) {
    Dialog(onDismissRequest=close,properties=DialogProperties(usePlatformDefaultWidth=false)) {
        BoxWithConstraints(Modifier.fillMaxSize().padding(24.dp),contentAlignment=Alignment.Center) {
            val first=remember {FocusRequester()}
            var help by remember {mutableStateOf(SettingsHelpRC103(title,subtitle,"taste",""))}
            // Reserve a readable side panel on TV; compact windows show help above the list.
            val wide=maxWidth>=720.dp
            LaunchedEffect(Unit) {withFrameNanos {};runCatching {first.requestFocus()}}
            Column(Modifier.widthIn(max=1120.dp).fillMaxWidth().heightIn(max=maxHeight)
                .clip(RoundedCornerShape(26.dp)).background(Bg)
                .border(1.dp,PanelBorder,RoundedCornerShape(26.dp)).padding(22.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(18.dp)) {
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                        Text("B R U N I O  /  "+tr("TU EXPERIENCIA","YOUR EXPERIENCE"),color=SettingsAccentRC103,fontSize=10.sp,fontWeight=FontWeight.Bold)
                        Text(title,color=Color.White,fontSize=27.sp,fontWeight=FontWeight.Bold)
                        Text(subtitle,color=Muted,fontSize=13.sp,lineHeight=18.sp)
                    }
                    FocusButton(tr("Listo","Done"),modifier=Modifier.focusRequester(first)) {close()}
                }
                CompositionLocalProvider(LocalSettingsHelpRC103 provides {help=it},
                    androidx.compose.foundation.gestures.LocalBringIntoViewSpec provides SettingsBringRP277) {
                    if(wide) Row(Modifier.weight(1f,fill=false).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(18.dp)) {
                        Column(Modifier.weight(.65f).verticalScroll(rememberScrollState()).padding(vertical=6.dp).focusGroup(),verticalArrangement=Arrangement.spacedBy(16.dp),content=content)
                        Column(Modifier.weight(.35f).verticalScroll(rememberScrollState())) {SettingsHelpPanelRC103(help)}
                    } else Column(Modifier.weight(1f,fill=false).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical=6.dp).focusGroup(),verticalArrangement=Arrangement.spacedBy(16.dp)) {
                        SettingsHelpPanelRC103(help)
                        content()
                    }
                }
            }
        }
    }
}
