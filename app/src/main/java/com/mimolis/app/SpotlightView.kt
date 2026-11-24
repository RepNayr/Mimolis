package com.mimolis.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View

/**
 * Soft Center Spotlight custom view for Mimolis Onboarding.
 * 
 * Specifications:
 * - Character: Soft Center Spotlight
 * - Intensity: 25%
 * - Dimensions: 150% width and height of the brand group
 * - Shape: Horizontal Ellipse
 * - Behavior: Static (no breathing/pulsing)
 * - Layer: Placed above dark overlay, behind UI content.
 */
class SpotlightView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val spotlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private var focalCenterX = 0f
    private var focalCenterY = 0f
    private var spotlightWidth = 0f
    private var spotlightHeight = 0f
    private var isAnchored = false

    private val gradientMatrix = Matrix()
    private val spotlightRect = RectF()

    fun anchorToBrandBounds(centerX: Float, centerY: Float, brandWidth: Float, brandHeight: Float) {
        this.focalCenterX = centerX
        this.focalCenterY = centerY
        // 150% of brand group dimensions
        this.spotlightWidth = maxOf(brandWidth * 1.50f, 200f * resources.displayMetrics.density)
        this.spotlightHeight = maxOf(brandHeight * 1.50f, 160f * resources.displayMetrics.density)
        this.isAnchored = true

        setupGradient()
        invalidate()
    }

    private fun setupGradient() {
        if (spotlightWidth <= 0f || spotlightHeight <= 0f) return

        val radius = maxOf(spotlightWidth, spotlightHeight) / 2f

        // 25% intensity soft center spot fading to 0% transparent
        val centerColor = Color.argb((0.25f * 255).toInt(), 0xD8, 0xD8, 0xD8)
        val midColor = Color.argb((0.10f * 255).toInt(), 0x30, 0x30, 0x2F)
        val outerColor = Color.argb(0, 0x19, 0x18, 0x17)

        val gradient = RadialGradient(
            0f, 0f, radius,
            intArrayOf(centerColor, midColor, outerColor),
            floatArrayOf(0.0f, 0.5f, 1.0f),
            Shader.TileMode.CLAMP
        )

        // Scale matrix for Horizontal Ellipse (Width 150% vs Height 150%)
        val scaleX = 1.0f
        val scaleY = spotlightHeight / spotlightWidth

        gradientMatrix.reset()
        gradientMatrix.postScale(scaleX, scaleY)
        gradientMatrix.postTranslate(focalCenterX, focalCenterY)

        gradient.setLocalMatrix(gradientMatrix)
        spotlightPaint.shader = gradient

        spotlightRect.set(
            focalCenterX - spotlightWidth / 2f,
            focalCenterY - spotlightHeight / 2f,
            focalCenterX + spotlightWidth / 2f,
            focalCenterY + spotlightHeight / 2f
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (!isAnchored) return
        canvas.drawOval(spotlightRect, spotlightPaint)
    }
}
