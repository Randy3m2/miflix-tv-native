package com.miflix.native2.player
internal object SubtitleTimingIdentityRP304 {
    fun key(cloud:String,season:Int,episode:Int,source:String,filename:String,size:Long,id:String,label:String,language:String,external:String):String {
        val raw=listOf(cloud,season.toString(),episode.toString(),source,filename,size.toString(),id,label,language,external).joinToString("\u0000")
        return java.security.MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8)).joinToString("") {"%02x".format(it)}
    }
}
