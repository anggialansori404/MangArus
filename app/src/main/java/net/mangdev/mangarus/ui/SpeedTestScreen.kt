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
import androidx.compose.ui.graphics.drawscope.Stroke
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
import kotlin.math.ln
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
        progress = SpeedTestProgress(SpeedTestPhase.PING)
        job = scope.launch {
            try {
                val info = runCatching { NetworkInfoProvider.fetch(context) }.getOrNull()
                if (info != null) networkInfo = info
                val result = engine.run { progress = it }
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
        hasLastResult -> lastDownMbps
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
        null -> if (hasLastResult) "Mbps download · tes terakhir" else "Mbps"
    }
    val subtitle = networkInfo?.let { info ->
        buildString {
            append(info.label)
            info.maskedIp?.let { append(" · IP $it") }
        }
    } ?: "Server Cloudflare"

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
                Spacer(Modifier.height(20.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    SpeedArc(mbps = animatedMbps.toDouble())
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (phase == null && !hasLastResult) {
                                "—"
                            } else {
                                SpeedFormatter.formatDisplayMbps(animatedMbps.toDouble())
                            },
                            fontSize = 64.sp,
                            fontWeight = FontWeight.Light,
                        )
                        Text(
                            text = displayLabel,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    PhaseChip("Ping", phase == SpeedTestPhase.PING)
                    Spacer(Modifier.size(8.dp))
                    PhaseChip(
                        "Download",
                        phase == SpeedTestPhase.DOWNLOAD || phase == SpeedTestPhase.DONE,
                    )
                    Spacer(Modifier.size(8.dp))
                    PhaseChip("Upload", phase == SpeedTestPhase.UPLOAD)
                }
                Spacer(Modifier.height(28.dp))
                MetricRow("Ping", progress?.pingMs?.let { "${it.roundToInt()} ms" })
                MetricRow("Jitter", progress?.jitterMs?.let { "${it.roundToInt()} ms" })
                MetricRow(
                    "Packet loss",
                    progress?.packetLossPercent?.let {
                        "${SpeedFormatter.formatDisplayMbps(it)}%"
                    },
                )
                MetricRow(
                    "Latensi terbebani download",
                    progress?.loadedLatencyMs?.let { "${it.roundToInt()} ms" },
                )
                MetricRow(
                    "Latensi terbebani upload",
                    progress?.loadedUploadLatencyMs?.let { "${it.roundToInt()} ms" },
                )
                if (phase == SpeedTestPhase.DONE) {
                    Spacer(Modifier.height(10.dp))
                    MetricRow(
                        "Download",
                        progress?.downloadMbps?.let {
                            "${SpeedFormatter.formatDisplayMbps(it)} Mbps"
                        },
                    )
                    MetricRow(
                        "Upload",
                        progress?.uploadMbps?.let {
                            "${SpeedFormatter.formatDisplayMbps(it)} Mbps"
                        },
                    )
                    val ping = progress?.pingMs
                    val loadedDown = progress?.loadedLatencyMs
                    val loadedUp = progress?.loadedUploadLatencyMs
                    val worst = listOfNotNull(loadedDown, loadedUp).maxOrNull()
                    if (ping != null && worst != null) {
                        Spacer(Modifier.height(14.dp))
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
                        Spacer(Modifier.height(14.dp))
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

@Composable
private fun SpeedArc(mbps: Double) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    val arc = MaterialTheme.colorScheme.primary
    // Log scale so 10..1000 Mbps all read sensibly on one arc.
    val fraction = if (mbps <= 0.0) 0f else {
        (ln(1.0 + mbps) / ln(1.0 + 1000.0)).toFloat().coerceIn(0f, 1f)
    }
    Canvas(modifier = Modifier.size(260.dp)) {
        val stroke = 10f
        val inset = stroke / 2f + 4f
        val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
        val topLeft = Offset(inset, inset)
        drawArc(
            color = track,
            startAngle = 135f,
            sweepAngle = 270f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        if (fraction > 0f) {
            drawArc(
                color = arc,
                startAngle = 135f,
                sweepAngle = 270f * fraction,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
    }
}

@Composable
private fun PhaseChip(label: String, active: Boolean) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(
                if (active) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                },
            )
            .padding(horizontal = 18.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (active) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

@Composable
private fun MetricRow(label: String, value: String?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value ?: "—",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
        )
    }
}
