package net.mangdev.mangarus.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.mangdev.mangarus.ui.components.AppUsageRow
import net.mangdev.mangarus.ui.components.ScreenHeader
import net.mangdev.mangarus.ui.components.UsageErrorState
import net.mangdev.mangarus.ui.components.UsageLoadingState
import net.mangdev.mangarus.ui.components.UsagePermissionState
import net.mangdev.mangarus.usage.DayUsage
import net.mangdev.mangarus.usage.UsageFormatter
import java.time.DayOfWeek

private enum class RiwayatTab { HARIAN, PER_APLIKASI }

@Composable
fun RiwayatScreen(
    usageState: UsageUiState,
    onOpenUsageSettings: () -> Unit,
    onRetryUsage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var tab by remember { mutableStateOf(RiwayatTab.HARIAN) }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
        ScreenHeader(title = "Riwayat", subtitle = "7 hari terakhir")
        Spacer(modifier = Modifier.height(20.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = tab == RiwayatTab.HARIAN,
                onClick = { tab = RiwayatTab.HARIAN },
                label = { Text("Harian") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
            FilterChip(
                selected = tab == RiwayatTab.PER_APLIKASI,
                onClick = { tab = RiwayatTab.PER_APLIKASI },
                label = { Text("Per aplikasi") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
        }
        Spacer(modifier = Modifier.height(20.dp))

        when (usageState) {
            UsageUiState.Loading -> UsageLoadingState()
            UsageUiState.NoPermission -> UsagePermissionState(onOpenSettings = onOpenUsageSettings)
            is UsageUiState.Error -> UsageErrorState(
                message = usageState.message,
                onRetry = onRetryUsage,
            )

            is UsageUiState.Loaded -> {
                val snapshot = usageState.snapshot
                AnimatedContent(
                    targetState = tab,
                    transitionSpec = {
                        (fadeIn(tween(220)) + slideInHorizontally(tween(220)) { it / 10 })
                            .togetherWith(
                                fadeOut(tween(160)) +
                                    slideOutHorizontally(tween(160)) { -it / 10 },
                            )
                    },
                    label = "riwayatTab",
                ) { currentTab ->
                Column {
                when (currentTab) {
                    RiwayatTab.HARIAN -> {
                        TwoLineChart(days = snapshot.last7Days)
                        Spacer(modifier = Modifier.height(28.dp))
                        Text(
                            text = "Aplikasi terboros hari ini",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        if (snapshot.topAppsToday.isEmpty()) {
                            Text(
                                text = "Belum ada pemakaian per aplikasi hari ini.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            val maxTotal = snapshot.topAppsToday.maxOf { it.totalBytes }
                            snapshot.topAppsToday.take(3).forEach { app ->
                                AppUsageRow(app = app, maxTotalBytes = maxTotal, showSplit = false)
                            }
                        }
                    }

                    RiwayatTab.PER_APLIKASI -> {
                        Text(
                            text = "Pemakaian hari ini per aplikasi",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        if (snapshot.topAppsToday.isEmpty()) {
                            Text(
                                text = "Belum ada pemakaian per aplikasi hari ini.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            val maxTotal = snapshot.topAppsToday.maxOf { it.totalBytes }
                            snapshot.topAppsToday.forEach { app ->
                                AppUsageRow(app = app, maxTotalBytes = maxTotal, showSplit = true)
                            }
                        }
                    }
                }
                }
                }
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = "Data dari statistik jaringan Android; bisa berbeda tipis dari catatan operator.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun TwoLineChart(days: List<DayUsage>) {
    val wifiColor = MaterialTheme.colorScheme.primary
    val mobileColor = MaterialTheme.colorScheme.secondary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val textMeasurer = rememberTextMeasurer()

    val maxBytes = remember(days) {
        days.maxOfOrNull { maxOf(it.wifiBytes, it.mobileBytes) } ?: 0L
    }
    val peakDay = remember(days) {
        days.maxByOrNull { maxOf(it.wifiBytes, it.mobileBytes) }
    }
    val totalBytes = remember(days) { days.sumOf { it.totalBytes } }
    val peakLabel = remember(maxBytes, labelColor) {
        if (maxBytes > 0L) {
            textMeasurer.measure(
                text = "${UsageFormatter.formatGbValue(maxBytes)} GB",
                style = TextStyle(color = labelColor, fontSize = 12.sp),
            )
        } else {
            null
        }
    }

    if (maxBytes <= 0L) {
        Text(
            text = "Belum ada pemakaian tercatat dalam 7 hari terakhir.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 32.dp),
        )
    } else {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp),
        ) {
            val leftPad = 14.dp.toPx()
            val rightPad = 14.dp.toPx()
            val topPad = 30.dp.toPx()
            val bottomPad = 10.dp.toPx()
            val chartWidth = size.width - leftPad - rightPad
            val chartHeight = size.height - topPad - bottomPad
            val stepX = if (days.size > 1) chartWidth / (days.size - 1) else chartWidth

            fun point(index: Int, bytes: Long): Offset {
                val x = leftPad + index * stepX
                val y = topPad + chartHeight - (bytes.toFloat() / maxBytes.toFloat()) * chartHeight
                return Offset(x, y)
            }

            // Hairline grid at 0%, 50%, 100% of peak.
            for (fraction in listOf(0f, 0.5f, 1f)) {
                val y = topPad + chartHeight - fraction * chartHeight
                drawLine(
                    color = gridColor,
                    start = Offset(leftPad, y),
                    end = Offset(size.width - rightPad, y),
                    strokeWidth = 1f,
                )
            }

            fun drawSeries(values: List<Long>, color: androidx.compose.ui.graphics.Color) {
                var previous: Offset? = null
                values.forEachIndexed { index, bytes ->
                    val current = point(index, bytes)
                    previous?.let { prev ->
                        drawLine(
                            color = color,
                            start = prev,
                            end = current,
                            strokeWidth = 3f,
                            cap = StrokeCap.Round,
                        )
                    }
                    previous = current
                }
                values.forEachIndexed { index, bytes ->
                    val current = point(index, bytes)
                    drawCircle(color = color, radius = 5f, center = current)
                }
            }

            drawSeries(days.map { it.wifiBytes }, wifiColor)
            drawSeries(days.map { it.mobileBytes }, mobileColor)

            // Peak label above the highest point (measured once, cached above).
            if (peakDay != null && peakLabel != null) {
                val peakIndex = days.indexOf(peakDay)
                val peakBytes = maxOf(peakDay.wifiBytes, peakDay.mobileBytes)
                val peakPoint = point(peakIndex, peakBytes)
                val labelX = (peakPoint.x - peakLabel.size.width / 2f)
                    .coerceIn(0f, size.width - peakLabel.size.width)
                drawText(
                    textLayoutResult = peakLabel,
                    topLeft = Offset(
                        labelX,
                        (peakPoint.y - peakLabel.size.height - 8f).coerceAtLeast(0f),
                    ),
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp)) {
            days.forEach { day ->
                Text(
                    text = dayLabel(day.date.dayOfWeek),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(14.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LegendDot(color = wifiColor, label = "Wi-Fi")
        Spacer(modifier = Modifier.size(16.dp))
        LegendDot(color = mobileColor, label = "Data seluler")
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = "total ${UsageFormatter.formatBytes(totalBytes)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LegendDot(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp),
        )
    }
}

private fun dayLabel(day: DayOfWeek): String = when (day) {
    DayOfWeek.MONDAY -> "Sen"
    DayOfWeek.TUESDAY -> "Sel"
    DayOfWeek.WEDNESDAY -> "Rab"
    DayOfWeek.THURSDAY -> "Kam"
    DayOfWeek.FRIDAY -> "Jum"
    DayOfWeek.SATURDAY -> "Sab"
    DayOfWeek.SUNDAY -> "Min"
}
