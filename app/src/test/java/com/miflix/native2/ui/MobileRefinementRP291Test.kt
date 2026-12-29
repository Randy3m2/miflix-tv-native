package com.miflix.native2.ui

import android.app.DownloadManager
import com.miflix.native2.model.MediaSummary
import com.miflix.native2.model.PlaybackProgress
import org.junit.Assert.*
import org.junit.Test

class MobileRefinementRP291Test {
    private fun item(id:Int,type:String="movie",title:String="T$id",poster:String?="p",year:String="2024")=MediaSummary(id,type,title,"",null,poster,0.0,year)
    private fun entry(id:Long,item:MediaSummary,season:Int=0,episode:Int=0,status:Int=DownloadManager.STATUS_SUCCESSFUL,bytes:Long=10,total:Long=10,uri:String?=if(status==DownloadManager.STATUS_SUCCESSFUL) "content://$id" else null)=
        MobileDownloadEntryRP134(id,item,season,episode,status,bytes,total,uri,0)

    @Test fun carouselKeepsFiveDifferentTitlesWithPictures() {
        val rows=(1..9).map {item(it)}
        assertEquals(listOf(4,1,3,5,6),MobileFeaturedFormatRP291.pick(item(4),listOf(item(1),item(2,poster=null))+rows.drop(2),emptySet()).map {it.id})
        assertEquals(listOf(4,2),MobileFeaturedFormatRP291.pick(item(4),rows.take(2),setOf(item(1).cloudId)).map {it.id})
        assertTrue(MobileFeaturedFormatRP291.pick(null,emptyList(),emptySet()).isEmpty())
    }
    @Test fun carouselTurnsBothWays() {
        val start=MobileFeaturedFormatRP291.start(5,3)
        assertEquals(3,MobileFeaturedFormatRP291.index(start,5))
        assertEquals(4,MobileFeaturedFormatRP291.index(start+1,5));assertEquals(0,MobileFeaturedFormatRP291.index(start+2,5))
        assertTrue(start in 1 until MobileFeaturedFormatRP291.pages(5)-1)
        assertEquals(start+2,MobileFeaturedFormatRP291.target(start,5,0));assertEquals(start-2,MobileFeaturedFormatRP291.target(start,5,1));assertEquals(start,MobileFeaturedFormatRP291.target(start,5,3))
        assertEquals(1,MobileFeaturedFormatRP291.pages(1));assertEquals(0,MobileFeaturedFormatRP291.start(1,-1))
    }
    @Test fun carouselNeverHoldsMoreThanTwoPictures() {
        assertEquals(listOf(10),MobileFeaturedFormatRP291.layers(10f,true))
        assertEquals(listOf(10,11),MobileFeaturedFormatRP291.layers(10.4f,true))
        assertEquals(listOf(9,10),MobileFeaturedFormatRP291.layers(9.7f,true))
        assertEquals(listOf(10),MobileFeaturedFormatRP291.layers(10.4f,false));assertEquals(listOf(11),MobileFeaturedFormatRP291.layers(10.6f,false))
        assertEquals(1f,MobileFeaturedFormatRP291.weight(10,10f),0f);assertEquals(.4f,MobileFeaturedFormatRP291.weight(11,10.4f),.001f)
        assertEquals("covered before it leaves",1f,MobileFeaturedFormatRP291.weight(10,10.5f),0f);assertEquals(0f,MobileFeaturedFormatRP291.weight(10,11f),.001f)
        assertEquals(1f,MobileFeaturedFormatRP291.share(0,5f,5),0f);assertEquals(.5f,MobileFeaturedFormatRP291.share(0,4.5f,5),.001f);assertEquals(0f,MobileFeaturedFormatRP291.share(2,5f,5),0f)
    }
    @Test fun castShowsOnlyWhatIsReported() {
        val bare=CastMediaRP291("Dune")
        assertEquals("",CastFormatRP291.meta(bare));assertEquals("",CastFormatRP291.episode(bare));assertNull(bare.volume);assertTrue(bare.quality.isEmpty())
        val full=bare.copy(year="2021",runtimeMinutes=155,genre="Sci-fi",season=1,episode=2,episodeTitle="Dos",positionMs=60_000,durationMs=180_000)
        assertEquals("2021  ·  2 h 35 min  ·  Sci-fi",CastFormatRP291.meta(full));assertTrue(CastFormatRP291.episode(full).endsWith("1 E2  ·  Dos"));assertEquals("−2:00",CastFormatRP291.remaining(full))
        assertEquals("45 min",CastFormatRP291.runtime(45));assertEquals("2 h",CastFormatRP291.runtime(120))
    }
    @Test fun castOrderAndStates() {
        val rows=listOf(CastDeviceRP291("3","Sala",CastKindRP291.DLNA),CastDeviceRP291("2","Zeta",CastKindRP291.GOOGLE),CastDeviceRP291("1","alfa",CastKindRP291.GOOGLE),CastDeviceRP291("0","TV",CastKindRP291.BRUNIO),CastDeviceRP291("0","TV",CastKindRP291.BRUNIO))
        assertEquals(listOf("0","1","2","3"),CastFormatRP291.ordered(rows).map {it.id})
        assertEquals(listOf(CastLinkRP291.CONNECTED),CastLinkRP291.entries.filter(CastFormatRP291::live))
        assertNull("no engine is pretended",CastBridgeRP291.engine);assertEquals(CastLinkRP291.IDLE,CastUiRP291().link)
    }
    @Test fun downloadLooks() {
        val show=item(8,"series")
        fun look(vararg rows:MobileDownloadEntryRP134,expected:Int=1)=DownloadMarksRP291.mark(rows.toList(),expected)
        assertEquals(DownloadLookRP291.NONE,look().look)
        assertEquals(DownloadLookRP291.DONE,look(entry(1,item(1))).look)
        assertEquals("file was deleted",DownloadLookRP291.UNAVAILABLE,look(entry(1,item(1),uri=null)).look)
        assertEquals(DownloadLookRP291.UNAVAILABLE,look(entry(1,item(1),status=DownloadManager.STATUS_FAILED)).look)
        assertEquals(DownloadLookRP291.PAUSED,look(entry(1,item(1),status=DownloadManager.STATUS_PAUSED)).look)
        val part=look(entry(1,show,1,1),entry(2,show,1,2,DownloadManager.STATUS_RUNNING,30,100),expected=3)
        assertEquals(DownloadLookRP291.DOWNLOADING,part.look);assertEquals(30,part.percent);assertTrue(part.held)
        val some=look(entry(1,show,1,1),expected=3)
        assertEquals(DownloadLookRP291.PARTIAL,some.look);assertEquals(1,some.ready);assertEquals(3,some.expected);assertFalse("the rest can still be asked for",some.held)
        assertFalse(look(entry(1,item(1),uri=null)).held)
    }
    @Test fun offlineShelvesHoldOnlyWhatPlays() {
        val movie=item(1,title="Canción de otoño");val show=item(8,"series","Foundation")
        val rows=listOf(entry(1,movie),entry(2,show,1,2),entry(3,show,1,1),entry(4,item(5),status=DownloadManager.STATUS_RUNNING),entry(5,item(6),uri=null))
        val titles=OfflineShelfRP291.ready(rows)
        assertEquals(listOf(1,8),titles.map {it.item.id});assertEquals(listOf(1,2),titles[1].ready.map {it.episode})
        assertEquals(listOf(1),OfflineShelfRP291.search(titles,"  OTONO cancion").map {it.item.id});assertEquals(2,OfflineShelfRP291.search(titles," ").size);assertTrue(OfflineShelfRP291.search(titles,"dune").isEmpty())
        val seen=mapOf(show.cloudId to PlaybackProgress(40.0,20,50,1,1,2))
        assertEquals(2,OfflineShelfRP291.next(titles[1],seen)?.episode);assertEquals(1,OfflineShelfRP291.next(titles[1],emptyMap())?.episode)
        assertNull(OfflineShelfRP291.started(titles[0],seen))
    }
    @Test fun personPageWords() {
        assertEquals("12 de marzo de 1990",MobilePersonFormatRP291.born("1990-03-12",true));assertEquals("March 12, 1990",MobilePersonFormatRP291.born("1990-03-12",false))
        assertEquals("1990",MobilePersonFormatRP291.born("1990",true))
        assertEquals("https://image.tmdb.org/t/p/h632/a.jpg",MobilePersonFormatRP291.photo("https://image.tmdb.org/t/p/w185/a.jpg"));assertNull(MobilePersonFormatRP291.photo(null))
        val rows=listOf(item(1),item(2,"series"),item(3),item(4))
        assertEquals("T1  ·  T2  ·  T3",MobilePersonFormatRP291.known(rows));assertEquals("",MobilePersonFormatRP291.known(emptyList()))
        assertEquals(listOf(2),MobilePersonFormatRP291.titles(rows,"series").map {it.id});assertEquals(4,MobilePersonFormatRP291.titles(rows,"").size)
        assertEquals("Stunts",MobilePersonFormatRP291.department("Stunts"))
    }
}
