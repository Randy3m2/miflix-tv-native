package com.miflix.native2.data

import com.miflix.native2.model.MediaSummary
import java.util.Locale

/** A video from the person's own TorBox library. It has no catalog page, so nothing about it is shared or recorded as watched. */
internal object TorBoxFilesRP298 {
    const val TYPE="file"
    private val episode=Regex("(?i)(?<![a-z0-9])s(\\d{1,2})[ ._-]*e(\\d{1,3})(?!\\d)|(?<![a-z0-9])(\\d{1,2})x(\\d{2,3})(?!\\d)")
    private val year=Regex("(?<!\\d)(19\\d{2}|20\\d{2})(?!\\d)")
    private val release=Regex("(?i)(?<![a-z0-9])(2160p|1440p|1080p|720p|576p|480p|4k|uhd|bluray|blu-ray|bdrip|brrip|web-?dl|webrip|hdtv|dvdrip|remux|x26[45]|h\\.?26[45]|hevc|multi|dual)(?![a-z0-9])")

    fun personal(item:MediaSummary)=item.type==TYPE

    /** "Dune.Part.Two.2024.2160p.mkv" reads as "Dune Part Two (2024)". Falls back to the whole name. */
    fun title(file:String):String {
        val name=file.replace(Regex("\\.[A-Za-z0-9]{2,4}$"),"").replace(Regex("^\\[[^]]*]\\s*"),"")
        val chapter=episode.find(name)
        val made=year.findAll(name).lastOrNull {it.range.first>0 && (chapter==null || it.range.first<chapter.range.first)}
        val end=listOfNotNull(chapter?.range?.first,made?.range?.first,release.find(name)?.range?.first?.takeIf {it>0}).minOrNull() ?: name.length
        val words=name.take(end).replace('.',' ').replace('_',' ').replace(Regex("\\s+")," ").trim(' ','-','(','[')
        if(words.isBlank()) return file
        val number=chapter?.let {m->val s=m.groupValues[1].ifBlank {m.groupValues[3]};val e=m.groupValues[2].ifBlank {m.groupValues[4]};" · T${s.toInt()} E${e.toInt()}"}
        return words+(number ?: made?.let {" (${it.value})"}.orEmpty())
    }

    fun detail(file:String,size:Long):String {
        val found=Regex("(?i)(?<![a-z0-9])(2160|1080|720|480)p|(?<![a-z0-9])4k(?![a-z0-9])").find(file)?.value?.lowercase()
        val quality=when(found) {null->"";"2160p","4k"->"4K";else->found}
        val weight=when {size>=1_000_000_000->String.format(Locale.US,"%.1f GB",size/1e9);size>0->String.format(Locale.US,"%.0f MB",size/1e6);else->""}
        return listOf(quality,weight).filter {it.isNotBlank()}.joinToString(" · ")
    }

    fun item(file:MobileTorBoxAccount.CloudFile)=MediaSummary("${file.kind}:${file.parentId}:${file.fileId}".hashCode(),TYPE,title(file.name),"",null,null,0.0,"")
}

/** Old installs, saved links and party guests still know the source by its first name; people only see the current one. */
internal fun sourceLabelRP298(name:String)=if(name.trim()=="BruniO Native" || name.startsWith("BruniO Native ·")) "BruniO + TorBox" else name
