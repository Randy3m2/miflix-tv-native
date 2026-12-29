package com.miflix.native2.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text

@Composable
internal fun BruniODetailAction(
    label:String,icon:String,modifier:Modifier=Modifier,onFocus:(Boolean)->Unit={},
    onHold:(()->Unit)?=null,selected:Boolean=false,onClick:()->Unit
) {
    if(TvSkinRP287.on) {
        TvTextTabRP287(label,selected,modifier,detailGlyphRP287[icon]?.takeUnless {selected},onFocus=onFocus,onHold=onHold,onClick=onClick)
        return
    }
    var focused by remember {mutableStateOf(false)}
    val fill by animateColorAsState(if(focused) Color(0xFFF5F5F5) else if(selected) Color(0xFF373941) else Color.Transparent,
        tween(130),label="details-action-fill")
    val ink=if(focused) Color(0xFF161616) else Color(0xFFF4F4F4)
    val shape=RoundedCornerShape(50)
    Row(modifier.widthIn(min=94.dp).height(34.dp)
        .onFocusChanged {
            if(focused!=it.isFocused) {focused=it.isFocused;onFocus(focused)}
        }
        .then(if(onHold==null) Modifier.tvClick(onClick) else Modifier.tvPlaybackClick(onClick,onHold))
        .clickable(onClick=onClick).clip(shape).background(fill)
        .then(if(focused) Modifier.border(1.dp,Color(0xFFF5F5F5),shape) else Modifier)
        .padding(horizontal=13.dp),verticalAlignment=Alignment.CenterVertically,
        horizontalArrangement=Arrangement.spacedBy(7.dp)) {
        DetailIconRP68(icon,ink)
        Text(label,color=ink,fontSize=13.sp,fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis)
    }
}

/** Same actions, drawn with the icon set of the redesign. */
internal val detailGlyphRP287=mapOf("play" to "play","plus" to "plus","check" to "check","more" to "more","list" to "episodes","queue" to "library","link" to "link",
    "share" to "share","star" to "star","hide" to "close","close" to "close")
