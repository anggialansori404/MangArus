package net.mangdev.mangarus.usage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class QuotaCalculatorTest {

    @Test
    fun periodStart_onResetDay_startsToday() {
        assertEquals(
            LocalDate.of(2026, 12, 17),
            QuotaCalculator.periodStart(LocalDate.of(2026, 12, 17), resetDay = 17),
        )
    }

    @Test
    fun periodStart_afterResetDay_startsThisMonth() {
        assertEquals(
            LocalDate.of(2026, 12, 1),
            QuotaCalculator.periodStart(LocalDate.of(2026, 12, 17), resetDay = 1),
        )
    }

    @Test
    fun periodStart_beforeResetDay_startsLastMonth() {
        assertEquals(
            LocalDate.of(2026, 11, 25),
            QuotaCalculator.periodStart(LocalDate.of(2026, 12, 17), resetDay = 25),
        )
    }

    @Test
    fun periodStart_resetDay31_clampsToFebruaryLength() {
        // 2027 is not a leap year: February reset lands on the 28th.
        assertEquals(
            LocalDate.of(2027, 2, 28),
            QuotaCalculator.periodStart(LocalDate.of(2027, 3, 5), resetDay = 31),
        )
        assertEquals(
            LocalDate.of(2027, 3, 31),
            QuotaCalculator.nextReset(LocalDate.of(2027, 3, 5), resetDay = 31),
        )
    }

    @Test
    fun remaining_neverNegative() {
        assertEquals(0L, QuotaCalculator.remainingBytes(10.0, 12_000_000_000L))
        assertEquals(0.0, QuotaCalculator.remainingFraction(10.0, 12_000_000_000L)!!, 0.0001)
    }

    @Test
    fun warning_at20Percent_oncePerPeriod() {
        val used = 8_100_000_000L // 19% of 10 GB remaining
        assertEquals(
            20,
            QuotaCalculator.warningThresholdToNotify(
                quotaGb = 10.0,
                usedBytes = used,
                warningsEnabled = true,
                currentPeriodKey = "2026-12-01",
                lastWarnedPeriodKey = "",
                lastWarnedThreshold = 0,
            ),
        )
        // Already warned at 20 this period: no repeat.
        assertNull(
            QuotaCalculator.warningThresholdToNotify(
                quotaGb = 10.0,
                usedBytes = used,
                warningsEnabled = true,
                currentPeriodKey = "2026-12-01",
                lastWarnedPeriodKey = "2026-12-01",
                lastWarnedThreshold = 20,
            ),
        )
        // A warning from a previous period does not suppress this period.
        assertEquals(
            20,
            QuotaCalculator.warningThresholdToNotify(
                quotaGb = 10.0,
                usedBytes = used,
                warningsEnabled = true,
                currentPeriodKey = "2027-01-01",
                lastWarnedPeriodKey = "2026-12-01",
                lastWarnedThreshold = 20,
            ),
        )
    }

    @Test
    fun warning_at5Percent_after20PercentWarning() {
        assertEquals(
            5,
            QuotaCalculator.warningThresholdToNotify(
                quotaGb = 10.0,
                usedBytes = 9_600_000_000L, // 4% remaining
                warningsEnabled = true,
                currentPeriodKey = "2026-12-01",
                lastWarnedPeriodKey = "2026-12-01",
                lastWarnedThreshold = 20,
            ),
        )
    }

    @Test
    fun warning_noneWhenDisabledOrNoQuotaOrPlentyLeft() {
        assertNull(
            QuotaCalculator.warningThresholdToNotify(
                quotaGb = 10.0,
                usedBytes = 9_900_000_000L,
                warningsEnabled = false,
                currentPeriodKey = "2026-12-01",
                lastWarnedPeriodKey = "",
                lastWarnedThreshold = 0,
            ),
        )
        assertNull(
            QuotaCalculator.warningThresholdToNotify(
                quotaGb = 0.0,
                usedBytes = 9_900_000_000L,
                warningsEnabled = true,
                currentPeriodKey = "2026-12-01",
                lastWarnedPeriodKey = "",
                lastWarnedThreshold = 0,
            ),
        )
        assertNull(
            QuotaCalculator.warningThresholdToNotify(
                quotaGb = 10.0,
                usedBytes = 1_000_000_000L,
                warningsEnabled = true,
                currentPeriodKey = "2026-12-01",
                lastWarnedPeriodKey = "",
                lastWarnedThreshold = 0,
            ),
        )
    }
}

class UsageFormatterTest {

    @Test
    fun formatBytes_indonesianComma() {
        assertEquals("18,4 GB", UsageFormatter.formatBytes(18_400_000_000L))
        assertEquals("1,2 GB", UsageFormatter.formatBytes(1_200_000_000L))
        assertEquals("512 MB", UsageFormatter.formatBytes(512_000_000L))
        assertEquals("4,8 MB", UsageFormatter.formatBytes(4_800_000L))
        assertEquals("0 B", UsageFormatter.formatBytes(0L))
    }

    @Test
    fun formatQuotaGb_wholeAndFraction() {
        assertEquals("25 GB", UsageFormatter.formatQuotaGb(25.0))
        assertEquals("2,5 GB", UsageFormatter.formatQuotaGb(2.5))
    }
}

class UsageBucketMathTest {

    @org.junit.Test
    fun prorate_fullOverlap_countsAll() {
        org.junit.Assert.assertEquals(
            1_000L,
            UsageBucketMath.prorateBytes(1_000L, 0L, 100L, 0L, 100L),
        )
    }

    @org.junit.Test
    fun prorate_halfOverlap_countsHalf() {
        // Bucket 0..100, range starts halfway: only half counts toward today.
        org.junit.Assert.assertEquals(
            500L,
            UsageBucketMath.prorateBytes(1_000L, 0L, 100L, 50L, 200L),
        )
    }

    @org.junit.Test
    fun prorate_noOverlap_countsZero() {
        org.junit.Assert.assertEquals(
            0L,
            UsageBucketMath.prorateBytes(1_000L, 0L, 100L, 100L, 200L),
        )
    }
}

class SpeedUnitFormatterTest {

    @org.junit.Test
    fun statusBar_unitsConvertAndCompact() {
        val f = net.mangdev.mangarus.meter.SpeedFormatter
        val u = net.mangdev.mangarus.meter.SpeedUnit::class
        org.junit.Assert.assertEquals(
            "53", f.formatStatusBar(53.0, net.mangdev.mangarus.meter.SpeedUnit.MBPS),
        )
        org.junit.Assert.assertEquals(
            "6,6", f.formatStatusBar(53.0, net.mangdev.mangarus.meter.SpeedUnit.MB_PER_SEC),
        )
        org.junit.Assert.assertEquals(
            "6,6k", f.formatStatusBar(53.0, net.mangdev.mangarus.meter.SpeedUnit.KB_PER_SEC),
        )
        org.junit.Assert.assertEquals(
            "53k", f.formatStatusBar(53.0, net.mangdev.mangarus.meter.SpeedUnit.KBPS),
        )
        org.junit.Assert.assertEquals(
            "0,0", f.formatStatusBar(0.0, net.mangdev.mangarus.meter.SpeedUnit.KB_PER_SEC),
        )
        org.junit.Assert.assertNotNull(u)
    }
}
