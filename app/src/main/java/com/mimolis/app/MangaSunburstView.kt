package com.mimolis.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View

/**
 * Custom View that draws subtle manga-style radial sunburst lines
 * behind the countdown focus panel.
 */
class MangaSunburstView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#191817")
        alpha = 18 // ~7% opacity for subtle manga radial texture
        style = Paint.Style.FILL
    }

    private val rayPath = Path()
    private val numRays = 16

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0 || h <= 0) return

        val cx = w / 2f
        val cy = h / 2f
        val maxRadius = Math.hypot(cx.toDouble(), cy.toDouble()).toFloat()

        val angleStep = (2.0 * Math.PI / numRays).toFloat()
        val rayWidth = angleStep * 0.35f

        for (i in 0 until numRays) {
            val angle = i * angleStep
            val a1 = angle - rayWidth / 2f
            val a2 = angle + rayWidth / 2f

            rayPath.reset()
            rayPath.moveTo(cx, cy)
            rayPath.lineTo(
                cx + maxRadius * Math.cos(a1.toDouble()).toFloat(),
                cy + maxRadius * Math.sin(a1.toDouble()).toFloat()
            )
            rayPath.lineTo(
                cx + maxRadius * Math.cos(a2.toDouble()).toFloat(),
                cy + maxRadius * Math.sin(a2.toDouble()).toFloat()
            )
            rayPath.close()

            canvas.drawPath(rayPath, linePaint)
        }
    }
}
