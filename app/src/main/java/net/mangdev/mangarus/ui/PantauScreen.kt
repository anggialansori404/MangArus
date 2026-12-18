package net.mangdev.mangarus.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.mangdev.mangarus.data.AppPreferences
import net.mangdev.mangarus.meter.IndicatorDirection
import net.mangdev.mangarus.meter.MeterSnapshot
import net.mangdev.mangarus.meter.SpeedFormatter
import net.mangdev.mangarus.ui.components.Hairline
import net.mangdev.mangarus.ui.components.MangIcon
import net.mangdev.mangarus.ui.components.MangIconView
import net.mangdev.mangarus.ui.components.ScreenHeader
import net.mangdev.mangarus.ui.components.TonalIconCircle
import net.mangdev.mangarus.ui.components.UsageErrorState
import net.mangdev.mangarus.ui.components.UsageLoadingState
import net.mangdev.mangarus.ui.components.UsagePermissionState
import net.mangdev.mangarus.usage.QuotaCalculator
import net.mangdev.mangarus.usage.UsageFormatter

@Composable
fun PantauScreen(
    prefs: AppPreferences,
    meterState: State<MeterSnapshot>,
    usageState: UsageUiState,
    hasNotifPermission: Boolean,
    onRequestNotifPermission: () -> Unit,
    onOpenUsageSettings: () -> Unit,
    onRetryUsage: () -> Unit,
    onOpenSettingsTab: () -> Unit,
    onSpeedTestClick: () -> Unit,
    isActive: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
        LiveSpeedSection(
            meterState = meterState,
            isActive = isActive,
            unitLabel = prefs.statusBarUnit.label,
        )

        if (!hasNotifPermission) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Izin notifikasi diperlukan",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Tanpa izin notifikasi, angka kecepatan di status bar tidak bisa tampil.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = onRequestNotifPermission) {
                        Text("Izinkan notifikasi")
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }

        when (usageState) {
            UsageUiState.Loading -> UsageLoadingState()
            UsageUiState.NoPermission -> UsagePermissionState(onOpenSettings = onOpenUsageSettings)
            is UsageUiState.Error -> UsageErrorState(
                message = usageState.message,
                onRetry = onRetryUsage,
            )

            is UsageUiState.Loaded -> {
                val snapshot = usageState.snapshot
                UsageRow(
                    icon = MangIcon.WIFI,
                    container = MaterialTheme.colorScheme.primaryContainer,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    title = "Wi-Fi hari ini",
                    value = UsageFormatter.formatBytes(snapshot.todayWifiBytes),
                )
                UsageRow(
                    icon = MangIcon.SIGNAL,
                    container = MaterialTheme.colorScheme.secondaryContainer,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    title = "Data seluler hari ini",
                    value = UsageFormatter.formatBytes(snapshot.todayMobileBytes),
                )
                if (prefs.quotaGb > 0.0) {
                    val remaining = QuotaCalculator.remainingBytes(
                        prefs.quotaGb,
                        snapshot.mobileSincePeriodStartBytes,
                    )
                    val fraction = QuotaCalculator.remainingFraction(
                        prefs.quotaGb,
                        snapshot.mobileSincePeriodStartBytes,
                    ) ?: 0.0
                    Column(modifier = Modifier.padding(vertical = 12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TonalIconCircle(
                                icon = MangIcon.QUOTA,
                                container = MaterialTheme.colorScheme.surfaceContainer,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Column(modifier = Modifier.padding(start = 14.dp)) {
                                Text(
                                    text = "Kuota tersisa",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "${UsageFormatter.formatBytes(remaining)} dari " +
                                        "${UsageFormatter.formatQuotaGb(prefs.quotaGb)} · " +
                                        "reset tanggal ${prefs.quotaResetDay}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        LinearProgressIndicator(
                            progress = { fraction.toFloat().coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape),
                            color = if (fraction <= 0.20) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            trackColor = MaterialTheme.colorScheme.surfaceContainer,
                            drawStopIndicator = {},
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenSettingsTab)
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TonalIconCircle(
                            icon = MangIcon.QUOTA,
                            container = MaterialTheme.colorScheme.surfaceContainer,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Column(modifier = Modifier.padding(start = 14.dp)) {
                            Text(
                                text = "Kuota data seluler",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Belum diatur — ketuk untuk mengatur di Pengaturan",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        FilledTonalButton(
            onClick = onSpeedTestClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = CircleShape,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.primary,
            ),
        ) {
            MangIconView(
                icon = MangIcon.GAUGE,
                tint = MaterialTheme.colorScheme.primary,
                size = 22.dp,
            )
            Text(
                text = "Tes kecepatan",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(start = 10.dp),
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

/**
 * The only part of Pantau that reads the 1-second meter tick, so the rest of
 * the screen (and the other pager pages) never recompose on a tick.
 */
@Composable
private fun LiveSpeedSection(
    meterState: State<MeterSnapshot>,
    isActive: Boolean,
    unitLabel: String,
) {
    // While another menu is showing, do not read the 1-second tick at all:
    // the pager keeps this page composed, and ticking offscreen stole frames
    // from the menu swipe. The last seen snapshot stays on screen.
    var lastMeter by remember { mutableStateOf(meterState.value) }
    val meter = if (isActive) meterState.value else lastMeter
    SideEffect {
        if (isActive) lastMeter = meter
    }
    ScreenHeader(
        title = "MangArus",
        subtitle = "Kecepatan + pemakaian hari ini",
        chipLabel = when {
            !meter.isServiceRunning -> "Meter nonaktif"
            meter.isPausedScreenOff -> "Meter jeda"
            else -> "Meter aktif"
        },
        chipDotColor = if (meter.isServiceRunning && !meter.isPausedScreenOff) {
            Color(0xFF43A047)
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
    )

    Spacer(modifier = Modifier.height(20.dp))
    Text(
        text = "Kecepatan sekarang",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(modifier = Modifier.height(6.dp))
    Row(verticalAlignment = Alignment.Bottom) {
        Text(
            text = SpeedFormatter.formatDisplayMbps(meter.downMbps),
            fontSize = 64.sp,
            fontWeight = FontWeight.Light,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = " Mbps",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 14.dp),
        )
    }
    val symbol = when (meter.direction) {
        IndicatorDirection.UPLOAD -> "▲"
        IndicatorDirection.BALANCED -> "◈"
        IndicatorDirection.DOWNLOAD, IndicatorDirection.IDLE -> "▼"
    }
    Text(
        text = "Turun · Naik ${SpeedFormatter.formatDisplayMbps(meter.upMbps)} Mbps · " +
            "Status bar: $symbol ${meter.statusBarText} $unitLabel",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.primary,
    )

    Spacer(modifier = Modifier.height(16.dp))
    Sparkline(samples = meter.recentDownMbps)
    Hairline()
    Spacer(modifier = Modifier.height(8.dp))
}

@Composable
private fun UsageRow(
    icon: MangIcon,
    container: androidx.compose.ui.graphics.Color,
    tint: androidx.compose.ui.graphics.Color,
    title: String,
    value: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TonalIconCircle(icon = icon, container = container, tint = tint)
        Column(modifier = Modifier.padding(start = 14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Sparkline(samples: List<Float>) {
    val lineColor = MaterialTheme.colorScheme.primary
    val maxSample = remember(samples) {
        samples.maxOrNull()?.coerceAtLeast(0.1f) ?: 0.1f
    }
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
    ) {
        if (samples.size < 2) {
            drawLine(
                color = lineColor.copy(alpha = 0.4f),
                start = Offset(0f, size.height - 2f),
                end = Offset(size.width, size.height - 2f),
                strokeWidth = 2f,
                cap = StrokeCap.Round,
            )
            return@Canvas
        }
        val stepX = size.width / (samples.size - 1).coerceAtLeast(1)
        val path = Path()
        samples.forEachIndexed { index, value ->
            val x = index * stepX
            val y = size.height - 4f - (value / maxSample) * (size.height - 12f)
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 2.5f, cap = StrokeCap.Round),
        )
    }
}
