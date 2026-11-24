package com.mimolis.app

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.util.Log
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator

/**
 * Alignment metadata for paired logo artwork and mask resources.
 */
data class LogoMetadata(
    val logoResId: Int,
    val maskResId: Int,
    val normMinX: Float,
    val normMinY: Float,
    val normWidth: Float,
    val normHeight: Float
)

/**
 * System Boot Emblem view for Mimolis Onboarding.
 * 
 * Composition & Geometry:
 * - Emblem View: 140dp × 140dp
 * - Outer Silver Ring: 1.6dp stroke, #D8D8D8, visible inner diameter 124.8dp
 * - Deep Graphite Channel: 6dp per side, #242322
 * - Circular Logo Badge: 112.8dp diameter (56.4dp radius)
 * 
 * Animation Sequence:
 * 1. Ring Draw-On: 0° to 360° clockwise from 12 o'clock (800ms)
 * 2. Delay: 100ms
 * 3. Unified Badge Reveal: 85% to 100% scale, 0% to 100% opacity (400ms Ease-Out)
 * 4. Ring Dimming: 100% to 35% opacity (200ms) - completes BEFORE light sweep
 * 5. Light Sweep: 45° diagonal reflection pass (800ms Ease-In-Out) + Afterglow (120ms)
 * 6. Completion Listener
 */
class SystemBootEmblemView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    companion object {
        private const val TAG = "SystemBootEmblemView"

