package net.mangdev.mangarus.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.net.TrafficStats
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.PowerManager
import android.os.Process
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.IconCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import net.mangdev.mangarus.MainActivity
import net.mangdev.mangarus.R
import net.mangdev.mangarus.data.AppPreferences
import net.mangdev.mangarus.data.MeterPreferences
import net.mangdev.mangarus.meter.IndicatorDirection
import net.mangdev.mangarus.meter.IndicatorOutput
import net.mangdev.mangarus.meter.MeterRepository
import net.mangdev.mangarus.meter.SpeedFormatter
import net.mangdev.mangarus.meter.SpeedIndicatorStateMachine
import net.mangdev.mangarus.meter.StatusBarIconRenderer
import net.mangdev.mangarus.meter.UsagePermissionHelper

/**
 * Lightweight foreground service polling TrafficStats once per second (screen-on by default)
 * with zero wakelocks and redraw-guarded 2-line persistent notification.
 */
class MeterService : Service() {

    private lateinit var notificationManager: NotificationManager
    private lateinit var powerManager: PowerManager
    private lateinit var preferences: MeterPreferences

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var meterThread: HandlerThread
    private lateinit var meterHandler: Handler

    private val stateMachine = SpeedIndicatorStateMachine()
    private val iconRenderer = StatusBarIconRenderer()

    @Volatile
    private var currentPrefs = AppPreferences()

    @Volatile
    private var isScreenOn = true

    private var prevRxBytes = -1L
    private var prevTxBytes = -1L
    private var prevSampleElapsedMs = 0L
    private var lastRenderedKey: String? = null
    private var isPolling = false

