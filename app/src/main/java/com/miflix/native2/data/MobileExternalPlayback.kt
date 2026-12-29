package com.miflix.native2.data

import com.miflix.native2.model.EpisodeSummary
import com.miflix.native2.model.MediaSummary
import com.miflix.native2.model.StreamChoice
import java.net.URI

/** Only export standalone HTTP(S) playback URLs, never private headers or native credentials. */
internal object MobileExternalPlayback {
    data class Target(val season:Int=0,val episode:Int=0,val title:String="",val overview:String="") {
        val episodeLabel:String get()=if(episode>0) "S${season}E${episode}" else ""
    }

    fun target(item:MediaSummary,ep:EpisodeSummary?):Target =
        if(item.type!="series") Target()
        else if(ep==null) Target(1,1)
        else Target(ep.season,ep.episode,ep.title,ep.overview)

    fun exportable(stream:StreamChoice):Boolean {
        if(stream.nativeSource!=null || stream.requestHeaders.isNotEmpty()) return false
        return runCatching {
            val uri=URI(stream.url)
            if(uri.scheme?.lowercase() !in setOf("http","https") || uri.host.isNullOrBlank() || uri.userInfo!=null) return false
            // Never send an explicit account API key, password or bearer credential.
            val privateNames=setOf("apikey","api_key","access_token","refresh_token","authorization","password","auth")
            uri.rawQuery.orEmpty().split('&').none {part->
                java.net.URLDecoder.decode(part.substringBefore('='),"UTF-8").lowercase() in privateNames
            }
        }.getOrDefault(false)
    }

    fun caption(item:MediaSummary,target:Target,url:String,linkLabel:String):String =
        listOf(
            listOf(item.title,item.year.takeIf {it.isNotBlank()}?.let {"($it)"}.orEmpty()).filter {it.isNotBlank()}.joinToString(" "),
            listOf(target.episodeLabel,target.title).filter {it.isNotBlank()}.joinToString(" · "),
            target.overview.ifBlank {item.overview}.trim(),
            "$linkLabel:\n$url"
        ).filter {it.isNotBlank()}.joinToString("\n\n")
}
