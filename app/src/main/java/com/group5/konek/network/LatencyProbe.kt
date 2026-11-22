package com.group5.konek.network

import android.net.TrafficStats
import android.os.Process
import com.group5.konek.domain.ProbeMetrics
import com.group5.konek.domain.SwitchLogEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Call
import okhttp3.Callback
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Live per-request progress emitted during [LatencyProbe.runProbe] to drive the real-time RTT
 * sparkline and Koni probe progress animation.
 */
data class ProbeStep(
    val completedRequests: Int,
    val totalRequests: Int = LatencyProbe.TOTAL_REQUESTS,
    val lastRttMs: Int?,
    val rttHistory: List<Int>
)

/**
 * Outcome returned by [LatencyProbe.runProbe].
 */
sealed class ProbeOutcome {
    data class Success(val metrics: ProbeMetrics) : ProbeOutcome()

    data class Interrupted(
        val fromNetwork: String,
        val toNetwork: String,
        val fromIp: String,
        val toIp: String,
        val gapSeconds: Double
    ) : ProbeOutcome()

    data object NoInternet : ProbeOutcome()

    data object Cancelled : ProbeOutcome()

    data class Error(val message: String) : ProbeOutcome()
}

/**
 * Executes a lightweight HTTPS 204 latency and jitter probe over a single shared [OkHttpClient]
 * connection pool, capped at 6 seconds and <= 20 KB of mobile/Wi-Fi data.
 */
