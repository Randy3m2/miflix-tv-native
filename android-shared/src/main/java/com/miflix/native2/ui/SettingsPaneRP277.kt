@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.ui.ExperimentalComposeUiApi::class)
package com.miflix.native2.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text

/**
 * A fixed category rail and independent, single scrolling form.
 * The rail always stays put while the focused setting is brought into view.
 * Up/down on the rail is explicit; right enters the form, left returns to the selected category.
 */
@Composable
internal fun SettingsPaneRP277(
    category:String, categories:List<SettingsCategory>, onCategory:(String)->Unit,
    helpTitle:String,helpDescription:String,helpValue:String,
    content:@Composable SettingsItemsRP138.()->Unit
) {
    val railFocus=remember(categories) {categories.associate {it.id to FocusRequester()}}
    val contentFocus=remember {FocusRequester()}
    val currentRail=railFocus[category] ?: railFocus.values.first()
    CompositionLocalProvider(LocalSettingsViewportRP129 provides null,LocalBringIntoViewSpec provides SettingsBringRP277) {
        Row(Modifier.fillMaxSize().padding(horizontal=28.dp,vertical=8.dp),horizontalArrangement=Arrangement.spacedBy(20.dp)) {
            Column(Modifier.width(170.dp).fillMaxHeight().padding(end=4.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text(tr("Ajustes","Settings"),color=Color.White,fontSize=27.sp,lineHeight=32.sp,fontWeight=FontWeight.Bold,
                    modifier=Modifier.padding(start=8.dp,bottom=4.dp))
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).focusGroup(),
                    verticalArrangement=Arrangement.spacedBy(5.dp)) {
                    categories.forEachIndexed {index,tab ->
                        val label=if(tab.id=="sources") tr("Complementos","Add-ons") else tr(tab.spanish,tab.english)
                        var focused by remember(tab.id) {mutableStateOf(false)}
                        val active=actionFocusVisibleRP64(focused)
                        val selected=tab.id==category
                        val activate={onCategory(tab.id)}
                        Row(Modifier.fillMaxWidth().height(39.dp).testTag("settings-category-${tab.id}")
                            .focusRequester(railFocus.getValue(tab.id))
                            .focusProperties {
                                if(index>0) up=railFocus.getValue(categories[index-1].id)
                                if(index<categories.lastIndex) down=railFocus.getValue(categories[index+1].id)
                                else down=FocusRequester.Cancel
                                left=FocusRequester.Cancel
                                right=contentFocus
                            }
                            .onFocusChanged {focused=it.isFocused;if(it.isFocused && !selected) activate()}
                            .semantics {this.selected=selected}
                            .tvClick(activate).clickable(role=Role.Tab,onClick=activate)
                            .background(TvActionStyleRP277.fill(active,selected),TvActionStyleRP277.shape)
                            .padding(horizontal=12.dp),verticalAlignment=Alignment.CenterVertically) {
                            Text(label,color=TvActionStyleRP277.ink(active),maxLines=1,overflow=TextOverflow.Ellipsis,
                                fontSize=14.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.weight(1f))
                            if(selected) Text("›",color=TvActionStyleRP277.ink(active),fontSize=18.sp)
                        }
                    }
                }
            }
            Column(Modifier.weight(1f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                // Fixed geometry: changes in the selected item's help never resize the scroll viewport.
                Column(Modifier.fillMaxWidth().height(76.dp).background(Color(0xFF141518),RoundedCornerShape(14.dp))
                    .border(1.dp,Color(0xFF303136),RoundedCornerShape(14.dp)).padding(horizontal=14.dp,vertical=9.dp),
                    verticalArrangement=Arrangement.spacedBy(3.dp)) {
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                        Text(helpTitle,color=Color.White,fontSize=16.sp,fontWeight=FontWeight.SemiBold,
                            maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.weight(1f))
                        if(helpValue.isNotBlank()) Text(helpValue,color=Color(0xFFC8C9CF),fontSize=12.sp,maxLines=1,overflow=TextOverflow.Ellipsis,
                            modifier=Modifier.widthIn(max=190.dp))
                    }
                    Text(helpDescription,color=Muted,fontSize=12.sp,lineHeight=15.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
                }
                // A fresh scroll state per category, not an asynchronous scrollTo racing native focus.
                key(category) {
                    val scroll=rememberScrollState()
                    SettingsScrollColumnRP138(Modifier.weight(1f).fillMaxWidth().testTag("settings-form")
                        .focusRequester(contentFocus)
                        .focusProperties {
                            onExit = {
                                when(requestedFocusDirection) {
                                    FocusDirection.Left -> currentRail.requestFocus()
                                    FocusDirection.Down,FocusDirection.Right -> cancelFocusChange()
                                    else -> Unit
                                }
                            }
                        }.focusGroup(),
                        scroll,content)
                }
            }
        }
    }
}
