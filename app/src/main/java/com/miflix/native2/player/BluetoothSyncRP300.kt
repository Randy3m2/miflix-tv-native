package com.miflix.native2.player
internal object BluetoothSyncRP300 {
    fun clamp(ms: Long) = ms.coerceIn(-500L,500L)
    fun positionUs(position: Long, delay: Long, ended: Boolean): Long {
        if(position==Long.MIN_VALUE || ended || delay==0L) return position
        val shifted=position-clamp(delay)*1000L
        return if(position>=0L) shifted.coerceAtLeast(0L) else shifted
    }
}
