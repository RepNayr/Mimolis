package com.mimolis.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View

/**
 * HalftoneBackgroundView
 * Renders a subtle manga printed halftone dot texture over paper background (#FAF9F5).
 */
class HalftoneBackgroundView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val bgPaint = Paint().apply {
        color = Color.parseColor("#FAF9F5")
        style = Paint.Style.FILL
    }

    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#191817")
        alpha = 14 // ~5.5% opacity for fine printed screen-tone dot pattern
        style = Paint.Style.FILL
    }

    private val dotRadiusDp = 1.2f
    private val spacingDp = 10f

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0 || h <= 0) return

        // 1. Base Paper Color (#FAF9F5)
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        // 2. Fine Staggered Manga Halftone Dot Grid
        val density = resources.displayMetrics.density
        val radius = dotRadiusDp * density
        val spacing = spacingDp * density

        val cols = (w / spacing).toInt() + 1
        val rows = (h / spacing).toInt() + 1

        for (row in 0..rows) {
            val y = row * spacing
            val xOffset = if (row % 2 == 1) spacing / 2f else 0f
            for (col in 0..cols) {
                val x = col * spacing + xOffset
                if (x in 0f..w && y in 0f..h) {
                    canvas.drawCircle(x, y, radius, dotPaint)
                }
            }
        }
    }
}
