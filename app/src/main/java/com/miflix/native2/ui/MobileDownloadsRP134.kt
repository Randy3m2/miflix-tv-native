package com.miflix.native2.ui

import android.app.DownloadManager
import androidx.compose.runtime.collectAsState
import android.content.Context
import com.miflix.native2.data.LocalStore
import com.miflix.native2.model.*
import org.json.JSONObject

internal data class MobileDownloadEntryRP134(val id:Long,val item:MediaSummary,val season:Int,val episode:Int,val status:Int,val bytes:Long,val total:Long,val uri:String?,val reason:Int)

internal object MobileDownloadsRP134 {
    val revision=kotlinx.coroutines.flow.MutableStateFlow(0L)
    private fun prefs(c:Context)=c.getSharedPreferences("brunio_mobile_downloads_rp134",Context.MODE_PRIVATE)
    fun owner(c:Context):String {val local=LocalStore(c);return "${local.loadSession()?.userId ?: "local"}:${local.profileId() ?: "primary"}"}
    @Synchronized fun enqueue(c:Context,item:MediaSummary,stream:StreamChoice,season:Int=0,episode:Int=0,scope:String=owner(c)):Long {
        val existing=entries(c,scope).firstOrNull {it.item.cloudId==item.cloudId && it.season==season && it.episode==episode && (it.status in listOf(DownloadManager.STATUS_PENDING,DownloadManager.STATUS_RUNNING,DownloadManager.STATUS_PAUSED) || it.uri!=null)}
        if(existing!=null) return existing.id
        entries(c,scope).filter {it.item.cloudId==item.cloudId && it.season==season && it.episode==episode && it.status==DownloadManager.STATUS_FAILED}.forEach {old->
            (c.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).remove(old.id)
            prefs(c).edit().remove("entry:${old.id}").apply()
        }
        val cover=java.io.File(c.filesDir,"download-covers-rp134/${item.type}-${item.id}.jpg")
        runCatching {
            val uri=java.net.URI(item.poster.orEmpty())
            if(!cover.isFile && uri.scheme=="https" && uri.host=="image.tmdb.org") {
                cover.parentFile?.mkdirs()
                val connection=uri.toURL().openConnection().apply {connectTimeout=5000;readTimeout=5000}
                val bytes=connection.getInputStream().use {input->
                    val out=java.io.ByteArrayOutputStream();val buffer=ByteArray(8192)
                    while(out.size()<=2*1024*1024) {val n=input.read(buffer);if(n<0) break;out.write(buffer,0,n)}
                    out.toByteArray()
                }
                if(bytes.isNotEmpty() && bytes.size<=2*1024*1024) cover.writeBytes(bytes)
            }
        }
        val id=MobileDownloadRP133.enqueue(c,item.title+(if(season>0) " S$season E$episode" else ""),stream)
        val data=JSONObject().put("owner",scope).put("media",item.id).put("type",item.type).put("title",item.title)
            .put("overview",item.overview).put("rating",item.rating).put("releaseDate",item.releaseDate).put("poster",item.poster.orEmpty()).put("localPoster",if(cover.isFile) cover.absolutePath else "").put("backdrop",item.backdrop.orEmpty()).put("year",item.year)
            .put("season",season).put("episode",episode)
        prefs(c).edit().putString("entry:$id",data.toString()).commit();revision.value++
        return id
    }
    fun planned(c:Context,scope:String,item:MediaSummary,season:Int,total:Int) {prefs(c).edit().putInt("season:$scope:${item.cloudId}:$season",total).apply();revision.value++}
    fun planned(c:Context,scope:String,item:MediaSummary,season:Int)=prefs(c).getInt("season:$scope:${item.cloudId}:$season",0)
    fun entries(c:Context,scope:String):List<MobileDownloadEntryRP134> {
        val manager=c.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        return prefs(c).all.entries.filter {it.key.startsWith("entry:")}.mapNotNull {(key,value)->runCatching {
            val j=JSONObject(value as String);if(j.optString("owner")!=scope) return@runCatching null
            val id=key.substringAfter(':').toLong()
            manager.query(DownloadManager.Query().setFilterById(id))?.use {cursor->
                if(!cursor.moveToFirst()) return@use null
                fun number(name:String)=cursor.getLong(cursor.getColumnIndexOrThrow(name))
                val status=number(DownloadManager.COLUMN_STATUS).toInt()
                val uri=if(status==DownloadManager.STATUS_SUCCESSFUL) manager.getUriForDownloadedFile(id)?.takeIf {uri->runCatching {c.contentResolver.openFileDescriptor(uri,"r")?.use {true} ?: false}.getOrDefault(false)}?.toString() else null
                MobileDownloadEntryRP134(id,MediaSummary(j.getInt("media"),j.getString("type"),j.getString("title"),j.optString("overview"),j.optString("backdrop").ifBlank {null},(j.optString("localPoster").takeIf {it.isNotBlank() && java.io.File(it).isFile} ?: j.optString("poster")).ifBlank {null},j.optDouble("rating",0.0),j.optString("year"),releaseDate=j.optString("releaseDate")),j.optInt("season"),j.optInt("episode"),status,number(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR),number(DownloadManager.COLUMN_TOTAL_SIZE_BYTES),uri,number(DownloadManager.COLUMN_REASON).toInt())
            }
        }.getOrNull()}.sortedWith(compareBy<MobileDownloadEntryRP134> {it.item.title}.thenBy {it.season}.thenBy {it.episode})
    }
    fun remove(c:Context,id:Long,scope:String) {
        if(entries(c,scope).none {it.id==id}) return
        (c.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).remove(id)
        prefs(c).edit().remove("entry:$id").apply();revision.value++
    }
}


@androidx.compose.runtime.Composable
internal fun rememberDownloadedRP289(item:MediaSummary):Boolean {
    val context=androidx.compose.ui.platform.LocalContext.current
    val scope=MobileDownloadsRP134.owner(context)
    val revision=MobileDownloadsRP134.revision.collectAsState()
    val downloaded=androidx.compose.runtime.produceState(false,item.cloudId,scope,revision.value) {
        do {
            val entries=kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                MobileDownloadsRP134.entries(context,scope).filter {it.item.cloudId==item.cloudId}
            }
            value=entries.any {it.uri!=null}
            if(entries.none {it.status in listOf(DownloadManager.STATUS_PENDING,DownloadManager.STATUS_RUNNING,DownloadManager.STATUS_PAUSED)}) break
            kotlinx.coroutines.delay(2000)
        } while(true)
    }
    return downloaded.value
}
