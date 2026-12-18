package net.mangdev.mangarus.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import net.mangdev.mangarus.meter.SpeedFormatter
import net.mangdev.mangarus.speedtest.SpeedTestEngine
import net.mangdev.mangarus.speedtest.SpeedTestPhase
import net.mangdev.mangarus.speedtest.SpeedTestProgress
import kotlin.math.ln
import kotlin.math.roundToInt

/**
 * Stage 6 speedtest sub-screen (mockup v16 panel 3): thin arc + live
 * number, Ping/Turun/Naik phase chips, ping/jitter/loaded-latency rows,
 * filled Berhenti while running. No navbar. Honest error state.
 */
@Composable
fun SpeedTestScreen(
    lastDownMbps: Double,
    lastUpMbps: Double,
    hasLastResult: Boolean,
    onResult: (downMbps: Double, upMbps: Double) -> Unit,
    onClose: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val engine = remember { SpeedTestEngine() }
    var progress by remember { mutableStateOf<SpeedTestProgress?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var job by remember { mutableStateOf<Job?>(null) }
    val running = job?.isActive == true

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
                val result = engine.run { progress = it }
                val down = result.downloadMbps
                val up = result.uploadMbps
                if (down != null && up != null) onResult(down, up)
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

    val phase = progress?.phase
    val displayMbps = when {
        phase == SpeedTestPhase.DOWNLOAD || phase == SpeedTestPhase.UPLOAD ->
            progress?.liveMbps ?: 0.0
        phase == SpeedTestPhase.DONE -> progress?.downloadMbps ?: 0.0
        hasLastResult -> lastDownMbps
        else -> 0.0
    }
    val displayLabel = when (phase) {
        SpeedTestPhase.PING -> "Mengukur ping…"
        SpeedTestPhase.DOWNLOAD -> "Mbps download"
        SpeedTestPhase.UPLOAD -> "Mbps upload"
        SpeedTestPhase.DONE -> "Mbps download"
        null -> if (hasLastResult) "Mbps download · tes terakhir" else "Mbps"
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
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = "Tes kecepatan",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Server Cloudflare",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(28.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    SpeedArc(mbps = displayMbps)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (phase == null && !hasLastResult) {
                                "—"
                            } else {
                                SpeedFormatter.formatDisplayMbps(displayMbps)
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
                    "Latensi terbebani",
                    progress?.loadedLatencyMs?.let { "${it.roundToInt()} ms" },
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
                Button(
                    onClick = { start() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(50),
                ) {
                    Text(
                        text = if (phase == SpeedTestPhase.DONE) "Tes lagi" else "Mulai tes",
                        fontSize = 17.sp,
                    )
                }
                TextButton(onClick = onClose, modifier = Modifier.fillMaxWidth()) {
                    Text("Kembali")
                }
            }
        }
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
