package net.mangdev.mangarus.service

import android.os.Build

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
}
