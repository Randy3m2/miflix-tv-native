package com.miflix.native2.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage

/** RP192: fixed-size artwork with no per-card infinite shimmer animation.
 * Hundreds of animated placeholders previously competed with scroll and focus frames.
 * Coil handles image memory/disk caching; the fixed container prevents layout shifts.
 */
@Composable
internal fun LoadingArtworkRP58(
    model: Any?, contentDescription: String?, modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    // Read only while drawing: an arriving image repaints this card and never recomposes it.
    val waiting = remember(model) { mutableStateOf(true) }
    Box(modifier.drawBehind { if (waiting.value) drawRect(Color(0xFF252528)) }) {
        AsyncImage(
            model = model,
            contentDescription = contentDescription,
            modifier = Modifier.matchParentSize(),
            contentScale = contentScale,
            onLoading = { waiting.value = true },
            onSuccess = { waiting.value = false },
            onError = { waiting.value = true }
        )
    }
}
