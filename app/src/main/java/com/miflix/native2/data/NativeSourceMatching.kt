package com.miflix.native2.data

import java.text.Normalizer
import java.util.Locale

/** Conservative release-identity checks; no fuzzy title matching or first-video fallback. */
internal object NativeSourceMatching {
    private val marks=Regex("\\p{M}+")
    private val separators=Regex("[^\\p{L}\\d]+")
    private val space=Regex("\\s+")
    private val leadingGroups=Regex("^\\s*(?:\\[[^]]+]\\s*)+")
    private val videoExtension=Regex("(?i)\\.(mkv|mp4|m4v|avi|mov|ts|m2ts|webm)$")
    private val yearStart=Regex("^(18\\d{2}|19\\d{2}|20\\d{2})(?: |$)")
    private val episodeStart=Regex("^(?:s(?:eason)? ?|temporada )(\\d{1,2}) ?(?:e(?:p(?:isode)?)? ?|episodio )(\\d{1,3})(?= |e\\d|$)|^(\\d{1,2})x(\\d{1,3})(?= |$)")
    private val seasonStart=Regex("^(?:s(?:eason)? ?|temporada )(\\d{1,2})(?= |s\\d|$)")
    private val episodeRange=Regex("^(?: ?(?:e|ep|episode|episodio) ?| )(\\d{1,3})(?= |e\\d|$)")
    private val seasonRange=Regex("^ ?(?:s(?:eason)? ?|temporada )(\\d{1,2})(?= |$)")
    private val anotherEpisode=Regex("(?:^| )(?:s\\d{1,2} ?e\\d{1,3}|\\d{1,2}x\\d{1,3}|e\\d{1,3})(?= |$)")
    private val pack=Regex("^(?:complete(?: series| seasons)?|all seasons|full series|serie completa|temporadas completas)(?: |$)")
    private val technical=Regex("^(?:4320p|2160p|1440p|1080p|720p|576p|480p|360p|8k|4k|uhd|hd|sd|web(?: dl| rip)?|webdl|webrip|bluray|blu ray|bdrip|brrip|remux|hdtv|hdrip|dvdrip|dvd|x26[45]|h ?26[45]|hevc|avc|av1|hdr(?:10)?|dv|dolby vision|proper|repack|remastered|extended|unrated|theatrical|directors cut|criterion|imax|multi|dual audio|latino|latam|spanish|castellano|english|eng|spa|esp|es|ddp|aac|atmos|amzn|nf|hmax|dsnp|atvp)(?: |$)")
    private val edition=Regex("^(?:extended(?: cut| edition)?|directors cut|theatrical(?: cut)?|unrated(?: cut| edition)?|remastered|special edition|final cut|ultimate edition)(?: |$)")
    private val extras=Regex("(?:^| )(?:sample|samples|trailer|trailers|featurette|featurettes|extras|bonus(?: features)?|deleted scenes|behind the scenes)(?: |$)")

    fun normalize(value:String)=Normalizer.normalize(value,Normalizer.Form.NFD).replace(marks,"")
        .lowercase(Locale.ROOT).replace("&"," and ").replace(separators," ").trim().replace(space," ")
    /** "Film: Story Part 1: Story" is released as "Film Story Part 1". Only a subtitle already present earlier is dropped. */
    fun withoutRepeatedSubtitle(title:String):String? {
        val cut=title.lastIndexOf(':')
        if(cut<=0) return null
        val head=normalize(title.substring(0,cut));val tail=normalize(title.substring(cut+1))
        return head.takeIf {tail.isNotBlank() && " $head ".contains(" $tail ")}
    }
    private fun basename(value:String)=value.substringAfterLast('/').substringAfterLast('\\')
    private fun variants(value:String):List<String> {
        val raw=basename(value).replace(videoExtension,"")
        return listOf(normalize(raw),normalize(raw.replace(leadingGroups,""))).distinct()
    }
    private fun tails(value:String,titles:List<String>):List<String> =
        variants(value).flatMap { clean -> titles.mapNotNull { title ->
            if(clean==title) "" else if(clean.startsWith("$title ")) clean.substring(title.length+1) else null
        } }.distinct()
    private fun takeYear(tail:String):Pair<Int?,String> {
        val match=yearStart.find(tail) ?: return null to tail
        return match.groupValues[1].toInt() to tail.substring(match.range.last+1).trim()
    }
    private fun skipEdition(tail:String):String {
        val marker=edition.find(tail) ?: return tail
        return tail.substring(marker.range.last+1).trim()
    }
    private data class Episode(val season:Int,val number:Int,val rest:String)
    private fun episode(tail:String):Episode? {
        val match=episodeStart.find(tail) ?: return null
        val s=match.groupValues[1].ifBlank {match.groupValues[3]}.toInt()
        val e=match.groupValues[2].ifBlank {match.groupValues[4]}.toInt()
        return Episode(s,e,tail.substring(match.range.last+1))
    }
    private fun singleEpisode(row:Episode,season:Int,number:Int):Boolean =
        row.season==season && row.number==number && !episodeRange.containsMatchIn(row.rest) &&
            !anotherEpisode.containsMatchIn(row.rest) &&
            row.rest.trim().split(' ').let { words ->
                words.indices.none {index -> NativeSourceMatching.episode(words.drop(index).joinToString(" "))!=null}
            }

