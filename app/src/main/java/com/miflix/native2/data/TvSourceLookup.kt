package com.miflix.native2.data

import com.miflix.native2.model.StreamChoice
import java.io.IOException
import java.io.InterruptedIOException
import java.net.UnknownHostException
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONException

/** A per-search snapshot. Never put request URLs, credentials or exception messages in the UI. */
data class SourceProviderReport(
    val state: State,
    val direct: Int = 0,
    val accepted: Int = 0,
    val torrents: Int = 0,
    val httpCode: Int = 0,
    val attempts: Int = 1,
    val native: NativeSearchCounts? = null
) {
    enum class State { PENDING, READY, TIMEOUT, NETWORK, DNS, HTTP, INVALID, TOO_LARGE, DEADLINE, FAILED, KEY }
    val failed get() = state != State.READY && state != State.PENDING
    internal val retryable get() = state == State.TIMEOUT || state == State.NETWORK ||
        (state == State.HTTP && httpCode in listOf(408, 502, 503, 504))

    companion object {
        internal fun failure(e: Exception): SourceProviderReport = when (e) {
            is AddonHttpFailureRP12 -> SourceProviderReport(State.HTTP, httpCode = e.status)
            is HttpFailure -> SourceProviderReport(State.HTTP, httpCode = e.status)
            is AddonTransportFailure -> SourceProviderReport(e.reason)
            is InterruptedIOException, is kotlinx.coroutines.TimeoutCancellationException -> SourceProviderReport(State.TIMEOUT)
            is UnknownHostException -> SourceProviderReport(State.DNS)
            is JSONException -> SourceProviderReport(State.INVALID)
            is IOException -> SourceProviderReport(State.NETWORK)
            else -> nativeFailure(e.message.orEmpty())
        }
        // Built from SourceHttp's own fixed messages; the text itself is never shown.
        private val nativeHttp = Regex("^(?:TorBox|Knaben) · HTTP (\\d{3})$")
        private fun nativeFailure(message: String): SourceProviderReport {
            val code = nativeHttp.find(message)?.groupValues?.get(1)?.toInt() ?: 0
            return when {
                message == NATIVE_KEY_MISSING || (message.startsWith("TorBox") && (code == 401 || code == 403 || "TOKEN" in message || "AUTH" in message)) ->
                    SourceProviderReport(State.KEY)
                message.startsWith("TorBox · espera") -> SourceProviderReport(State.HTTP, httpCode = 429)
                code > 0 -> SourceProviderReport(State.HTTP, httpCode = code)
                message.endsWith("· connection unavailable") -> SourceProviderReport(State.NETWORK)
                else -> SourceProviderReport(State.FAILED)
            }
        }
        internal const val NATIVE_KEY_MISSING = "native-key-missing"
    }
}

internal data class ProviderBatch(val rows: List<StreamChoice>, val direct: Int, val torrents: Int = 0)

/** One instance per playback key, including when a picker joins a details prefetch. */
internal class TvSourceLookup {
    val batches = MutableStateFlow<List<StreamChoice>>(emptyList())
    private val reports = ConcurrentHashMap<String, SourceProviderReport>()
    @Volatile private var hadFailure = false

    fun begin(key: String, attempts: Int = 1) {
        reports[key] = SourceProviderReport(SourceProviderReport.State.PENDING, attempts = attempts)
    }

    fun failed(key: String, report: SourceProviderReport) {
        hadFailure = true
        reports[key] = report
    }

    fun accept(key: String, batch: ProviderBatch, attempts: Int = 1): List<StreamChoice> {
        // The batch has already passed eligibility filters. Retain it before doing any ranking.
        if (batch.rows.isNotEmpty()) batches.update { it + batch.rows }
        reports[key] = SourceProviderReport(SourceProviderReport.State.READY, batch.direct,
            batch.rows.size, batch.torrents, attempts = attempts)
        return batch.rows
    }

    fun counted(key: String, counts: NativeSearchCounts) {
        reports.computeIfPresent(key) { _, report -> report.copy(native = counts) }
    }

    suspend fun provider(key: String, timeouts:List<Int> = listOf(15_000,20_000), read: suspend (Int) -> ProviderBatch): List<StreamChoice> {
        for (attempt in 1..timeouts.size) {
            begin(key, attempt)
            try {
                val batch = read(timeouts[attempt-1])
                currentCoroutineContext().ensureActive()
                return accept(key, batch, attempt)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val report = SourceProviderReport.failure(e).copy(attempts = attempt)
                if (attempt == timeouts.size || !report.retryable) {
                    failed(key, report)
                    return emptyList()
                }
                delay(250)
            }
        }
        return emptyList()
    }

    suspend fun run(
        deadlineMs: Long = SourceLookupResultRP258.TV_DEADLINE_MS,
        fetch: suspend () -> List<StreamChoice>,
        rank: suspend (List<StreamChoice>) -> List<StreamChoice>
    ): SourceLookupResultRP258<StreamChoice> {
        val fetched = withTimeoutOrNull(deadlineMs) { fetch() }
        val snapshot = reports.mapValues { (_, report) ->
            if (report.state == SourceProviderReport.State.PENDING)
                report.copy(state = SourceProviderReport.State.DEADLINE)
            else report
        }
        val complete = fetched != null && !hadFailure && snapshot.values.none { it.failed }
        // A slow sort must never turn a successful network response into a missing provider.
        val ranked = rank(fetched ?: batches.value)
        return SourceLookupResultRP258(ranked, complete, snapshot)
    }

    companion object {
        const val NATIVE = "label:BruniO Native"
    }
}
