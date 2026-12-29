package com.miflix.native2.data

import android.content.Context
import android.util.AtomicFile
import com.google.gson.Gson
import com.miflix.native2.model.MediaSummary
import java.io.File
import java.security.MessageDigest

/** Bounded, profile/language scoped catalog snapshots. No account credentials or stream URLs. */
internal object HomeCatalogCacheRP290 {
    data class Snapshot(val savedAt:Long,val rows:List<List<MediaSummary>>)
    private const val MAX_AGE=7L*24*60*60*1000
    private val gson=Gson()
    private fun dir(context:Context)=File(context.cacheDir,"home-rp290")
    private fun file(context:Context,key:String):File {
        val hash=MessageDigest.getInstance("SHA-256").digest(key.toByteArray()).joinToString("") {"%02x".format(it.toInt() and 255)}
        return File(dir(context),hash+".json")
    }
    @Synchronized fun read(context:Context,key:String,expectedRows:Int=4):List<List<MediaSummary>>?=runCatching {
        val f=file(context,key)
        if(f.length() !in 1L..512_000L) return null
        val data=gson.fromJson(AtomicFile(f).readFully().decodeToString(),Snapshot::class.java)
        if(System.currentTimeMillis()-data.savedAt !in 0L..MAX_AGE || data.rows.size!=expectedRows) return null
        data.rows.map {rows->rows.filter {it.id>0 && it.type in listOf("movie","series") && it.title.isNotBlank()}.take(20)}
            .takeIf {it.any {row->row.isNotEmpty()}}
    }.getOrNull()
    @Synchronized fun write(context:Context,key:String,rows:List<List<MediaSummary>>,expectedRows:Int=4) {
        if(rows.size!=expectedRows || rows.any {it.isEmpty()}) return
        runCatching {
            val folder=dir(context).apply {mkdirs()}
            val bytes=gson.toJson(Snapshot(System.currentTimeMillis(),rows.map {it.take(20)})).toByteArray()
            if(bytes.size>512_000) return
            val file=AtomicFile(file(context,key))
            val out=file.startWrite()
            try {out.write(bytes);file.finishWrite(out)} catch(e:Exception) {file.failWrite(out);throw e}
            folder.listFiles()?.filter {it.extension=="json"}?.sortedByDescending {it.lastModified()}?.drop(8)?.forEach {it.delete()}
        }
    }
    @Synchronized fun clear(context:Context) {dir(context).deleteRecursively()}
}
