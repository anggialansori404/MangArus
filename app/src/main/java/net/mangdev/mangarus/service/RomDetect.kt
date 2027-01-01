package net.mangdev.mangarus.service

import android.os.Build
import net.mangdev.mangarus.data.IconMode

/** Broad ColorOS detection; custom ROMs spoof manufacturer/brand. */
object RomDetect {
    fun isColorOs(): Boolean {
        val haystack = listOf(
            Build.MANUFACTURER, Build.BRAND, Build.FINGERPRINT,
            Build.DISPLAY, Build.PRODUCT, Build.DEVICE,
        ).joinToString(" ").lowercase()
        return listOf("oppo", "oplus", "oneplus", "realme", "coloros")
            .any { it in haystack }
    }

    /**
     * Effective hide decision. SHOW always wins over auto-detection so a
     * user with an LSPosed icon module gets the normal number back
     * (Boss, 2027-01-02); HIDE always hides; AUTO hides only on ColorOS.
     */
    fun hideIcon(mode: IconMode): Boolean = when (mode) {
        IconMode.HIDE -> true
        IconMode.SHOW -> false
        IconMode.AUTO -> isColorOs()
    }
}
