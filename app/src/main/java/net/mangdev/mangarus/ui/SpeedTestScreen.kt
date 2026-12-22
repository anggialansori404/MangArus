package net.mangdev.mangarus.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import net.mangdev.mangarus.meter.SpeedFormatter
import net.mangdev.mangarus.speedtest.BufferbloatGrade
import net.mangdev.mangarus.speedtest.NetworkInfo
import net.mangdev.mangarus.speedtest.NetworkInfoProvider
import net.mangdev.mangarus.speedtest.SpeedTestEngine
import net.mangdev.mangarus.speedtest.SpeedTestEntry
import net.mangdev.mangarus.speedtest.SpeedTestPhase
import net.mangdev.mangarus.speedtest.SpeedTestProgress
import net.mangdev.mangarus.ui.components.Hairline
import net.mangdev.mangarus.ui.components.ScreenHeader
import net.mangdev.mangarus.usage.UsageFormatter
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.roundToInt

/**
 * Speedtest v2 (approved mockup 2026-12-18): header chip + network subtitle,
 * arc + live number, Ping/Download/Upload chips, metric rows, bufferbloat
 * grade card, data used, share, and on-device result history below.
 * No navbar. Honest error state; no fake numbers.
 */
@Composable
fun SpeedTestScreen(
    lastDownMbps: Double,
    lastUpMbps: Double,
    hasLastResult: Boolean,
    history: List<SpeedTestEntry>,
    onResult: (SpeedTestEntry) -> Unit,
    onDeleteEntry: (SpeedTestEntry) -> Unit,
    onClearHistory: () -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val engine = remember { SpeedTestEngine() }
    var progress by remember { mutableStateOf<SpeedTestProgress?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var job by remember { mutableStateOf<Job?>(null) }
    var networkInfo by remember { mutableStateOf<NetworkInfo?>(null) }
    var lastEntry by remember { mutableStateOf<SpeedTestEntry?>(null) }
    val downSamples = remember { mutableStateListOf<Double>() }
    val upSamples = remember { mutableStateListOf<Double>() }
    val running = job?.isActive == true

    LaunchedEffect(Unit) {
        networkInfo = runCatching { NetworkInfoProvider.fetch(context) }.getOrNull()
    }

    DisposableEffect(Unit) {
        onDispose {
            engine.cancel()
            job?.cancel()
        }
    }
    BackHandler {
        engine.cancel()
        job?.cancel()
        onClose()
    }

    fun start() {
        error = null
        downSamples.clear()
        upSamples.clear()
        progress = SpeedTestProgress(SpeedTestPhase.PING)
        job = scope.launch {
            try {
                val info = runCatching { NetworkInfoProvider.fetch(context) }.getOrNull()
                if (info != null) networkInfo = info
                // Engine callbacks arrive on IO threads; marshal every state
                // mutation to main or Compose can crash iterating samples.
                val result = engine.run { update ->
                    scope.launch {
                        progress = update
                        val live = update.liveMbps
                        if (live != null) {
                            when (update.phase) {
                                SpeedTestPhase.DOWNLOAD -> {
                                    downSamples.add(live)
                                    if (downSamples.size > 160) downSamples.removeAt(0)
                                }
                                SpeedTestPhase.UPLOAD -> {
                                    upSamples.add(live)
                                    if (upSamples.size > 160) upSamples.removeAt(0)
                                }
                                else -> Unit
                            }
                        }
                    }
                }
                val down = result.downloadMbps
                val up = result.uploadMbps
                if (down != null && up != null) {
                    val entry = SpeedTestEntry(
                        atMs = System.currentTimeMillis(),
                        downloadMbps = down,
                        uploadMbps = up,
                        pingMs = result.pingMs ?: 0.0,
                        jitterMs = result.jitterMs ?: 0.0,
                        loadedLatencyMs = result.loadedLatencyMs,
                        loadedUploadLatencyMs = result.loadedUploadLatencyMs,
                        packetLossPercent = result.packetLossPercent,
                        networkLabel = info?.label ?: networkInfo?.label ?: "",
                        bytesUsed = result.bytesUsed,
                    )
                    lastEntry = entry
                    onResult(entry)
                }
            } catch (e: SpeedTestEngine.SpeedTestCancelled) {
                progress = null
            } catch (e: CancellationException) {
                progress = null
            } catch (e: Exception) {
                error = "Tes gagal: ${e.message ?: e.javaClass.simpleName}"
                progress = null
            }
        }
    }

    fun stop() {
        engine.cancel()
        job?.cancel()
        progress = null
    }

    fun share(entry: SpeedTestEntry) {
        val grade = entry.grade?.let { " · Bufferbloat ${it.letter}" } ?: ""
        val text = "Hasil tes kecepatan MangArus\n" +
            "Download ${SpeedFormatter.formatDisplayMbps(entry.downloadMbps)} Mbps · " +
            "Upload ${SpeedFormatter.formatDisplayMbps(entry.uploadMbps)} Mbps\n" +
            "Ping ${entry.pingMs.roundToInt()} ms · Jitter ${entry.jitterMs.roundToInt()} ms" +
            (entry.packetLossPercent?.let {
                " · Packet loss ${SpeedFormatter.formatDisplayMbps(it)}%"
            } ?: "") + "$grade\n" +
            entry.networkLabel
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Bagikan hasil"))
        }
    }

    val phase = progress?.phase
    val displayMbps = when {
        phase == SpeedTestPhase.DOWNLOAD || phase == SpeedTestPhase.UPLOAD ->
            progress?.liveMbps ?: 0.0
        phase == SpeedTestPhase.DONE -> progress?.downloadMbps ?: 0.0
        else -> 0.0
    }
    // Glide between engine samples instead of stepping.
    val animatedMbps by animateFloatAsState(
        targetValue = displayMbps.toFloat(),
        animationSpec = tween(durationMillis = 350),
        label = "speedGauge",
    )
    val displayLabel = when (phase) {
        SpeedTestPhase.PING -> "Mengukur ping…"
        SpeedTestPhase.DOWNLOAD -> "Mbps download"
        SpeedTestPhase.UPLOAD -> "Mbps upload"
        SpeedTestPhase.DONE -> "Mbps download"
        null -> "Mbps"
    }
    val subtitle = networkInfo?.label ?: "Server Cloudflare"
    val detailLine = networkInfo?.detailLine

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
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                ScreenHeader(
                    title = "Tes kecepatan",
                    subtitle = subtitle,
                    chipLabel = "Cloudflare",
                )
                if (detailLine != null) {
                    Text(
                        text = detailLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                Spacer(Modifier.height(8.dp))
                // nPerf-style semicircle gauge with needle.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(252.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    SpeedGauge(
                        mbps = animatedMbps.toDouble(),
                        color = if (phase == SpeedTestPhase.UPLOAD) {
                            Color(0xFFA882FA)
                        } else {
                            Color(0xFFF6821F)
                        },
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(top = 128.dp),
                    ) {
                        Text(
                            text = if (phase == null) {
                                "0,0"
                            } else {
                                SpeedFormatter.formatDisplayMbps(animatedMbps.toDouble())
                            },
                            fontSize = 56.sp,
                            fontWeight = FontWeight.Light,
                        )
                        Text(
                            text = displayLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                // Cloudflare-style live area charts.
                ChartRow(
                    label = "Download",
                    valueMbps = when (phase) {
                        SpeedTestPhase.DOWNLOAD -> progress?.liveMbps
                        SpeedTestPhase.DONE, SpeedTestPhase.UPLOAD ->
                            progress?.downloadMbps
                        else -> null
                    },
                    samples = downSamples,
                    color = Color(0xFFF6821F),
                )
                Spacer(Modifier.height(14.dp))
                ChartRow(
                    label = "Upload",
                    valueMbps = when (phase) {
                        SpeedTestPhase.UPLOAD -> progress?.liveMbps
                        SpeedTestPhase.DONE -> progress?.uploadMbps
                        else -> null
                    },
                    samples = upSamples,
                    color = Color(0xFFA882FA),
                )
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricCard(
                        label = "Latency",
                        value = progress?.pingMs?.let { "${it.roundToInt()} ms" },
                        sub = run {
                            val d = progress?.loadedLatencyMs
                            val u = progress?.loadedUploadLatencyMs
                            if (d != null || u != null) {
                                "↓${d?.roundToInt() ?: "—"} ↑${u?.roundToInt() ?: "—"}"
                            } else {
                                null
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                    MetricCard(
                        label = "Jitter",
                        value = progress?.jitterMs?.let { "${it.roundToInt()} ms" },
                        sub = null,
                        modifier = Modifier.weight(1f),
                    )
                    MetricCard(
                        label = "Packet loss",
                        value = progress?.packetLossPercent?.let {
                            "${SpeedFormatter.formatDisplayMbps(it)}%"
                        },
                        sub = null,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (phase == SpeedTestPhase.DONE) {
                    val down = progress?.downloadMbps ?: 0.0
                    val ping = progress?.pingMs ?: 0.0
                    val loss = progress?.packetLossPercent ?: 0.0
                    Spacer(Modifier.height(18.dp))
                    EstimateBar(
                        label = "Browsing (estimasi)",
                        percent = estimateBrowsing(down, ping, loss),
                    )
                    Spacer(Modifier.height(12.dp))
                    EstimateBar(
                        label = "Streaming (estimasi)",
                        percent = estimateStreaming(down, loss),
                    )
                    val loadedDown = progress?.loadedLatencyMs
                    val loadedUp = progress?.loadedUploadLatencyMs
                    val worst = listOfNotNull(loadedDown, loadedUp).maxOrNull()
                    if (worst != null) {
                        Spacer(Modifier.height(16.dp))
                        GradeCard(
                            grade = BufferbloatGrade.fromDeltaMs(worst - ping),
                            deltaMs = (worst - ping).roundToInt(),
                            worstDirection = if (loadedUp != null && loadedUp == worst) {
                                "upload"
                            } else {
                                "download"
                            },
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Packet loss = permintaan ping gagal dari 20x",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    val bytes = progress?.bytesUsed ?: 0L
                    if (bytes > 0L) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Data terpakai tes ini: ${UsageFormatter.formatBytes(bytes)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (error != null) {
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = error!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (!running && phase != SpeedTestPhase.DONE) {
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "Tes memakai data sekitar 300–600 MB. " +
                            "Gunakan Wi-Fi bila kuota seluler terbatas.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (history.isNotEmpty()) {
                    Spacer(Modifier.height(32.dp))
                    Hairline()
                    Spacer(Modifier.height(20.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Riwayat tes",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "Hapus semua",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onClearHistory() }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                        )
                    }
                    val recent = history.take(7).reversed()
                    if (recent.size > 1) {
                        Spacer(Modifier.height(12.dp))
                        TrendSparkline(values = recent.map { it.downloadMbps })
                        val average = recent.map { it.downloadMbps }.average()
                        Text(
                            text = "Download ${recent.size} tes terakhir · rata-rata " +
                                "${SpeedFormatter.formatDisplayMbps(average)} Mbps",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    history.forEach { entry ->
                        HistoryCard(entry = entry, onDelete = { onDeleteEntry(entry) })
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Hasil tersimpan di perangkat · ketuk × untuk hapus",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            if (running) {
                Button(
                    onClick = { stop() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(50),
                ) {
                    Text(text = "Berhenti", fontSize = 17.sp)
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = { start() },
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            text = if (phase == SpeedTestPhase.DONE) "Tes lagi" else "Mulai tes",
                            fontSize = 17.sp,
                        )
                    }
                    val shareEntry = lastEntry ?: history.firstOrNull()
                    if (shareEntry != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .clickable { share(shareEntry) },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Bagikan hasil",
                                    fontSize = 17.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
                TextButton(onClick = onClose, modifier = Modifier.fillMaxWidth()) {
                    Text("Kembali")
                }
            }
        }
    }
}

@Composable
private fun GradeCard(grade: BufferbloatGrade, deltaMs: Int, worstDirection: String) {
    val (container, content) = when (grade) {
        BufferbloatGrade.A, BufferbloatGrade.B ->
            Color(0xFF1B4D30) to Color(0xFF81C995)
        BufferbloatGrade.C -> Color(0xFF4D3F1B) to Color(0xFFFDD663)
        BufferbloatGrade.D, BufferbloatGrade.F ->
            Color(0xFF4D1B1B) to Color(0xFFF28B82)
    }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(container),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = grade.letter,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = content,
                )
            }
            Column(modifier = Modifier.padding(start = 14.dp)) {
                Text(
                    text = "Bufferbloat ${grade.letter} — ${grade.label}",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = "Terburuk: latensi naik $deltaMs ms ($worstDirection)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun HistoryCard(entry: SpeedTestEntry, onDelete: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = formatEntryTime(entry.atMs),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "▼ ${SpeedFormatter.formatDisplayMbps(entry.downloadMbps)}  " +
                        "▲ ${SpeedFormatter.formatDisplayMbps(entry.uploadMbps)}",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = "×",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(start = 12.dp)
                        .clip(CircleShape)
                        .clickable { onDelete() }
                        .padding(horizontal = 6.dp),
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (entry.networkLabel.isNotBlank()) {
                        Text(
                            text = entry.networkLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = "Ping ${entry.pingMs.roundToInt()} ms",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                entry.grade?.let { grade ->
                    val color = when (grade) {
                        BufferbloatGrade.A, BufferbloatGrade.B -> Color(0xFF81C995)
                        BufferbloatGrade.C -> Color(0xFFFDD663)
                        BufferbloatGrade.D, BufferbloatGrade.F -> Color(0xFFF28B82)
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerLow),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = grade.letter,
                            fontWeight = FontWeight.Bold,
                            color = color,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrendSparkline(values: List<Double>) {
    val color = MaterialTheme.colorScheme.primary
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
    ) {
        if (values.size < 2) return@Canvas
        val max = values.max().coerceAtLeast(1.0)
        val min = values.min()
        val range = (max - min).coerceAtLeast(1.0)
        val points = values.mapIndexed { index, value ->
            Offset(
                x = size.width * index / (values.size - 1),
                y = size.height * (0.85f - 0.7f * ((value - min) / range).toFloat()),
            )
        }
        for (i in 0 until points.size - 1) {
            drawLine(color, points[i], points[i + 1], strokeWidth = 4f, cap = StrokeCap.Round)
        }
        points.forEach { drawCircle(color, radius = 6f, center = it) }
    }
}

private fun formatEntryTime(atMs: Long): String {
    val now = Calendar.getInstance()
    val then = Calendar.getInstance().apply { timeInMillis = atMs }
    val time = SimpleDateFormat("HH.mm", Locale("id", "ID")).format(Date(atMs))
    val sameDay = now.get(Calendar.YEAR) == then.get(Calendar.YEAR) &&
        now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    val isYesterday = yesterday.get(Calendar.YEAR) == then.get(Calendar.YEAR) &&
        yesterday.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)
    return when {
        sameDay -> "Hari ini $time"
        isYesterday -> "Kemarin $time"
        else -> SimpleDateFormat("d MMM HH.mm", Locale("id", "ID")).format(Date(atMs))
    }
}





/** nPerf-style semicircle gauge: log scale 0..300 Mbps, needle + arc. */
@Composable
private fun SpeedGauge(mbps: Double, color: Color) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    val needle = MaterialTheme.colorScheme.onSurface
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val fraction = if (mbps <= 0.0) 0f else {
        (log10(1.0 + mbps) / log10(301.0)).toFloat().coerceIn(0f, 1f)
    }
    Canvas(modifier = Modifier.size(width = 300.dp, height = 190.dp)) {
        val stroke = 16f
        val radius = (size.width / 2f) - 34f
        val center = Offset(size.width / 2f, radius + 26f)
        val arcSize = Size(radius * 2, radius * 2)
        val topLeft = Offset(center.x - radius, center.y - radius)
        drawArc(
            color = track,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        if (fraction > 0f) {
            drawArc(
                color = color,
                startAngle = 180f,
                sweepAngle = 180f * fraction,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
        // Scale labels.
        val paint = android.graphics.Paint().apply {
            this.color = labelColor.toArgb()
            textSize = 30f
            textAlign = android.graphics.Paint.Align.CENTER
            isAntiAlias = true
        }
        listOf(0, 10, 50, 100, 300).forEach { value ->
            val f = log10(1.0 + value) / log10(301.0)
            val angle = Math.toRadians(180.0 + 180.0 * f)
            val lx = center.x + (radius + 30f) * cos(angle).toFloat()
            val ly = center.y + (radius + 30f) * sin(angle).toFloat() + 10f
            drawContext.canvas.nativeCanvas.drawText(value.toString(), lx, ly, paint)
        }
        // Needle.
        val needleAngle = Math.toRadians(180.0 + 180.0 * fraction)
        drawLine(
            color = needle,
            start = center,
            end = Offset(
                center.x + (radius - 30f) * cos(needleAngle).toFloat(),
                center.y + (radius - 30f) * sin(needleAngle).toFloat(),
            ),
            strokeWidth = 6f,
            cap = StrokeCap.Round,
        )
        drawCircle(color = needle, radius = 11f, center = center)
    }
}

/** Cloudflare-style label + value + live area chart. */
@Composable
private fun ChartRow(
    label: String,
    valueMbps: Double?,
    samples: List<Double>,
    color: Color,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = color,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = valueMbps?.let {
                    "${SpeedFormatter.formatDisplayMbps(it)} Mbps"
                } ?: "— Mbps",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Medium,
            )
        }
        Spacer(Modifier.height(6.dp))
        AreaChart(samples = samples, color = color)
    }
}

@Composable
private fun AreaChart(samples: List<Double>, color: Color) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp),
    ) {
        drawLine(
            color = track,
            start = Offset(0f, size.height - 1f),
            end = Offset(size.width, size.height - 1f),
            strokeWidth = 2f,
        )
        val snapshot = samples.toList()
        if (snapshot.size < 2) return@Canvas
        val maxValue = (snapshot.maxOrNull() ?: 1.0).coerceAtLeast(1.0) * 1.15
        val stepX = size.width / (snapshot.size - 1)
        val linePath = Path()
        snapshot.forEachIndexed { index, value ->
            val x = index * stepX
            val y = size.height - (value / maxValue * size.height).toFloat()
            if (index == 0) linePath.moveTo(x, y) else linePath.lineTo(x, y)
        }
        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(path = fillPath, color = color.copy(alpha = 0.28f))
        drawPath(
            path = linePath,
            color = color,
            style = Stroke(width = 4f, cap = StrokeCap.Round),
        )
    }
}

@Composable
private fun MetricCard(
    label: String,
    value: String?,
    sub: String?,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.extraLarge,
        modifier = modifier,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value ?: "—",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = sub ?: " ",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EstimateBar(label: String, percent: Int) {
    Column {
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "$percent%",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(percent / 100f)
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF81C995)),
            )
        }
    }
}

/** Honest estimates from measured speed/latency/loss, labelled as such. */
private fun estimateBrowsing(downMbps: Double, pingMs: Double, lossPercent: Double): Int {
    val speedScore = (log10(1.0 + downMbps) / log10(101.0)) * 70.0
    val latencyScore = (30.0 - (pingMs / 10.0)).coerceIn(0.0, 30.0)
    return (speedScore + latencyScore - lossPercent * 2.0)
        .roundToInt().coerceIn(0, 100)
}

private fun estimateStreaming(downMbps: Double, lossPercent: Double): Int {
    val speedScore = (log10(1.0 + downMbps) / log10(51.0)) * 100.0
    return (speedScore - lossPercent * 2.0).roundToInt().coerceIn(0, 100)
}
