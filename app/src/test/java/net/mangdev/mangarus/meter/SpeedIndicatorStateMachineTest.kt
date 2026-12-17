package net.mangdev.mangarus.meter

import org.junit.Assert.assertEquals
import org.junit.Test

class SpeedIndicatorStateMachineTest {

    @Test
    fun idleBelowThresholdReturnsIdleZero() {
        val sm = SpeedIndicatorStateMachine()
        val out = sm.update(downMbps = 0.02, upMbps = 0.04, nowMs = 1_000L)
        assertEquals(IndicatorDirection.IDLE, out.direction)
        assertEquals("0,0", out.displayText)
    }

    @Test
    fun downloadDominantFormatsOneDecimalUnderTenAndIntegerTenPlus() {
        val sm = SpeedIndicatorStateMachine()
        val low = sm.update(downMbps = 4.84, upMbps = 0.6, nowMs = 1_000L)
        assertEquals(IndicatorDirection.DOWNLOAD, low.direction)
        assertEquals("4,8", low.displayText)

        val high = sm.update(downMbps = 287.4, upMbps = 12.1, nowMs = 2_000L)
        assertEquals(IndicatorDirection.DOWNLOAD, high.direction)
        assertEquals("287", high.displayText)
    }

    @Test
    fun directionSwitchRequiresTwentyPercentSustainedForTwoSeconds() {
        val sm = SpeedIndicatorStateMachine(hysteresisDurationMs = 2_000L)

        // Start download dominant (<= 0.5 Mbps so balanced disc does not apply)
        assertEquals(IndicatorDirection.DOWNLOAD, sm.update(0.40, 0.10, 0L).direction)

        // Upload is +12.5% (<=20%): must stay DOWNLOAD even past 2s
        assertEquals(IndicatorDirection.DOWNLOAD, sm.update(0.40, 0.45, 1_000L).direction)
        assertEquals(IndicatorDirection.DOWNLOAD, sm.update(0.40, 0.45, 3_500L).direction)

        // Upload exceeds by +50% (>20%): still DOWNLOAD before 2000ms elapses
        assertEquals(IndicatorDirection.DOWNLOAD, sm.update(0.40, 0.60, 4_000L).direction)
        assertEquals(IndicatorDirection.DOWNLOAD, sm.update(0.40, 0.60, 5_500L).direction)

        // Sustained 2000ms -> flips to UPLOAD
        val flipped = sm.update(0.40, 0.60, 6_000L)
        assertEquals(IndicatorDirection.UPLOAD, flipped.direction)
        assertEquals("0,6", flipped.displayText)
    }

    @Test
    fun balancedDiscTriggersWhenBothAboveHalfMbpsAndRatioWithinRange() {
        val sm = SpeedIndicatorStateMachine()
        val out = sm.update(downMbps = 4.0, upMbps = 4.5, nowMs = 1_000L)
        assertEquals(IndicatorDirection.BALANCED, out.direction)
        assertEquals("8,5", out.displayText)
    }

    @Test
    fun lowSymmetricTrafficUnderHalfMbpsDoesNotTriggerBalanced() {
        val sm = SpeedIndicatorStateMachine()
        val out = sm.update(downMbps = 0.4, upMbps = 0.4, nowMs = 1_000L)
        assertEquals(IndicatorDirection.DOWNLOAD, out.direction)
        assertEquals("0,4", out.displayText)
    }
}
