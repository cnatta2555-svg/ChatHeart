package com.chatheart.assistant.service

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import android.view.RoundedCorner
import android.view.View
import android.view.animation.LinearInterpolator

/** Glowing border around all four screen edges. Draws only; never takes touches. */
class EdgeFrameView(context: Context, color: Int) : View(context) {

    private val density = resources.displayMetrics.density
    private val stroke = 5f * density
    private val glowWidth = 16f * density

    private val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = glowWidth
        maskFilter = BlurMaskFilter(12f * density, BlurMaskFilter.Blur.NORMAL)
    }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = stroke
    }
    private val rect = RectF()
    private var pulse = 1f
    private var animator: ValueAnimator? = null

    init {
        // BlurMaskFilter needs a software layer.
        setLayerType(LAYER_TYPE_SOFTWARE, null)
        setColor(color)
    }

    fun setColor(color: Int) {
        glow.color = color
        line.color = color
        invalidate()
    }

    /** Breathing animation while Claude is thinking. */
    fun setBusy(busy: Boolean) {
        animator?.cancel()
        animator = null
        if (busy) {
            animator = ValueAnimator.ofFloat(1f, 0.35f).apply {
                duration = 700
                repeatMode = ValueAnimator.REVERSE
                repeatCount = ValueAnimator.INFINITE
                interpolator = LinearInterpolator()
                addUpdateListener {
                    pulse = it.animatedValue as Float
                    invalidate()
                }
                start()
            }
        } else {
            pulse = 1f
            invalidate()
        }
    }

    private fun cornerRadius(): Float {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val r = rootWindowInsets?.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius
            if (r != null && r > 0) return r.toFloat()
        }
        return 28f * density
    }

    override fun onDraw(canvas: Canvas) {
        val inset = stroke / 2f
        rect.set(inset, inset, width - inset, height - inset)
        val r = (cornerRadius() - inset).coerceAtLeast(0f)
        glow.alpha = (200 * pulse).toInt()
        line.alpha = (255 * (0.55f + 0.45f * pulse)).toInt()
        canvas.drawRoundRect(rect, r, r, glow)
        canvas.drawRoundRect(rect, r, r, line)
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        super.onDetachedFromWindow()
    }
}
