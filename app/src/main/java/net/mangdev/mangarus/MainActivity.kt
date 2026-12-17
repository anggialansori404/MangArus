package net.mangdev.mangarus

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.launch
import net.mangdev.mangarus.data.AppPreferences
import net.mangdev.mangarus.data.MeterPreferences
import net.mangdev.mangarus.meter.IndicatorDirection
import net.mangdev.mangarus.meter.MeterRepository
import net.mangdev.mangarus.meter.MeterSnapshot
import net.mangdev.mangarus.meter.SpeedFormatter
import net.mangdev.mangarus.meter.UsagePermissionHelper
import net.mangdev.mangarus.service.MeterService
import net.mangdev.mangarus.ui.theme.MangArusTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val preferences = MeterPreferences(applicationContext)
        setContent {
            val prefs by preferences.preferences.collectAsState(initial = AppPreferences())
            val meterState by MeterRepository.state.collectAsState()

            MangArusTheme(themeMode = prefs.themeMode) {
                StageTwoMeterScreen(
                    prefs = prefs,
                    meter = meterState,
                    preferences = preferences,
                )
            }
        }
    }
}

@Composable
private fun StageTwoMeterScreen(
    prefs: AppPreferences,
    meter: MeterSnapshot,
    preferences: MeterPreferences,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var hasNotifPermission by remember {
        mutableStateOf(UsagePermissionHelper.hasNotificationPermission(context))
    }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasNotifPermission = granted
        if (granted && prefs.meterEnabled) {
            MeterService.start(context)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotifPermission = UsagePermissionHelper.hasNotificationPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(prefs.meterEnabled, hasNotifPermission) {
        if (prefs.meterEnabled && hasNotifPermission && !meter.isServiceRunning) {
            runCatching { MeterService.start(context) }
        } else if (!prefs.meterEnabled && meter.isServiceRunning) {
            MeterService.stop(context)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp, vertical = 20.dp),
        ) {
            Text(
                text = "MangArus",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = if (meter.isServiceRunning) {
                    if (meter.isPausedScreenOff) "Meter jeda (layar mati)" else "Meter aktif di status bar"
                } else {
                    "Meter nonaktif"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Kecepatan sekarang",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))

            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = SpeedFormatter.formatDisplayMbps(meter.downMbps),
                    fontSize = 52.sp,
                    fontWeight = FontWeight.Light,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = " Mbps",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 10.dp),
                )
            }

            val symbol = when (meter.direction) {
                IndicatorDirection.UPLOAD -> "▲"
                IndicatorDirection.BALANCED -> "◈"
                IndicatorDirection.DOWNLOAD, IndicatorDirection.IDLE -> "▼"
            }
            Text(
                text = "Turun · Naik ${SpeedFormatter.formatDisplayMbps(meter.upMbps)} Mbps · Status bar: $symbol ${meter.statusBarText}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )

            Spacer(modifier = Modifier.height(20.dp))

            if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Izin notifikasi diperlukan",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tanpa izin notifikasi, angka kecepatan di status bar tidak bisa tampil.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                },
                            ) {
                                Text("Izinkan notifikasi")
                            }
                            Button(
                                onClick = {
                                    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                    }
                                    context.startActivity(intent)
                                },
                            ) {
                                Text("Pengaturan")
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            ToggleRow(
                title = "Meter aktif",
                subtitle = "Jalankan layanan latar pemantau kecepatan",
                checked = prefs.meterEnabled,
                onCheckedChange = { enabled ->
                    scope.launch {
                        preferences.setMeterEnabled(enabled)
                        if (enabled && hasNotifPermission) {
                            MeterService.start(context)
                        } else if (!enabled) {
                            MeterService.stop(context)
                        }
                    }
                },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            ToggleRow(
                title = "Angka di status bar",
                subtitle = "Indikator dinamis arah dominan",
                checked = prefs.statusBarEnabled,
                onCheckedChange = { enabled ->
                    scope.launch { preferences.setStatusBarEnabled(enabled) }
                },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            ToggleRow(
                title = "Hanya saat layar menyala",
                subtitle = "Meter jeda saat layar mati, hemat baterai",
                checked = prefs.screenOnOnly,
                onCheckedChange = { enabled ->
                    scope.launch { preferences.setScreenOnOnly(enabled) }
                },
            )
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}
