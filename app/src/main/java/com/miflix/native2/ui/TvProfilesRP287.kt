package com.miflix.native2.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.miflix.native2.model.MediaSummary
import com.miflix.native2.model.Profile

/** Who is watching: everyone in one row over the artwork. Down from a profile reaches its Editar button. */
@Composable
internal fun TvProfilePickerRP287(profiles:List<Profile>,picking:Boolean,art:MediaSummary?,drift:()->Float,first:FocusRequester,onSelect:(Profile)->Unit,onManage:()->Unit,onEdit:(Profile)->Unit) {
    var chosen by remember {mutableStateOf(profiles.firstOrNull()?.id)}
    BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xFF050505)).clipToBounds()) {
        Crossfade(art?.backdrop,animationSpec=tween(1100),label="tvProfileArt") {url->
            if(url!=null) AsyncImage(url,null,Modifier.fillMaxSize().graphicsLayer {scaleX=1.065f;scaleY=1.065f;translationX=(drift()-.5f)*size.width*.035f},contentScale=ContentScale.Crop)
        }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Black.copy(alpha=.62f),.45f to Color.Black.copy(alpha=.5f),1f to Color.Black.copy(alpha=.9f))))
        val room=(maxWidth-TvLookRP286.margin*2)/(profiles.size+1).coerceAtLeast(1)-26.dp
        val face=room.coerceIn(92.dp,128.dp)
        Column(Modifier.fillMaxSize(),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(34.dp,Alignment.CenterVertically)) {
            TvTitleRP287(if(picking) tr("Preparando tu perfil…","Preparing your profile…") else tr("¿Quién va a ver?","Who's watching?"),size=38)
            LazyRow(contentPadding=PaddingValues(horizontal=TvLookRP286.margin,vertical=8.dp),horizontalArrangement=Arrangement.spacedBy(26.dp)) {
                items(profiles,key={it.id}) {profile->
                    var focused by remember {mutableStateOf(false)}
                    Column(Modifier.width(face),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(12.dp)) {
                        Box((if(profile.id==profiles.firstOrNull()?.id) Modifier.focusRequester(first) else Modifier).size(face).onFocusChanged {focused=it.isFocused;if(it.isFocused) chosen=profile.id}
                            .outlineRP286(focused,face/2).remoteRP286(null) {if(!picking) onSelect(profile)}) {
                            ProfileAvatar(profile,Modifier.fillMaxSize(),cornerRadius=face/2)
                        }
                        Text(profile.name,color=Color.White.copy(alpha=if(focused) 1f else .72f),fontSize=17.sp,lineHeight=22.sp,fontWeight=if(focused) FontWeight.SemiBold else FontWeight.Medium,letterSpacing=(-.015).em,textAlign=TextAlign.Center,maxLines=1,overflow=TextOverflow.Ellipsis)
                        // The room is always kept, so faces do not move when the button appears.
                        Box(Modifier.height(36.dp)) {if(chosen==profile.id) TvTextTabRP287(tr("Editar","Edit"),false,icon="edit",description=tr("Editar perfil","Edit profile")) {onEdit(profile)}}
                    }
                }
                item {
                    var focused by remember {mutableStateOf(false)}
                    Column(Modifier.width(face),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.size(face).onFocusChanged {focused=it.isFocused;if(it.isFocused) chosen=null}.outlineRP286(focused,face/2).remoteRP286(tr("Agregar perfil","Add profile"),onManage)
                            .background(TvLookRP286.glass,CircleShape),contentAlignment=Alignment.Center) {MobileGlyphRP274("plus",size=34.dp)}
                        Text(tr("Agregar","Add"),color=Color.White.copy(alpha=if(focused) 1f else .72f),fontSize=17.sp,lineHeight=22.sp,fontWeight=FontWeight.Medium,maxLines=1)
                    }
                }
            }
        }
        if(art!=null) Text(tr("Tendencia","Trending")+"  ·  "+art.title,Modifier.align(Alignment.BottomEnd).padding(end=TvLookRP286.margin,bottom=28.dp),color=TvSkinRP287.muted,fontSize=14.sp,lineHeight=18.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
    }
}
