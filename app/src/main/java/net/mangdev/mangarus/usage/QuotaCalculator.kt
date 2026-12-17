package net.mangdev.mangarus.usage

import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

/** Pure quota-period and warning logic, unit-tested without Android. */
object QuotaCalculator {

    const val BYTES_PER_GB: Long = 1_000_000_000L

    fun quotaBytes(quotaGb: Double): Long =
        if (quotaGb <= 0.0) 0L else (quotaGb * BYTES_PER_GB).toLong()

    private fun effectiveResetDate(yearMonth: YearMonth, resetDay: Int): LocalDate {
        val day = resetDay.coerceIn(1, 31).coerceAtMost(yearMonth.lengthOfMonth())
        return yearMonth.atDay(day)
    }

    /** Start of the quota period containing [today] for a monthly reset on [resetDay]. */
    fun periodStart(today: LocalDate, resetDay: Int): LocalDate {
        val thisMonth = effectiveResetDate(YearMonth.from(today), resetDay)
        return if (!today.isBefore(thisMonth)) {
            thisMonth
        } else {
            effectiveResetDate(YearMonth.from(today).minusMonths(1), resetDay)
        }
    }

    /** First day of the next quota period (the next reset date). */
    fun nextReset(today: LocalDate, resetDay: Int): LocalDate {
        val start = periodStart(today, resetDay)
        return effectiveResetDate(YearMonth.from(start).plusMonths(1), resetDay)
    }

    fun periodKey(periodStart: LocalDate): String = periodStart.toString()

    fun remainingBytes(quotaGb: Double, usedBytes: Long): Long =
        (quotaBytes(quotaGb) - usedBytes).coerceAtLeast(0L)

    /** Remaining fraction in 0.0..1.0, or null when no quota is set. */
    fun remainingFraction(quotaGb: Double, usedBytes: Long): Double? {
        val total = quotaBytes(quotaGb)
        if (total <= 0L) return null
        return remainingBytes(quotaGb, usedBytes).toDouble() / total.toDouble()
    }

    /**
     * Threshold (20 or 5, percent remaining) that should warn now, or null.
     * Each threshold warns once per period: [lastWarnedThreshold] is the lowest
     * threshold already warned in [lastWarnedPeriodKey].
     */
    fun warningThresholdToNotify(
        quotaGb: Double,
        usedBytes: Long,
        warningsEnabled: Boolean,
        currentPeriodKey: String,
        lastWarnedPeriodKey: String,
        lastWarnedThreshold: Int,
    ): Int? {
        if (!warningsEnabled) return null
        val fraction = remainingFraction(quotaGb, usedBytes) ?: return null
        val alreadyWarned = if (lastWarnedPeriodKey == currentPeriodKey) lastWarnedThreshold else Int.MAX_VALUE
        return when {
            fraction <= 0.05 && alreadyWarned > 5 -> 5
            fraction <= 0.20 && alreadyWarned > 20 -> 20
            else -> null
        }
    }
}

/** Indonesian byte formatting with decimal comma (e.g. "18,4 GB"). */
object UsageFormatter {
    private val idLocale: Locale = Locale.forLanguageTag("id-ID")

    fun formatBytes(bytes: Long): String {
        val value = bytes.coerceAtLeast(0L).toDouble()
        return when {
            value >= 1_000_000_000.0 -> String.format(idLocale, "%.1f GB", value / 1_000_000_000.0)
            value >= 100_000_000.0 -> String.format(idLocale, "%.0f MB", value / 1_000_000.0)
            value >= 1_000_000.0 -> String.format(idLocale, "%.1f MB", value / 1_000_000.0)
            value >= 1_000.0 -> String.format(idLocale, "%.0f KB", value / 1_000.0)
            else -> String.format(idLocale, "%.0f B", value)
        }
    }

    /** GB value without unit, one decimal, for chart peak labels. */
    fun formatGbValue(bytes: Long): String =
        String.format(idLocale, "%.1f", bytes.coerceAtLeast(0L).toDouble() / 1_000_000_000.0)

    fun formatQuotaGb(quotaGb: Double): String =
        if (quotaGb % 1.0 == 0.0) {
            String.format(idLocale, "%.0f GB", quotaGb)
        } else {
            String.format(idLocale, "%.1f GB", quotaGb)
        }
}
