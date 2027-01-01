package net.mangdev.mangarus.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import net.mangdev.mangarus.BuildConfig
import net.mangdev.mangarus.data.AppPreferences
import net.mangdev.mangarus.data.MeterPreferences
import net.mangdev.mangarus.meter.MeterRepository
import net.mangdev.mangarus.meter.MeterSnapshot
import net.mangdev.mangarus.ota.ApkInstaller
import net.mangdev.mangarus.ota.UpdateInfo
import net.mangdev.mangarus.ota.UpdateLogic
import net.mangdev.mangarus.ota.UpdateManager
import net.mangdev.mangarus.meter.UsagePermissionHelper
import net.mangdev.mangarus.service.MeterService
import net.mangdev.mangarus.service.RomDetect
import net.mangdev.mangarus.service.ShadeNotification
import net.mangdev.mangarus.service.ShadeUpdaterService
import net.mangdev.mangarus.ui.components.MangIcon
import net.mangdev.mangarus.ui.components.MangIconView
import net.mangdev.mangarus.usage.QuotaCalculator
import net.mangdev.mangarus.usage.UsageRepository
import java.time.LocalDate

enum class Destination(val label: String, val icon: MangIcon) {
    PANTAU("Pantau", MangIcon.GAUGE),
    RIWAYAT("Riwayat", MangIcon.HISTORY),
    PENGATURAN("Pengaturan", MangIcon.SETTINGS),
}

