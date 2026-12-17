package net.mangdev.mangarus.ota

import androidx.compose.runtime.Immutable

import android.content.Context
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

@Immutable
data class UpdateInfo(
    val version: String,
    val versionCode: Int,
    val commit: String,
    /** APK filename pattern from version.json, containing the literal "ABI". */
    val apkPattern: String,
    val notes: String,
) {
    fun apkFileName(abi: String): String = apkPattern.replace("ABI", abi)

    fun apkUrl(channel: String, abi: String): String =
        "https://github.com/anggialansori404/MangArus/releases/download/$channel/${apkFileName(abi)}"
}

/** Pure update-decision logic, unit-tested without Android. */
object UpdateLogic {

    val SUPPORTED_ABIS = listOf("arm64-v8a", "armeabi-v7a", "x86_64")

    fun parseVersionJson(json: String): UpdateInfo {
        val obj = JSONObject(json)
        return UpdateInfo(
            version = obj.optString("version"),
            versionCode = obj.optInt("versionCode", 0),
            commit = obj.optString("commit"),
            apkPattern = obj.optString("apk"),
            notes = obj.optString("notes"),
        )
    }

    fun isUpdateAvailable(currentVersionCode: Int, remote: UpdateInfo): Boolean =
        remote.versionCode > currentVersionCode &&
            remote.version.isNotBlank() &&
            remote.apkPattern.contains("ABI")

    /** First device ABI we publish a split APK for, or null if none match. */
    fun selectAbi(deviceAbis: List<String>): String? =
        deviceAbis.firstOrNull { it in SUPPORTED_ABIS }

    /**
     * OTA channel for a build type. Debug and release APKs have different
     * signers and Android refuses cross-signed updates, so a build only ever
     * updates from its own channel: debug -> "debug" prerelease tag,
     * release -> "release" tag (published once release signing exists).
     */
    fun channelForBuildType(isDebugBuild: Boolean): String =
        if (isDebugBuild) "debug" else "release"

    fun versionJsonUrl(channel: String): String =
        "https://github.com/anggialansori404/MangArus/releases/download/$channel/version.json"
}

/**
 * OTA updates from GitHub releases, channel-matched to this build's signer
 * (see [UpdateLogic.channelForBuildType]): `version.json` for the check,
 * split APK for the download. No auto-download — the user confirms in the
 * popup first.
 */
object UpdateManager {

    /** Channel this build updates from, baked in per build type. */
    val channel: String = net.mangdev.mangarus.BuildConfig.UPDATE_CHANNEL

    suspend fun checkForUpdate(): UpdateInfo = withContext(Dispatchers.IO) {
        val connection = openConnection(UpdateLogic.versionJsonUrl(channel))
        try {
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            UpdateLogic.parseVersionJson(body)
        } finally {
            connection.disconnect()
        }
    }

    fun deviceAbi(): String? = UpdateLogic.selectAbi(Build.SUPPORTED_ABIS.toList())

    /**
     * Downloads [url] into cacheDir/updates, reporting progress as
     * (downloadedBytes, totalBytes) with totalBytes = -1 when unknown.
     * Partial files are deleted on cancel or error.
     */
    suspend fun downloadApk(
        context: Context,
        url: String,
        fileName: String,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val target = File(dir, fileName)
        val partial = File(dir, "$fileName.part")
        partial.delete()

        val connection = openConnection(url)
        try {
            val total = connection.contentLengthLong
            var downloaded = 0L
            connection.inputStream.use { input ->
                partial.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        onProgress(downloaded, total)
                    }
                }
            }
            if (downloaded <= 0L) {
                throw IllegalStateException("Unduhan kosong, coba lagi.")
            }
            if (total > 0L && downloaded != total) {
                throw IllegalStateException("Unduhan tidak lengkap, coba lagi.")
            }
            target.delete()
            if (!partial.renameTo(target)) {
                partial.copyTo(target, overwrite = true)
                partial.delete()
            }
            target
        } catch (e: Exception) {
            partial.delete()
            throw e
        } finally {
            connection.disconnect()
        }
    }

    private fun openConnection(url: String): HttpURLConnection {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.instanceFollowRedirects = true
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        connection.setRequestProperty("User-Agent", "MangArus-OTA")
        val code = connection.responseCode
        if (code !in 200..299) {
            connection.disconnect()
            throw IllegalStateException("Server pembaruan menjawab $code, coba lagi nanti.")
        }
        return connection
    }
}
