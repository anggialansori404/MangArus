package net.mangdev.mangarus.ota

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateLogicTest {

    private fun info(versionCode: Int) = UpdateInfo(
        version = "0.3.0",
        versionCode = versionCode,
        commit = "abc1234",
        apkPattern = "MangArus-0.3.0-abc1234-ABI-debug.apk",
        notes = "Catatan rilis",
    )

    @Test
    fun updateAvailable_onlyWhenRemoteCodeHigher() {
        assertTrue(UpdateLogic.isUpdateAvailable(currentVersionCode = 9, remote = info(10)))
        assertFalse(UpdateLogic.isUpdateAvailable(currentVersionCode = 10, remote = info(10)))
        assertFalse(UpdateLogic.isUpdateAvailable(currentVersionCode = 11, remote = info(10)))
    }

    @Test
    fun selectAbi_picksFirstSupportedDeviceAbi() {
        assertEquals("arm64-v8a", UpdateLogic.selectAbi(listOf("arm64-v8a", "armeabi-v7a")))
        assertEquals("armeabi-v7a", UpdateLogic.selectAbi(listOf("armeabi-v7a", "armeabi")))
        assertEquals("x86_64", UpdateLogic.selectAbi(listOf("x86_64", "x86")))
        assertNull(UpdateLogic.selectAbi(listOf("riscv64")))
        assertNull(UpdateLogic.selectAbi(emptyList()))
    }

    @Test
    fun apkFileNameAndUrl_substituteAbi() {
        assertEquals(
            "MangArus-0.3.0-abc1234-arm64-v8a-debug.apk",
            info(10).apkFileName("arm64-v8a"),
        )
        assertEquals(
            "https://github.com/anggialansori404/MangArus/releases/download/debug/" +
                "MangArus-0.3.0-abc1234-arm64-v8a-debug.apk",
            info(10).apkUrl("debug", "arm64-v8a"),
        )
    }

    @Test
    fun channel_followsBuildTypeSigner() {
        assertEquals("debug", UpdateLogic.channelForBuildType(isDebugBuild = true))
        assertEquals("release", UpdateLogic.channelForBuildType(isDebugBuild = false))
        assertEquals(
            "https://github.com/anggialansori404/MangArus/releases/download/debug/version.json",
            UpdateLogic.versionJsonUrl("debug"),
        )
        assertEquals(
            "https://github.com/anggialansori404/MangArus/releases/download/release/version.json",
            UpdateLogic.versionJsonUrl("release"),
        )
    }
}