@Composable
fun MangArusApp(
    prefs: AppPreferences,
    meterState: State<MeterSnapshot>,
    preferences: MeterPreferences,
    initialDestinationOrdinal: Int = 0,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    // Pager keeps neighbouring screens composed and preserves their scroll
    // positions, so menu switches slide instead of destroy/recreate.
    val pagerState = rememberPagerState(
        initialPage = initialDestinationOrdinal
            .coerceIn(0, Destination.entries.size - 1),
        pageCount = { Destination.entries.size },
    )
    // NOTE: pagerState.targetPage is deliberately NOT read here. Reading it at
    // this level recomposed the whole Scaffold + all three pager screens on
    // every menu flip, mid-animation — that was the menu-switch lag. The
    // navbar reads it in its own scope instead.
    val goToDestination: (Destination) -> Unit = remember(scope, pagerState) {
        { item ->
            scope.launch {
                pagerState.animateScrollToPage(
                    page = item.ordinal,
                    animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
                )
            }
        }
    }
    var hasNotifPermission by remember {
        mutableStateOf(UsagePermissionHelper.hasNotificationPermission(context))
    }
    var hasUsagePermission by remember {
        mutableStateOf(UsagePermissionHelper.hasUsageStatsPermission(context))
    }
    var usageState by remember { mutableStateOf<UsageUiState>(UsageUiState.Loading) }
    var usageRefreshTick by remember { mutableStateOf(0) }
    var updateState by remember { mutableStateOf<UpdateUiState>(UpdateUiState.Hidden) }
    var updateCheckInFlight by remember { mutableStateOf(false) }
    var downloadJob by remember { mutableStateOf<Job?>(null) }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasNotifPermission = granted
        if (granted && prefs.meterEnabled) {
            runCatching { MeterService.start(context) }
        }
    }

    fun requestNotifPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            hasNotifPermission = true
        }
    }

    fun openUsageSettings() {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        }
    }

    fun checkForUpdate(manual: Boolean) {
        if (updateCheckInFlight || updateState is UpdateUiState.Downloading) return
        updateCheckInFlight = true
        scope.launch {
            try {
                val remote = UpdateManager.checkForUpdate()
                when {
                    UpdateLogic.isUpdateAvailable(BuildConfig.VERSION_CODE, remote) ->
                        updateState = UpdateUiState.Available(remote)
                    manual -> snackbarHostState.showSnackbar(
                        "Sudah versi terbaru (${BuildConfig.VERSION_NAME}).",
                    )
                    else -> Unit
                }
            } catch (e: Exception) {
                if (manual) {
                    updateState = UpdateUiState.Failed(
                        info = null,
                        message = e.message ?: "Tidak bisa memeriksa pembaruan.",
                    )
                }
            } finally {
                updateCheckInFlight = false
            }
        }
    }

    fun startUpdateDownload(info: UpdateInfo) {
        val abi = UpdateManager.deviceAbi()
        if (abi == null) {
            updateState = UpdateUiState.Failed(
                info = null,
                message = "Arsitektur perangkat ini tidak punya paket MangArus.",
            )
            return
        }
        updateState = UpdateUiState.Downloading(info, downloadedBytes = 0L, totalBytes = -1L)
        downloadJob = scope.launch {
            try {
                val apk = UpdateManager.downloadApk(
                    context = context,
                    url = info.apkUrl(UpdateManager.channel, abi),
                    fileName = info.apkFileName(abi),
                ) { downloaded, total ->
                    updateState = UpdateUiState.Downloading(info, downloaded, total)
                }
                if (!ApkInstaller.hasSameSigner(context, apk)) {
                    apk.delete()
                    updateState = UpdateUiState.Failed(
                        info = null,
                        message = "Paket pembaruan beda signer dengan aplikasi terpasang " +
                            "(kanal ${UpdateManager.channel}), jadi tidak dipasang.",
                    )
                } else {
                    updateState = UpdateUiState.Downloaded(info, apk)
                }
            } catch (e: CancellationException) {
                updateState = UpdateUiState.Hidden
            } catch (e: Exception) {
                updateState = UpdateUiState.Failed(
                    info = info,
                    message = e.message ?: "Unduhan gagal, coba lagi.",
                )
            }
        }
    }

    fun installUpdate(apk: java.io.File) {
        if (!ApkInstaller.canInstall(context)) {
            scope.launch {
                snackbarHostState.showSnackbar(
                    "Izinkan MangArus memasang aplikasi, lalu ketuk Pasang sekarang lagi.",
                )
            }
            runCatching { ApkInstaller.openInstallPermissionSettings(context) }
            return
        }
        runCatching { ApkInstaller.install(context, apk) }
            .onFailure {
                updateState = UpdateUiState.Failed(
                    info = null,
                    message = "Pemasang Android tidak bisa dibuka: ${it.message}",
                )
            }
    }

    // Auto-check once per cold open (silent when up to date or offline).
    LaunchedEffect(prefs.autoUpdateCheckEnabled) {
        if (prefs.autoUpdateCheckEnabled) {
            delay(800)
            checkForUpdate(manual = false)
        }
    }

    // Recheck permissions whenever we return from Settings.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotifPermission = UsagePermissionHelper.hasNotificationPermission(context)
                val usageGranted = UsagePermissionHelper.hasUsageStatsPermission(context)
                if (usageGranted != hasUsagePermission) {
                    hasUsagePermission = usageGranted
                    UsageRepository.invalidate()
                }
                usageRefreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Keep the meter service in sync with the master toggle.
    val hideMode = prefs.hideStatusBarIcon || RomDetect.isColorOs()
    LaunchedEffect(prefs.meterEnabled, hasNotifPermission, hideMode) {
        val running = MeterRepository.state.value.isServiceRunning
        if (prefs.meterEnabled && hasNotifPermission && !hideMode && !running) {
            runCatching { MeterService.start(context) }
        } else if ((!prefs.meterEnabled || hideMode) && running) {
            MeterService.stop(context)
        }
        if (hideMode && prefs.meterEnabled && hasNotifPermission) {
            ShadeUpdaterService.start(context)
        } else {
            ShadeUpdaterService.stop(context)
            ShadeNotification.cancel(context)
        }
    }

    // Usage loads on open / resume / quota change; the repository caches and
    // rate-limits, so tab switches do not hammer NetworkStatsManager.
    LaunchedEffect(usageRefreshTick, prefs.quotaResetDay, hasUsagePermission) {
        if (!hasUsagePermission) {
            usageState = UsageUiState.NoPermission
            return@LaunchedEffect
        }
        if (usageState !is UsageUiState.Loaded) {
            usageState = UsageUiState.Loading
        }
        val periodStart = QuotaCalculator.periodStart(LocalDate.now(), prefs.quotaResetDay)
        usageState = try {
            val snapshot = UsageRepository.getUsage(
                context = context,
                periodStart = periodStart,
                forceRefresh = usageRefreshTick > 0,
            )
            if (snapshot == null) {
                hasUsagePermission = false
                UsageUiState.NoPermission
            } else {
                UsageUiState.Loaded(snapshot)
            }
        } catch (e: Exception) {
            UsageUiState.Error(e.message ?: "Statistik jaringan tidak bisa dibaca.")
        }
    }

    val onRetryUsage: () -> Unit = remember {
        {
            UsageRepository.invalidate()
            usageRefreshTick++
        }
    }
    val onOpenSettingsTab: () -> Unit = remember(goToDestination) {
        { goToDestination(Destination.PENGATURAN) }
    }
    var showSpeedTest by remember { mutableStateOf(false) }
    val speedTestHistory = remember {
        net.mangdev.mangarus.data.SpeedTestHistory(context)
    }
    var speedTestEntries by remember {
        mutableStateOf<List<net.mangdev.mangarus.speedtest.SpeedTestEntry>>(emptyList())
    }
    LaunchedEffect(Unit) {
        speedTestEntries = speedTestHistory.load()
    }
    val onSpeedTestClick: () -> Unit = remember {
        { showSpeedTest = true }
    }

    if (!prefs.onboardingDone) {
        OnboardingScreen(
            hasNotifPermission = hasNotifPermission,
            hasUsagePermission = hasUsagePermission,
            screenOnOnly = prefs.screenOnOnly,
            onScreenOnOnlyChange = { enabled ->
                scope.launch { preferences.setScreenOnOnly(enabled) }
            },
            onRequestNotifPermission = { requestNotifPermission() },
            onOpenUsageSettings = { openUsageSettings() },
            onOpenBatterySettings = {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
                    )
                }.onFailure {
                    runCatching {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                android.net.Uri.parse("package:${context.packageName}"),
                            ),
                        )
                    }
                }
            },
            onFinish = { scope.launch { preferences.setOnboardingDone() } },
        )
        return
    }

    if (showSpeedTest) {
        SpeedTestScreen(
            lastDownMbps = prefs.lastSpeedtestDownMbps,
            lastUpMbps = prefs.lastSpeedtestUpMbps,
            hasLastResult = prefs.lastSpeedtestAtMs > 0L,
            history = speedTestEntries,
            onResult = { entry ->
                speedTestEntries = (listOf(entry) + speedTestEntries).take(50)
                scope.launch {
                    preferences.recordSpeedtest(
                        entry.downloadMbps,
                        entry.uploadMbps,
                        entry.atMs,
                    )
                    speedTestHistory.save(speedTestEntries)
                    runCatching {
                        net.mangdev.mangarus.widget.WidgetUpdater.updateAll(context)
                    }
                }
            },
            onDeleteEntry = { entry ->
                speedTestEntries = speedTestEntries.filterNot { it.atMs == entry.atMs }
                scope.launch { speedTestHistory.save(speedTestEntries) }
            },
            onClearHistory = {
                speedTestEntries = emptyList()
                scope.launch { speedTestHistory.save(emptyList()) }
            },
            onClose = { showSpeedTest = false },
        )
        return
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            ExpandingPillNavBar(
                pagerState = pagerState,
                onSelect = goToDestination,
            )
        },
    ) { innerPadding ->
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) { page ->
            when (Destination.entries[page]) {
                Destination.PANTAU -> PantauScreen(
                    prefs = prefs,
                    meterState = meterState,
                    usageState = usageState,
                    hasNotifPermission = hasNotifPermission,
                    onRequestNotifPermission = ::requestNotifPermission,
                    onOpenUsageSettings = ::openUsageSettings,
                    isActive = pagerState.targetPage == Destination.PANTAU.ordinal,
                    onRetryUsage = onRetryUsage,
                    onOpenSettingsTab = onOpenSettingsTab,
                    onSpeedTestClick = onSpeedTestClick,
                    modifier = Modifier.fillMaxSize(),
                )

                Destination.RIWAYAT -> RiwayatScreen(
                    usageState = usageState,
                    onOpenUsageSettings = ::openUsageSettings,
                    onRetryUsage = onRetryUsage,
                    modifier = Modifier.fillMaxSize(),
                )

                Destination.PENGATURAN -> PengaturanScreen(
                    prefs = prefs,
                    hasNotifPermission = hasNotifPermission,
                    hasUsagePermission = hasUsagePermission,
                    onMeterEnabledChange = { enabled ->
                        scope.launch {
                            preferences.setMeterEnabled(enabled)
                            if (enabled && hasNotifPermission && !hideMode) {
                                runCatching { MeterService.start(context) }
                            } else if (!enabled) {
                                MeterService.stop(context)
                            }
                        }
                    },
                    onStatusBarEnabledChange = { enabled ->
                        scope.launch { preferences.setStatusBarEnabled(enabled) }
                    },
                    onStatusBarIconSizeChange = { size ->
                        scope.launch { preferences.setStatusBarIconSize(size) }
                    },
                    onStatusBarHighPriorityChange = { enabled ->
                        scope.launch { preferences.setStatusBarHighPriority(enabled) }
                    },
                    onLiveUpdateEnabledChange = { enabled ->
                        scope.launch { preferences.setLiveUpdateEnabled(enabled) }
                    },
                    onHideStatusBarIconChange = { enabled ->
                        scope.launch { preferences.setHideStatusBarIcon(enabled) }
                    },
                    onRequestAddTile = {
                        if (Build.VERSION.SDK_INT >= 33) {
                            val sbm = context.getSystemService(
                                android.app.StatusBarManager::class.java,
                            )
                            sbm?.requestAddTileService(
                                android.content.ComponentName(
                                    context,
                                    net.mangdev.mangarus.service.SpeedTileService::class.java,
                                ),
                                "MangArus",
                                android.graphics.drawable.Icon.createWithResource(
                                    context, net.mangdev.mangarus.R.drawable.ic_launcher_monochrome,
                                ),
                                { it.run() },
                                { },
                            )
                        }
                    },
                    onStatusBarUnitChange = { unit ->
                        scope.launch { preferences.setStatusBarUnit(unit) }
                    },
                    onPersistentNotifEnabledChange = { enabled ->
                        scope.launch { preferences.setPersistentNotifEnabled(enabled) }
                    },
                    onScreenOnOnlyChange = { enabled ->
                        scope.launch { preferences.setScreenOnOnly(enabled) }
                    },
                    onQuotaWarningsEnabledChange = { enabled ->
                        scope.launch { preferences.setQuotaWarningsEnabled(enabled) }
                    },
                    onThemeModeChange = { mode ->
                        scope.launch { preferences.setThemeMode(mode) }
                    },
                    onSaveQuota = { quotaGb, resetDay ->
                        scope.launch {
                            preferences.setQuota(quotaGb, resetDay)
                            UsageRepository.invalidate()
                            usageRefreshTick++
                        }
                    },
                    onRequestNotifPermission = ::requestNotifPermission,
                    onOpenUsageSettings = ::openUsageSettings,
                    onCheckForUpdate = { checkForUpdate(manual = true) },
                    updateCheckInFlight = updateCheckInFlight,
                    onAutoUpdateCheckChange = { enabled ->
                        scope.launch { preferences.setAutoUpdateCheckEnabled(enabled) }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

    UpdateDialog(
        state = updateState,
        currentVersion = BuildConfig.VERSION_NAME,
        onDownloadNow = ::startUpdateDownload,
        onLater = { updateState = UpdateUiState.Hidden },
        onCancelDownload = {
            downloadJob?.cancel()
            updateState = UpdateUiState.Hidden
        },
        onInstall = ::installUpdate,
        onRetry = ::startUpdateDownload,
    )
}

/**
 * Floating expanding-pill navbar: the active destination shows icon + label
 * inside a primaryContainer pill, inactive destinations are icon-only, and
 * the width animates as the label expands/collapses.
 */
@Composable
private fun ExpandingPillNavBar(
    pagerState: androidx.compose.foundation.pager.PagerState,
    onSelect: (Destination) -> Unit,
) {
    // Read here so only the navbar recomposes when the target page flips.
    val destination = Destination.entries[pagerState.targetPage]
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Destination.entries.forEach { item ->
                val selected = item == destination
                val containerColor by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    label = "navPillColor",
                )
                val contentColor = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(containerColor)
                        .clickable { onSelect(item) }
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MangIconView(icon = item.icon, tint = contentColor, size = 24.dp)
                    AnimatedVisibility(
                        visible = selected,
                        enter = expandHorizontally(
                            animationSpec = tween(320, easing = FastOutSlowInEasing),
                        ) + fadeIn(tween(200)),
                        exit = shrinkHorizontally(
                            animationSpec = tween(320, easing = FastOutSlowInEasing),
                        ) + fadeOut(tween(120)),
                    ) {
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = contentColor,
                            modifier = Modifier.padding(start = 8.dp),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
