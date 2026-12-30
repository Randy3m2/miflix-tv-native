package com.miflix.native2.data

import android.content.Context
import com.miflix.native2.model.StreamChoice

/** Device-specific; never synced between a phone and a television. */
internal enum class VideoCompatibilityRP302 {
    AUTO, SAFE, ALL;
    companion object {
        private const val STORE="brunio_video_compatibility"
        fun read(context:Context):VideoCompatibilityRP302=runCatching {
            valueOf(context.getSharedPreferences(STORE,Context.MODE_PRIVATE).getString("mode","AUTO") ?: "AUTO")
        }.getOrDefault(AUTO)
        fun save(context:Context,mode:VideoCompatibilityRP302) {
            context.getSharedPreferences(STORE,Context.MODE_PRIVATE).edit().putString("mode",mode.name).apply()
        }
    }
}
internal object VideoFormatRP302 {
    private val dolby=Regex("""(?i)(?<![a-z0-9])(?:dolby[ ._-]*vision|dovi|dv|dvhe|dvh1|dvav|dva1)(?![a-z0-9])""")
    private val dv5=Regex("""(?i)(?:dvhe|dvh1)[ ._-]0?5(?:[ ._-]|$)|(?<![a-z0-9])(?:dv|dovi|dolby[ ._-]*vision)[ ._-]*(?:p|profile[ ._-]*)0?5(?![0-9])""")
    private val hdr10=Regex("""(?i)(?<![a-z0-9])hdr[ ._-]*10(?:[+]|plus)?(?![a-z0-9])""")
    private val hlg=Regex("""(?i)(?<![a-z0-9])hlg(?![a-z0-9])""")
    private val hdr=Regex("""(?i)(?<![a-z0-9])hdr(?![a-z0-9])""")
    fun label(row:StreamChoice)=listOf(row.name,row.title,row.filename).joinToString(" ")
    fun hasDolby(text:String)=dolby.containsMatchIn(text)
    fun hasHdr(text:String)=hasDolby(text)||hdr10.containsMatchIn(text)||hlg.containsMatchIn(text)||hdr.containsMatchIn(text)
    /** A dual-labelled source can have a usable base layer; profile 5 never qualifies. */
    fun hasCompatibleBase(text:String,types:Set<Int>?):Boolean =
        !dv5.containsMatchIn(text) && ((hdr10.containsMatchIn(text) && (types==null || 2 in types || 4 in types)) ||
            (hlg.containsMatchIn(text) && (types==null || 3 in types)))
    fun incompatibleDolby(text:String,types:Set<Int>?,decoderHeight:Int?,hevcHeight:Int?):Boolean {
        if(!hasDolby(text)) return false
        val direct=(types==null || 1 in types) && decoderHeight!=0
        val base=hasCompatibleBase(text,types) && hevcHeight!=0
        return !direct && !base
    }
}
