package com.miflix.native2.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class MobileTorBoxAccountTest {
    @Test fun deviceAuthorizationDoesNotSendExistingCredentials()=runBlocking {
        var calls=0
        val repo=MobileTorBoxAccount {url,headers,body,_->
            assertTrue(headers.isEmpty())
            calls++
            if(url.contains("/start?")) {
                assertNull(body)
                """{"success":true,"data":{"device_code":"device-secret","code":"ABCD","verification_url":"https://torbox.app/authorize","interval":1}}"""
            } else {
                assertTrue(body.orEmpty().contains("device-secret"))
                if(calls==2) """{"success":false,"detail":"not been used yet"}"""
                else """{"success":true,"data":{"access_token":"token-for-account"}}"""
            }
        }
        val code=repo.start()
        assertEquals("ABCD",code.code);assertEquals(5000L,code.intervalMs)
        assertFalse(code.toString().contains("device-secret"))
        assertEquals(MobileTorBoxAccount.Poll.Pending,repo.poll(code))
        assertEquals("token-for-account",(repo.poll(code) as MobileTorBoxAccount.Poll.Authorized).token)
    }
    @Test fun rejectsUntrustedVerificationHost()=runBlocking {
        val repo=MobileTorBoxAccount {_,_,_,_->"""{"success":true,"data":{"device_code":"x","code":"y","verification_url":"https://torbox.app.invalid/authorize"}}"""}
        assertTrue(runCatching {repo.start()}.isFailure)
    }
    @Test fun filtersNonVideoAndIncompleteEntriesAndUsesExactFileId()=runBlocking {
        val repo=MobileTorBoxAccount {url,headers,_,_->
            assertEquals("Bearer account-api-token",headers["Authorization"])
            if(url.contains("mylist")) """{"success":true,"data":[{"id":10,"download_present":true,"files":[{"id":2,"name":"folder/video.mp4","size":123},{"id":3,"name":"notes.txt"}]},{"id":11,"download_present":false,"files":[{"id":4,"name":"unfinished.mkv"}]}]}"""
            else {assertTrue(url.contains("torrent_id=10&file_id=2"));"""{"success":true,"data":"https://cdn.example.test/video.mp4"}"""}
        }
        val page=repo.listFiles("account-api-token",MobileTorBoxAccount.Kind.TORRENTS)
        assertNull(page.nextOffset);val file=page.files.single()
        assertEquals("video.mp4",file.name);assertEquals(2L,file.fileId)
        assertEquals("https://cdn.example.test/video.mp4",repo.playbackUrl("account-api-token",file))
    }
    @Test fun refusesToHandOffRawAccountToken()=runBlocking {
        val repo=MobileTorBoxAccount {_,_,_,_->"""{"success":true,"data":"https://example.test/file?token=account-api-token"}"""}
        assertTrue(runCatching {repo.playbackUrl("account-api-token",MobileTorBoxAccount.CloudFile(MobileTorBoxAccount.Kind.WEB,1,2,"file.mp4",1))}.isFailure)
    }
}