    private val contentPendingIntent: PendingIntent by lazy {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    isScreenOn = false
                    meterHandler.post { handleScreenStateChanged() }
                }
                Intent.ACTION_SCREEN_ON -> {
                    isScreenOn = true
                    meterHandler.post { handleScreenStateChanged() }
                }
            }
        }
    }

    private val pollRunnable = object : Runnable {
        override fun run() {
            if (!shouldPollNow()) {
                isPolling = false
                return
            }
            sampleAndDispatch()
            meterHandler.postDelayed(this, POLL_INTERVAL_MS)
        }
    }

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(NotificationManager::class.java)
        powerManager = getSystemService(PowerManager::class.java)
        preferences = MeterPreferences(applicationContext)

        isScreenOn = powerManager.isInteractive
        createNotificationChannel()

        meterThread = HandlerThread("MangArusMeter", Process.THREAD_PRIORITY_BACKGROUND).apply {
            start()
        }
        meterHandler = Handler(meterThread.looper)

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        ContextCompat.registerReceiver(this, screenReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)

        serviceScope.launch {
            preferences.preferences.collectLatest { prefs ->
                currentPrefs = prefs
                if (!prefs.meterEnabled) {
                    stopSelfSafely()
                    return@collectLatest
                }
                meterHandler.post {
                    handleScreenStateChanged()
                    refreshNotificationIfNeeded(
                        downMbps = MeterRepository.state.value.downMbps,
                        upMbps = MeterRepository.state.value.upMbps,
                        indicator = IndicatorOutput(
                            direction = MeterRepository.state.value.direction,
                            displayText = MeterRepository.state.value.statusBarText,
                        ),
                    )
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelfSafely()
            return START_NOT_STICKY
        }

        val initialIndicator = IndicatorOutput(IndicatorDirection.IDLE, "0,0")
        val initialNotif = buildNotification(0.0, 0.0, initialIndicator)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                initialNotif,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NOTIFICATION_ID, initialNotif)
        }

        meterHandler.post { handleScreenStateChanged() }
        return START_STICKY
    }

    override fun onDestroy() {
        isPolling = false
        meterHandler.removeCallbacksAndMessages(null)
        meterThread.quitSafely()
        runCatching { unregisterReceiver(screenReceiver) }
        serviceScope.cancel()
        MeterRepository.setServiceStopped()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun shouldPollNow(): Boolean {
        return currentPrefs.meterEnabled && (!currentPrefs.screenOnOnly || isScreenOn)
    }

    private fun handleScreenStateChanged() {
        if (shouldPollNow()) {
            if (!isPolling) {
                isPolling = true
                resetTrafficBaseline()
                stateMachine.reset()
                MeterRepository.setPausedScreenOff(false)
                meterHandler.removeCallbacks(pollRunnable)
                meterHandler.postDelayed(pollRunnable, POLL_INTERVAL_MS)
            }
        } else {
            isPolling = false
            meterHandler.removeCallbacks(pollRunnable)
            stateMachine.reset()
            MeterRepository.setPausedScreenOff(true)
            refreshNotificationIfNeeded(
                downMbps = 0.0,
                upMbps = 0.0,
                indicator = IndicatorOutput(IndicatorDirection.IDLE, "0,0"),
            )
        }
    }

    private fun resetTrafficBaseline() {
        prevRxBytes = TrafficStats.getTotalRxBytes()
        prevTxBytes = TrafficStats.getTotalTxBytes()
        prevSampleElapsedMs = SystemClock.elapsedRealtime()
    }

    private fun sampleAndDispatch() {
        val nowElapsed = SystemClock.elapsedRealtime()
        val rx = TrafficStats.getTotalRxBytes()
        val tx = TrafficStats.getTotalTxBytes()

        val unsupported = TrafficStats.UNSUPPORTED.toLong()
        val deltaRx = if (rx != unsupported && prevRxBytes != unsupported && prevRxBytes >= 0L && rx >= prevRxBytes) {
            rx - prevRxBytes
        } else {
            0L
        }
        val deltaTx = if (tx != unsupported && prevTxBytes != unsupported && prevTxBytes >= 0L && tx >= prevTxBytes) {
            tx - prevTxBytes
        } else {
            0L
        }

        val elapsedMs = (nowElapsed - prevSampleElapsedMs).coerceAtLeast(1L)
        prevRxBytes = rx
        prevTxBytes = tx
        prevSampleElapsedMs = nowElapsed

        val downBps = deltaRx * 1000L / elapsedMs
        val upBps = deltaTx * 1000L / elapsedMs

        val downMbps = SpeedFormatter.bytesPerSecToMbps(downBps)
        val upMbps = SpeedFormatter.bytesPerSecToMbps(upBps)

        val indicator = stateMachine.update(downMbps, upMbps, nowElapsed)
        MeterRepository.publishSample(
            downBytesPerSec = downBps,
            upBytesPerSec = upBps,
            indicator = indicator,
            pausedScreenOff = false,
        )
        refreshNotificationIfNeeded(downMbps, upMbps, indicator)
    }

    private fun refreshNotificationIfNeeded(
        downMbps: Double,
        upMbps: Double,
        indicator: IndicatorOutput,
    ) {
        val line1 = formatNotificationLine1(downMbps, upMbps)
        val line2 = formatNotificationLine2()
        val statusIconKey = if (currentPrefs.statusBarEnabled) {
            "${indicator.direction.ordinal}:${indicator.displayText}"
        } else {
            "STATIC"
        }
        val key = "$statusIconKey|$line1|$line2"
        if (key == lastRenderedKey) return

        lastRenderedKey = key
        val notification = buildNotification(downMbps, upMbps, indicator)
        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    private fun buildNotification(
        downMbps: Double,
        upMbps: Double,
        indicator: IndicatorOutput,
    ): Notification {
        val line1 = formatNotificationLine1(downMbps, upMbps)
        val line2 = formatNotificationLine2()

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(line1)
            .setContentText(line2)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(contentPendingIntent)

        if (currentPrefs.statusBarEnabled) {
            val bitmap = iconRenderer.render(indicator.direction, indicator.displayText)
            builder.setSmallIcon(IconCompat.createWithBitmap(bitmap))
        } else {
            builder.setSmallIcon(R.drawable.ic_launcher_monochrome)
        }

        return builder.build()
    }

    private fun formatNotificationLine1(downMbps: Double, upMbps: Double): String {
        val downStr = SpeedFormatter.formatDisplayMbps(downMbps)
        val upStr = SpeedFormatter.formatDisplayMbps(upMbps)
        return "$downStr Mbps turun · $upStr naik"
    }

    private fun formatNotificationLine2(): String {
        // Honest Stage 2 status until Stage 3 implements NetworkStatsManager usage totals
        return if (UsagePermissionHelper.hasUsageStatsPermission(this)) {
            "Pemakaian hari ini: segera hadir"
        } else {
            "Izin akses penggunaan belum aktif"
        }
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Meter kecepatan",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Menampilkan kecepatan internet langsung di status bar"
            setShowBadge(false)
            enableLights(false)
            enableVibration(false)
            setSound(null, null)
        }
        notificationManager.createNotificationChannel(channel)
    }

    private fun stopSelfSafely() {
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    companion object {
        const val CHANNEL_ID = "mangarus_meter"
        const val NOTIFICATION_ID = 1001
        const val ACTION_STOP = "net.mangdev.mangarus.action.STOP_METER"
        private const val POLL_INTERVAL_MS = 1_000L

        fun start(context: Context) {
            val intent = Intent(context, MeterService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, MeterService::class.java))
        }
    }
}
