package net.mangdev.mangarus.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.mangdev.mangarus.speedtest.SpeedTestEntry
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** On-device speedtest history (JSON file, newest first, capped). */
class SpeedTestHistory(context: Context) {
    private val file = File(context.filesDir, "speedtest_history.json")

    suspend fun load(): List<SpeedTestEntry> = withContext(Dispatchers.IO) {
        runCatching {
            if (!file.exists()) return@runCatching emptyList()
            val array = JSONArray(file.readText())
            (0 until array.length()).map { i ->
                val o = array.getJSONObject(i)
                SpeedTestEntry(
                    atMs = o.getLong("atMs"),
                    downloadMbps = o.getDouble("down"),
                    uploadMbps = o.getDouble("up"),
                    pingMs = o.getDouble("ping"),
                    jitterMs = o.optDouble("jitter", 0.0),
                    loadedLatencyMs = if (o.has("loaded") && !o.isNull("loaded")) {
                        o.getDouble("loaded")
                    } else {
                        null
                    },
                    loadedUploadLatencyMs = if (o.has("loadedUp") && !o.isNull("loadedUp")) {
                        o.getDouble("loadedUp")
                    } else {
                        null
                    },
                    packetLossPercent = if (o.has("loss") && !o.isNull("loss")) {
                        o.getDouble("loss")
                    } else {
                        null
                    },
                    networkLabel = o.optString("network", ""),
                    bytesUsed = o.optLong("bytes", 0L),
                )
            }
        }.getOrDefault(emptyList())
    }

    suspend fun save(entries: List<SpeedTestEntry>) = withContext(Dispatchers.IO) {
        val array = JSONArray()
        entries.take(MAX_ENTRIES).forEach { e ->
            array.put(
                JSONObject()
                    .put("atMs", e.atMs)
                    .put("down", e.downloadMbps)
                    .put("up", e.uploadMbps)
                    .put("ping", e.pingMs)
                    .put("jitter", e.jitterMs)
                    .put("loaded", e.loadedLatencyMs ?: JSONObject.NULL)
                    .put("loadedUp", e.loadedUploadLatencyMs ?: JSONObject.NULL)
                    .put("loss", e.packetLossPercent ?: JSONObject.NULL)
                    .put("network", e.networkLabel)
                    .put("bytes", e.bytesUsed),
            )
        }
        runCatching { file.writeText(array.toString()) }
        Unit
    }

    companion object {
        const val MAX_ENTRIES = 50
    }
}
