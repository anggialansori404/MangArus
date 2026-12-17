package net.mangdev.mangarus.meter

import androidx.compose.runtime.Immutable

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

@Immutable
data class MeterSnapshot(
    val downBytesPerSec: Long = 0L,
    val upBytesPerSec: Long = 0L,
    val downMbps: Double = 0.0,
    val upMbps: Double = 0.0,
    val direction: IndicatorDirection = IndicatorDirection.IDLE,
    val statusBarText: String = "0,0",
    val isServiceRunning: Boolean = false,
    val isPausedScreenOff: Boolean = false,
    val recentDownMbps: List<Float> = emptyList(),
)

object MeterRepository {
    private const val MAX_SPARKLINE_SAMPLES = 60

    private val _state = MutableStateFlow(MeterSnapshot())
    val state: StateFlow<MeterSnapshot> = _state.asStateFlow()

    fun publishSample(
        downBytesPerSec: Long,
        upBytesPerSec: Long,
        indicator: IndicatorOutput,
        pausedScreenOff: Boolean = false,
    ) {
        val downMbps = SpeedFormatter.bytesPerSecToMbps(downBytesPerSec)
        val upMbps = SpeedFormatter.bytesPerSecToMbps(upBytesPerSec)
        _state.update { prev ->
            val updatedSamples = if (pausedScreenOff) {
                prev.recentDownMbps
            } else {
                val next = prev.recentDownMbps + downMbps.toFloat()
                if (next.size > MAX_SPARKLINE_SAMPLES) next.drop(next.size - MAX_SPARKLINE_SAMPLES) else next
            }
            prev.copy(
                downBytesPerSec = downBytesPerSec,
                upBytesPerSec = upBytesPerSec,
                downMbps = downMbps,
                upMbps = upMbps,
                direction = indicator.direction,
                statusBarText = indicator.displayText,
                isServiceRunning = true,
                isPausedScreenOff = pausedScreenOff,
                recentDownMbps = updatedSamples,
            )
        }
    }

    fun setPausedScreenOff(paused: Boolean) {
        _state.update { prev ->
            if (prev.isPausedScreenOff == paused) prev
            else prev.copy(
                isPausedScreenOff = paused,
                downBytesPerSec = if (paused) 0L else prev.downBytesPerSec,
                upBytesPerSec = if (paused) 0L else prev.upBytesPerSec,
                downMbps = if (paused) 0.0 else prev.downMbps,
                upMbps = if (paused) 0.0 else prev.upMbps,
                direction = if (paused) IndicatorDirection.IDLE else prev.direction,
                statusBarText = if (paused) "0,0" else prev.statusBarText,
            )
        }
    }

    fun setServiceStopped() {
        _state.value = MeterSnapshot(isServiceRunning = false)
    }
}
