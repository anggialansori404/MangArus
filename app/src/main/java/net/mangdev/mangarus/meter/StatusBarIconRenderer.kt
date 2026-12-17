package net.mangdev.mangarus.meter

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.Typeface
import kotlin.math.roundToInt

/**
 * Renders the monochrome white-on-transparent status-bar small icon bitmap.
 *
 * The user size setting scales how much of the icon slot the digits fill:
 * Android scales the bitmap into the slot by height, so apparent size comes
 * from the digit height fraction, plus a wider canvas at larger scales so
 * digits are not squeezed. The bitmap is recreated only when scale changes;
 * per-second renders reuse it.
 */
class StatusBarIconRenderer {
    private var currentScale: Float = 0f
    private var width: Int = 1
    private var height: Int = BASE_HEIGHT
    private var bitmap: Bitmap = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
    private var canvas: Canvas = Canvas(bitmap)

    private val shapePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
        textAlign = Paint.Align.LEFT
    }

    private val iconPath = Path()
    private val cutoutPath = Path()
    private val fontMetrics = Paint.FontMetrics()

    fun render(direction: IndicatorDirection, displayText: String, scale: Float): Bitmap {
        ensureBitmap(scale)
        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)

        val iconRight = when (direction) {
            IndicatorDirection.BALANCED -> drawBalancedDisc(scale)
            IndicatorDirection.UPLOAD -> drawDirectionArrow(upward = true, scale = scale)
            IndicatorDirection.DOWNLOAD,
            IndicatorDirection.IDLE,
            -> drawDirectionArrow(upward = false, scale = scale)
        }

        val textLeft = iconRight + ICON_TEXT_GAP * scale
        val maxTextWidth = (width - textLeft - RIGHT_PADDING).coerceAtLeast(16f)

        var textSize = (BASE_TEXT_SIZE * scale)
            .coerceAtMost(height * MAX_TEXT_HEIGHT_FRACTION)
        textPaint.textSize = textSize
        val measured = textPaint.measureText(displayText)
        if (measured > maxTextWidth && measured > 0f) {
            textSize = (textSize * (maxTextWidth / measured)).coerceAtLeast(MIN_TEXT_SIZE)
            textPaint.textSize = textSize
        }

        textPaint.getFontMetrics(fontMetrics)
        val baselineY = height / 2f - (fontMetrics.ascent + fontMetrics.descent) / 2f
        canvas.drawText(displayText, textLeft, baselineY, textPaint)

        return bitmap
    }

    private fun ensureBitmap(scale: Float) {
        if (scale == currentScale) return
        currentScale = scale
        width = (BASE_WIDTH * scale).roundToInt().coerceAtLeast(48)
        height = BASE_HEIGHT
        bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        canvas = Canvas(bitmap)
    }

    private fun drawDirectionArrow(upward: Boolean, scale: Float): Float {
        val left = LEFT_PADDING
        val right = left + ARROW_WIDTH * scale
        val midX = (left + right) / 2f
        val arrowHeight = (ARROW_HEIGHT * scale).coerceAtMost(height * 0.42f)
        val top = (height - arrowHeight) / 2f
        val bottom = top + arrowHeight

        iconPath.reset()
        if (upward) {
            iconPath.moveTo(midX, top)
            iconPath.lineTo(right, bottom)
            iconPath.lineTo(left, bottom)
        } else {
            iconPath.moveTo(left, top)
            iconPath.lineTo(right, top)
            iconPath.lineTo(midX, bottom)
        }
        iconPath.close()
        canvas.drawPath(iconPath, shapePaint)
        return right
    }

    /**
     * Filled disc with up/down triangular cutouts (v12 B).
     */
    private fun drawBalancedDisc(scale: Float): Float {
        val radius = (DISC_RADIUS * scale).coerceAtMost(height * 0.42f)
        val cx = LEFT_PADDING + radius
        val cy = height / 2f

        iconPath.reset()
        iconPath.addCircle(cx, cy, radius, Path.Direction.CW)

        cutoutPath.reset()
        // Upper upward triangle cutout
        val triHalfW = radius * 0.48f
        val gap = 1.6f
        val topApexY = cy - radius * 0.68f
        val topBaseY = cy - gap
        cutoutPath.moveTo(cx, topApexY)
        cutoutPath.lineTo(cx + triHalfW, topBaseY)
        cutoutPath.lineTo(cx - triHalfW, topBaseY)
        cutoutPath.close()

        // Lower downward triangle cutout
        val botBaseY = cy + gap
        val botApexY = cy + radius * 0.68f
        cutoutPath.moveTo(cx - triHalfW, botBaseY)
        cutoutPath.lineTo(cx + triHalfW, botBaseY)
        cutoutPath.lineTo(cx, botApexY)
        cutoutPath.close()

        iconPath.op(cutoutPath, Path.Op.DIFFERENCE)
        canvas.drawPath(iconPath, shapePaint)
        return cx + radius
    }

    companion object {
        private const val BASE_WIDTH = 96f
        private const val BASE_HEIGHT = 72
        private const val LEFT_PADDING = 1f
        private const val RIGHT_PADDING = 1f
        private const val ICON_TEXT_GAP = 4f
        private const val ARROW_WIDTH = 17f
        private const val ARROW_HEIGHT = 15f
        private const val DISC_RADIUS = 12f
        // 52/72 = 72% of slot height at scale 1.0 (was 44/72 = 61%: too small).
        private const val BASE_TEXT_SIZE = 52f
        private const val MAX_TEXT_HEIGHT_FRACTION = 0.94f
        private const val MIN_TEXT_SIZE = 24f
    }
}
