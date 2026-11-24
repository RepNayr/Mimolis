package com.mimolis.app

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.toColorInt

/**
 * Custom START Button for Mimolis Onboarding.
 * 
 * Specifications (Section 9):
 * - Corner radius: 6dp
 * - Surface gradient: #484745 -> #747370 -> #898885 -> #BDBBB7
 * - Satin Sweep: 800ms sweep, 2000ms pause (2800ms cycle), paused on press and resumed on release.
 * - Underlayer: 2.5dp #302F2D
 * - Typography: START in Proxime Regular, 16sp, #242322
 * - Slim Arrow: 20dp, stroke 1.6dp, 17dp gap from text
 */
class StartButton @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    private val density = resources.displayMetrics.density

    // Dimensions
    private val cornerRadius = 6.dpToPx()
    private val underlayerDepth = 2.5f.dpToPx()
    private val pressTranslation = 2.0f.dpToPx()
    private val arrowPressShift = 4.0f.dpToPx()
    private val textArrowGap = 17.0f.dpToPx()
    private val arrowSize = 20.0f.dpToPx()
    private val arrowStrokeWidth = 1.6f.dpToPx()

    // Multi-Layered Premium Shadow System Paints
    private val contactShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb((0.55f * 255).toInt(), 0x00, 0x00, 0x00)
    }
    private val midShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb((0.35f * 255).toInt(), 0x1F, 0x1E, 0x1D)
    }
    private val diffuseShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb((0.20f * 255).toInt(), 0x14, 0x13, 0x12)
    }

    private val underlayerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = "#302F2D".toColorInt()
    }
    private val buttonSurfacePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val pressDarkenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val sweepPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = "#242322".toColorInt()
        textSize = 16f * density
        letterSpacing = 0.15f
    }
    private val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = "#242322".toColorInt()
        style = Paint.Style.STROKE
        strokeWidth = arrowStrokeWidth
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    // Geometry objects
    private val buttonRect = RectF()
    private val underlayerRect = RectF()
    private val contactShadowRect = RectF()
    private val midShadowRect = RectF()
    private val diffuseShadowRect = RectF()
    private val sheenRect = RectF()
    private val buttonClipPath = Path()
    private val arrowPath = Path()

    // Animation state variables
    private var pressProgress = 0f
    private var sweepProgress = 0f
    private var pressAnimator: ValueAnimator? = null
    private var sweepAnimator: ValueAnimator? = null

    private val mainHandler = Handler(Looper.getMainLooper())
    private var isSweepActive = false
    private var isSweepPaused = false

    private val sweepRunnable = Runnable {
        if (isAttachedToWindow && visibility == VISIBLE && !isSweepPaused) {
            startSweepAnimation()
        }
    }

    init {
        try {
            val font = ResourcesCompat.getFont(context, R.font.proxime)
            if (font != null) {
                textPaint.typeface = font
            } else {
                textPaint.typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            }
        } catch (_: Exception) {
            textPaint.typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        }

        setupSweepAnimator()
    }

    private fun setupSweepAnimator() {
        sweepAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 800L // 800ms sweep
            interpolator = LinearInterpolator()
            addUpdateListener { anim ->
                sweepProgress = anim.animatedValue as Float
                invalidate()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (isAttachedToWindow && visibility == VISIBLE && isSweepActive) {
                        mainHandler.postDelayed(sweepRunnable, 2000L) // 2000ms pause -> 2800ms cycle
                    }
                }
            })
        }
    }

    fun startSatinSweepAfterEntrance() {
        isSweepActive = true
        isSweepPaused = false
        mainHandler.removeCallbacks(sweepRunnable)
        startSweepAnimation()
    }

    private fun startSweepAnimation() {
        if (!isSweepActive || isSweepPaused) return
        sweepAnimator?.cancel()
        sweepAnimator?.start()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w <= 0 || h <= 0) return

        // 1. Horizontal LinearGradient base surface
        val baseGradient = LinearGradient(
            0f, 0f, w.toFloat(), 0f,
            intArrayOf(
                "#484745".toColorInt(),
                "#747370".toColorInt(),
                "#898885".toColorInt(),
                "#BDBBB7".toColorInt()
            ),
            floatArrayOf(0.0f, 0.33f, 0.66f, 1.0f),
            Shader.TileMode.CLAMP
        )
        buttonSurfacePaint.shader = baseGradient

        // 2. Static Satin Sheen at top
        val sheenGradient = LinearGradient(
            0f, 0f, 0f, 18.dpToPx(),
            intArrayOf(
                Color.argb((0.10f * 255).toInt(), 0xFF, 0xFF, 0xFF),
                Color.argb(0, 0xFF, 0xFF, 0xFF)
            ),
            null,
            Shader.TileMode.CLAMP
        )
        sheenPaint.shader = sheenGradient

        // 3. Satin Sweep Gradient (~19% Soft Silver band)
        val sweepSilver = Color.argb((0.19f * 255).toInt(), 0xD8, 0xD8, 0xD8)
        val sweepMid = Color.argb((0.08f * 255).toInt(), 0xD8, 0xD8, 0xD8)
        val sweepTransparent = Color.argb(0, 0xD8, 0xD8, 0xD8)

        val bandWidth = w * 0.35f
        val sweepGradient = LinearGradient(
            -bandWidth / 2f, 0f, bandWidth / 2f, 0f,
            intArrayOf(sweepTransparent, sweepMid, sweepSilver, sweepMid, sweepTransparent),
            floatArrayOf(0.0f, 0.35f, 0.5f, 0.65f, 1.0f),
            Shader.TileMode.CLAMP
        )
        sweepPaint.shader = sweepGradient
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0 || h <= 0) return

        val buttonHeight = h - underlayerDepth
        val currentPressY = pressProgress * pressTranslation

        // Shadows
        diffuseShadowRect.set(w * 0.05f, buttonHeight + 2.dpToPx(), w * 0.95f, h + 6.dpToPx())
        canvas.drawRoundRect(diffuseShadowRect, cornerRadius + 4.dpToPx(), cornerRadius + 4.dpToPx(), diffuseShadowPaint)

        midShadowRect.set(w * 0.025f, buttonHeight + 1.dpToPx(), w * 0.975f, h + 3.5f.dpToPx())
        canvas.drawRoundRect(midShadowRect, cornerRadius + 2.dpToPx(), cornerRadius + 2.dpToPx(), midShadowPaint)

        contactShadowRect.set(w * 0.01f, buttonHeight + 0.5f.dpToPx(), w * 0.99f, h + 1.5f.dpToPx())
        canvas.drawRoundRect(contactShadowRect, cornerRadius, cornerRadius, contactShadowPaint)

        // Underlayer
        underlayerRect.set(0f, buttonHeight - cornerRadius, w, h)
        canvas.drawRoundRect(underlayerRect, cornerRadius, cornerRadius, underlayerPaint)

        // Main Surface
        val surfTop = currentPressY
        val surfBottom = surfTop + buttonHeight
        buttonRect.set(0f, surfTop, w, surfBottom)

        buttonClipPath.reset()
        buttonClipPath.addRoundRect(buttonRect, cornerRadius, cornerRadius, Path.Direction.CW)

        canvas.save()
        canvas.clipPath(buttonClipPath)

        canvas.drawRect(buttonRect, buttonSurfacePaint)

        if (pressProgress > 0f) {
            pressDarkenPaint.color = Color.argb((pressProgress * 0.10f * 255).toInt(), 0, 0, 0)
            canvas.drawRect(buttonRect, pressDarkenPaint)
        }

        sheenRect.set(0f, surfTop, w, surfTop + 18.dpToPx())
        canvas.drawRect(sheenRect, sheenPaint)

        // Satin Sweep (Behind typography)
        if (isSweepActive) {
            val bandWidth = w * 0.35f
            val totalTravel = w + h * 2.5f + bandWidth
            val currentTravel = -bandWidth + sweepProgress * totalTravel

            canvas.save()
            canvas.translate(currentTravel - w * 0.2f, surfTop)
            canvas.rotate(40f, 0f, 0f)
            canvas.drawRect(-bandWidth, -h * 2f, bandWidth, h * 3f, sweepPaint)
            canvas.restore()
        }

        canvas.restore() // End surface clipping

        // Typography and Arrow Icon Group
        val textStr = "START"
        val textWidth = textPaint.measureText(textStr)
        val totalGroupWidth = textWidth + textArrowGap + arrowSize
        val groupStartX = (w - totalGroupWidth) / 2f

        val fontMetrics = textPaint.fontMetrics
        val surfCenterY = surfTop + (buttonHeight / 2f)
        val textBaselineY = surfCenterY - (fontMetrics.descent + fontMetrics.ascent) / 2f

        canvas.drawText(textStr, groupStartX, textBaselineY, textPaint)

        val arrowStartX = groupStartX + textWidth + textArrowGap + (pressProgress * arrowPressShift)
        val arrowStartY = surfCenterY - (arrowSize / 2f)

        drawSlimArrow(canvas, arrowStartX, arrowStartY, arrowSize, arrowSize)
    }

    private fun drawSlimArrow(canvas: Canvas, x: Float, y: Float, width: Float, height: Float) {
        val midY = y + height / 2f
        val startX = x
        val endX = x + width
        val wingLenX = width * 0.32f
        val wingLenY = height * 0.28f

        arrowPath.reset()
        arrowPath.moveTo(startX, midY)
        arrowPath.lineTo(endX, midY)
        arrowPath.moveTo(endX - wingLenX, midY - wingLenY)
        arrowPath.lineTo(endX, midY)
        arrowPath.lineTo(endX - wingLenX, midY + wingLenY)

        canvas.drawPath(arrowPath, arrowPaint)
    }

    override fun dispatchSetPressed(pressed: Boolean) {
        super.dispatchSetPressed(pressed)
        if (pressed) {
            pauseSweepOnPress()
            animatePress(1.0f)
        } else {
            resumeSweepOnRelease()
            animatePress(0.0f)
        }
    }

    private fun pauseSweepOnPress() {
        isSweepPaused = true
        sweepAnimator?.pause()
    }

    private fun resumeSweepOnRelease() {
        isSweepPaused = false
        sweepAnimator?.resume()
    }

    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        if (!enabled && pressProgress > 0f) {
            animatePress(0.0f)
        }
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!isEnabled) {
            if (pressProgress > 0f) {
                animatePress(0.0f)
            }
            return false
        }

        val handled = super.onTouchEvent(event)

        when (event.action) {
            MotionEvent.ACTION_UP -> {
                if (pressProgress > 0f || isPressed) {
                    animatePress(0.0f)
                }
                if (isPointInside(event.x, event.y)) {
                    performClick()
                }
            }
            MotionEvent.ACTION_CANCEL -> {
                if (pressProgress > 0f || isPressed) {
                    animatePress(0.0f)
                }
            }
        }

        return handled
    }

    private fun isPointInside(x: Float, y: Float): Boolean {
        return x >= 0 && x <= width && y >= 0 && y <= height
    }

    private fun animatePress(target: Float) {
        pressAnimator?.cancel()
        pressAnimator = ValueAnimator.ofFloat(pressProgress, target).apply {
            duration = 180L
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                pressProgress = anim.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val defaultHeight = (56f * density).toInt() // 56dp height
        val h = resolveSize(defaultHeight, heightMeasureSpec)
        setMeasuredDimension(resolveSize(0, widthMeasureSpec), h)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        mainHandler.removeCallbacks(sweepRunnable)
        sweepAnimator?.cancel()
        pressAnimator?.cancel()
    }

    private fun Int.dpToPx(): Float = this * density
    private fun Float.dpToPx(): Float = this * density
}