    /** Compatibility helper with exact title boundaries instead of permissive prefix matching. */
    fun titleMatches(release:String,titles:List<String>):Boolean =
        tails(release,titles.map(::normalize).filter {it.isNotBlank()}).any { tail ->
            tail.isBlank() || yearStart.containsMatchIn(tail) || episode(tail)!=null ||
                seasonStart.containsMatchIn(tail) || pack.containsMatchIn(tail) || technical.containsMatchIn(tail)
        }

    fun episodeMatches(name:String,season:Int,episode:Int):Boolean =
        variants(name).any { clean ->
            val words=clean.split(' ')
            val row=words.indices.asSequence().mapNotNull {index ->
                NativeSourceMatching.episode(words.drop(index).joinToString(" "))
            }.firstOrNull()
            row!=null && singleEpisode(row,season,episode)
        }

    /** APIs may prepend or omit a root directory, but never accept a different same-named folder. */
    fun sameFilePath(first:String,second:String):Boolean {
        fun path(value:String)=value.replace('\\','/').trim('/')
        val a=path(first);val b=path(second)
        return a.isNotBlank() && b.isNotBlank() && (a==b || a.endsWith("/$b") || b.endsWith("/$a"))
    }

    fun video(name:String):Boolean {
        val base=basename(name)
        return videoExtension.containsMatchIn(base) &&
            !Regex("(?i)(^|[ ._\\-])(sample|trailer|featurette)([ ._\\-]|$)").containsMatchIn(base)
    }

    /** The index release and the actual cached file must independently agree with the selected title. */
    class Identity(titles:List<String>,private val type:String,year:String,private val season:Int,private val episode:Int) {
        private val names=(titles+titles.mapNotNull(::withoutRepeatedSubtitle)).map(::normalize).filter { it.isNotBlank() }.distinct().sortedByDescending {it.length}
        private val expectedYear=year.take(4).toIntOrNull()
        private val series=type=="series"

        private fun seriesTail(tail:String):String? {
            val (actual,rest)=takeYear(tail)
            if(actual!=null && expectedYear!=null && actual!=expectedYear) return null
            return rest
        }

        private fun movieTail(tail:String,requireYear:Boolean):Boolean {
            // Never infer movie identity from a title prefix or a single arbitrary video file.
            val (actual,rest)=takeYear(skipEdition(tail))
            if(actual!=null && (expectedYear==null || actual!=expectedYear)) return false
            if(requireYear && (expectedYear==null || actual!=expectedYear)) return false
            val suffix=skipEdition(rest)
            // A second year or a sequel subtitle is not technical metadata.
            return (suffix.isBlank() || technical.containsMatchIn(suffix)) &&
                !anotherEpisode.containsMatchIn(suffix) && NativeSourceMatching.episode(suffix)==null && !seasonStart.containsMatchIn(suffix)
        }

        private fun seriesRelease(tail:String):Boolean {
            val rest=seriesTail(tail) ?: return false
            val row=NativeSourceMatching.episode(rest)
            if(row!=null) {
                if(row.season!=season) return false
                val end=episodeRange.find(row.rest)?.groupValues?.get(1)?.toIntOrNull()
                return if(end!=null) episode in row.number..end else row.number==episode
            }
            val marker=seasonStart.find(rest)
            if(marker!=null) {
                val first=marker.groupValues[1].toInt()
                val following=rest.substring(marker.range.last+1)
                val last=seasonRange.find(following)?.groupValues?.get(1)?.toIntOrNull() ?: first
                return season in first..last
            }
            val complete=pack.find(rest) ?: return false
            val ending=rest.substring(complete.range.last+1).trim()
            return ending.isBlank() || technical.containsMatchIn(ending)
        }

        fun releaseMatches(release:String):Boolean =
            tails(release,names).any { !extras.containsMatchIn(it) &&
                (if(series) seriesRelease(it) else type=="movie" && movieTail(it,true)) }

        fun fileMatches(name:String):Boolean {
            if(!video(name)) return false
            val directories=name.replace('\\','/').split('/').dropLast(1).filter {it.isNotBlank()}
            if(directories.any {folder -> extras.containsMatchIn(normalize(folder)) && tails(folder,names).isEmpty()}) return false
            // A named file cannot override a contradictory catalog year/season in its own named parent.
            if(directories.any {folder ->
                val known=tails(folder,names)
                val marker=seasonStart.find(normalize(folder))
                (series && marker!=null && marker.range.last==normalize(folder).lastIndex && marker.groupValues[1].toInt()!=season) ||
                    (known.isNotEmpty() && known.none {it.isBlank() || if(series) seriesRelease(it) else movieTail(it,false)})
            }) return false
            val fileTails=tails(name,names).filterNot {extras.containsMatchIn(it)}
            if(!series) return type=="movie" && fileTails.any {movieTail(it,false)}
            if(fileTails.any {tail -> seriesTail(tail)?.let {NativeSourceMatching.episode(it)}?.let {singleEpisode(it,season,episode)}==true}) return true
            // Episode-only filenames are allowed in a verified pack, but not under an unrelated title folder.
            val trustedFolders=directories.all {folder ->
                val clean=normalize(folder)
                clean in setOf("video","videos","episodes") ||
                    seasonStart.find(clean)?.let {it.groupValues[1].toInt()==season && it.range.last==clean.lastIndex}==true ||
                    tails(folder,names).any { it.isBlank() || seriesRelease(it) }
            }
            return trustedFolders && variants(name).any {!extras.containsMatchIn(it) && NativeSourceMatching.episode(it)?.let {row -> singleEpisode(row,season,episode)}==true}
        }
    }
}
