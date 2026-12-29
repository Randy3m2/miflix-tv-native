package com.miflix.native2.data

import java.security.MessageDigest

/** Small memory-only cache. Keys never contain raw account credentials. */
internal class MobileTorBoxLinkCache(private val now:()->Long = {System.nanoTime()/1_000_000L}) {
    private data class Entry(val url:String,val created:Long)
    private val entries=LinkedHashMap<String,Entry>(16,.75f,true)
    private var epoch=0L
    @Synchronized fun generation()=epoch
    fun key(token:String,source:NativeSource):String {
        val hash=MessageDigest.getInstance("SHA-256").digest(token.toByteArray(Charsets.UTF_8)).joinToString("") {"%02x".format(it)}
        return "$hash:${source.hash}:${source.fileSize}:${source.fileName}"
    }
    @Synchronized fun get(key:String):String? {
        val entry=entries[key] ?: return null
        val age=now()-entry.created
        if(age<0 || age>=120_000L) {entries.remove(key);return null}
        return entry.url
    }
    @Synchronized fun put(key:String,url:String,generation:Long) {
        if(generation!=epoch) return
        entries[key]=Entry(url,now())
        while(entries.size>12) entries.remove(entries.keys.first())
    }
    @Synchronized fun forget(url:String) {entries.entries.removeAll {it.value.url==url}}
    @Synchronized fun clear() {epoch++;entries.clear()}
}
