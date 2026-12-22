package net.mangdev.mangarus

import net.mangdev.mangarus.speedtest.BufferbloatGrade
import net.mangdev.mangarus.speedtest.NetworkInfoProvider
import org.junit.Assert.assertEquals
import org.junit.Test

class SpeedTestV2Test {
    @Test
    fun gradeThresholds() {
        assertEquals(BufferbloatGrade.A, BufferbloatGrade.fromDeltaMs(15.0))
        assertEquals(BufferbloatGrade.A, BufferbloatGrade.fromDeltaMs(30.0))
        assertEquals(BufferbloatGrade.B, BufferbloatGrade.fromDeltaMs(45.0))
        assertEquals(BufferbloatGrade.C, BufferbloatGrade.fromDeltaMs(80.0))
        assertEquals(BufferbloatGrade.D, BufferbloatGrade.fromDeltaMs(150.0))
        assertEquals(BufferbloatGrade.F, BufferbloatGrade.fromDeltaMs(500.0))
    }

    @Test
    fun maskIp() {
        assertEquals("36.85.xxx.xxx", NetworkInfoProvider.maskIp("36.85.12.34"))
        assertEquals("2404:6800:…", NetworkInfoProvider.maskIp("2404:6800:4001::1"))
    }
}

class ProviderNameTest {
    @org.junit.Test
    fun indonesianProviders() {
        org.junit.Assert.assertEquals(
            "Telkom Indonesia (IndiHome)",
            net.mangdev.mangarus.speedtest.NetworkInfoProvider
                .cleanProviderName("PT Telekomunikasi Indonesia", isWifi = true),
        )
        org.junit.Assert.assertEquals(
            "Telkomsel",
            net.mangdev.mangarus.speedtest.NetworkInfoProvider
                .cleanProviderName("PT Telekomunikasi Selular", isWifi = false),
        )
        org.junit.Assert.assertEquals(
            "Biznet",
            net.mangdev.mangarus.speedtest.NetworkInfoProvider
                .cleanProviderName("Biznet Networks", isWifi = true),
        )
    }
}