class LatencyProbe(
    private val networkReader: NetworkReader,
    private val switchMonitor: NetworkSwitchMonitor,
    private val okHttpClient: OkHttpClient = sharedOkHttpClient
) {

    /**
     * Runs up to 10 HTTPS GET requests ~300 ms apart within a 6000 ms timeout.
     *
     * Emits a [ProbeStep] after each completed request (`1..10`) with the latest RTT sample and
     * accumulated `rttHistory` for the live sparkline. Request #1 warms up DNS/TCP/TLS and is
     * excluded from the final median latency and RFC 3550 jitter calculation per Proposal Part 3B.
     * Aborts immediately with [ProbeOutcome.Interrupted] if a vertical handoff is detected
     * mid-probe.
     */
    suspend fun runProbe(onProgress: (ProbeStep) -> Unit = {}): ProbeOutcome =
        withContext(Dispatchers.IO) {
            val initialSnapshot = networkReader.readSnapshot()
            if (!initialSnapshot.isConnected || !initialSnapshot.hasInternet) {
                return@withContext ProbeOutcome.NoInternet
            }

            switchMonitor.beginProbeSession()

            val uid = Process.myUid()
            val startRx = TrafficStats.getUidRxBytes(uid)
            val startTx = TrafficStats.getUidTxBytes(uid)

            val allRttHistory = mutableListOf<Int>()
            val measuredRtts = mutableListOf<Int>()
            var warmupRtt: Int? = null
            var failedCount = 0
            var attemptsMade = 0
            var sawNon204PortalResponse = false
            var activeEndpoint = PRIMARY_PROBE_URL
            val activeCallRef = AtomicReference<Call?>(null)
            var interruptedBySwitch: SwitchLogEntity? = null

            try {
                coroutineScope {
                    val probeJob = launch {
                        withTimeoutOrNull(TOTAL_PROBE_TIMEOUT_MS) {
                            for (requestIndex in 1..TOTAL_REQUESTS) {
                                currentCoroutineContext().ensureActive()
                                attemptsMade = requestIndex

                                val result = if (requestIndex == 1) {
                                    val primary = executeSingleGet(activeEndpoint, activeCallRef)
                                    if (primary.rttMs != null || primary.sawCaptivePortal) {
                                        primary
                                    } else if (interruptedBySwitch == null) {
                                        val fallback = executeSingleGet(FALLBACK_PROBE_URL, activeCallRef)
                                        if (fallback.rttMs != null) {
                                            activeEndpoint = FALLBACK_PROBE_URL
                                        }
                                        fallback
                                    } else {
                                        primary
                                    }
                                } else {
                                    executeSingleGet(activeEndpoint, activeCallRef)
                                }

                                if (interruptedBySwitch != null) break

                                if (result.sawCaptivePortal) {
                                    sawNon204PortalResponse = true
                                }

                                if (result.rttMs != null) {
                                    allRttHistory.add(result.rttMs)
                                    if (requestIndex == 1) {
                                        warmupRtt = result.rttMs
                                    } else {
                                        measuredRtts.add(result.rttMs)
                                    }
                                } else {
                                    failedCount++
                                }

                                onProgress(
                                    ProbeStep(
                                        completedRequests = requestIndex,
                                        totalRequests = TOTAL_REQUESTS,
                                        lastRttMs = result.rttMs,
                                        rttHistory = allRttHistory.toList()
                                    )
                                )

                                if (requestIndex < TOTAL_REQUESTS) {
                                    delay(INTER_REQUEST_DELAY_MS)
                                }
                            }
                        }
                    }

                    val switchWatcher = launch {
                        switchMonitor.probeInterrupt
                            .filterNotNull()
                            .collect { switchEvent ->
                                interruptedBySwitch = switchEvent
                                activeCallRef.getAndSet(null)?.cancel()
                                probeJob.cancel()
                            }
                    }

                    probeJob.join()
                    switchWatcher.cancel()
                }
            } catch (cancelled: CancellationException) {
                activeCallRef.getAndSet(null)?.cancel()
                val switchEvent = interruptedBySwitch
                if (switchEvent != null) {
                    return@withContext switchEvent.toInterruptedOutcome()
                }
                if (!currentCoroutineContext().isActive) {
                    return@withContext ProbeOutcome.Cancelled
                }
                throw cancelled
            } finally {
                activeCallRef.getAndSet(null)?.cancel()
                switchMonitor.endProbeSession()
            }

            interruptedBySwitch?.let { switchEvent ->
                return@withContext switchEvent.toInterruptedOutcome()
            }

            // Account for an in-flight request cut off by the 6-second timeout.
            val completedCount = measuredRtts.size + failedCount + if (warmupRtt != null) 1 else 0
            if (attemptsMade > completedCount) {
                failedCount += (attemptsMade - completedCount)
            }

            if (measuredRtts.isEmpty() && warmupRtt == null) {
                val postSnapshot = networkReader.readSnapshot()
                return@withContext if (!postSnapshot.isConnected || !postSnapshot.hasInternet || sawNon204PortalResponse) {
                    ProbeOutcome.NoInternet
                } else {
                    ProbeOutcome.Error("Unable to reach probe server. Please try again.")
                }
            }

            val samplesForStats = if (measuredRtts.isNotEmpty()) measuredRtts else listOfNotNull(warmupRtt)
            val latencyMs = computeMedian(samplesForStats)
            val jitterMs = computeRfc3550Jitter(samplesForStats)
            val dataUsedKb = computeDataUsedKb(uid, startRx, startTx, attemptsMade)

            ProbeOutcome.Success(
                ProbeMetrics(
                    latencyMs = latencyMs,
                    jitterMs = jitterMs,
                    failedCount = failedCount.coerceIn(0, TOTAL_REQUESTS),
                    totalRequests = TOTAL_REQUESTS,
                    dataUsedKb = dataUsedKb
                )
            )
        }

    private suspend fun executeSingleGet(
        url: String,
        activeCallRef: AtomicReference<Call?>
    ): SingleRequestResult = suspendCancellableCoroutine { continuation ->
        val request = Request.Builder()
            .url(url)
            .get()
            .header("Cache-Control", "no-store")
            .build()

        val call = okHttpClient.newCall(request)
        activeCallRef.set(call)

        continuation.invokeOnCancellation {
            activeCallRef.compareAndSet(call, null)
            call.cancel()
        }

        val startNs = System.nanoTime()
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                activeCallRef.compareAndSet(call, null)
                if (continuation.isActive) {
                    continuation.resume(SingleRequestResult(rttMs = null, sawCaptivePortal = false))
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000.0)
                    .roundToInt()
                    .coerceAtLeast(1)
                activeCallRef.compareAndSet(call, null)
                response.use { res ->
                    val outcome = when {
                        res.code == 204 -> SingleRequestResult(
                            rttMs = elapsedMs,
                            sawCaptivePortal = false
                        )
                        res.isRedirect || res.code == 200 -> SingleRequestResult(
                            rttMs = null,
                            sawCaptivePortal = true
                        )
                        else -> SingleRequestResult(
                            rttMs = null,
                            sawCaptivePortal = false
                        )
                    }
                    if (continuation.isActive) {
                        continuation.resume(outcome)
                    }
                }
            }
        })
    }

    private fun computeMedian(samples: List<Int>): Int {
        if (samples.isEmpty()) return 0
        val sorted = samples.sorted()
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 1) {
            sorted[mid]
        } else {
            ((sorted[mid - 1] + sorted[mid]) / 2.0).roundToInt()
        }
    }

    /**
     * Computes RFC 3550 mean consecutive latency delta jitter across ordered successful samples.
     */
    private fun computeRfc3550Jitter(samples: List<Int>): Int {
        if (samples.size < 2) return 0
        var deltaSum = 0L
        for (i in 1 until samples.size) {
            deltaSum += abs(samples[i] - samples[i - 1]).toLong()
        }
        return (deltaSum.toDouble() / (samples.size - 1)).roundToInt()
    }

    private fun computeDataUsedKb(
        uid: Int,
        startRx: Long,
        startTx: Long,
        attemptsMade: Int
    ): Double {
        val endRx = TrafficStats.getUidRxBytes(uid)
        val endTx = TrafficStats.getUidTxBytes(uid)
        val unsupported = TrafficStats.UNSUPPORTED.toLong()

        val totalBytes = if (
            startRx != unsupported &&
            startTx != unsupported &&
            endRx != unsupported &&
            endTx != unsupported
        ) {
            (endRx - startRx).coerceAtLeast(0L) + (endTx - startTx).coerceAtLeast(0L)
        } else {
            // Fallback estimate for kernels/emulators where TrafficStats returns UNSUPPORTED.
            3500L + (attemptsMade * 250L)
        }

        return ((totalBytes / 1024.0) * 10.0).roundToInt() / 10.0
    }

    private fun SwitchLogEntity.toInterruptedOutcome(): ProbeOutcome.Interrupted =
        ProbeOutcome.Interrupted(
            fromNetwork = fromNetwork,
            toNetwork = toNetwork,
            fromIp = fromIp,
            toIp = toIp,
            gapSeconds = gapSeconds
        )

    private data class SingleRequestResult(
        val rttMs: Int?,
        val sawCaptivePortal: Boolean
    )

    companion object {
        const val PRIMARY_PROBE_URL = "https://connectivitycheck.gstatic.com/generate_204"
        const val FALLBACK_PROBE_URL = "https://clients3.google.com/generate_204"
        const val TOTAL_REQUESTS = 10
        const val TOTAL_PROBE_TIMEOUT_MS = 6000L
        const val INTER_REQUEST_DELAY_MS = 300L

        private val sharedOkHttpClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .connectionPool(ConnectionPool(2, 60L, TimeUnit.SECONDS))
                .connectTimeout(1500L, TimeUnit.MILLISECONDS)
                .readTimeout(1500L, TimeUnit.MILLISECONDS)
                .writeTimeout(1500L, TimeUnit.MILLISECONDS)
                .callTimeout(2000L, TimeUnit.MILLISECONDS)
                .retryOnConnectionFailure(false)
                .followRedirects(false)
                .build()
        }
    }
}
