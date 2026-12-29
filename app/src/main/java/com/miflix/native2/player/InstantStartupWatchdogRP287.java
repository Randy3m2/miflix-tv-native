package com.miflix.native2.player;

/** Only for normal automatic VOD startup. Never count time spent paused/backgrounded. */
public final class InstantStartupWatchdogRP287 {
    private long started=-1, lastProgress=-1, lastBuffer=-1;
    public boolean shouldAdvance(long now,long bufferedPosition,boolean firstFrame,boolean eligible) {
        if(!eligible || firstFrame) {started=lastProgress=lastBuffer=-1;return false;}
        if(started<0 || now<started) {
            started=lastProgress=now;lastBuffer=bufferedPosition;return false;
        }
        // Slow but progressing media is not treated like a dead connection.
        if(bufferedPosition>lastBuffer+250) {lastProgress=now;lastBuffer=bufferedPosition;}
        if(now-lastProgress<8500 && now-started<25000) return false;
        started=lastProgress=now;lastBuffer=bufferedPosition;
        return true;
    }
}
