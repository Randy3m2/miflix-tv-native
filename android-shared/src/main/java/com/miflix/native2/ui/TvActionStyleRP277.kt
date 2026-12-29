package com.miflix.native2.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/** Keep the header and playback surfaces exactly as they were. */
internal val LocalLegacyTvActionRP277=staticCompositionLocalOf {false}

@Composable
internal fun modernTvActionRP277():Boolean =
    !LocalMobileBrunioRP133.current && !LocalPlayerMenuSide.current && !LocalLegacyTvActionRP277.current

internal object TvActionStyleRP277 {
    val focusFill=Color(0xFFF5F5F5)
    val focusInk=Color(0xFF161616)
    val focusMuted=Color(0xFF454545)
    val restingFill=Color.Transparent
    val selectedFill=Color(0xFF373941)
    val restingInk=Color(0xFFF4F4F4)
    val shape=RoundedCornerShape(50)
    val cardShape=RoundedCornerShape(16.dp)

    fun fill(focused:Boolean,selected:Boolean=false):Color =
        if(focused) focusFill else if(selected) selectedFill else restingFill
    fun ink(focused:Boolean,destructive:Boolean=false):Color =
        if(focused) focusInk else if(destructive) Color(0xFFFFB9C3) else restingInk
    fun edge(focused:Boolean,selected:Boolean=false,destructive:Boolean=false):Color =
        if(focused) focusFill else if(destructive) Color(0xFF78404B) else if(selected) Color(0xFF777980) else Color(0xFF383A40)
}
