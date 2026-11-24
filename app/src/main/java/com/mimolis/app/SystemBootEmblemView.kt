package com.mimolis.app

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import androidx.core.content.ContextCompat

/**
 * System Boot Emblem view for Mimolis Onboarding.
 * 
 * Animation Stages:
 * 1. Ring Draw-On: 0° to 360° clockwise starting from 12 o'clock, 800ms.
 * 2. Delay 100ms.
 * 3. Logo Reveal: 85% to 100% scale, 0% to 100% alpha, 400ms Ease-Out.
 * 4. Ring Alpha: Dims to 35% opacity.
 * 5. Light Sweep: 45° diagonal reflection pass (800ms) with 120ms afterglow, shape-aware clipped.
 * 6. Triggers completion listener.
 */
class SystemBootEmblemView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val density = resources.displayMetrics.density

    // Logo Drawable
    private var logoDrawable: Drawable? = ContextCompat.getDrawable(context, R.drawable.ic_mimolis_placeholder)

    // Animation progress states
    private var ringProgress = 0f        // 0f to 1f (draw-on angle fraction)
    private var logoScale = 0.85f        // 0.85f to 1.0f
    private var logoAlpha = 0f           // 0f to 1f
    private var ringAlpha = 1.0f         // 1.0f -> 0.35f
    private var sweepProgress = 0f       // 0f to 1f (light sweep path)
    private var sweepAlpha = 0f          // 0f to 0.25f (intensity)
    private var isSweeping = false

    // Paints
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.6f * density
        color = Color.parseColor("#D8D8D8")
    }

    private val sweepPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
    }

    private val ringBounds = RectF()
    private val logoBounds = RectF()

    private var onAnimationCompleteListener: (() -> Unit)? = null

    fun setLogoDrawable(drawable: Drawable?) {
        this.logoDrawable = drawable
        invalidate()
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
        // 2. Logo Reveal (85%->100%, alpha 0->1, 400ms Ease-Out)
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
                    // Dim ring to 35% opacity
                    dimRingOpacity()
                    // Start Light Sweep
                    startLightSweep()
                }
            })
        }
        logoAnim.start()
    }

    private fun dimRingOpacity() {
        val ringDimAnim = ValueAnimator.ofFloat(1.0f, 0.35f).apply {
            duration = 200L
            addUpdateListener { anim ->
                ringAlpha = anim.animatedValue as Float
                invalidate()
            }
        }
        ringDimAnim.start()
    }

    private fun startLightSweep() {
        isSweeping = true
        sweepAlpha = 0.25f

        // 3. Light Sweep (800ms Ease-In-Out)
        val sweepAnim = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 800L
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener { anim ->
                sweepProgress = anim.animatedValue as Float
                invalidate()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    // Afterglow for 120ms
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

        val bandWidth = w * 0.20f
        val sweepColor = Color.argb((0.25f * 255).toInt(), 0xD8, 0xD8, 0xD8)
        val transparentColor = Color.argb(0, 0xD8, 0xD8, 0xD8)

        val gradient = LinearGradient(
            -bandWidth / 2f, 0f, bandWidth / 2f, 0f,
            intArrayOf(transparentColor, sweepColor, transparentColor),
            floatArrayOf(0.0f, 0.5f, 1.0f),
            Shader.TileMode.CLAMP
        )
        sweepPaint.shader = gradient
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0 || h <= 0) return

        val padding = 6f * density
        val strokeHalf = ringPaint.strokeWidth / 2f
        ringBounds.set(
            padding + strokeHalf,
            padding + strokeHalf,
            w - padding - strokeHalf,
            h - padding - strokeHalf
        )

        val saveCount = canvas.saveLayer(0f, 0f, w, h, null)

        // A. Draw Ring (Clockwise from 12 o'clock = -90 degrees)
        if (ringProgress > 0f) {
            ringPaint.alpha = (ringAlpha * 255).toInt()
            val sweepAngle = 360f * ringProgress
            canvas.drawArc(ringBounds, -90f, sweepAngle, false, ringPaint)
        }

        // B. Draw Logo (Scaled & Faded)
        if (logoAlpha > 0f && logoDrawable != null) {
            val logoSize = (w - (padding + strokeHalf * 2) * 2) * logoScale
            val centerX = w / 2f
            val centerY = h / 2f

            logoBounds.set(
                centerX - logoSize / 2f,
                centerY - logoSize / 2f,
                centerX + logoSize / 2f,
                centerY + logoSize / 2f
            )

            logoDrawable?.let { d ->
                d.setBounds(
                    logoBounds.left.toInt(),
                    logoBounds.top.toInt(),
                    logoBounds.right.toInt(),
                    logoBounds.bottom.toInt()
                )
                d.alpha = (logoAlpha * 255).toInt()
                d.draw(canvas)
            }
        }

        // C. Draw Light Sweep (Clipped to Ring & Logo content)
        if (isSweeping && sweepAlpha > 0f) {
            val bandWidth = w * 0.20f
            val totalTravel = w + h + bandWidth * 2f
            val currentTravel = -bandWidth + (sweepProgress * totalTravel)

            canvas.save()
            canvas.translate(currentTravel, 0f)
            canvas.rotate(45f, 0f, 0f)
            canvas.drawRect(-bandWidth, -h * 2f, bandWidth, h * 3f, sweepPaint)
            canvas.restore()
        }

        canvas.restoreToCount(saveCount)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val defaultSize = (140f * density).toInt()
        val width = resolveSize(defaultSize, widthMeasureSpec)
        val height = resolveSize(defaultSize, heightMeasureSpec)
        val size = minOf(width, height)
        setMeasuredDimension(size, size)
    }
}