        // Default paired logo metadata for logo_apk.jpg and logo_apk_mask.png
        val DEFAULT_LOGO_METADATA = LogoMetadata(
            logoResId = R.drawable.logo_apk,
            maskResId = R.drawable.logo_apk_mask,
            normMinX = 0.1430664f,
            normMinY = 0.1904297f,
            normWidth = 0.7294922f,
            normHeight = 0.6171875f
        )
    }

    private val density = resources.displayMetrics.density

    private var currentMetadata: LogoMetadata = DEFAULT_LOGO_METADATA
    private var logoBitmap: Bitmap? = null
    private var maskBitmap: Bitmap? = null

    // Animation progress states
    private var ringProgress = 0f        // 0f to 1f
    private var logoScale = 0.85f        // 0.85f to 1.0f
    private var logoAlpha = 0f           // 0f to 1f
    private var ringAlpha = 1.0f         // 1.0f -> 0.35f
    private var sweepProgress = 0f       // 0f to 1f
    private var sweepAlpha = 0f          // 0f to 0.25f
    private var isSweeping = false

    // Paints
    private val graphitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#242322")
    }

    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.6f * density
        color = Color.parseColor("#D8D8D8")
    }

    private val logoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    private val sweepPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
    }

    private val ringSweepPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
    }

    // Geometry objects for zero-allocation rendering
    private val ringBounds = RectF()
    private val badgeRect = RectF()
    private val maskRect = RectF()
    private val badgeClipPath = Path()

    private var onAnimationCompleteListener: (() -> Unit)? = null

    init {
        loadLogoResources(currentMetadata)
    }

    fun setLogoMetadata(metadata: LogoMetadata) {
        this.currentMetadata = metadata
        loadLogoResources(metadata)
        invalidate()
    }

    private fun loadLogoResources(metadata: LogoMetadata) {
        try {
            logoBitmap = BitmapFactory.decodeResource(resources, metadata.logoResId)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load logo bitmap: ${e.message}")
            logoBitmap = null
        }

        try {
            maskBitmap = BitmapFactory.decodeResource(resources, metadata.maskResId)
        } catch (e: Exception) {
            Log.w(TAG, "Mask bitmap missing or failed to decode, using reflection fallback: ${e.message}")
            maskBitmap = null
        }
    }

    fun setOnAnimationCompleteListener(listener: () -> Unit) {
        this.onAnimationCompleteListener = listener
    }

    fun startBootSequence() {
        ringProgress = 0f
        logoScale = 0.85f
        logoAlpha = 0f
        ringAlpha = 1.0f
        sweepProgress = 0f
        sweepAlpha = 0f
        isSweeping = false
        invalidate()

        // 1. Ring Draw-On (800ms)
        val ringAnim = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 800L
            interpolator = LinearInterpolator()
            addUpdateListener { anim ->
                ringProgress = anim.animatedValue as Float
                invalidate()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    // Delay 100ms before Logo Reveal
                    postDelayed({ startLogoReveal() }, 100L)
                }
            })
        }
        ringAnim.start()
    }

    private fun startLogoReveal() {
        // 2. Unified Badge Reveal (85%->100% scale, 0%->100% alpha, 400ms Ease-Out)
        val logoAnim = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 400L
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                val fraction = anim.animatedValue as Float
                logoScale = 0.85f + (0.15f * fraction)
                logoAlpha = fraction
                invalidate()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    // 3. Ring Dimming FIRST (200ms) before Light Sweep
                    dimRingOpacityThenStartSweep()
                }
            })
        }
        logoAnim.start()
    }

    private fun dimRingOpacityThenStartSweep() {
        val ringDimAnim = ValueAnimator.ofFloat(1.0f, 0.35f).apply {
            duration = 200L
            addUpdateListener { anim ->
                ringAlpha = anim.animatedValue as Float
                invalidate()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    // 4. Start Light Sweep ONLY AFTER ring dimming completes
                    startLightSweep()
                }
            })
        }
        ringDimAnim.start()
    }

    private fun startLightSweep() {
        isSweeping = true
        sweepAlpha = 0.25f

        // 5. Light Sweep (800ms Ease-In-Out)
        val sweepAnim = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 800L
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener { anim ->
                sweepProgress = anim.animatedValue as Float
                invalidate()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    // 6. Afterglow for 120ms
                    startAfterglow()
                }
            })
        }
        sweepAnim.start()
    }

    private fun startAfterglow() {
        val glowAnim = ValueAnimator.ofFloat(0.25f, 0f).apply {
            duration = 120L
            addUpdateListener { anim ->
                sweepAlpha = anim.animatedValue as Float
                invalidate()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    isSweeping = false
                    invalidate()
                    onAnimationCompleteListener?.invoke()
                }
            })
        }
        glowAnim.start()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w <= 0 || h <= 0) return

        val outerSize = minOf(w, h).toFloat()
        val bandWidth = outerSize * 0.20f
        val sweepColor = Color.argb((0.25f * 255).toInt(), 0xD8, 0xD8, 0xD8)
        val transparentColor = Color.argb(0, 0xD8, 0xD8, 0xD8)

        val gradient = LinearGradient(
            -bandWidth / 2f, 0f, bandWidth / 2f, 0f,
            intArrayOf(transparentColor, sweepColor, transparentColor),
            floatArrayOf(0.0f, 0.5f, 1.0f),
            Shader.TileMode.CLAMP
        )
        sweepPaint.shader = gradient

        val ringSweepGradient = LinearGradient(
            -bandWidth / 2f, 0f, bandWidth / 2f, 0f,
            intArrayOf(transparentColor, Color.argb((0.18f * 255).toInt(), 0xD8, 0xD8, 0xD8), transparentColor),
            floatArrayOf(0.0f, 0.5f, 1.0f),
            Shader.TileMode.CLAMP
        )
        ringSweepPaint.shader = ringSweepGradient
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0 || h <= 0) return

        val outerSize = minOf(w, h)
        val centerX = w / 2f
        val centerY = h / 2f

        // Geometry Ratios (Section 6)
        val ringStrokePx = 1.6f * density
        val ringCenterlineRadius = (63.2f / 140f) * outerSize
        val ringInnerRadius = (62.4f / 140f) * outerSize
        val badgeFullRadius = (56.4f / 140f) * outerSize

        // LAYER 1 — Deep Graphite Channel (#242322)
        canvas.drawCircle(centerX, centerY, ringInnerRadius, graphitePaint)

        // LAYER 2 — Circular Logo Badge (Anti-Aliased Circular Clipping)
        if (logoAlpha > 0f && logoBitmap != null) {
            val currentBadgeRadius = badgeFullRadius * logoScale

            badgeClipPath.reset()
            badgeClipPath.addCircle(centerX, centerY, currentBadgeRadius, Path.Direction.CW)

            val saveBadge = canvas.save()
            canvas.clipPath(badgeClipPath)

            // Centered Fit-Center Badge Bounds
            badgeRect.set(
                centerX - currentBadgeRadius,
                centerY - currentBadgeRadius,
                centerX + currentBadgeRadius,
                centerY + currentBadgeRadius
            )

            logoPaint.alpha = (logoAlpha * 255).toInt()
            canvas.drawBitmap(logoBitmap!!, null, badgeRect, logoPaint)

            // LAYER 2.1 — Contour Light Sweep on Artwork (Mask-Aware)
            if (isSweeping && sweepAlpha > 0f) {
                if (maskBitmap != null && isValidMetadata(currentMetadata)) {
                    val saveSweep = canvas.saveLayer(badgeRect, null)

                    // 1. Draw Diagonal Light Sweep Band
                    val bandWidth = outerSize * 0.20f
                    val totalTravel = outerSize * 2.5f
                    val currentTravel = -bandWidth + (sweepProgress * totalTravel)

                    canvas.save()
                    canvas.translate(centerX + currentTravel - outerSize, centerY)
                    canvas.rotate(45f, 0f, 0f)
                    canvas.drawRect(-bandWidth, -outerSize * 2f, bandWidth, outerSize * 2f, sweepPaint)
                    canvas.restore()

                    // 2. Alpha Mask Compositing (DST_IN to artwork contours)
                    val maskX = badgeRect.left + (badgeRect.width() * currentMetadata.normMinX)
                    val maskY = badgeRect.top + (badgeRect.height() * currentMetadata.normMinY)
                    val maskW = badgeRect.width() * currentMetadata.normWidth
                    val maskH = badgeRect.height() * currentMetadata.normHeight
                    maskRect.set(maskX, maskY, maskX + maskW, maskY + maskH)

                    maskPaint.alpha = (sweepAlpha * 255).toInt()
                    canvas.drawBitmap(maskBitmap!!, null, maskRect, maskPaint)

                    canvas.restoreToCount(saveSweep)
                }
            }

            canvas.restoreToCount(saveBadge)
        }

        // LAYER 3 — Silver Ring (#D8D8D8 1.6dp stroke) - Drawn ON TOP of Badge
        if (ringProgress > 0f) {
            ringPaint.strokeWidth = ringStrokePx
            ringPaint.alpha = (ringAlpha * 255).toInt()
            ringBounds.set(
                centerX - ringCenterlineRadius,
                centerY - ringCenterlineRadius,
                centerX + ringCenterlineRadius,
                centerY + ringCenterlineRadius
            )
            val sweepAngle = 360f * ringProgress
            canvas.drawArc(ringBounds, -90f, sweepAngle, false, ringPaint)

            // LAYER 3.1 — Soft Ring Reflection
            if (isSweeping && sweepAlpha > 0f) {
                val saveRingSweep = canvas.saveLayer(ringBounds, null)
                canvas.drawArc(ringBounds, -90f, sweepAngle, false, ringPaint)

                val bandWidth = outerSize * 0.20f
                val totalTravel = outerSize * 2.5f
                val currentTravel = -bandWidth + (sweepProgress * totalTravel)

                canvas.save()
                canvas.translate(centerX + currentTravel - outerSize, centerY)
                canvas.rotate(45f, 0f, 0f)
                canvas.drawRect(-bandWidth, -outerSize * 2f, bandWidth, outerSize * 2f, ringSweepPaint)
                canvas.restore()

                canvas.restoreToCount(saveRingSweep)
            }
        }
    }

    private fun isValidMetadata(meta: LogoMetadata): Boolean {
        return meta.normWidth > 0f && meta.normHeight > 0f &&
                meta.normMinX >= 0f && meta.normMinY >= 0f &&
                (meta.normMinX + meta.normWidth) <= 1.05f &&
                (meta.normMinY + meta.normHeight) <= 1.05f
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val defaultSize = (140f * density).toInt()
        val width = resolveSize(defaultSize, widthMeasureSpec)
        val height = resolveSize(defaultSize, heightMeasureSpec)
        val size = minOf(width, height)
        setMeasuredDimension(size, size)
    }
}
