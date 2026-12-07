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
    onHold:(()->Unit)?=null,onClick:()->Unit
) {
    var focused by remember {mutableStateOf(false)}
    val fill by animateColorAsState(if(focused) Color(0xFFE9E0F8) else Color(0x88211A32),
        tween(130),label="details-action-fill")
    val ink=if(focused) Color(0xFF211731) else Color(0xFFF3EDF9)
    val shape=RoundedCornerShape(12.dp)
    Row(modifier.fillMaxWidth().height(42.dp)
        .onFocusChanged {
            if(focused!=it.isFocused) {focused=it.isFocused;onFocus(focused)}
        }
        .then(if(onHold==null) Modifier.tvClick(onClick) else Modifier.tvPlaybackClick(onClick,onHold))
        .clickable(onClick=onClick).clip(shape).background(fill)
        .border(1.dp,if(focused) Color(0xFFF8F2FF) else Color(0x226D528C),shape)
        .padding(horizontal=13.dp),verticalAlignment=Alignment.CenterVertically,
        horizontalArrangement=Arrangement.spacedBy(11.dp)) {
        DetailIconRP68(icon,ink)
        Text(label,color=ink,fontSize=15.sp,fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis)
    }
}
