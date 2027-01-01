package net.mangdev.mangarus.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.net.TrafficStats
import android.os.IBinder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Hide-mode live updater: a plain started service (NOT foreground, so no
 * status-bar icon) polling TrafficStats every second and refreshing the
 * panel notification. Android may kill it under memory pressure; the QS
 * tile and app reopen restart it. Battery: same 1s poll as the meter.
 */
class ShadeUpdaterService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        scope.launch {
            var lastRx = TrafficStats.getTotalRxBytes()
            var lastTx = TrafficStats.getTotalTxBytes()
            var lastAt = System.currentTimeMillis()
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
                ShadeNotification.post(this@ShadeUpdaterService, down, up)
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        fun start(context: Context) {
            runCatching {
                context.startService(Intent(context, ShadeUpdaterService::class.java))
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, ShadeUpdaterService::class.java))
        }
    }
}
