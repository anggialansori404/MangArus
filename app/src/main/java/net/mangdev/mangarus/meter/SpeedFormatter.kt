package net.mangdev.mangarus.meter

import java.util.Locale
import kotlin.math.roundToInt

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
    fun formatStatusBarMbps(mbps: Double): String {
        val clamped = if (mbps < 0.05) 0.0 else mbps
        return if (clamped < 10.0) {
            String.format(idLocale, "%.1f", clamped)
        } else {
            clamped.roundToInt().toString()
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
