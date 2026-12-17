package net.mangdev.mangarus.usage

import androidx.compose.runtime.Immutable

import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.content.Context
import android.net.ConnectivityManager
import android.os.RemoteException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import net.mangdev.mangarus.meter.UsagePermissionHelper
import java.time.LocalDate
import java.time.ZoneId

/** Pure bucket-overlap math, unit-tested without Android. */
object UsageBucketMath {
    /**
     * NetworkStats detail buckets are coarse (often ~2 hours) and a bucket
     * that merely overlaps the requested range would otherwise count in
     * full — that made "today" per-app totals overshoot the device total.
     * Prorate bucket bytes by the fraction overlapping the range.
     */
    fun prorateBytes(
        bytes: Long,
        bucketStartMs: Long,
        bucketEndMs: Long,
        rangeStartMs: Long,
        rangeEndMs: Long,
    ): Long {
        if (bytes <= 0L) return 0L
        val bucketDuration = bucketEndMs - bucketStartMs
        if (bucketDuration <= 0L) return bytes
        val overlapStart = maxOf(bucketStartMs, rangeStartMs)
        val overlapEnd = minOf(bucketEndMs, rangeEndMs)
        val overlap = overlapEnd - overlapStart
        if (overlap <= 0L) return 0L
        if (overlap >= bucketDuration) return bytes
        return (bytes.toDouble() * overlap.toDouble() / bucketDuration.toDouble()).toLong()
    }
}

@Immutable
data class DayUsage(
    val date: LocalDate,
    val wifiBytes: Long,
    val mobileBytes: Long,
) {
    val totalBytes: Long get() = wifiBytes + mobileBytes
}

@Immutable
data class AppUsage(
    val uid: Int,
    val label: String,
    val packageName: String?,
    val wifiBytes: Long,
    val mobileBytes: Long,
) {
    val totalBytes: Long get() = wifiBytes + mobileBytes
}

@Immutable
data class UsageSnapshot(
    val todayWifiBytes: Long,
    val todayMobileBytes: Long,
    val last7Days: List<DayUsage>,
    val topAppsToday: List<AppUsage>,
    val mobileSincePeriodStartBytes: Long,
    val periodStart: LocalDate,
    val loadedAtMs: Long,
)

/**
 * Real usage from [NetworkStatsManager]. Needs Usage Access; without it every
 * caller shows an honest permission state instead of numbers.
 *
 * Queries are cached: the service reuses a snapshot for up to an hour, the UI
 * may force a refresh on open but never more than once per 30 seconds, so
 * NetworkStats is never queried per second.
 */
object UsageRepository {

    private const val CACHE_TTL_MS = 60L * 60L * 1000L
    private const val MIN_REFRESH_INTERVAL_MS = 30L * 1000L
    private const val MAX_TOP_APPS = 12

    private val mutex = Mutex()

    @Volatile
    private var cached: UsageSnapshot? = null

    /** Returns null when Usage Access is not granted. Throws on query failure. */
    suspend fun getUsage(
        context: Context,
        periodStart: LocalDate,
        forceRefresh: Boolean = false,
    ): UsageSnapshot? {
        if (!UsagePermissionHelper.hasUsageStatsPermission(context)) {
            cached = null
            return null
        }
        val now = System.currentTimeMillis()
        cached?.takeIf { snapshot ->
            snapshot.periodStart == periodStart &&
                now - snapshot.loadedAtMs < if (forceRefresh) MIN_REFRESH_INTERVAL_MS else CACHE_TTL_MS
        }?.let { return it }

        return mutex.withLock {
            val lockedNow = System.currentTimeMillis()
            cached?.takeIf { snapshot ->
                snapshot.periodStart == periodStart &&
                    lockedNow - snapshot.loadedAtMs <
                    if (forceRefresh) MIN_REFRESH_INTERVAL_MS else CACHE_TTL_MS
            }?.let { return@withLock it }

            val snapshot = withContext(Dispatchers.IO) {
                queryUsage(context.applicationContext, periodStart)
            }
            cached = snapshot
            snapshot
        }
    }

    fun invalidate() {
        cached = null
    }

    @Suppress("DEPRECATION") // TYPE_WIFI/TYPE_MOBILE still work on every API level we support.
    private fun queryUsage(context: Context, periodStart: LocalDate): UsageSnapshot {
        val manager = context.getSystemService(Context.NETWORK_STATS_SERVICE) as NetworkStatsManager
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)

        fun startMs(date: LocalDate): Long = date.atStartOfDay(zone).toInstant().toEpochMilli()

        val days = (6 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            val from = startMs(date)
            val to = if (date == today) System.currentTimeMillis() else startMs(date.plusDays(1))
            DayUsage(
                date = date,
                wifiBytes = queryDeviceTotal(manager, ConnectivityManager.TYPE_WIFI, from, to),
                mobileBytes = queryDeviceTotal(manager, ConnectivityManager.TYPE_MOBILE, from, to),
            )
        }

