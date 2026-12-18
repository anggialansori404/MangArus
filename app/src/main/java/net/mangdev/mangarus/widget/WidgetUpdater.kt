package net.mangdev.mangarus.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import kotlinx.coroutines.flow.first
import net.mangdev.mangarus.MainActivity
import net.mangdev.mangarus.R
import net.mangdev.mangarus.data.MeterPreferences
import net.mangdev.mangarus.meter.MeterRepository
import net.mangdev.mangarus.meter.SpeedFormatter
import net.mangdev.mangarus.meter.UsagePermissionHelper
import net.mangdev.mangarus.usage.QuotaCalculator
import net.mangdev.mangarus.usage.UsageFormatter
import net.mangdev.mangarus.usage.UsageRepository
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Builds RemoteViews for the three home-screen widgets from real state only:
 * live meter snapshot, cached NetworkStats usage, and saved preferences.
 * Honest empty/permission states instead of invented numbers.
 */
object WidgetUpdater {

    suspend fun updateAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val liveIds = manager.getAppWidgetIds(
            ComponentName(context, LiveWidgetProvider::class.java),
        )
        val quotaIds = manager.getAppWidgetIds(
            ComponentName(context, QuotaWidgetProvider::class.java),
        )
        val testIds = manager.getAppWidgetIds(
            ComponentName(context, SpeedtestWidgetProvider::class.java),
        )
        if (liveIds.isEmpty() && quotaIds.isEmpty() && testIds.isEmpty()) return

        val prefs = MeterPreferences(context).preferences.first()
        val periodStart = QuotaCalculator.periodStart(LocalDate.now(), prefs.quotaResetDay)
        val usage = if (UsagePermissionHelper.hasUsageStatsPermission(context)) {
            runCatching {
                UsageRepository.getUsage(context, periodStart, forceRefresh = false)
            }.getOrNull()
        } else {
            null
        }
        val meter = MeterRepository.state.value

        if (liveIds.isNotEmpty()) {
            val views = RemoteViews(context.packageName, R.layout.widget_live)
            if (meter.isServiceRunning && !meter.isPausedScreenOff) {
                views.setTextViewText(
                    R.id.widget_live_speed,
                    "▼ ${SpeedFormatter.formatStatusBar(meter.downMbps, prefs.statusBarUnit)} " +
                        prefs.statusBarUnit.label,
                )
                views.setTextViewText(
                    R.id.widget_live_up,
                    "▲ ${SpeedFormatter.formatStatusBar(meter.upMbps, prefs.statusBarUnit)} " +
                        "${prefs.statusBarUnit.label} naik",
                )
            } else {
                views.setTextViewText(
                    R.id.widget_live_speed,
                    if (meter.isPausedScreenOff) "Meter jeda" else "Meter nonaktif",
                )
                views.setTextViewText(R.id.widget_live_up, "Ketuk untuk membuka MangArus")
            }
            views.setTextViewText(
                R.id.widget_live_today,
                when {
                    usage != null ->
                        "Wi-Fi ${UsageFormatter.formatBytes(usage.todayWifiBytes)} · " +
                            "Data ${UsageFormatter.formatBytes(usage.todayMobileBytes)} hari ini"
                    !UsagePermissionHelper.hasUsageStatsPermission(context) ->
                        "Izin akses penggunaan belum aktif"
                    else -> "Pemakaian hari ini belum bisa dibaca"
                },
            )
            views.setOnClickPendingIntent(R.id.widget_root, openAppIntent(context, 0))
            liveIds.forEach { manager.updateAppWidget(it, views) }
        }

        if (quotaIds.isNotEmpty()) {
            val views = RemoteViews(context.packageName, R.layout.widget_quota)
            when {
                prefs.quotaGb <= 0.0 -> {
                    views.setTextViewText(R.id.widget_quota_value, "Belum diatur")
                    views.setProgressBar(R.id.widget_quota_progress, 100, 0, false)
                    views.setTextViewText(
                        R.id.widget_quota_detail,
                        "Ketuk untuk mengatur di Pengaturan",
                    )
                }
                usage == null -> {
                    views.setTextViewText(R.id.widget_quota_value, "—")
                    views.setProgressBar(R.id.widget_quota_progress, 100, 0, false)
                    views.setTextViewText(
                        R.id.widget_quota_detail,
                        "Izin akses penggunaan belum aktif",
                    )
                }
                else -> {
                    val remaining = QuotaCalculator.remainingBytes(
                        prefs.quotaGb,
                        usage.mobileSincePeriodStartBytes,
                    )
                    val fraction = QuotaCalculator.remainingFraction(
                        prefs.quotaGb,
                        usage.mobileSincePeriodStartBytes,
                    ) ?: 0.0
                    val nextReset = QuotaCalculator.nextReset(
                        LocalDate.now(),
                        prefs.quotaResetDay,
                    )
                    val resetText = nextReset.format(
                        DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("id-ID")),
                    )
                    views.setTextViewText(
                        R.id.widget_quota_value,
                        UsageFormatter.formatBytes(remaining),
                    )
                    views.setProgressBar(
                        R.id.widget_quota_progress,
                        100,
                        (fraction * 100).toInt().coerceIn(0, 100),
                        false,
                    )
                    views.setTextViewText(
                        R.id.widget_quota_detail,
                        "dari ${UsageFormatter.formatQuotaGb(prefs.quotaGb)} · reset $resetText",
                    )
                }
            }
            views.setOnClickPendingIntent(R.id.widget_root, openAppIntent(context, 2))
            quotaIds.forEach { manager.updateAppWidget(it, views) }
        }

        if (testIds.isNotEmpty()) {
            val views = RemoteViews(context.packageName, R.layout.widget_speedtest)
            if (prefs.lastSpeedtestAtMs > 0L) {
                views.setTextViewText(
                    R.id.widget_test_value,
                    "▼ ${SpeedFormatter.formatDisplayMbps(prefs.lastSpeedtestDownMbps)} Mbps",
                )
                views.setTextViewText(
                    R.id.widget_test_detail,
                    "▲ ${SpeedFormatter.formatDisplayMbps(prefs.lastSpeedtestUpMbps)} Mbps naik",
                )
            } else {
                views.setTextViewText(R.id.widget_test_value, "Belum ada tes")
                views.setTextViewText(
                    R.id.widget_test_detail,
                    "Hasil tes akan tampil di sini",
                )
            }
            views.setOnClickPendingIntent(R.id.widget_root, openAppIntent(context, 0))
            testIds.forEach { manager.updateAppWidget(it, views) }
        }
    }

    private fun openAppIntent(context: Context, destinationOrdinal: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_DESTINATION, destinationOrdinal)
        }
        return PendingIntent.getActivity(
            context,
            destinationOrdinal,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
