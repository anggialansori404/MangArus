package net.mangdev.mangarus.meter

enum class IndicatorDirection {
    IDLE,
    DOWNLOAD,
    UPLOAD,
    BALANCED,
}

data class IndicatorOutput(
    val direction: IndicatorDirection,
    val displayText: String,
)

/**
 * Stateful anti-flicker hysteresis state machine for the dynamic status-bar speed indicator.
 *
 * Rules (locked v11-v13):
 * - Idle: both directions < 0.05 Mbps -> IDLE ("0,0").
 * - Balanced: both directions > 0.5 Mbps and ratio within [0.8, 1.25] -> BALANCED (combined total).
 * - Dominant direction switch requires the opposite direction to exceed current by >20%
 *   sustained for at least [hysteresisDurationMs] (default 2000 ms).
 */
class SpeedIndicatorStateMachine(
    private val hysteresisDurationMs: Long = 2_000L,
) {
    private var activeDominant: IndicatorDirection = IndicatorDirection.DOWNLOAD
    private var challengerDirection: IndicatorDirection? = null
    private var challengerSinceMs: Long? = null

    fun update(
        downMbps: Double,
        upMbps: Double,
        nowMs: Long,
        unit: SpeedUnit = SpeedUnit.MBPS,
    ): IndicatorOutput {
        if (downMbps < IDLE_THRESHOLD_MBPS && upMbps < IDLE_THRESHOLD_MBPS) {
            resetChallenger()
            activeDominant = IndicatorDirection.DOWNLOAD
            return IndicatorOutput(
                direction = IndicatorDirection.IDLE,
                displayText = SpeedFormatter.formatStatusBar(0.0, unit),
            )
        }

        if (isBalanced(downMbps, upMbps)) {
            resetChallenger()
            return IndicatorOutput(
                direction = IndicatorDirection.BALANCED,
                displayText = SpeedFormatter.formatStatusBar(downMbps + upMbps, unit),
            )
        }

        val currentDominant = resolveDominantWithHysteresis(downMbps, upMbps, nowMs)
        val shownValue = when (currentDominant) {
            IndicatorDirection.UPLOAD -> upMbps
            else -> downMbps
        }
        return IndicatorOutput(
            direction = currentDominant,
            displayText = SpeedFormatter.formatStatusBar(shownValue, unit),
        )
    }

    fun reset() {
        activeDominant = IndicatorDirection.DOWNLOAD
        resetChallenger()
    }

    private fun resolveDominantWithHysteresis(
        downMbps: Double,
        upMbps: Double,
        nowMs: Long,
    ): IndicatorDirection {
        val wantsUpload = upMbps > downMbps * HYSTERESIS_RATIO
        val wantsDownload = downMbps > upMbps * HYSTERESIS_RATIO

        val target = when (activeDominant) {
            IndicatorDirection.DOWNLOAD -> if (wantsUpload) IndicatorDirection.UPLOAD else null
            IndicatorDirection.UPLOAD -> if (wantsDownload) IndicatorDirection.DOWNLOAD else null
            else -> if (upMbps > downMbps * HYSTERESIS_RATIO) IndicatorDirection.UPLOAD else IndicatorDirection.DOWNLOAD
        }

        if (target == null) {
            resetChallenger()
            return activeDominant
        }

        if (challengerDirection != target) {
            challengerDirection = target
            challengerSinceMs = nowMs
            return activeDominant
        }

        val startedAt = challengerSinceMs ?: nowMs
        if (nowMs - startedAt >= hysteresisDurationMs) {
            activeDominant = target
            resetChallenger()
        }
        return activeDominant
    }

    private fun resetChallenger() {
        challengerDirection = null
        challengerSinceMs = null
    }

    private fun isBalanced(downMbps: Double, upMbps: Double): Boolean {
        if (downMbps <= BALANCED_MIN_MBPS || upMbps <= BALANCED_MIN_MBPS) return false
        val ratio = downMbps / upMbps
        return ratio in BALANCED_MIN_RATIO..BALANCED_MAX_RATIO
    }

    companion object {
        private const val IDLE_THRESHOLD_MBPS = 0.05
        private const val BALANCED_MIN_MBPS = 0.5
        private const val BALANCED_MIN_RATIO = 0.8
        private const val BALANCED_MAX_RATIO = 1.25
        private const val HYSTERESIS_RATIO = 1.20
    }
}