        val todayStart = startMs(today)
        val nowMs = System.currentTimeMillis()
        val topApps = queryTopApps(context, manager, todayStart, nowMs)
        val mobileSincePeriod = queryDeviceTotal(
            manager,
            ConnectivityManager.TYPE_MOBILE,
            startMs(periodStart),
            nowMs,
        )

        return UsageSnapshot(
            todayWifiBytes = days.last().wifiBytes,
            todayMobileBytes = days.last().mobileBytes,
            last7Days = days,
            topAppsToday = topApps,
            mobileSincePeriodStartBytes = mobileSincePeriod,
            periodStart = periodStart,
            loadedAtMs = System.currentTimeMillis(),
        )
    }

    private fun queryDeviceTotal(
        manager: NetworkStatsManager,
        networkType: Int,
        startMs: Long,
        endMs: Long,
    ): Long {
        if (endMs <= startMs) return 0L
        return try {
            val bucket = manager.querySummaryForDevice(networkType, null, startMs, endMs)
            (bucket.rxBytes.coerceAtLeast(0L) + bucket.txBytes.coerceAtLeast(0L))
        } catch (e: RemoteException) {
            throw IllegalStateException("Statistik jaringan tidak bisa dibaca", e)
        } catch (e: SecurityException) {
            throw IllegalStateException("Statistik jaringan tidak bisa dibaca", e)
        }
    }

    @Suppress("DEPRECATION")
    private fun queryTopApps(
        context: Context,
        manager: NetworkStatsManager,
        startMs: Long,
        endMs: Long,
    ): List<AppUsage> {
        // uid -> [wifiBytes, mobileBytes]
        val byUid = HashMap<Int, LongArray>()
        collectPerUid(manager, ConnectivityManager.TYPE_WIFI, startMs, endMs, byUid, index = 0)
        collectPerUid(manager, ConnectivityManager.TYPE_MOBILE, startMs, endMs, byUid, index = 1)

        val packageManager = context.packageManager
        return byUid.entries
            .filter { (uid, bytes) -> uid >= 0 && bytes[0] + bytes[1] > 0L }
            .sortedByDescending { (_, bytes) -> bytes[0] + bytes[1] }
            .take(MAX_TOP_APPS)
            .map { (uid, bytes) ->
                val packageName = runCatching {
                    packageManager.getPackagesForUid(uid)?.firstOrNull()
                }.getOrNull()
                val label = packageName?.let { pkg ->
                    runCatching {
                        val info = packageManager.getApplicationInfo(pkg, 0)
                        packageManager.getApplicationLabel(info).toString()
                    }.getOrNull()
                } ?: knownSystemUidLabel(uid) ?: "UID $uid"
                AppUsage(
                    uid = uid,
                    label = label,
                    packageName = packageName,
                    wifiBytes = bytes[0],
                    mobileBytes = bytes[1],
                )
            }
    }

    private fun knownSystemUidLabel(uid: Int): String? = when (uid) {
        0 -> "Root"
        1000 -> "Sistem Android"
        1001 -> "Radio"
        1002 -> "Bluetooth"
        1013 -> "Media"
        1027 -> "NFC"
        1036 -> "Log"
        1041 -> "Audio"
        1051 -> "DNS"
        1073 -> "Koneksi jaringan"
        else -> null
    }

    private fun collectPerUid(
        manager: NetworkStatsManager,
        networkType: Int,
        startMs: Long,
        endMs: Long,
        byUid: HashMap<Int, LongArray>,
        index: Int,
    ) {
        val stats: NetworkStats = try {
            // queryDetails (not querySummary) so each bucket carries its own
            // start/end and can be prorated to the requested day window.
            manager.queryDetails(networkType, null, startMs, endMs)
        } catch (e: RemoteException) {
            throw IllegalStateException("Statistik jaringan tidak bisa dibaca", e)
        } catch (e: SecurityException) {
            throw IllegalStateException("Statistik jaringan tidak bisa dibaca", e)
        }
        stats.use { networkStats ->
            val bucket = NetworkStats.Bucket()
            while (networkStats.hasNextBucket()) {
                networkStats.getNextBucket(bucket)
                val rawTotal = bucket.rxBytes.coerceAtLeast(0L) +
                    bucket.txBytes.coerceAtLeast(0L)
                val total = UsageBucketMath.prorateBytes(
                    bytes = rawTotal,
                    bucketStartMs = bucket.startTimeStamp,
                    bucketEndMs = bucket.endTimeStamp,
                    rangeStartMs = startMs,
                    rangeEndMs = endMs,
                )
                if (total <= 0L) continue
                val entry = byUid.getOrPut(bucket.uid) { LongArray(2) }
                entry[index] += total
            }
        }
    }
}
