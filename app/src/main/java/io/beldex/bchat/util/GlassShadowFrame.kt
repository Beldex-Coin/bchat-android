package io.beldex.bchat.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.widget.FrameLayout
import androidx.annotation.ColorInt
import io.beldex.bchat.R
import kotlin.math.ceil
import kotlin.math.max

class GlassShadowFrame @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    private val density = resources.displayMetrics.density

    @ColorInt var shadowColor: Int = Color.argb(166, 0, 0, 0)
        set(value) { field = value; paint.color = value; invalidate() }

    var shadowBlur: Float = 16f * density
        set(value) { field = value; cache = null; invalidate() }

    var shadowDy: Float = 6.65f * density
        set(value) { field = value; invalidate() }

    var cornerRadius: Float = 26f * density
        set(value) { field = value; cache = null; invalidate() }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private var cache: Bitmap? = null
    private var cacheWidth = 0
    private var cacheHeight = 0

    init {
        setWillNotDraw(false)
        context.obtainStyledAttributes(attrs, R.styleable.GlassShadowFrame).apply {
            shadowColor = getColor(R.styleable.GlassShadowFrame_shadow_color, shadowColor)
            shadowBlur = getDimension(R.styleable.GlassShadowFrame_shadow_blur, shadowBlur)
            shadowDy = getDimension(R.styleable.GlassShadowFrame_shadow_dy, shadowDy)
            cornerRadius = getDimension(R.styleable.GlassShadowFrame_shadow_cornerRadius, cornerRadius)
            recycle()
        }
        paint.color = shadowColor
    }

    private val margin get() = shadowBlur * 1.5f

    private fun shadowBitmap(width: Int, height: Int): Bitmap? {
        cache?.let { if (cacheWidth == width && cacheHeight == height && !it.isRecycled) return it }
        cache?.recycle()
        cache = null
        val m = margin
        val bw = ceil((width + 2 * m) * SCALE).toInt()
        val bh = ceil((height + 2 * m) * SCALE).toInt()
        if (bw <= 0 || bh <= 0) return null
        val bitmap = runCatching { Bitmap.createBitmap(bw, bh, Bitmap.Config.ALPHA_8) }.getOrNull() ?: return null
        // A design blur of B is a Gaussian with sigma B / 2; BlurMaskFilter takes a radius (sigma ~= 0.577 r + 0.5).
        val sigma = shadowBlur / 2f * SCALE
        val radius = max(0.5f, (sigma - 0.5f) / 0.57735f)
        val shape = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            maskFilter = BlurMaskFilter(radius, BlurMaskFilter.Blur.NORMAL)
        }
        val r = cornerRadius * SCALE
        Canvas(bitmap).drawRoundRect(
            RectF(m * SCALE, m * SCALE, (m + width) * SCALE, (m + height) * SCALE), r, r, shape
        )
        cache = bitmap
        cacheWidth = width
        cacheHeight = height
        return bitmap
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val panel = getChildAt(0) ?: return
        if (panel.visibility != VISIBLE || panel.width <= 0 || panel.height <= 0) return
        val bitmap = shadowBitmap(panel.width, panel.height) ?: return
        val m = margin
        canvas.save()
        canvas.translate(panel.left - m, panel.top - m + shadowDy)
        canvas.scale(1f / SCALE, 1f / SCALE)
        canvas.drawBitmap(bitmap, 0f, 0f, paint)
        canvas.restore()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        cache?.recycle()
        cache = null
    }

    private companion object {
        const val SCALE = 0.25f
    }
}
