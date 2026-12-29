package com.miflix.native2.data

import com.miflix.native2.model.StreamChoice
import java.net.URI

/** Provider identity is based on the configured manifest, never a stream title. */
internal object MandanguitaTracks {
    private val host=URI(BundledAddonsRP12.mandanguita).host
    private val id=AddonPriorityRP2.id(BundledAddonsRP12.mandanguita)
    fun matches(stream:StreamChoice):Boolean = stream.nativeSource==null &&
        (stream.sourceAddonId==id || (stream.sourceAddonId.isBlank() && stream.sourceAddonHost.equals(host,true)))
    fun trusted(stream:StreamChoice):Boolean = LiteEdition.enabled || matches(stream)
    fun rank(stream:StreamChoice,language:String?,label:String?):Int =
        if(trusted(stream)) MandanguitaLanguage.trackRank(language,label) else SpanishAudioRP83.rank(language,label)
    fun language(stream:StreamChoice,raw:String):String =
        if(trusted(stream)) MandanguitaLanguage.canonical(raw) else raw
}
