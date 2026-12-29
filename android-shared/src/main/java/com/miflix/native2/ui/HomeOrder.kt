package com.miflix.native2.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.miflix.native2.data.TvHomeCatalogRP262

internal data class HomeSection(val key:String,val content:@Composable ()->Unit)
private val legacyHomeRows=listOf(
    "continue" to "Continue Watching",
    "local_lists" to "My local lists",
    "explore-shortcuts" to "Explore",
    "mood-selector" to "Mood selector",
    "discovery-picks" to "Mood picks",
    "live_favorites" to "Favorite Live Channels",
    "streaming" to "Streaming",
    "genres_home" to "Browse by genre",
    "comfort_comedies" to "Comfort comedies",
    "novelas" to "Telenovelas",
    "for_you" to "For you",
    "because_you_watched" to "Because you watched",
    "ranked_movies" to "Top 10 Movies",
    "oscar_picks" to "Oscar picks",
    "emmy_picks" to "Emmy picks",
    "rewatch_favorites" to "Make me forget",
    "romance_picks" to "Romance",
    "korean_picks" to "K-dramas",
    "classic_picks" to "Classics",
    "franchises_home" to "Franchises",
    "seasonal" to "Seasonal picks",
    "movies" to "Popular Movies",
    "series" to "Popular Series",
    "top" to "Top Rated",
    "now_playing" to "Now playing",
    "best_series" to "Top Series",
    "action" to "Action",
    "scifi" to "Science fiction",
    "comedy" to "Comedy",
    "thrillers" to "Thrillers",
    "horror_movies" to "Horror",
    "christmas_movies" to "Christmas Movies",
    "coming_soon_home" to "Coming Soon",
    "simple-actions" to "Simple Home actions",
    "discovery-retry" to "Discovery retry"
)
internal val HomeRows=if(com.miflix.native2.BuildConfig.APPLICATION_ID.startsWith("com.brunio.mobile")) {
    legacyHomeRows
} else {
    val names=legacyHomeRows.toMap()
    TvHomeCatalogRP262.order(names.keys.toList()).map {key ->
        key to (names[key] ?: TvHomeCatalogRP262.byKey.getValue(key).en)
    }
}

@Composable
internal fun HomeOrderDialog(state:AppState,close:()->Unit) {
    val labels=localizedHomeRowsRP264().toMap()
    val default=HomeRows.map {it.first}
    var order by remember {mutableStateOf(com.miflix.native2.data.DailyRotationPolicyRP188.homeOrder(state.homeRowOrder+default).filter {it in default})}
    PlayerSideSheet(tr("Orden de Inicio","Home row order"),close) {
        item {CinemaBanner(tr("BRUNIO · PERSONALIZA EL INICIO","BRUNIO · HOME STUDIO"),tr("Tu inicio, a tu manera","Your Home, your way"),tr("Pon primero lo que más disfrutas.","Put what you love first."))}
        item {Text(tr("Ordena el inicio del perfil. Se sincroniza al guardar, sin consultas periódicas.","Order this profile’s Home. Changes sync on save without polling."),color=Muted)}
        item {FocusButton(tr("Restablecer orden","Reset order")) {order=default;state.saveHomeRowOrder(emptyList())}}
        items(order,key={it}) {key ->
            val index=order.indexOf(key)
            Row(Modifier.fillMaxWidth().background(Panel,RoundedCornerShape(16.dp)).padding(10.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                Text("${index+1}. "+(labels[key] ?: key),color=Color.White,modifier=Modifier.weight(1f).padding(top=12.dp))
                if(key=="continue") Text(tr("Siempre primero","Always first"),color=Muted,modifier=Modifier.padding(top=12.dp))
                fun move(delta:Int) {val target=index+delta;if(index>0 && target in 1..order.lastIndex) {val copy=order.toMutableList();java.util.Collections.swap(copy,index,target);order=copy;state.saveHomeRowOrder(order)}}
                if(index>1) FocusButton("↑",horizontalPadding=14.dp) {move(-1)}
                if(index>0 && index<order.lastIndex) FocusButton("↓",horizontalPadding=14.dp) {move(1)}
                if(key!="continue") FocusButton(if(key in state.hiddenHomeRows) tr("Mostrar","Show") else tr("Ocultar","Hide"),horizontalPadding=14.dp) {state.setHomeRowVisible(key,key in state.hiddenHomeRows)}
            }
        }
    }
}
