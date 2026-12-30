package com.miflix.native2.ui

import com.miflix.native2.data.VideoCompatibilityRP302
internal fun videoCompatibilityLabelRP302(mode:VideoCompatibilityRP302)=when(mode) {
    VideoCompatibilityRP302.AUTO->tr("Automático","Automatic")
    VideoCompatibilityRP302.SAFE->tr("Máxima compatibilidad","Maximum compatibility")
    VideoCompatibilityRP302.ALL->tr("Todos los formatos","All formats")
}
internal fun videoCompatibilityNoteRP302(mode:VideoCompatibilityRP302)=when(mode) {
    VideoCompatibilityRP302.AUTO->tr("Evita Dolby Vision incompatible con esta pantalla.","Avoid Dolby Vision incompatible with this display.")
    VideoCompatibilityRP302.SAFE->tr("Prioriza SDR y códecs compatibles. Evita Dolby Vision incompatible.","Prioritize SDR and compatible codecs. Avoid incompatible Dolby Vision.")
    VideoCompatibilityRP302.ALL->tr("Permite intentar cualquier formato, incluso si el dispositivo no lo declara compatible.","Allow any format, even if the device does not report support.")
}
