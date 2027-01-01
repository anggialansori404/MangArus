package net.mangdev.mangarus.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Stage 5 onboarding, built to mockup v18: welcome hero card, then three
 * permission steps with progress segments. Every step is skippable;
 * granted permissions auto-advance (rechecked on resume by the caller).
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

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
        ) {
            when (step) {
                0 -> WelcomeStep(onStart = { step = 1 })
                1 -> NotifStep(
                    onPrimary = onRequestNotifPermission,
                    onSkip = { step = 2 },
                )
                2 -> UsageStep(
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
}

@Composable
private fun ColumnScope.WelcomeStep(onStart: () -> Unit) {
    Column(
        modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState()),
    ) {
        // Hero card: disc mark, name, status-bar strip preview.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            DiscMark(size = 104.dp)
            Spacer(Modifier.height(18.dp))
            Text(
                text = "MangArus",
                fontSize = 34.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.background)
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = "20.41", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.width(20.dp))
                Text(
                    text = "▼ 4,8",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "status bar",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(22.dp))
        Text(
            text = "Meter kecepatan dan pemakaian data, langsung di status " +
                "bar, notifikasi, dan widget.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(18.dp))
        TracePreview()
        Spacer(Modifier.height(22.dp))
        PointRow(
            glyph = Glyph.GAUGE,
            title = "Indikator dinamis",
            body = "Panah mengikuti arah lalu lintas dominan.",
        )
        PointRow(
            glyph = Glyph.BATTERY,
            title = "Hemat baterai",
            body = "Meter jeda saat layar mati. Tanpa wakelock.",
        )
        PointRow(
            glyph = Glyph.SHIELD,
            title = "Data tetap di perangkat",
            body = "Tidak ada akun, tidak ada pengiriman data.",
        )
    }
    Spacer(Modifier.height(16.dp))
    PrimaryButton(label = "Mulai", onClick = onStart)
}

@Composable
private fun ColumnScope.NotifStep(onPrimary: () -> Unit, onSkip: () -> Unit) {
    Column(
        modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState()),
    ) {
        ProgressSegments(current = 1)
        Spacer(Modifier.height(28.dp))
        StepTitle(glyph = Glyph.BELL, title = "Izin notifikasi")
        Spacer(Modifier.height(16.dp))
        StepBody(
            "Satu notifikasi persisten yang simpel. Tanpa izin ini, angka " +
                "di status bar tidak bisa tampil.",
        )
        Spacer(Modifier.height(22.dp))
        // Shade preview card.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                .padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = "20.41", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.width(20.dp))
                Text(
                    text = "▼ 4,8",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.background)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "▼",
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontSize = 18.sp,
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(
                        text = "MangArus · sekarang",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "4,8 Mbps turun · 0,6 naik",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Wi-Fi 18,4 GB · Data 1,2 GB hari ini",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Spacer(Modifier.height(22.dp))
        CheckRow("Tanpa bunyi, tanpa getar")
        CheckRow("Bisa dimatikan kapan saja di Pengaturan")
    }
    Spacer(Modifier.height(16.dp))
    PrimaryButton(label = "Izinkan notifikasi", onClick = onPrimary)
    SkipButton(onClick = onSkip)
}

@Composable
private fun ColumnScope.UsageStep(onPrimary: () -> Unit, onSkip: () -> Unit) {
    Column(
        modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState()),
    ) {
        ProgressSegments(current = 2)
        Spacer(Modifier.height(28.dp))
        StepTitle(glyph = Glyph.BARS, title = "Akses penggunaan")
        Spacer(Modifier.height(16.dp))
        StepBody(
            "Untuk riwayat, kuota, dan pemakaian per aplikasi. MangArus " +
                "hanya membaca total pemakaian, bukan isi data.",
        )
        Spacer(Modifier.height(22.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                .padding(18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Riwayat 7 hari",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "128,6 GB",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.height(12.dp))
            UsageChartPreview()
        }
        Spacer(Modifier.height(24.dp))
        NumberedStep(1, "Ketuk Buka Pengaturan")
        NumberedStep(2, "Pilih MangArus, aktifkan akses penggunaan")
        NumberedStep(
            3,
            "Muncul \"App was denied access\"? Info aplikasi, menu \u22EE, " +
                "\"Allow restricted settings\", lalu ulangi langkah 1-2",
        )
        NumberedStep(4, "Kembali ke sini, otomatis lanjut")
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Tanpa izin ini meter tetap jalan; riwayat tidak tampil.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Spacer(Modifier.height(16.dp))
    PrimaryButton(label = "Buka Pengaturan", onClick = onPrimary)
    SkipButton(onClick = onSkip)
}

@Composable
private fun ColumnScope.BackgroundStep(
    screenOnOnly: Boolean,
    onScreenOnOnlyChange: (Boolean) -> Unit,
    onOpenBatterySettings: () -> Unit,
    onFinish: () -> Unit,
) {
    Column(
        modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState()),
    ) {
        ProgressSegments(current = 3)
        Spacer(Modifier.height(28.dp))
        StepTitle(glyph = Glyph.BATTERY, title = "Jalan di latar")
        Spacer(Modifier.height(16.dp))
        StepBody(
            "Sebagian HP, termasuk vivo, mematikan aplikasi latar secara " +
                "agresif. Tiga pengaturan ini membuat meter tidak berhenti sendiri.",
        )
        Spacer(Modifier.height(22.dp))
        SettingCard(
            glyph = Glyph.PLAY,
            title = "Mulai otomatis",
            body = "Hidup lagi setelah restart.",
            trailing = {
                TextButton(onClick = onOpenBatterySettings) { Text("Atur") }
            },
        )
        Spacer(Modifier.height(12.dp))
        SettingCard(
            glyph = Glyph.BATTERY,
            title = "Tanpa batas baterai",
            body = "Sistem tidak menghentikan.",
            trailing = {
                TextButton(onClick = onOpenBatterySettings) { Text("Atur") }
            },
        )
        Spacer(Modifier.height(12.dp))
        SettingCard(
            glyph = Glyph.GAUGE,
            title = "Hanya layar menyala",
            body = "Polling jeda saat layar mati.",
            trailing = {
                Switch(checked = screenOnOnly, onCheckedChange = onScreenOnOnlyChange)
            },
        )
    }
    Spacer(Modifier.height(16.dp))
    PrimaryButton(label = "Atur izin latar", onClick = onOpenBatterySettings)
    TextButton(onClick = onFinish, modifier = Modifier.fillMaxWidth()) {
        Text("Selesai, mulai pantau")
    }
}

// --- Shared pieces ---

@Composable
private fun PrimaryButton(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        shape = RoundedCornerShape(50),
    ) {
        Text(text = label, fontSize = 17.sp)
    }
}

@Composable
private fun SkipButton(onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Text("Lewati dulu")
    }
}

