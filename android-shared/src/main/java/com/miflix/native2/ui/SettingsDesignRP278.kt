@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.miflix.native2.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text

/** Non-interactive settings status, in the same visual language as Catalog Layout. */
@Composable
internal fun SettingsInfoRP278(title:String,description:String,icon:String) {
    val shape=TvActionStyleRP277.cardShape
    Row(Modifier.fillMaxWidth().background(Color(0xFF1C1D21),shape)
        .border(1.dp,Color(0xFF35373E),shape).padding(14.dp),
        horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.CenterVertically) {
        SettingsIconRC103(icon)
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)) {
            Text(title,color=Color.White,fontSize=16.sp,lineHeight=21.sp,fontWeight=FontWeight.SemiBold)
            Text(description,color=Muted,fontSize=13.sp,lineHeight=18.sp)
        }
    }
}

/** Mutually-exclusive options use equal-width cards instead of uneven legacy pills. */
@Composable
internal fun <T> SettingsChoiceGridRP278(options:List<Pair<T,String>>,selected:T,description:String,icon:String,
    columns:Int=3,onSelect:(T)->Unit) {
    FlowRow(Modifier.fillMaxWidth(),maxItemsInEachRow=columns,
        horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        options.forEach {(value,label) ->
            key(value) {
                var focused by remember {mutableStateOf(false)}
                val active=actionFocusVisibleRP64(focused)
                val chosen=value==selected
                val shape=TvActionStyleRP277.cardShape
                Row(Modifier.weight(1f).heightIn(min=52.dp)
                    .onFocusChanged {focused=it.isFocused}
                    .settingsHelpRC103(label,description,icon,if(chosen) tr("Seleccionado","Selected") else tr("Elegir","Select"))
                    .tvClick {onSelect(value)}.selectable(selected=chosen,role=Role.RadioButton,onClick={onSelect(value)})
                    .background(TvActionStyleRP277.fill(active,chosen),shape)
                    .border(1.dp,TvActionStyleRP277.edge(active,chosen),shape).padding(horizontal=13.dp,vertical=10.dp),
                    horizontalArrangement=Arrangement.spacedBy(7.dp),verticalAlignment=Alignment.CenterVertically) {
                    Text(label,color=TvActionStyleRP277.ink(active),fontSize=14.sp,lineHeight=18.sp,
                        fontWeight=FontWeight.SemiBold,modifier=Modifier.weight(1f))
                    if(chosen) Text("✓",color=TvActionStyleRP277.ink(active),fontSize=15.sp,fontWeight=FontWeight.Bold)
                }
            }
        }
    }
}
