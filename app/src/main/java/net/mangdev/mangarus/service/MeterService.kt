package net.mangdev.mangarus.service

import android.os.Bundle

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
import net.mangdev.mangarus.usage.QuotaCalculator
import net.mangdev.mangarus.usage.UsageFormatter
import net.mangdev.mangarus.usage.UsageRepository
import net.mangdev.mangarus.widget.WidgetUpdater
import java.time.LocalDate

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

    @Volatile
    private var usageLine2: String? = null

    @Volatile
    private var lastUsageRefreshMs = 0L

    @Volatile
    private var usageRefreshInFlight = false

    @Volatile
    private var lastQuotaKey: String? = null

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
        createNotificationChannels()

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
                val quotaKey = "${prefs.quotaGb}|${prefs.quotaResetDay}|${prefs.quotaWarningsEnabled}"
                if (quotaKey != lastQuotaKey) {
                    val first = lastQuotaKey == null
                    lastQuotaKey = quotaKey
                    if (!first) UsageRepository.invalidate()
                    refreshUsageAsync(force = true)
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
                refreshUsageAsync(force = false)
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

        refreshUsageAsync(force = false)
        val indicator = stateMachine.update(
            downMbps, upMbps, nowElapsed, currentPrefs.statusBarUnit,
        )
        MeterRepository.publishSample(
            downBytesPerSec = downBps,
            upBytesPerSec = upBps,
            indicator = indicator,
            pausedScreenOff = false,
        )
        refreshNotificationIfNeeded(downMbps, upMbps, indicator)
        maybeUpdateWidgets(downMbps, upMbps)
    }

    private var lastWidgetBucket: String? = null
    private var lastWidgetUpdateMs: Long = 0L

    /**
     * Push widget updates only when the displayed value bucket changes and
     * at most every 2 seconds, so home-screen widgets stay live without
     * draining battery.
     */
    private fun maybeUpdateWidgets(downMbps: Double, upMbps: Double) {
        val bucket = "${SpeedFormatter.formatDisplayMbps(downMbps)}|" +
            "${SpeedFormatter.formatDisplayMbps(upMbps)}|${usageLine2 ?: ""}"
        val now = System.currentTimeMillis()
        if (bucket == lastWidgetBucket) return
        if (now - lastWidgetUpdateMs < WIDGET_MIN_INTERVAL_MS) return
        lastWidgetBucket = bucket
        lastWidgetUpdateMs = now
        serviceScope.launch {
            runCatching { WidgetUpdater.updateAll(applicationContext) }
        }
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
        val key = "$statusIconKey|${currentPrefs.persistentNotifEnabled}|" +
            "${currentPrefs.statusBarIconSize}|${currentPrefs.statusBarHighPriority}|" +
            "${currentPrefs.liveUpdateEnabled}|${currentPrefs.hideStatusBarIcon}|" +
            "${currentPrefs.statusBarUnit}|$line1|$line2"
        if (key == lastRenderedKey) return

        lastRenderedKey = key
        val notification = buildNotification(downMbps, upMbps, indicator)
        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    /**
     * Broad ColorOS detection: custom ROMs may report a manufacturer
     * outside oppo/oneplus/realme, so brand/fingerprint/display count too.
     */
    private fun isColorOs(): Boolean {
        val haystack = listOf(
            Build.MANUFACTURER, Build.BRAND, Build.FINGERPRINT,
            Build.DISPLAY, Build.PRODUCT, Build.DEVICE,
        ).joinToString(" ").lowercase()
        return listOf("oppo", "oplus", "oneplus", "realme", "coloros")
            .any { it in haystack }
    }

    private fun buildNotification(
        downMbps: Double,
        upMbps: Double,
        indicator: IndicatorOutput,
    ): Notification {
        val line1 = formatNotificationLine1(downMbps, upMbps)
        val line2 = formatNotificationLine2()

        // High priority ranks the icon first among app icons so other
        // notifications do not push it aside. Android still decides the
        // exact slot (apps cannot pin left/right); silent + ongoing keeps
        // it from peeking or making sound.
        // ColorOS 15+ forcibly replaces the small icon with the app icon,
        // so the speed number can never appear there (Boss verdict
        // 2027-01-01: hide it, no root, no capsule). IMPORTANCE_MIN keeps
        // the notification in the shade/quick settings with no status-bar
        // icon at all.
        val colorOs = isColorOs() || currentPrefs.hideStatusBarIcon
        val highPriority = !colorOs && currentPrefs.persistentNotifEnabled &&
            currentPrefs.statusBarHighPriority
        val channelId = when {
            colorOs || !currentPrefs.persistentNotifEnabled -> CHANNEL_MINIMAL_ID
            highPriority -> CHANNEL_HIGH_ID
            else -> CHANNEL_ID
        }
        val builder = NotificationCompat.Builder(this, channelId)
            .setContentTitle(line1)
            .setContentText(line2)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .setPriority(
                when {
                    highPriority -> NotificationCompat.PRIORITY_MAX
                    colorOs -> NotificationCompat.PRIORITY_MIN
                    currentPrefs.persistentNotifEnabled -> NotificationCompat.PRIORITY_LOW
                    else -> NotificationCompat.PRIORITY_MIN
                },
            )
            .setSortKey("0")
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(contentPendingIntent)

        if (currentPrefs.statusBarEnabled) {
            val bitmap = iconRenderer.render(
                indicator.direction,
                indicator.displayText,
                currentPrefs.statusBarIconSize.scale,
            )
            builder.setSmallIcon(IconCompat.createWithBitmap(bitmap))
        } else {
            builder.setSmallIcon(R.drawable.ic_launcher_monochrome)
        }

        // Android 16+ Live Updates: ColorOS 15+ replaces the small icon
        // with the app icon, so the speed number never reaches the status
        // bar there; the Fluid Cloud capsule was tried and rejected as
        // ugly, so ColorOS hides the icon instead (above). On other
        // Android 16+ ROMs a promoted ongoing notification shows a chip
        // carrying the speed as short critical text. The bitmap icon path
        // stays untouched (OriginOS verified working).
        if (Build.VERSION.SDK_INT >= 36 && !colorOs && currentPrefs.statusBarEnabled &&
            currentPrefs.liveUpdateEnabled
        ) {
            builder.addExtras(
                Bundle().apply {
                    putBoolean("android.requestPromotedOngoing", true)
                    putString("android.shortCriticalText", indicator.displayText)
                },
            )
        }

        return builder.build()
    }

    private fun formatNotificationLine1(downMbps: Double, upMbps: Double): String {
        val downStr = SpeedFormatter.formatDisplayMbps(downMbps)
        val upStr = SpeedFormatter.formatDisplayMbps(upMbps)
        return "$downStr Mbps turun · $upStr naik"
    }

    private fun formatNotificationLine2(): String {
        if (!UsagePermissionHelper.hasUsageStatsPermission(this)) {
            return "Izin akses penggunaan belum aktif"
        }
        return usageLine2 ?: "Pemakaian hari ini: memuat…"
    }

    /**
     * Refreshes today-usage totals and checks quota warnings at most once an
     * hour (the repository caches too), never on the per-second poll path.
     */
    private fun refreshUsageAsync(force: Boolean) {
        val now = System.currentTimeMillis()
        if (usageRefreshInFlight) return
        if (!force && now - lastUsageRefreshMs < USAGE_REFRESH_INTERVAL_MS) return
        if (!UsagePermissionHelper.hasUsageStatsPermission(this)) {
            usageLine2 = null
            lastUsageRefreshMs = now
            return
        }
        usageRefreshInFlight = true
        lastUsageRefreshMs = now
        serviceScope.launch {
            try {
                val prefs = currentPrefs
                val periodStart = QuotaCalculator.periodStart(LocalDate.now(), prefs.quotaResetDay)
                val snapshot = UsageRepository.getUsage(
                    context = applicationContext,
                    periodStart = periodStart,
                    forceRefresh = force,
                )
                if (snapshot != null) {
                    usageLine2 = "Wi-Fi ${UsageFormatter.formatBytes(snapshot.todayWifiBytes)} · " +
                        "Data ${UsageFormatter.formatBytes(snapshot.todayMobileBytes)} hari ini"
                    checkQuotaWarning(prefs, periodStart, snapshot.mobileSincePeriodStartBytes)
                }
            } catch (e: Exception) {
                usageLine2 = "Pemakaian hari ini belum bisa dibaca"
            } finally {
                usageRefreshInFlight = false
                meterHandler.post {
                    val state = MeterRepository.state.value
                    refreshNotificationIfNeeded(
                        downMbps = state.downMbps,
                        upMbps = state.upMbps,
                        indicator = IndicatorOutput(state.direction, state.statusBarText),
                    )
                }
            }
        }
    }

    private suspend fun checkQuotaWarning(
        prefs: AppPreferences,
        periodStart: LocalDate,
        mobileUsedBytes: Long,
    ) {
        val periodKey = QuotaCalculator.periodKey(periodStart)
        val threshold = QuotaCalculator.warningThresholdToNotify(
            quotaGb = prefs.quotaGb,
            usedBytes = mobileUsedBytes,
            warningsEnabled = prefs.quotaWarningsEnabled,
            currentPeriodKey = periodKey,
            lastWarnedPeriodKey = prefs.lastQuotaWarningPeriod,
            lastWarnedThreshold = prefs.lastQuotaWarningThreshold,
        ) ?: return
        // Do not consume the once-per-period warning if it cannot be shown.
        if (!UsagePermissionHelper.hasNotificationPermission(this)) return

        val remaining = QuotaCalculator.remainingBytes(prefs.quotaGb, mobileUsedBytes)
        val notification = NotificationCompat.Builder(this, CHANNEL_QUOTA_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle("Kuota tersisa $threshold%")
            .setContentText(
                "Sisa ${UsageFormatter.formatBytes(remaining)} dari " +
                    "${UsageFormatter.formatQuotaGb(prefs.quotaGb)} · reset tanggal ${prefs.quotaResetDay}",
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()
        notificationManager.notify(QUOTA_NOTIFICATION_ID, notification)
        preferences.recordQuotaWarning(periodKey, threshold)
    }

    private fun createNotificationChannels() {
        val meterChannel = NotificationChannel(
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
        // Android requires a notification for a foreground service; when the
        // persistent notification toggle is off this minimal channel is used.
        val minimalChannel = NotificationChannel(
            CHANNEL_MINIMAL_ID,
            "Meter kecepatan (minimal)",
            NotificationManager.IMPORTANCE_MIN,
        ).apply {
            description = "Notifikasi layanan latar yang diminimalkan"
            setShowBadge(false)
            enableLights(false)
            enableVibration(false)
            setSound(null, null)
        }
        val quotaChannel = NotificationChannel(
            CHANNEL_QUOTA_ID,
            "Peringatan kuota",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Peringatan saat kuota data tersisa 20% dan 5%"
            setShowBadge(true)
        }
        val highChannel = NotificationChannel(
            CHANNEL_HIGH_ID,
            "Meter kecepatan (prioritas tinggi)",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Angka status bar diurutkan paling depan di antara ikon aplikasi"
            setShowBadge(false)
            enableLights(false)
            enableVibration(false)
            setSound(null, null)
        }
        notificationManager.createNotificationChannel(meterChannel)
        notificationManager.createNotificationChannel(highChannel)
        notificationManager.createNotificationChannel(minimalChannel)
        notificationManager.createNotificationChannel(quotaChannel)
    }

    private fun stopSelfSafely() {
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    companion object {
        const val CHANNEL_ID = "mangarus_meter"
        const val CHANNEL_HIGH_ID = "mangarus_meter_high"
        const val CHANNEL_MINIMAL_ID = "mangarus_meter_minimal_v2"
        const val CHANNEL_QUOTA_ID = "mangarus_quota"
        const val NOTIFICATION_ID = 1001
        const val QUOTA_NOTIFICATION_ID = 1002
        private const val USAGE_REFRESH_INTERVAL_MS = 60L * 60L * 1000L
        private const val WIDGET_MIN_INTERVAL_MS = 2_000L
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
