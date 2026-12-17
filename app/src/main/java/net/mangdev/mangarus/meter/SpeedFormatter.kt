package net.mangdev.mangarus.meter

import java.util.Locale
import kotlin.math.roundToInt

enum class SpeedUnit(val label: String) {
    MBPS("Mbps"),
    MB_PER_SEC("MB/s"),
    KB_PER_SEC("KB/s"),
    KBPS("Kbps"),
}

object SpeedFormatter {
    private val idLocale: Locale = Locale.forLanguageTag("id-ID")

    fun bytesPerSecToMbps(bytesPerSec: Long): Double {
        if (bytesPerSec <= 0L) return 0.0
        return bytesPerSec * 8.0 / 1_000_000.0
    }

    /**
     * Status-bar number without unit:
     * - Under 10 Mbps: 1 decimal place with Indonesian comma (e.g. "0,0", "4,8").
     * - 10 Mbps and above: rounded whole number (e.g. "12", "287") to stay legible in 24dp slot.
     */
    fun formatStatusBarMbps(mbps: Double): String =
        formatStatusBar(mbps, SpeedUnit.MBPS)

    /**
     * Status-bar number in the chosen unit, compact enough for the icon slot:
     * under 10 one decimal ("0,0", "6,7"), under 1000 whole ("53", "662"),
     * 1000 and above in thousands ("6,6k", "53k").
     */
    fun formatStatusBar(mbps: Double, unit: SpeedUnit): String {
        val converted = when (unit) {
            SpeedUnit.MBPS -> mbps
            SpeedUnit.MB_PER_SEC -> mbps / 8.0
            SpeedUnit.KB_PER_SEC -> mbps * 125.0
            SpeedUnit.KBPS -> mbps * 1_000.0
        }
        val clamped = if (converted < 0.05) 0.0 else converted
        return when {
            clamped < 10.0 -> String.format(idLocale, "%.1f", clamped)
            clamped < 1_000.0 -> clamped.roundToInt().toString()
            clamped < 10_000.0 -> String.format(idLocale, "%.1fk", clamped / 1_000.0)
            else -> "${(clamped / 1_000.0).roundToInt()}k"
        }
    }

    /**
     * Notification and in-app Mbps number with Indonesian comma.
     */
    fun formatDisplayMbps(mbps: Double): String {
        val clamped = if (mbps < 0.05) 0.0 else mbps
        return String.format(idLocale, "%.1f", clamped)
    }
}
