package com.miflix.native2.ui

import android.app.DownloadManager
import com.miflix.native2.model.MediaSummary
import org.junit.Assert.*
import org.junit.Test

class MobileLibraryRP276Test {
    private fun item(id:Int,type:String,poster:String?="p")=MediaSummary(id,type,"T$id","",null,poster,0.0,"")
    private fun file(status:Int,bytes:Long=0,total:Long=0,uri:String?=null)=MobileDownloadEntryRP134(1,item(1,"movie"),0,0,status,bytes,total,uri,1008)

    @Test fun discoverAlternatesAndFilters() {
        val movies=listOf(item(1,"movie"),item(2,"movie"),item(3,"movie",null));val series=listOf(item(1,"series"))
        val mixed=MobileDiscoverRP276.mix(movies,series)
        assertEquals(listOf("tmdb:movie:1","tmdb:series:1","tmdb:movie:2","tmdb:movie:3"),mixed.map {it.cloudId})
        assertEquals(listOf("tmdb:movie:1","tmdb:series:1","tmdb:movie:2"),MobileDiscoverRP276.pick(mixed+movies,"").map {it.cloudId})
        assertEquals(listOf("tmdb:series:1"),MobileDiscoverRP276.pick(mixed,"series").map {it.cloudId})
    }

    @Test fun downloadProgressAndStates() {
        val running=file(DownloadManager.STATUS_RUNNING,30,60)
        assertEquals(50,MobileDownloadFormatRP276.percent(running));assertTrue(MobileDownloadFormatRP276.pending(running))
        assertEquals("50%",MobileDownloadFormatRP276.status(running))
        val unknown=file(DownloadManager.STATUS_RUNNING,3L*1024*1024,-1)
        assertNull(MobileDownloadFormatRP276.percent(unknown));assertEquals("3 MB",MobileDownloadFormatRP276.status(unknown))
        assertFalse(MobileDownloadFormatRP276.pending(file(DownloadManager.STATUS_SUCCESSFUL,uri="content://x")))
        assertTrue(MobileDownloadFormatRP276.status(file(DownloadManager.STATUS_FAILED)).endsWith("1008"))
        assertNotEquals(MobileDownloadFormatRP276.status(file(DownloadManager.STATUS_SUCCESSFUL)),MobileDownloadFormatRP276.status(file(DownloadManager.STATUS_SUCCESSFUL,uri="content://x")))
    }
}