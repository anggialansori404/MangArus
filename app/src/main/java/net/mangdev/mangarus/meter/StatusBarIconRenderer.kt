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
 * Reuses a single Bitmap, Canvas, Paint, and Path to avoid per-second allocations.
 */
class StatusBarIconRenderer(
    private val width: Int = 84,
    private val height: Int = 72,
) {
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

    fun render(direction: IndicatorDirection, displayText: String): Bitmap {
        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)

        val iconRight = when (direction) {
            IndicatorDirection.BALANCED -> drawBalancedDisc()
            IndicatorDirection.UPLOAD -> drawDirectionArrow(upward = true)
            IndicatorDirection.DOWNLOAD,
            IndicatorDirection.IDLE,
            -> drawDirectionArrow(upward = false)
        }

        val textLeft = iconRight + ICON_TEXT_GAP
        val maxTextWidth = (width - textLeft - RIGHT_PADDING).coerceAtLeast(16f)

        var textSize = BASE_TEXT_SIZE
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

    private fun drawDirectionArrow(upward: Boolean): Float {
        val left = LEFT_PADDING
        val right = left + ARROW_WIDTH
        val midX = (left + right) / 2f
        val top = (height - ARROW_HEIGHT) / 2f
        val bottom = top + ARROW_HEIGHT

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
    private fun drawBalancedDisc(): Float {
        val cx = LEFT_PADDING + DISC_RADIUS
        val cy = height / 2f

        iconPath.reset()
        iconPath.addCircle(cx, cy, DISC_RADIUS, Path.Direction.CW)

        cutoutPath.reset()
        // Upper upward triangle cutout
        val triHalfW = DISC_RADIUS * 0.48f
        val gap = 1.6f
        val topApexY = cy - DISC_RADIUS * 0.68f
        val topBaseY = cy - gap
        cutoutPath.moveTo(cx, topApexY)
        cutoutPath.lineTo(cx + triHalfW, topBaseY)
        cutoutPath.lineTo(cx - triHalfW, topBaseY)
        cutoutPath.close()

        // Lower downward triangle cutout
        val botBaseY = cy + gap
        val botApexY = cy + DISC_RADIUS * 0.68f
        cutoutPath.moveTo(cx - triHalfW, botBaseY)
        cutoutPath.lineTo(cx + triHalfW, botBaseY)
        cutoutPath.lineTo(cx, botApexY)
        cutoutPath.close()

        iconPath.op(cutoutPath, Path.Op.DIFFERENCE)
        canvas.drawPath(iconPath, shapePaint)
        return cx + DISC_RADIUS
    }

    companion object {
        private const val LEFT_PADDING = 2f
        private const val RIGHT_PADDING = 2f
        private const val ICON_TEXT_GAP = 4f
        private const val ARROW_WIDTH = 16f
        private const val ARROW_HEIGHT = 14f
        private const val DISC_RADIUS = 11f
        private const val BASE_TEXT_SIZE = 44f
        private const val MIN_TEXT_SIZE = 24f
    }
}
