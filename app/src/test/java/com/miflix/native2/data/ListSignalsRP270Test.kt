package com.miflix.native2.data

import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import org.junit.Assert.*
import org.junit.Test

class ListSignalsRP270Test {
    @Test fun noIdleReadsAndRapidEventsAreCoalesced() = runBlocking {
        val signals=Channel<Unit>(Channel.CONFLATED)
        var reads=0
        val job=launch(start=CoroutineStart.UNDISPATCHED) {
            ListSignalsRP267.collectChanges(signals,false) {reads++}
        }
        try {
            delay(10_500)
            assertEquals("idle",0,reads)
            repeat(5) {signals.trySend(Unit)}
            delay(1300)
            assertEquals("burst",1,reads)
            signals.trySend(Unit)
            withTimeout(2500L) {while(reads<2) delay(10)}
            assertEquals(2,reads)
        } finally {job.cancelAndJoin()}
    }
}
