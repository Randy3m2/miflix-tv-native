package com.miflix.native2.ui

import com.miflix.native2.data.ListSignalsRP267
import kotlinx.coroutines.*
import java.util.UUID
import org.junit.Test

class ListNotificationRP267Test {
    // Only the PR validation runner. An ephemeral empty channel, no accounts
    // or database records. Exercise the actual REST-to-WebSocket delivery path.
    @Test fun receivesRealtimeInvalidation() {
        if(System.getenv("GITHUB_EVENT_NAME")!="pull_request") return
        runBlocking {
            val owner=UUID.randomUUID().toString()+":ci"
            val received=CompletableDeferred<Unit>()
            val refreshed=CompletableDeferred<Unit>()
            val job=launch {
                ListSignalsRP267.watch(owner,{received.complete(Unit)}) {
                    if(received.isCompleted) refreshed.complete(Unit)
                }
            }
            try {
                withTimeout(30_000L) {
                    while(!received.isCompleted) {
                        delay(1500)
                        ListSignalsRP267.notifySaved(owner)
                    }
                    refreshed.await()
                }
            } finally {job.cancelAndJoin()}
        }
    }
}
