package com.miflix.native2.data

import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.CancellationException
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class UpdateMetadataRP187Test {
    private fun metadata(app:String="com.brunio.mobile",code:Int=22326)=JSONObject()
        .put("applicationId",app).put("version","1.0.8-m9-rp187").put("versionCode",code)
        .put("downloadUrl",if(app=="com.brunio.mobile") "https://github.com/Randy3m2/miflix-tv-native/releases/download/mobile-v1.0.8-m9-rp187/BruniO-Mobile.apk" else "https://github.com/Randy3m2/miflix-tv-native/releases/download/native-v2.0.0-rp187/MiFlix-TV-Native.apk")
        .put("sha256","a".repeat(64)).put("sizeBytes",1024)
    private val direct="https://github.com/Randy3m2/miflix-tv-native/releases/download/mobile-latest/update.json"
    private fun release(url:String=direct)="""{"assets":[{"name":"update.json","browser_download_url":"$url"}]}"""

    @Test fun betaFeedsAreSeparateAndRequireTheExactApplicationId()=runBlocking {
        for((id,family) in listOf("com.miflix.native2" to "native","com.brunio.mobile" to "mobile","com.brunio.lite" to "lite")) {
            val expected="https://github.com/dioniciogarcia/BruniOTV/releases/download/$family-beta-latest/update.json"
            val url="https://github.com/dioniciogarcia/BruniOTV/releases/download/$family-beta-v2.0.0-rp294/BruniO.apk"
            val body=metadata(id,22434).put("downloadUrl",url)
            val calls=mutableListOf<String>()
            val repo=UpdateMetadataRP187(id,{calls.add(it);body.toString()},{},beta=true)
            assertTrue(repo.check(22433).isNewer);assertEquals(listOf(expected),calls)
            assertFalse(repo.check(22434).isNewer)
            for(bad in listOf(body.toString().let {JSONObject(it).apply {remove("applicationId")}},
                JSONObject(body.toString()).put("applicationId","com.other.app"),
                JSONObject(body.toString()).put("downloadUrl",url.replace("$family-beta-","$family-")),
                JSONObject(body.toString()).put("downloadUrl",url.replace("dioniciogarcia/BruniOTV","Randy3m2/miflix-tv-native")))) {
                val rejected=UpdateMetadataRP187(id,{bad.toString()},{},beta=true)
                try {rejected.check(22433);fail("Beta metadata must match exact channel and package")} catch(_:UpdateCheckUnavailableRP187) {}
            }
        }
    }
    @Test fun independentStableRequiresExplicitExactIdentity()=runBlocking {
        val id="com.miflix.native2.fork"
        val url="https://github.com/dioniciogarcia/BruniOTV/releases/download/fork-native-v2.0.0-rp302/BruniO-TV.apk"
        val body=metadata(id,22439).put("downloadUrl",url)
        val good=UpdateMetadataRP187(id,{body.toString()},{})
        assertTrue(good.check(22438).isNewer)
        for(bad in listOf(JSONObject(body.toString()).apply {remove("applicationId")},JSONObject(body.toString()).put("applicationId","com.miflix.native2"),JSONObject(body.toString()).put("downloadUrl",url.replace("fork-native-","native-")))) {
            try {UpdateMetadataRP187(id,{bad.toString()},{ }).check(22438);fail("Wrong fork identity or channel")} catch(_:UpdateCheckUnavailableRP187) {}
        }
    }
    @Test fun directMetadataNeedsNoReleaseApiAndKeepsVerifiedFields()=runBlocking {
        val calls=mutableListOf<String>()
        val repo=UpdateMetadataRP187("com.brunio.mobile",{calls.add(it);metadata().toString()},{})
        val info=repo.check(22324)
        assertEquals(listOf(direct),calls);assertTrue(info.isNewer);assertEquals(22326,info.versionCode)
        assertEquals("a".repeat(64),info.sha256);assertEquals(1024L,info.sizeBytes)
    }
    @Test fun unavailableDirectEndpointFallsBackToDiscoveryAndOneMetadataRetry()=runBlocking {
        val calls=mutableListOf<String>();var paused=0
        val repo=UpdateMetadataRP187("com.brunio.mobile",{url->
            calls.add(url)
            when(calls.size) {1->throw IllegalStateException("HTTP 503: <!DOCTYPE html> private diagnostic");2->release();else->metadata().toString()}
        },{paused++})
        assertTrue(repo.check(22324).isNewer);assertEquals(3,calls.size);assertTrue(calls[1].startsWith("https://api.github.com/"));assertEquals(1,paused)
    }
    @Test fun failuresNeverExposeHtmlOrMasqueradeAsUpToDate()=runBlocking {
        val repo=UpdateMetadataRP187("com.brunio.mobile",{throw IllegalStateException("HTTP 503: <!DOCTYPE html> secret");},{})
        try {repo.check(22324);fail("Must report unavailable")} catch(e:UpdateCheckUnavailableRP187) {
            assertFalse(e.message.orEmpty().contains("DOCTYPE"));assertFalse(e.message.orEmpty().contains("secret"));assertNull(e.cause)
        }
    }
    @Test fun wrongPackageBadHashAndUntrustedDownloadsAreRejected()=runBlocking {
        val bad=listOf(metadata("com.miflix.native2"),metadata().put("sha256","bad"),metadata().put("downloadUrl","https://evil.example/app.apk"),metadata().put("sizeBytes",UpdatePolicy.MAX_BYTES+1))
        for(body in bad) {
            val repo=UpdateMetadataRP187("com.brunio.mobile",{if(it.startsWith("https://api.github.com"))release() else body.toString()},{})
            try {repo.check(22324);fail("Must reject unverified metadata")} catch(_:UpdateCheckUnavailableRP187) {}
        }
    }
    @Test fun cancellationDoesNotTriggerFallbackRequests()=runBlocking {
        var calls=0
        val repo=UpdateMetadataRP187("com.brunio.mobile",{calls++;throw CancellationException()},{})
        try {repo.check(22324);fail("Must cancel")} catch(_:CancellationException) {}
        assertEquals(1,calls)
    }
    @Test fun tvAndMobileChannelsAreDistinctAndEqualCodesAreNotUpdates()=runBlocking {
        var seen=""
        val repo=UpdateMetadataRP187("com.miflix.native2",{seen=it;metadata("com.miflix.native2").toString()},{})
        assertFalse(repo.check(22326).isNewer);assertTrue(seen.contains("/native-latest/"))
        assertFalse(UpdatePolicy.metadataApiUrl("https://api.github.com/repos/another/repo/releases/latest"))
        assertFalse(UpdatePolicy.metadataApiUrl("http://api.github.com/repos/Randy3m2/miflix-tv-native/releases/tags/native-latest"))
    }
    @Test fun legacyTvMetadataWithoutApplicationIdIsAcceptedOnlyOnTvChannel()=runBlocking {
        val legacy=metadata("com.miflix.native2").apply {remove("applicationId")}.toString()
        val tv=UpdateMetadataRP187("com.miflix.native2",{legacy},{})
        assertTrue(tv.check(22324).isNewer)
        val mobile=UpdateMetadataRP187("com.brunio.mobile",{if(it.startsWith("https://api.github.com"))release() else legacy},{})
        try {mobile.check(22324);fail("TV metadata must not be accepted by mobile")} catch(_:UpdateCheckUnavailableRP187) {}
    }
}
