package net.mangdev.mangarus.speedtest

import androidx.compose.runtime.Immutable

/** Bufferbloat grade from loaded-minus-idle latency (ms). */
enum class BufferbloatGrade(val letter: String, val label: String) {
    A("A", "sangat baik"),
    B("B", "baik"),
    C("C", "cukup"),
    D("D", "buruk"),
    F("F", "sangat buruk"),
    ;

    companion object {
        fun fromDeltaMs(deltaMs: Double): BufferbloatGrade = when {
            deltaMs <= 30.0 -> A
            deltaMs <= 60.0 -> B
            deltaMs <= 100.0 -> C
            deltaMs <= 200.0 -> D
            else -> F
        }
    }
}

@Immutable
data class SpeedTestEntry(
    val atMs: Long,
    val downloadMbps: Double,
    val uploadMbps: Double,
    val pingMs: Double,
    val jitterMs: Double,
    val loadedLatencyMs: Double?,
    val loadedUploadLatencyMs: Double? = null,
    val packetLossPercent: Double? = null,
    val networkLabel: String,
    val bytesUsed: Long,
) {
    /** Worst loaded-minus-idle delta across download and upload. */
    val worstDeltaMs: Double?
        get() = listOfNotNull(loadedLatencyMs, loadedUploadLatencyMs)
            .maxOrNull()?.minus(pingMs)

    val grade: BufferbloatGrade?
        get() = worstDeltaMs?.let { BufferbloatGrade.fromDeltaMs(it) }
}
