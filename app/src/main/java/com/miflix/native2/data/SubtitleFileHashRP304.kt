package com.miflix.native2.data

import com.miflix.native2.model.StreamChoice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale

/** OpenSubtitles uses a video-file hash, not the torrent info hash.
 * Never download an entire file: two 64 KiB ranges, only on explicit subtitle lookup. */
internal object SubtitleFileHashRP304 {
    private const val CHUNK=65536
    fun hash(size:Long,first:ByteArray,last:ByteArray):String? {
        if(size<CHUNK*2L || first.size!=CHUNK || last.size!=CHUNK) return null
        var sum=size
        for(bytes in listOf(first,last)) {
            val b=ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            while(b.remaining()>=8) sum+=b.long
        }
        return String.format(Locale.ROOT,"%016x",sum)
    }
    suspend fun resolve(stream:StreamChoice):StreamChoice=withContext(Dispatchers.IO) {
        if(stream.videoHash.matches(Regex("(?i)[a-f0-9]{16}"))) return@withContext stream
        if(stream.videoSize<CHUNK*2L || stream.requestHeaders.isNotEmpty()) return@withContext stream
        val url=runCatching {URL(stream.url)}.getOrNull() ?: return@withContext stream
        if(url.protocol!="https" || url.userInfo!=null || url.port !in listOf(-1,443)) return@withContext stream
        fun range(start:Long):ByteArray? {
            val end=start+CHUNK-1
            val c=(url.openConnection() as? HttpURLConnection) ?: return null
            try {
                c.instanceFollowRedirects=false;c.connectTimeout=2500;c.readTimeout=2500
                c.setRequestProperty("Range","bytes=$start-$end")
                c.setRequestProperty("Accept-Encoding","identity")
                if(c.responseCode!=206 || c.getHeaderField("Content-Range")!="bytes $start-$end/${stream.videoSize}") return null
                if(c.contentLengthLong>CHUNK) return null
                val b=ByteArray(CHUNK)
                return c.inputStream.use {input->
                    var offset=0
                    while(offset<b.size) {val n=input.read(b,offset,b.size-offset);if(n<=0)return@use null;offset+=n}
                    b
                }
            } finally {c.disconnect()}
        }
        val computed=try {val first=range(0L);val last=if(first!=null) range(stream.videoSize-CHUNK) else null
            if(first!=null && last!=null) hash(stream.videoSize,first,last) else null
        } catch(_:java.io.IOException) {null}
        if(computed==null) stream else stream.copy(videoHash=computed)
    }
}
