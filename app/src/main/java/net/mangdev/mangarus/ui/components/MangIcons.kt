package net.mangdev.mangarus.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

enum class MangIcon {
    GAUGE,
    HISTORY,
    SETTINGS,
    WIFI,
    SIGNAL,
    QUOTA,
    DOWN,
    UP,
    BELL,
    MOON,
    WARN,
    THEME,
    UPDATE,
    INFO,
    LANG,
}

/**
 * Small line icons drawn in Compose so the app needs no icon-font dependency.
 * Stroke-only, round caps, matching the minimalist Material direction.
 */
@Composable
fun MangIconView(
    icon: MangIcon,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val strokeWidth = this.size.minDimension * 0.09f
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f

        when (icon) {
            MangIcon.GAUGE -> {
                // Semicircle arc opening downward + needle.
                drawArc(
                    color = tint,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(w * 0.10f, h * 0.22f),
                    size = Size(w * 0.80f, h * 0.80f),
                    style = stroke,
                )
                drawLine(
                    color = tint,
                    start = Offset(cx, h * 0.62f),
                    end = Offset(w * 0.68f, h * 0.38f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round,
                )
                drawCircle(color = tint, radius = strokeWidth * 0.9f, center = Offset(cx, h * 0.62f))
            }

            MangIcon.HISTORY -> {
                // Clock face with a counter-clockwise arrow gap at top-left.
                drawArc(
                    color = tint,
                    startAngle = -60f,
                    sweepAngle = 300f,
                    useCenter = false,
                    topLeft = Offset(w * 0.14f, h * 0.14f),
                    size = Size(w * 0.72f, h * 0.72f),
                    style = stroke,
                )
                // Arrowhead at the arc start (top, slightly right of centre).
                val tip = Offset(cx + w * 0.18f, h * 0.16f)
                drawLine(tint, tip, Offset(tip.x - w * 0.16f, tip.y - h * 0.02f), strokeWidth, StrokeCap.Round)
                drawLine(tint, tip, Offset(tip.x - w * 0.02f, tip.y + h * 0.16f), strokeWidth, StrokeCap.Round)
                // Hands.
                drawLine(tint, Offset(cx, cy), Offset(cx, h * 0.32f), strokeWidth, StrokeCap.Round)
                drawLine(tint, Offset(cx, cy), Offset(w * 0.64f, cy), strokeWidth, StrokeCap.Round)
            }

            MangIcon.SETTINGS -> {
                // Gear: thick ring + short teeth + centre dot.
                drawCircle(
                    color = tint,
                    radius = w * 0.27f,
                    center = Offset(cx, cy),
                    style = Stroke(width = strokeWidth * 1.5f, cap = StrokeCap.Round),
                )
                for (i in 0 until 8) {
                    val angle = Math.toRadians(i * 45.0)
                    val inner = w * 0.33f
                    val outer = w * 0.44f
                    drawLine(
                        color = tint,
                        start = Offset(cx + (inner * cos(angle)).toFloat(), cy + (inner * sin(angle)).toFloat()),
                        end = Offset(cx + (outer * cos(angle)).toFloat(), cy + (outer * sin(angle)).toFloat()),
                        strokeWidth = strokeWidth * 1.7f,
                        cap = StrokeCap.Round,
                    )
                }
                drawCircle(color = tint, radius = strokeWidth * 0.95f, center = Offset(cx, cy))
            }

            MangIcon.WIFI -> {
                for ((index, fraction) in listOf(0.86f, 0.60f, 0.34f).withIndex()) {
                    val arcSize = w * fraction
                    drawArc(
                        color = tint,
                        startAngle = 215f,
                        sweepAngle = 110f,
                        useCenter = false,
                        topLeft = Offset(cx - arcSize / 2f, h * 0.78f - arcSize / 2f),
                        size = Size(arcSize, arcSize),
                        style = stroke,
                    )
                    if (index == 2) break
                }
                drawCircle(color = tint, radius = strokeWidth, center = Offset(cx, h * 0.78f))
            }

            MangIcon.SIGNAL -> {
                val barWidth = w * 0.13f
                val gap = w * 0.09f
                val heights = listOf(0.28f, 0.48f, 0.68f, 0.88f)
                var x = w * 0.10f
                for (fraction in heights) {
                    val barHeight = h * fraction
                    drawLine(
                        color = tint,
                        start = Offset(x + barWidth / 2f, h * 0.90f),
                        end = Offset(x + barWidth / 2f, h * 0.90f - barHeight),
                        strokeWidth = barWidth,
                        cap = StrokeCap.Round,
                    )
                    x += barWidth + gap
                }
            }

            MangIcon.QUOTA -> {
                // Percent mark inside a circle.
                drawCircle(
                    color = tint,
                    radius = w * 0.38f,
                    center = Offset(cx, cy),
                    style = stroke,
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.62f, h * 0.34f),
                    end = Offset(w * 0.38f, h * 0.66f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round,
                )
                drawCircle(color = tint, radius = strokeWidth * 0.85f, center = Offset(w * 0.38f, h * 0.36f))
                drawCircle(color = tint, radius = strokeWidth * 0.85f, center = Offset(w * 0.62f, h * 0.64f))
            }

            MangIcon.DOWN -> {
                val path = Path().apply {
                    moveTo(w * 0.22f, h * 0.32f)
                    lineTo(w * 0.78f, h * 0.32f)
                    lineTo(cx, h * 0.72f)
                    close()
                }
                drawPath(path, color = tint)
            }

            MangIcon.UP -> {
                drawLine(tint, Offset(cx, h * 0.82f), Offset(cx, h * 0.30f), strokeWidth, StrokeCap.Round)
                val path = Path().apply {
                    moveTo(w * 0.26f, h * 0.42f)
                    lineTo(w * 0.74f, h * 0.42f)
                    lineTo(cx, h * 0.14f)
                    close()
                }
                drawPath(path, color = tint)
            }

            MangIcon.BELL -> {
                drawArc(
                    color = tint,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(w * 0.24f, h * 0.14f),
                    size = Size(w * 0.52f, h * 0.62f),
                    style = stroke,
                )
                drawLine(tint, Offset(w * 0.24f, h * 0.45f), Offset(w * 0.16f, h * 0.72f), strokeWidth, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.76f, h * 0.45f), Offset(w * 0.84f, h * 0.72f), strokeWidth, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.14f, h * 0.72f), Offset(w * 0.86f, h * 0.72f), strokeWidth, StrokeCap.Round)
                drawCircle(color = tint, radius = strokeWidth * 0.9f, center = Offset(cx, h * 0.84f))
            }

            MangIcon.MOON -> {
                drawArc(
                    color = tint,
                    startAngle = 55f,
                    sweepAngle = 250f,
                    useCenter = false,
                    topLeft = Offset(w * 0.14f, h * 0.12f),
                    size = Size(w * 0.72f, h * 0.76f),
                    style = stroke,
                )
                drawArc(
                    color = tint,
                    startAngle = 290f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(w * 0.34f, h * 0.10f),
                    size = Size(w * 0.62f, h * 0.80f),
                    style = stroke,
                )
            }

            MangIcon.WARN -> {
                val path = Path().apply {
                    moveTo(cx, h * 0.14f)
                    lineTo(w * 0.86f, h * 0.80f)
                    lineTo(w * 0.14f, h * 0.80f)
                    close()
                }
                drawPath(path, color = tint, style = stroke)
                drawLine(tint, Offset(cx, h * 0.42f), Offset(cx, h * 0.62f), strokeWidth, StrokeCap.Round)
                drawCircle(color = tint, radius = strokeWidth * 0.85f, center = Offset(cx, h * 0.72f))
            }

            MangIcon.THEME -> {
                drawCircle(color = tint, radius = w * 0.36f, center = Offset(cx, cy), style = stroke)
                drawArc(
                    color = tint,
                    startAngle = -90f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(cx - w * 0.36f, cy - h * 0.36f),
                    size = Size(w * 0.72f, h * 0.72f),
                )
            }

            MangIcon.UPDATE -> {
                drawArc(
                    color = tint,
                    startAngle = -35f,
                    sweepAngle = 290f,
                    useCenter = false,
                    topLeft = Offset(w * 0.16f, h * 0.16f),
                    size = Size(w * 0.68f, h * 0.68f),
                    style = stroke,
                )
                val tip = Offset(w * 0.80f, h * 0.22f)
                drawLine(tint, tip, Offset(tip.x - w * 0.20f, tip.y - h * 0.02f), strokeWidth, StrokeCap.Round)
                drawLine(tint, tip, Offset(tip.x - w * 0.02f, tip.y + h * 0.20f), strokeWidth, StrokeCap.Round)
            }

            MangIcon.INFO -> {
                drawCircle(color = tint, radius = w * 0.38f, center = Offset(cx, cy), style = stroke)
                drawCircle(color = tint, radius = strokeWidth * 0.9f, center = Offset(cx, h * 0.34f))
                drawLine(tint, Offset(cx, h * 0.48f), Offset(cx, h * 0.70f), strokeWidth, StrokeCap.Round)
            }

            MangIcon.LANG -> {
                drawCircle(color = tint, radius = w * 0.38f, center = Offset(cx, cy), style = stroke)
                drawArc(
                    color = tint,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(cx - w * 0.17f, cy - h * 0.38f),
                    size = Size(w * 0.34f, h * 0.76f),
                    style = stroke,
                )
                drawLine(tint, Offset(w * 0.14f, cy), Offset(w * 0.86f, cy), strokeWidth, StrokeCap.Round)
            }
        }
    }
}
