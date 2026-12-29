package com.miflix.native2.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.miflix.native2.model.MediaSummary

@Composable internal fun MobileRatingRP164(state:AppState,item:MediaSummary,close:()->Unit) {
    var score by remember(item.cloudId) {mutableIntStateOf(state.ratings[item.cloudId] ?: 5)}
    var saving by remember {mutableStateOf(false)}
    MobilePlayerAskRP279(tr("Puntuar","Rate"),item.title,close) {
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            MobileGlyphRP274("star",filled=true,size=28.dp)
            Text("$score / 10",color=Color.White,fontSize=28.sp,lineHeight=34.sp,fontWeight=FontWeight.SemiBold)
        }
        val wide=LocalConfiguration.current.let {it.screenWidthDp>it.screenHeightDp && it.screenWidthDp>=600 && it.fontScale<=1.25f}
        (1..10).chunked(if(wide) 10 else 5).forEach {row->Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {row.forEach {value->
            val on=score==value
            Box(Modifier.weight(1f).heightIn(min=46.dp).clip(CircleShape).background(if(on) Color.White else MobileLookRP274.glass).clickable(role=Role.Button) {score=value}.semantics {selected=on},contentAlignment=Alignment.Center) {
                Text(value.toString(),color=if(on) MobileLookRP274.dark else Color.White,fontSize=16.sp,fontWeight=FontWeight.SemiBold)
            }
        }}}
        MobileNoteRP276(tr("Se guarda en el mismo perfil de TV y móvil.","Saved to the same TV and mobile profile."))
        MobilePillRP274(if(saving) tr("Guardando…","Saving…") else tr("Guardar puntuación","Save rating"),Modifier.fillMaxWidth(),"check",enabled=!saving) {if(!saving) state.launch {saving=true;try {state.rate(item,score);close()} finally {saving=false}}}
    }
}