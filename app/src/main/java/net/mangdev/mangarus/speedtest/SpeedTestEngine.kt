package net.mangdev.mangarus.speedtest

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs

enum class SpeedTestPhase { PING, DOWNLOAD, UPLOAD, DONE }

data class SpeedTestProgress(
    val phase: SpeedTestPhase,
    val liveMbps: Double = 0.0,
    val pingMs: Double? = null,
    val jitterMs: Double? = null,
    val loadedLatencyMs: Double? = null,
    val loadedUploadLatencyMs: Double? = null,
    val packetLossPercent: Double? = null,
    val downloadMbps: Double? = null,
    val uploadMbps: Double? = null,
    val bytesUsed: Long = 0L,
)

/**
 * Cloudflare speed test: scheduled small requests for ping/jitter (ICMP is
 * restricted on Android), 4 parallel streams down/up with warm-up discarded
 * and the median window rate reported, loaded latency sampled during the
 * download. Cancellable via [cancel]; failures throw, never fake numbers.
 */
class SpeedTestEngine {

    @Volatile
    private var cancelled = false
    private val activeConnections = ConcurrentLinkedQueue<HttpURLConnection>()

    fun cancel() {
        cancelled = true
        activeConnections.forEach { runCatching { it.disconnect() } }
    }

    suspend fun run(onProgress: (SpeedTestProgress) -> Unit): SpeedTestProgress =
        withContext(Dispatchers.IO) { runInternal(onProgress) }

    private suspend fun runInternal(
        onProgress: (SpeedTestProgress) -> Unit,
    ): SpeedTestProgress {
        cancelled = false

        // --- Ping / jitter ---
        onProgress(SpeedTestProgress(SpeedTestPhase.PING))
        val pings = mutableListOf<Double>()
        var pingFailures = 0
        repeat(PING_COUNT) {
            if (cancelled) throw SpeedTestCancelled()
            runCatching { measurePingMs() }
                .onSuccess { pings += it }
                .onFailure {
                    if (cancelled) throw SpeedTestCancelled()
                    pingFailures++
                }
            delay(120)
        }
        if (pings.isEmpty()) {
            throw IllegalStateException("Server tes tidak bisa dijangkau.")
        }
        val packetLoss = pingFailures * 100.0 / PING_COUNT
        val ping = median(pings)
        val jitter = if (pings.size > 1) {
            pings.zipWithNext { a, b -> abs(b - a) }.average()
        } else {
            0.0
        }
        var progress = SpeedTestProgress(
            phase = SpeedTestPhase.DOWNLOAD,
            pingMs = ping,
            jitterMs = jitter,
            packetLossPercent = packetLoss,
        )
        onProgress(progress)

        // --- Download with loaded-latency sampling ---
        val loadedSamples = ConcurrentLinkedQueue<Double>()
        val (downloadMbps, downloadBytes) = coroutineScope {
            val latencyJob = launch(Dispatchers.IO) {
                delay(2_500)
                while (isActive && !cancelled) {
                    runCatching { loadedSamples += measurePingMs() }
                    delay(1_000)
                }
            }
            val result = runTransfer(download = true) { live ->
                onProgress(progress.copy(liveMbps = live))
            }
            latencyJob.cancel()
            result
        }
        val loaded = if (loadedSamples.isEmpty()) null else median(loadedSamples.toList())
        progress = progress.copy(
            phase = SpeedTestPhase.UPLOAD,
            liveMbps = 0.0,
            loadedLatencyMs = loaded,
            downloadMbps = downloadMbps,
        )
        onProgress(progress)

        // --- Upload with loaded-latency sampling ---
        val loadedUploadSamples = ConcurrentLinkedQueue<Double>()
        val (uploadMbps, uploadBytes) = coroutineScope {
            val latencyJob = launch(Dispatchers.IO) {
                delay(2_500)
                while (isActive && !cancelled) {
                    runCatching { loadedUploadSamples += measurePingMs() }
                    delay(1_000)
                }
            }
            val result = runTransfer(download = false) { live ->
                onProgress(progress.copy(liveMbps = live))
            }
            latencyJob.cancel()
            result
        }
        val loadedUpload = if (loadedUploadSamples.isEmpty()) {
            null
        } else {
            median(loadedUploadSamples.toList())
        }
        progress = progress.copy(
            phase = SpeedTestPhase.DONE,
            liveMbps = uploadMbps,
            uploadMbps = uploadMbps,
            bytesUsed = downloadBytes + uploadBytes,
            loadedUploadLatencyMs = loadedUpload,
        )
        onProgress(progress)
        return progress
    }

