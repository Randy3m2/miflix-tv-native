package com.miflix.native2.data

import java.net.URI

internal object UpdatePolicy {
    const val MAX_BYTES=400L*1024*1024
    const val UPSTREAM="Randy3m2/miflix-tv-native"
    const val FORK="dioniciogarcia/BruniOTV"
    fun forkEdition(applicationId:String)=applicationId in setOf("com.miflix.native2.fork","com.brunio.mobile.fork","com.brunio.lite.fork")
    fun family(applicationId:String)=when {
        applicationId=="com.brunio.lite" || applicationId=="com.brunio.lite.fork" -> "lite"
        applicationId.startsWith("com.brunio.mobile") -> "mobile"
        else -> "native"
    }
    fun repo(applicationId:String,beta:Boolean)=if(forkEdition(applicationId) || beta || family(applicationId)=="lite") FORK else UPSTREAM
    private fun channelFamily(applicationId:String)=(if(forkEdition(applicationId)) "fork-" else "")+family(applicationId)
    fun channel(applicationId:String,beta:Boolean)=channelFamily(applicationId)+(if(beta) "-beta-latest" else "-latest")
    fun matchesChannel(value:String,applicationId:String,beta:Boolean):Boolean=runCatching {
        val u=URI(value)
        if(!releaseUrl(value)) return@runCatching false
        val prefix="/"+repo(applicationId,beta)+"/releases/download/"
        if(!u.path.startsWith(prefix,ignoreCase=true)) return@runCatching false
        val tag=u.path.substring(prefix.length).substringBefore('/')
        val family=channelFamily(applicationId)
        if(beta) tag.startsWith("$family-beta-") else tag.startsWith("$family-") && !tag.startsWith("$family-beta-")
    }.getOrDefault(false)
    fun metadataApiUrl(value:String):Boolean = runCatching {
        val u=URI(value)
        u.scheme=="https" && u.host.equals("api.github.com",true) && u.userInfo==null && u.port==-1 &&
            u.path.lowercase(java.util.Locale.ROOT) in (listOf(
                "/repos/$UPSTREAM/releases/tags/mobile-latest","/repos/$UPSTREAM/releases/tags/native-latest",
                "/repos/$FORK/releases/tags/native-beta-latest","/repos/$FORK/releases/tags/mobile-beta-latest",
                "/repos/$FORK/releases/tags/lite-beta-latest","/repos/$FORK/releases/tags/lite-latest",
                "/repos/$FORK/releases/tags/fork-native-latest","/repos/$FORK/releases/tags/fork-native-beta-latest",
                "/repos/$FORK/releases/tags/fork-mobile-latest","/repos/$FORK/releases/tags/fork-mobile-beta-latest",
                "/repos/$FORK/releases/tags/fork-lite-latest","/repos/$FORK/releases/tags/fork-lite-beta-latest"
            ).map {it.lowercase(java.util.Locale.ROOT)})
    }.getOrDefault(false)
    fun newer(candidate: String,current: String): Boolean {
        fun parts(value: String)=Regex("^(\\d+)\\.(\\d+)\\.(\\d+)(?:-rc(\\d+))?$").matchEntire(value.trim())
        val a=parts(candidate) ?: return false
        val b=parts(current) ?: return false
        val aa=(1..3).map { a.groupValues[it].toLongOrNull() ?: 0L }
        val bb=(1..3).map { b.groupValues[it].toLongOrNull() ?: 0L }
        for(i in aa.indices) if(aa[i]!=bb[i]) return aa[i]>bb[i]
        val ar=a.groupValues[4].toLongOrNull() ?: Long.MAX_VALUE
        val br=b.groupValues[4].toLongOrNull() ?: Long.MAX_VALUE
        return ar>br
    }
    fun releaseUrl(value: String): Boolean = runCatching {
        val u=URI(value)
        u.scheme=="https" && u.host.equals("github.com",true) && u.userInfo==null && u.port==-1 &&
            listOf(UPSTREAM,FORK).any {u.path.startsWith("/$it/releases/download/",ignoreCase=true)} &&
            !u.path.contains("..")
    }.getOrDefault(false)
    fun downloadHost(value: String): Boolean = runCatching {
        val u=URI(value)
        u.scheme=="https" && u.userInfo==null && u.port==-1 && u.host.lowercase(java.util.Locale.ROOT) in
            setOf("github.com","release-assets.githubusercontent.com","objects.githubusercontent.com")
    }.getOrDefault(false)
}
