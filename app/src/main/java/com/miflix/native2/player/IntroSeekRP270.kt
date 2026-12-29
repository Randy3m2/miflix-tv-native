package com.miflix.native2.player

/** Don't persist Media3's speculative seek position until playback actually advances. */
internal class IntroSeekRP270 {
    private var from=-1L
    private var target=0L
    private var since=-1L
    private var resumeSince=-1L
    private var retriedResume=false
    // Older builds could save the destination while a skip was still buffering.
    fun resumeFallback(now:Long,waiting:Boolean,saved:Long,start:Long?,end:Long?):Long? {
        if(!waiting || retriedResume || saved<=0) {resumeSince=-1L;return null}
        if(resumeSince<0) resumeSince=now
        if(now-resumeSince<8_000L || start==null || end==null || start<0 || end<=start ||
            saved !in end..(end+2_000L)) return null
        retriedResume=true
        return start
    }
    fun begin(current:Long,end:Long,duration:Long,seekable:Boolean):Boolean {
        if(!seekable || current<0 || end<=current || end>=duration || from>=0) return false
        from=current
        target=end
        since=-1L
        return true
    }
    fun bookmark(current:Long)=if(from>=0) from else current
    fun cancel() {from=-1L;since=-1L}
    fun sample(now:Long,eligible:Boolean,position:Long,playing:Boolean,error:Boolean):Long? {
        if(from<0) return null
        if(!eligible) {since=-1L;return null}
        if(playing && position>=target+250) {cancel();return null}
        if(since<0) since=now
        if(!error && now-since<10_000L) return null
        return from.also {cancel()}
    }
}
