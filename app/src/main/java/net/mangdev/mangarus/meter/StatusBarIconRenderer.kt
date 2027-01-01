package net.mangdev.mangarus.meter

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.Typeface

/**
 * Renders the monochrome white-on-transparent status-bar small icon bitmap.
 *
 * The user size setting scales how much of the icon slot the digits fill.
 * The bitmap aspect is FIXED at every scale: widening the canvas for larger
 * sizes made Android scale the whole bitmap down to the slot width, which
 * flattened (gepeng) the digits vertically. Instead, larger sizes use
 * taller, horizontally condensed digits inside the same canvas.
 */
class StatusBarIconRenderer {
    private val width: Int = BASE_WIDTH
    private val height: Int = BASE_HEIGHT
    private val bitmap: Bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    private val canvas: Canvas = Canvas(bitmap)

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
        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)

        val iconRight = when (direction) {
            IndicatorDirection.BALANCED -> drawBalancedDisc(scale)
            IndicatorDirection.UPLOAD -> drawDirectionArrow(upward = true, scale = scale)
            IndicatorDirection.DOWNLOAD,
            IndicatorDirection.IDLE,
            -> drawDirectionArrow(upward = false, scale = scale)
        }

        val textLeft = iconRight + ICON_TEXT_GAP
        val maxTextWidth = (width - textLeft - RIGHT_PADDING).coerceAtLeast(16f)

        // Distinct heights per size: Besar/Sangat besar previously both
        // hit the height cap and differed only by condensing, which read
        // as "size setting does nothing" in ColorOS's fixed icon slot
        // (Boss, 2027-01-02). Stroke weight also grows with size so the
        // difference survives slot scaling.
        var textSize = when {
            scale <= 0.9f -> 40f
            scale <= 1.1f -> 50f
            scale <= 1.45f -> 62f
            else -> height * MAX_TEXT_HEIGHT_FRACTION
        }
        textPaint.textSize = textSize
        textPaint.style = Paint.Style.FILL_AND_STROKE
        textPaint.strokeWidth = ((scale - 0.8f) * 3.2f).coerceAtLeast(0f)
        // Taller digits need horizontal condensing to fit the fixed canvas.
        textPaint.textScaleX = when {
            scale <= 0.9f -> 0.88f
            scale <= 1.1f -> 0.84f
            scale <= 1.45f -> 0.78f
            else -> 0.72f
        }
        textPaint.letterSpacing = -0.02f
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

    private fun drawDirectionArrow(upward: Boolean, scale: Float): Float {
        val left = LEFT_PADDING
        val right = left + ARROW_WIDTH * (0.8f + 0.2f * scale)
        val midX = (left + right) / 2f
        val arrowHeight = (ARROW_HEIGHT * (0.8f + 0.2f * scale)).coerceAtMost(height * 0.42f)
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
        val radius = (DISC_RADIUS * (0.8f + 0.2f * scale)).coerceAtMost(height * 0.42f)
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
        // Fixed narrow aspect (~1.17) at every size: wider canvases get
        // scaled down to the slot width by Android and flatten/shrink the
        // digits. Narrow canvas + tall condensed digits matches the height
        // of vivo's built-in net-speed indicator.
        private const val BASE_WIDTH = 84
        private const val BASE_HEIGHT = 72
        private const val LEFT_PADDING = 1f
        private const val RIGHT_PADDING = 1f
        private const val ICON_TEXT_GAP = 2f
        private const val ARROW_WIDTH = 13f
        private const val ARROW_HEIGHT = 12f
        private const val DISC_RADIUS = 10f
        // 58/72 = 81% of slot height at Sedang; Besar/Sangat besar hit the
        // 97% cap and differ by condensing. User compared against vivo's
        // built-in meter and the old 52 read too small.
        private const val BASE_TEXT_SIZE = 58f
        private const val MAX_TEXT_HEIGHT_FRACTION = 0.97f
        private const val MIN_TEXT_SIZE = 24f
    }
}
