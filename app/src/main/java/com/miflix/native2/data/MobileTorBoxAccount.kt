package com.miflix.native2.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.json.JSONObject
import java.net.URI
import java.net.URLEncoder
import java.time.Instant

/** Device authorization and read-only access to the user's own TorBox cloud files. */
internal class MobileTorBoxAccount(
    private val request:suspend (String,Map<String,String>,String?,Boolean)->String =
        {url,headers,body,error400->SourceHttp.text(url,"TorBox",headers,body,readError400=error400)}
) {
    internal data class DeviceCode(val secret:String,val code:String,val verificationUrl:String,val intervalMs:Long,val expiresAtMs:Long) {
        override fun toString()="TorBox device authorization"
    }
    internal sealed interface Poll {
        data object Pending:Poll
        data object Expired:Poll
        data object Failed:Poll
        class Authorized(val token:String):Poll {override fun toString()="TorBox authorized"}
    }
    enum class Kind(val endpoint:String,val idParam:String) {
        TORRENTS("torrents","torrent_id"), USENET("usenet","usenet_id"), WEB("webdl","web_id")
    }
    data class CloudFile(val kind:Kind,val parentId:Long,val fileId:Long,val name:String,val size:Long)
    data class Page(val files:List<CloudFile>,val nextOffset:Int?)
    private val base="https://api.torbox.app/v1/api"
    private fun encode(x:String)=URLEncoder.encode(x,"UTF-8")
    private fun headers(token:String)=mapOf("Authorization" to "Bearer $token")
    private fun trustedVerification(raw:String):Boolean=runCatching {
        val uri=URI(raw);val host=uri.host?.lowercase().orEmpty()
        uri.scheme=="https" && uri.userInfo==null && (host=="torbox.app" || host.endsWith(".torbox.app"))
    }.getOrDefault(false)

    suspend fun start():DeviceCode {
        val result=JSONObject(request("$base/user/auth/device/start?app=BruniO",emptyMap(),null,false))
        check(result.optBoolean("success")) {"TorBox authorization unavailable"}
        val data=result.getJSONObject("data")
        val secret=data.optString("device_code")
        val code=data.optString("code")
        val url=data.optString("verification_url")
        require(secret.isNotBlank() && code.isNotBlank() && trustedVerification(url)) {"Invalid TorBox authorization"}
        val now=System.currentTimeMillis()
        val expiry=runCatching {Instant.parse(data.optString("expires_at")).toEpochMilli()}.getOrDefault(now+300_000)
        return DeviceCode(secret,code,url,data.optLong("interval",5).coerceIn(5,60)*1000,minOf(expiry,now+600_000))
    }

    suspend fun poll(device:DeviceCode):Poll {
        if(System.currentTimeMillis()>=device.expiresAtMs) return Poll.Expired
        return try {
            val result=JSONObject(request("$base/user/auth/device/token",emptyMap(),JSONObject().put("device_code",device.secret).toString(),true))
            currentCoroutineContext().ensureActive()
            val token=result.optJSONObject("data")?.optString("access_token").orEmpty()
            if(result.optBoolean("success") && token.isNotBlank()) Poll.Authorized(token)
            else {
                val message=(result.optString("error")+" "+result.optString("detail")).lowercase()
                when {
                    "expired" in message -> Poll.Expired
                    listOf("pending","not authorized","not been used","not used yet","scan the code").any {it in message} -> Poll.Pending
                    else -> Poll.Failed
                }
            }
        } catch(e:CancellationException) {throw e}
        catch(e:Exception) {
            when(e.message) {
                "TorBox · HTTP 404","TorBox · HTTP 409","TorBox · HTTP 425" -> Poll.Pending
                "TorBox · HTTP 410" -> Poll.Expired
                else -> Poll.Failed
            }
        }
    }

    suspend fun listFiles(token:String,kind:Kind,offset:Int=0):Page {
        require(offset>=0)
        val pageSize=20
        val response=JSONObject(request("$base/${kind.endpoint}/mylist?offset=$offset&limit=$pageSize",headers(token),null,false))
        check(response.optBoolean("success")) {"TorBox library unavailable"}
        val data=response.optJSONArray("data") ?: error("Invalid TorBox library")
        val files=mutableListOf<CloudFile>()
        for(i in 0 until data.length()) {
            currentCoroutineContext().ensureActive()
            val item=data.optJSONObject(i) ?: continue
            val parent=item.optLong("id",-1)
            if(parent<0 || (item.has("download_present") && !item.optBoolean("download_present"))) continue
            val rows=item.optJSONArray("files") ?: continue
            for(j in 0 until rows.length()) {
                val file=rows.optJSONObject(j) ?: continue
                val id=file.optLong("id",-1)
                val name=file.optString("name").ifBlank {file.optString("short_name")}.substringAfterLast('/').substringAfterLast('\\')
                if(id>=0 && NativeSourceMatching.video(name)) files+=CloudFile(kind,parent,id,name,file.optLong("size").coerceAtLeast(0))
            }
        }
        return Page(files.distinctBy {it.parentId to it.fileId},if(data.length()>=pageSize) offset+pageSize else null)
    }

    suspend fun playbackUrl(token:String,file:CloudFile):String {
        require(file.parentId>=0 && file.fileId>=0)
        val url="$base/${file.kind.endpoint}/requestdl?token=${encode(token)}&${file.kind.idParam}=${file.parentId}&file_id=${file.fileId}&zip_link=false&redirect=false"
        val result=JSONObject(request(url,headers(token),null,false))
        val link=result.optString("data")
        check(result.optBoolean("success") && link.startsWith("https://")) {"TorBox file unavailable"}
        val uri=URI(link)
        check(uri.host!=null && uri.userInfo==null && !link.contains(token) && !link.contains(encode(token))) {"TorBox returned a private credential"}
        return link
    }
}
