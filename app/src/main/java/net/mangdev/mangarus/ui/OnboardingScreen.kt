package net.mangdev.mangarus.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Stage 5 onboarding (mockup v18): welcome -> notification permission ->
 * usage access -> background running. Every step is skippable; granted
 * permissions auto-advance (rechecked on resume by the caller).
 */
@Composable
fun OnboardingScreen(
    hasNotifPermission: Boolean,
    hasUsagePermission: Boolean,
    screenOnOnly: Boolean,
    onScreenOnOnlyChange: (Boolean) -> Unit,
    onRequestNotifPermission: () -> Unit,
    onOpenUsageSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onFinish: () -> Unit,
) {
    var step by remember { mutableIntStateOf(0) }

    LaunchedEffect(step, hasNotifPermission, hasUsagePermission) {
        if (step == 1 && hasNotifPermission) step = 2
        if (step == 2 && hasUsagePermission) step = 3
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
    ) {
        when (step) {
            0 -> WelcomeStep(onStart = { step = 1 }, onSkip = onFinish)
            1 -> PermissionStep(
                counter = "1 dari 3",
                title = "Izin notifikasi",
                body = "Angka kecepatan di status bar adalah ikon notifikasi " +
                    "persisten dua baris: kecepatan + pemakaian hari ini. " +
                    "Tanpa izin ini, angka tidak bisa tampil.",
                preview = { NotificationPreview() },
                primaryLabel = "Izinkan",
                onPrimary = onRequestNotifPermission,
                onSkip = { step = 2 },
            )
            2 -> PermissionStep(
                counter = "2 dari 3",
                title = "Akses penggunaan",
                body = "Untuk riwayat Wi-Fi vs data seluler, pemakaian per " +
                    "aplikasi, dan sisa kuota.\n\n" +
                    "1. Ketuk Buka Pengaturan di bawah.\n" +
                    "2. Pilih MangArus pada daftar.\n" +
                    "3. Aktifkan Izinkan akses penggunaan, lalu kembali.\n\n" +
                    "Dilewati pun tidak apa-apa: meter kecepatan tetap jalan, " +
                    "hanya riwayat dan kuota yang disembunyikan.",
                preview = { UsageChartPreview() },
                primaryLabel = "Buka Pengaturan",
                onPrimary = onOpenUsageSettings,
                onSkip = { step = 3 },
            )
            else -> BackgroundStep(
                screenOnOnly = screenOnOnly,
                onScreenOnOnlyChange = onScreenOnOnlyChange,
                onOpenBatterySettings = onOpenBatterySettings,
                onFinish = onFinish,
            )
        }
    }
}

@Composable
private fun WelcomeStep(onStart: () -> Unit, onSkip: () -> Unit) {
    HeroDisc()
    Spacer(Modifier.height(24.dp))
    Text(
        text = "Selamat datang di MangArus",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.SemiBold,
    )
    Spacer(Modifier.height(16.dp))
    StatusBarStripPreview()
    Spacer(Modifier.height(20.dp))
    PointRow(
        title = "Indikator dinamis",
        body = "Satu angka di status bar mengikuti arah dominan: ▼ turun, ▲ naik.",
    )
    PointRow(
        title = "Hemat baterai",
        body = "Polling hanya saat layar menyala, tanpa wakelock.",
    )
    PointRow(
        title = "Data tetap di perangkat",
        body = "Pemakaian dibaca dari sistem dan tidak dikirim ke mana pun.",
    )
    Spacer(Modifier.height(28.dp))
    Button(onClick = onStart, modifier = Modifier.fillMaxWidth()) {
        Text("Mulai")
    }
    TextButton(onClick = onSkip, modifier = Modifier.fillMaxWidth()) {
        Text("Lewati")
    }
}

