package net.mangdev.mangarus.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import net.mangdev.mangarus.MainActivity
import net.mangdev.mangarus.R
import net.mangdev.mangarus.meter.SpeedFormatter

/**
 * Hide-mode shade entry (Boss, 2027-01-01): a plain ongoing notification,
 * NOT a foreground service. IMPORTANCE_MIN keeps it in the shade/quick
 * settings panel with no status-bar icon; that only works because it is
 * not an FGS notification (those get promoted by the system). Refreshed
 * by the QS tile while the panel is open and when the app opens; between
 * refreshes it shows the last measured values.
 */
object ShadeNotification {

    private const val CHANNEL_ID = "mangarus_shade_minimal"
    private const val NOTIFICATION_ID = 1003

    fun post(context: Context, downMbps: Double, upMbps: Double) {
        val manager = context.getSystemService(NotificationManager::class.java)
            ?: return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                "Meter kecepatan (panel)",
                NotificationManager.IMPORTANCE_MIN,
            ).apply {
                description = "Kecepatan di panel notifikasi tanpa ikon status bar"
                setShowBadge(false)
                enableLights(false)
                enableVibration(false)
                setSound(null, null)
            },
        )
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(
                "${SpeedFormatter.formatDisplayMbps(downMbps)} Mbps turun · " +
                    "${SpeedFormatter.formatDisplayMbps(upMbps)} naik",
            )
            .setContentText("MangArus · mode panel (ColorOS)")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setContentIntent(pending)
            .build()
        runCatching { manager.notify(NOTIFICATION_ID, notification) }
    }

    fun cancel(context: Context) {
        context.getSystemService(NotificationManager::class.java)
            ?.cancel(NOTIFICATION_ID)
    }
}
