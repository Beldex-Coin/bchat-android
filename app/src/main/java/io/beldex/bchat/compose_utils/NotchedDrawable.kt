package io.beldex.bchat.compose_utils

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.drawable.Drawable

/**
 * Background with the Revamp_2026 cut corners (top-right and bottom-left), drawn at the view's real
 * size so wrap-content chips never stretch the way a fixed vector would.
 * Pass [cutBottomLeft] = false for cards that only have the top-right corner cut.
 * Pass [glassEdge] = true for a glass rim: the stroke catches light at the top-left, fades along the
 * middle and glows again at the bottom-right, instead of one flat colour all round.
 */
class NotchedDrawable @JvmOverloads constructor(
    private val notchPx: Float,
    private val strokePx: Float,
    fillColor: Int,
    private val strokeColor: Int,
    private val cutBottomLeft: Boolean = true,
    private val glassEdge: Boolean = false
) : Drawable() {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fillColor }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = strokeColor
        style = Paint.Style.STROKE
        strokeWidth = strokePx
    }
    private val path = Path()

    override fun onBoundsChange(bounds: Rect) {
        super.onBoundsChange(bounds)
        line.shader = if (glassEdge && bounds.width() > 0 && bounds.height() > 0) {
            LinearGradient(
                0f, 0f, bounds.width().toFloat(), bounds.height().toFloat(),
                intArrayOf(scaleAlpha(3f), scaleAlpha(0.5f), scaleAlpha(1.6f)),
                null,
                Shader.TileMode.CLAMP
            )
        } else null
    }

    private fun scaleAlpha(factor: Float): Int {
        val a = (Color.alpha(strokeColor) * factor).toInt().coerceIn(0, 255)
        return Color.argb(a, Color.red(strokeColor), Color.green(strokeColor), Color.blue(strokeColor))
    }

    override fun draw(canvas: Canvas) {
        val half = strokePx / 2
        val l = half
        val t = half
        val r = bounds.width() - half
        val b = bounds.height() - half
        val n = minOf(notchPx, (r - l) / 2, (b - t) / 2)
        path.reset()
        path.moveTo(l, t)
        path.lineTo(r - n, t)
        path.lineTo(r, t + n)
        path.lineTo(r, b)
        if (cutBottomLeft) {
            path.lineTo(l + n, b)
            path.lineTo(l, b - n)
        } else {
            path.lineTo(l, b)
        }
        path.close()
        canvas.drawPath(path, fill)
        if (strokePx > 0f) canvas.drawPath(path, line)
    }

    override fun setAlpha(alpha: Int) {
        fill.alpha = alpha
        line.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {}

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