@Composable
private fun ProgressSegments(current: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(3) { index ->
            Box(
                modifier = Modifier
                    .width(30.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (index < current) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                    ),
            )
            Spacer(Modifier.width(8.dp))
        }
        Spacer(Modifier.weight(1f))
        Text(
            text = "$current dari 3",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun StepTitle(glyph: Glyph, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconCircle(glyph = glyph, size = 46.dp)
        Spacer(Modifier.width(14.dp))
        Text(
            text = title,
            fontSize = 27.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun StepBody(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        lineHeight = 26.sp,
    )
}

@Composable
private fun PointRow(glyph: Glyph, title: String, body: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconCircle(glyph = glyph, size = 46.dp)
        Spacer(Modifier.width(16.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CheckRow(text: String) {
    Row(
        modifier = Modifier.padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "✓",
            color = MaterialTheme.colorScheme.secondary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.width(14.dp))
        Text(text = text, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun NumberedStep(number: Int, text: String) {
    Row(
        modifier = Modifier.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = number.toString(),
                color = MaterialTheme.colorScheme.onPrimary,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Spacer(Modifier.width(16.dp))
        Text(text = text, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun SettingCard(
    glyph: Glyph,
    title: String,
    body: String,
    trailing: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconCircle(glyph = glyph, size = 46.dp)
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        trailing()
    }
}

@Composable
private fun DiscMark(size: androidx.compose.ui.unit.Dp) {
    val disc = MaterialTheme.colorScheme.onBackground
    val cut = MaterialTheme.colorScheme.background
    Canvas(modifier = Modifier.size(size)) {
        drawCircle(color = disc, radius = this.size.minDimension / 2f)
        val w = this.size.width
        val h = this.size.height
        val up = Path().apply {
            moveTo(w * 0.50f, h * 0.20f)
            lineTo(w * 0.68f, h * 0.44f)
            lineTo(w * 0.32f, h * 0.44f)
            close()
        }
        val down = Path().apply {
            moveTo(w * 0.32f, h * 0.56f)
            lineTo(w * 0.68f, h * 0.56f)
            lineTo(w * 0.50f, h * 0.80f)
            close()
        }
        drawPath(up, color = cut)
        drawPath(down, color = cut)
    }
}

@Composable
private fun TracePreview() {
    val line = MaterialTheme.colorScheme.primary
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
    ) {
        val points = listOf(
            0.55f, 0.50f, 0.58f, 0.46f, 0.52f, 0.40f, 0.44f, 0.34f,
            0.38f, 0.30f, 0.33f, 0.26f, 0.29f, 0.22f, 0.25f, 0.20f,
        )
        val path = Path()
        points.forEachIndexed { index, value ->
            val x = size.width * index / (points.size - 1)
            val y = size.height * value
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        val fill = Path().apply {
            addPath(path)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(fill, color = line.copy(alpha = 0.16f))
        drawPath(path, color = line, style = Stroke(width = 4f))
        drawCircle(
            color = line,
            radius = 6f,
            center = Offset(size.width - 6f, size.height * points.last()),
        )
    }
}

@Composable
private fun UsageChartPreview() {
    val wifi = MaterialTheme.colorScheme.primary
    val mobile = MaterialTheme.colorScheme.secondary
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(110.dp),
    ) {
        fun trace(points: List<Float>, color: Color) {
            val path = Path()
            points.forEachIndexed { index, value ->
                val x = size.width * index / (points.size - 1)
                val y = size.height * (1f - value)
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, color = color, style = Stroke(width = 4f))
            points.forEachIndexed { index, value ->
                val x = size.width * index / (points.size - 1)
                val y = size.height * (1f - value)
                drawCircle(color, radius = 5f, center = Offset(x, y))
            }
        }
        trace(listOf(0.35f, 0.48f, 0.72f, 0.66f, 0.42f, 0.55f, 0.62f), wifi)
        trace(listOf(0.10f, 0.13f, 0.16f, 0.15f, 0.12f, 0.13f, 0.14f), mobile)
    }
}

private enum class Glyph { BELL, BARS, BATTERY, GAUGE, SHIELD, PLAY }

@Composable
private fun IconCircle(glyph: Glyph, size: androidx.compose.ui.unit.Dp) {
    val bg = MaterialTheme.colorScheme.primary
    val fg = MaterialTheme.colorScheme.onPrimary
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size * 0.52f)) {
            val w = this.size.width
            val h = this.size.height
            val stroke = Stroke(width = w * 0.09f)
            when (glyph) {
                Glyph.BELL -> {
                    val bell = Path().apply {
                        moveTo(w * 0.50f, h * 0.14f)
                        cubicTo(
                            w * 0.72f, h * 0.14f, w * 0.80f, h * 0.34f,
                            w * 0.80f, h * 0.58f,
                        )
                        lineTo(w * 0.88f, h * 0.76f)
                        lineTo(w * 0.12f, h * 0.76f)
                        lineTo(w * 0.20f, h * 0.58f)
                        cubicTo(
                            w * 0.20f, h * 0.34f, w * 0.28f, h * 0.14f,
                            w * 0.50f, h * 0.14f,
                        )
                        close()
                    }
                    drawPath(bell, color = fg, style = stroke)
                    drawCircle(fg, radius = w * 0.07f, center = Offset(w * 0.5f, h * 0.88f))
                }
                Glyph.BARS -> {
                    val heights = listOf(0.35f, 0.55f, 0.75f, 0.95f)
                    heights.forEachIndexed { index, frac ->
                        val barW = w * 0.16f
                        val x = w * (0.08f + index * 0.24f)
                        drawRoundRect(
                            color = fg,
                            topLeft = Offset(x, h * (1f - frac)),
                            size = Size(barW, h * frac),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                        )
                    }
                }
                Glyph.BATTERY -> {
                    drawRoundRect(
                        color = fg,
                        topLeft = Offset(w * 0.06f, h * 0.28f),
                        size = Size(w * 0.76f, h * 0.44f),
                        cornerRadius = CornerRadius(h * 0.10f, h * 0.10f),
                        style = stroke,
                    )
                    drawRoundRect(
                        color = fg,
                        topLeft = Offset(w * 0.16f, h * 0.38f),
                        size = Size(w * 0.42f, h * 0.24f),
                        cornerRadius = CornerRadius(h * 0.05f, h * 0.05f),
                    )
                    drawLine(
                        fg,
                        Offset(w * 0.90f, h * 0.40f),
                        Offset(w * 0.90f, h * 0.60f),
                        strokeWidth = w * 0.09f,
                    )
                }
                Glyph.GAUGE -> {
                    drawArc(
                        color = fg,
                        startAngle = 150f,
                        sweepAngle = 240f,
                        useCenter = false,
                        topLeft = Offset(w * 0.08f, h * 0.08f),
                        size = Size(w * 0.84f, h * 0.84f),
                        style = stroke,
                    )
                    drawLine(
                        fg,
                        Offset(w * 0.50f, h * 0.54f),
                        Offset(w * 0.72f, h * 0.30f),
                        strokeWidth = w * 0.09f,
                    )
                    drawCircle(fg, radius = w * 0.07f, center = Offset(w * 0.5f, h * 0.54f))
                }
                Glyph.SHIELD -> {
                    val shield = Path().apply {
                        moveTo(w * 0.50f, h * 0.08f)
                        lineTo(w * 0.84f, h * 0.20f)
                        cubicTo(
                            w * 0.84f, h * 0.58f, w * 0.70f, h * 0.82f,
                            w * 0.50f, h * 0.94f,
                        )
                        cubicTo(
                            w * 0.30f, h * 0.82f, w * 0.16f, h * 0.58f,
                            w * 0.16f, h * 0.20f,
                        )
                        close()
                    }
                    drawPath(shield, color = fg, style = stroke)
                    val check = Path().apply {
                        moveTo(w * 0.34f, h * 0.50f)
                        lineTo(w * 0.46f, h * 0.62f)
                        lineTo(w * 0.68f, h * 0.36f)
                    }
                    drawPath(check, color = fg, style = stroke)
                }
                Glyph.PLAY -> {
                    val play = Path().apply {
                        moveTo(w * 0.30f, h * 0.18f)
                        lineTo(w * 0.82f, h * 0.50f)
                        lineTo(w * 0.30f, h * 0.82f)
                        close()
                    }
                    drawPath(play, color = fg)
                }
            }
        }
    }
}