    /** Returns median Mbps to total bytes transferred. */
    private suspend fun runTransfer(
        download: Boolean,
        onLive: (Double) -> Unit,
    ): Pair<Double, Long> = coroutineScope {
        val totalBytes = AtomicLong(0)
        val startedAt = System.nanoTime()
        val windowRates = mutableListOf<Double>()
        var lastSampleBytes = 0L
        var lastSampleAt = startedAt

        val sampler = launch(Dispatchers.Default) {
            // Live display ticks every 100ms with EMA smoothing so the gauge
            // glides like Ookla/Cloudflare instead of stepping twice a
            // second. The reported result still uses 500ms window medians.
            var smoothedMbps: Double? = null
            var windowStartBytes = 0L
            var windowStartAt = startedAt
            while (isActive && !cancelled) {
                delay(100)
                val now = System.nanoTime()
                val bytes = totalBytes.get()
                val seconds = (now - lastSampleAt) / 1e9
                if (seconds > 0) {
                    val instantMbps = (bytes - lastSampleBytes) * 8.0 / seconds / 1e6
                    smoothedMbps = smoothedMbps?.let { it + 0.3 * (instantMbps - it) }
                        ?: instantMbps
                    onLive(smoothedMbps)
                }
                val windowSeconds = (now - windowStartAt) / 1e9
                if (windowSeconds >= 0.5) {
                    val windowMbps = (bytes - windowStartBytes) * 8.0 / windowSeconds / 1e6
                    val elapsed = (now - startedAt) / 1e9
                    if (elapsed > WARMUP_SECONDS) windowRates += windowMbps
                    windowStartBytes = bytes
                    windowStartAt = now
                }
                lastSampleBytes = bytes
                lastSampleAt = now
            }
        }

        val streams = (1..STREAMS).map {
            async(Dispatchers.IO) {
                if (download) downloadStream(totalBytes, startedAt)
                else uploadStream(totalBytes, startedAt)
            }
        }
        try {
            streams.awaitAll()
        } finally {
            sampler.cancel()
        }
        if (cancelled) throw SpeedTestCancelled()
        if (windowRates.isEmpty()) {
            throw IllegalStateException("Tidak ada data yang terukur.")
        }
        median(windowRates) to totalBytes.get()
    }

    private fun downloadStream(totalBytes: AtomicLong, startedAt: Long) {
        val buffer = ByteArray(64 * 1024)
        while (!cancelled && elapsedSeconds(startedAt) < TRANSFER_SECONDS) {
            val connection = open("$BASE/__down?bytes=25000000")
            try {
                connection.inputStream.use { input ->
                    while (!cancelled && elapsedSeconds(startedAt) < TRANSFER_SECONDS) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        totalBytes.addAndGet(read.toLong())
                    }
                }
            } catch (e: Exception) {
                // A reset stream reconnects; only cancellation stops the test.
                if (cancelled) throw SpeedTestCancelled()
            } finally {
                activeConnections.remove(connection)
                runCatching { connection.disconnect() }
            }
        }
    }

    private fun uploadStream(totalBytes: AtomicLong, startedAt: Long) {
        val chunk = ByteArray(256 * 1024) { (it % 251).toByte() }
        while (!cancelled && elapsedSeconds(startedAt) < TRANSFER_SECONDS) {
            // Cloudflare __up resets chunked uploads; fixed-length requests
            // (like the web speedtest) complete cleanly. Each request is
            // capped, the loop reopens until the transfer window ends.
            val requestBytes = UPLOAD_REQUEST_BYTES
            val connection = open("$BASE/__up").apply {
                requestMethod = "POST"
                doOutput = true
                setFixedLengthStreamingMode(requestBytes)
                setRequestProperty("Content-Type", "application/octet-stream")
            }
            try {
                connection.outputStream.use { output ->
                    var sent = 0L
                    while (!cancelled && sent < requestBytes &&
                        elapsedSeconds(startedAt) < TRANSFER_SECONDS
                    ) {
                        val toWrite = minOf(chunk.size.toLong(), requestBytes - sent).toInt()
                        output.write(chunk, 0, toWrite)
                        sent += toWrite
                        totalBytes.addAndGet(toWrite.toLong())
                    }
                }
                runCatching { connection.responseCode }
            } catch (e: Exception) {
                if (cancelled) throw SpeedTestCancelled()
                // Reset mid-upload: reconnect and keep measuring.
            } finally {
                activeConnections.remove(connection)
                runCatching { connection.disconnect() }
            }
        }
    }

    private fun measurePingMs(): Double {
        val connection = open("$BASE/__down?bytes=0").apply {
            connectTimeout = 3_000
            readTimeout = 3_000
        }
        try {
            val start = System.nanoTime()
            connection.inputStream.use { it.readBytes() }
            return (System.nanoTime() - start) / 1e6
        } finally {
            activeConnections.remove(connection)
            runCatching { connection.disconnect() }
        }
    }

    private fun open(url: String): HttpURLConnection {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 15_000
            useCaches = false
            setRequestProperty("Cache-Control", "no-store")
            setRequestProperty("User-Agent", "MangArus")
        }
        activeConnections += connection
        return connection
    }

    private fun elapsedSeconds(startedAt: Long): Double =
        (System.nanoTime() - startedAt) / 1e9

    private fun median(values: List<Double>): Double {
        val sorted = values.sorted()
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 1) sorted[mid]
        else (sorted[mid - 1] + sorted[mid]) / 2.0
    }

    class SpeedTestCancelled : Exception("Tes dibatalkan")

    companion object {
        private const val BASE = "https://speed.cloudflare.com"
        private const val STREAMS = 4
        private const val PING_COUNT = 20
        private const val TRANSFER_SECONDS = 10.0
        private const val WARMUP_SECONDS = 2.0
        private const val UPLOAD_REQUEST_BYTES = 10_000_000L
    }
}
