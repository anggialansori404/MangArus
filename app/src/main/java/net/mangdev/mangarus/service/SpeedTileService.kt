package net.mangdev.mangarus.service

import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import android.net.TrafficStats
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import net.mangdev.mangarus.MainActivity
import net.mangdev.mangarus.R
import net.mangdev.mangarus.meter.SpeedFormatter

/**
 * Quick Settings tile: the ColorOS surface (Boss, 2027-01-01). ColorOS
 * replaces notification small icons with the app icon and Android promotes
 * foreground-service notifications, so no status-bar number can exist
 * there. In hide mode the FGS does not run at all; this tile polls
 * TrafficStats once a second only while the QS panel is listening.
 */
class SpeedTileService : TileService() {

    private var scope: CoroutineScope? = null
    private var job: Job? = null

    override fun onStartListening() {
        super.onStartListening()
        ShadeUpdaterService.start(this)
        val tileScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        scope = tileScope
        job = tileScope.launch {
            var lastRx = TrafficStats.getTotalRxBytes()
            var lastTx = TrafficStats.getTotalTxBytes()
            var lastAt = System.currentTimeMillis()
            updateTile(0.0, 0.0)
            while (isActive) {
                delay(1000)
                val rx = TrafficStats.getTotalRxBytes()
                val tx = TrafficStats.getTotalTxBytes()
                val now = System.currentTimeMillis()
                val seconds = ((now - lastAt).coerceAtLeast(1)) / 1000.0
                val down = if (rx >= lastRx) (rx - lastRx) * 8.0 / seconds / 1_000_000.0 else 0.0
                val up = if (tx >= lastTx) (tx - lastTx) * 8.0 / seconds / 1_000_000.0 else 0.0
                lastRx = rx
                lastTx = tx
                lastAt = now
                updateTile(down, up)
                ShadeNotification.post(this@SpeedTileService, down, up)
            }
        }
    }

    override fun onStopListening() {
        job?.cancel()
        scope?.cancel()
        job = null
        scope = null
        super.onStopListening()
    }

    override fun onClick() {
        super.onClick()
        val intent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= 34) {
            val pending = PendingIntent.getActivity(
                this, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            startActivityAndCollapse(pending)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }

    private fun updateTile(downMbps: Double, upMbps: Double) {
        val tile = qsTile ?: return
        tile.state = Tile.STATE_ACTIVE
        // ColorOS small QS tiles render icon + label only; the subtitle
        // never shows (Boss photo 2027-01-01). Speed goes in the label.
        tile.label = "▼ ${SpeedFormatter.formatDisplayMbps(downMbps)} Mbps"
        tile.icon = Icon.createWithResource(this, R.drawable.ic_launcher_monochrome)
        if (Build.VERSION.SDK_INT >= 29) {
            tile.subtitle = "MangArus ▲ ${SpeedFormatter.formatDisplayMbps(upMbps)} Mbps"
        }
        if (Build.VERSION.SDK_INT >= 30) {
            tile.stateDescription =
                "Turun ${SpeedFormatter.formatDisplayMbps(downMbps)} Mbps, " +
                "naik ${SpeedFormatter.formatDisplayMbps(upMbps)} Mbps"
        }
        tile.updateTile()
    }
}