@Composable
private fun PermissionStep(
    counter: String,
    title: String,
    body: String,
    preview: @Composable () -> Unit,
    primaryLabel: String,
    onPrimary: () -> Unit,
    onSkip: () -> Unit,
) {
    Text(
        text = counter,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
    )
    Spacer(Modifier.height(8.dp))
    Text(
        text = title,
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.SemiBold,
    )
    Spacer(Modifier.height(20.dp))
    preview()
    Spacer(Modifier.height(20.dp))
    Text(text = body, style = MaterialTheme.typography.bodyLarge)
    Spacer(Modifier.height(28.dp))
    Button(onClick = onPrimary, modifier = Modifier.fillMaxWidth()) {
        Text(primaryLabel)
    }
    TextButton(onClick = onSkip, modifier = Modifier.fillMaxWidth()) {
        Text("Lewati")
    }
}

@Composable
private fun BackgroundStep(
    screenOnOnly: Boolean,
    onScreenOnOnlyChange: (Boolean) -> Unit,
    onOpenBatterySettings: () -> Unit,
    onFinish: () -> Unit,
) {
    Text(
        text = "3 dari 3",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
    )
    Spacer(Modifier.height(8.dp))
    Text(
        text = "Jalan di latar",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.SemiBold,
    )
    Spacer(Modifier.height(20.dp))
    Text(
        text = "Beberapa ponsel (terutama vivo) membatasi aplikasi latar. " +
            "Agar meter tidak dimatikan sistem, izinkan MangArus berjalan " +
            "di latar / autostart dan longgarkan batas baterainya.",
        style = MaterialTheme.typography.bodyLarge,
    )
    Spacer(Modifier.height(20.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("Hanya saat layar menyala", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Meter jeda saat layar mati, hemat baterai",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = screenOnOnly, onCheckedChange = onScreenOnOnlyChange)
    }
    Spacer(Modifier.height(28.dp))
    OutlinedButton(onClick = onOpenBatterySettings, modifier = Modifier.fillMaxWidth()) {
        Text("Buka pengaturan baterai")
    }
    Spacer(Modifier.height(12.dp))
    Button(onClick = onFinish, modifier = Modifier.fillMaxWidth()) {
        Text("Selesai")
    }
}

@Composable
private fun HeroDisc() {
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    Box(
        modifier = Modifier
            .size(96.dp)
            .clip(CircleShape)
            .background(primary),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(48.dp)) {
            val w = size.width
            val h = size.height
            val arrow = Path().apply {
                moveTo(w * 0.18f, h * 0.30f)
                lineTo(w * 0.82f, h * 0.30f)
                lineTo(w * 0.50f, h * 0.78f)
                close()
            }
            drawPath(arrow, color = onPrimary)
        }
    }
}

@Composable
private fun StatusBarStripPreview() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = "▼ 53",
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = "status bar kamu",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PointRow(title: String, body: String) {
    Column(modifier = Modifier.padding(vertical = 6.dp)) {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun NotificationPreview() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(16.dp),
    ) {
        Text(text = "MangArus", style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            text = "▼ 53,2 Mbps turun · ▲ 4,1 Mbps naik",
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = "Wi-Fi 957 MB · Data 9,7 MB hari ini",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun UsageChartPreview() {
    val wifi = MaterialTheme.colorScheme.primary
    val mobile = MaterialTheme.colorScheme.secondary
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(16.dp),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp),
        ) {
            fun trace(points: List<Float>, color: androidx.compose.ui.graphics.Color) {
                val path = Path()
                points.forEachIndexed { index, value ->
                    val x = size.width * index / (points.size - 1)
                    val y = size.height * (1f - value)
                    if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, color = color, style = Stroke(width = 5f))
                val lastX = size.width
                val lastY = size.height * (1f - points.last())
                drawCircle(color, radius = 7f, center = Offset(lastX - 7f, lastY))
            }
            trace(listOf(0.25f, 0.45f, 0.35f, 0.65f, 0.55f, 0.85f, 0.95f), wifi)
            trace(listOf(0.10f, 0.15f, 0.12f, 0.22f, 0.18f, 0.28f, 0.32f), mobile)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Wi-Fi vs data seluler, 7 hari",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
