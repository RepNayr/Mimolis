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
 * Custom Redesigned START Button for Mimolis Onboarding.
 * 
 * Features:
 * - Soft-Square 6dp corner radius.
 * - Horizontal 4-stop LinearGradient background (#484745 -> #747370 -> #898885 -> #BDBBB7).
 * - Static Gentle Satin Sheen lighting bias at upper surface.
 * - Animated Satin Sweep diagonal silver light band (1400ms sweep, 1000ms pause) that continues moving smoothly even while pressed/held down.
 * - Robust press state lifecycle (dispatches long press, drag release, focus change, and disable reset).
 * - Soft Press + Arrow Motion physics (180ms, 2dp button down, 4dp arrow right, surface darkening, depth compression).
 * - Proxime typography & Slim Arrow vector icon with 17dp gap.
 * - Multi-layered monochrome underlayer and 3-stage depth shadows (Contact + Mid Ambient + Diffuse Spread).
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
        color = Color.argb((0.60f * 255).toInt(), 0x00, 0x00, 0x00)
    }
    private val midShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb((0.42f * 255).toInt(), 0x1F, 0x1E, 0x1D)
    }
    private val diffuseShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb((0.26f * 255).toInt(), 0x14, 0x13, 0x12)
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

    // Geometry objects for zero-allocation rendering
    private val buttonRect = RectF()
    private val underlayerRect = RectF()
    private val contactShadowRect = RectF()
    private val midShadowRect = RectF()
    private val diffuseShadowRect = RectF()
    private val sheenRect = RectF()
    private val buttonClipPath = Path()
    private val arrowPath = Path()

    // Animation state variables
    private var pressProgress = 0f // 0f (unpressed) -> 1f (pressed)
    private var sweepProgress = 0f // 0f -> 1f sweep path
    private var pressAnimator: ValueAnimator? = null
    private var sweepAnimator: ValueAnimator? = null

    private val mainHandler = Handler(Looper.getMainLooper())
    private var isSweepIdleWaiting = false

    private val sweepRunnable = Runnable {
        if (isAttachedToWindow && visibility == VISIBLE) {
            startSweepAnimation()
        }
    }

    init {
        // Load custom Proxime font if available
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
            duration = 1400L
            interpolator = LinearInterpolator()
            addUpdateListener { anim ->
                sweepProgress = anim.animatedValue as Float
                invalidate()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (isAttachedToWindow && visibility == VISIBLE) {
                        isSweepIdleWaiting = true
                        mainHandler.postDelayed(sweepRunnable, 1000L)
                    }
                }
            })
        }
    }

    private fun startSweepAnimation() {
        isSweepIdleWaiting = false
        sweepAnimator?.cancel()
        sweepAnimator?.start()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w <= 0 || h <= 0) return

        // 1. Horizontal LinearGradient for base surface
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

        // 2. Static Gentle Satin Sheen (Top lighting bias fading down)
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

        // 3. Animated Satin Sweep Gradient (Diagonal band)
        val sweepSilver = Color.argb((0.19f * 255).toInt(), 0xD8, 0xD8, 0xD8)
        val sweepMid = Color.argb((0.08f * 255).toInt(), 0xD8, 0xD8, 0xD8)
        val sweepTransparent = Color.argb(0, 0xD8, 0xD8, 0xD8)

        val bandWidth = w * 0.42f
        val sweepGradient = LinearGradient(
            -bandWidth / 2f, 0f, bandWidth / 2f, 0f,
            intArrayOf(sweepTransparent, sweepMid, sweepSilver, sweepMid, sweepTransparent),
            floatArrayOf(0.0f, 0.35f, 0.5f, 0.65f, 1.0f),
            Shader.TileMode.CLAMP
        )
        sweepPaint.shader = sweepGradient

        // Start initial sweep loop if attached and visible
        if (isAttachedToWindow && visibility == VISIBLE && sweepAnimator?.isStarted != true) {
            mainHandler.removeCallbacks(sweepRunnable)
            startSweepAnimation()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0 || h <= 0) return

        val buttonHeight = h - underlayerDepth
        val currentPressY = pressProgress * pressTranslation

        // A. Multi-Layered Premium Shadow System
        // 1. Broad Soft Diffuse Ambient Shadow (Outer soft glow)
        diffuseShadowRect.set(
            w * 0.05f,
            buttonHeight + 2.dpToPx(),
            w * 0.95f,
            h + 6.dpToPx()
        )
        canvas.drawRoundRect(diffuseShadowRect, cornerRadius + 4.dpToPx(), cornerRadius + 4.dpToPx(), diffuseShadowPaint)

        // 2. Middle Ambient Depth Shadow (Underlayer depth extension)
        midShadowRect.set(
            w * 0.025f,
            buttonHeight + 1.dpToPx(),
            w * 0.975f,
            h + 3.5f.dpToPx()
        )
        canvas.drawRoundRect(midShadowRect, cornerRadius + 2.dpToPx(), cornerRadius + 2.dpToPx(), midShadowPaint)

        // 3. Tight Contact Base Shadow (Direct physical ground contact)
        contactShadowRect.set(
            w * 0.01f,
            buttonHeight + 0.5f.dpToPx(),
            w * 0.99f,
            h + 1.5f.dpToPx()
        )
        canvas.drawRoundRect(contactShadowRect, cornerRadius, cornerRadius, contactShadowPaint)

        // B. Underlayer Rect (Bottom depth 2.5dp)
        underlayerRect.set(0f, buttonHeight - cornerRadius, w, h)
        canvas.drawRoundRect(underlayerRect, cornerRadius, cornerRadius, underlayerPaint)

        // C. Main Button Surface Rect (shifts down on press)
        val surfTop = currentPressY
        val surfBottom = surfTop + buttonHeight
        buttonRect.set(0f, surfTop, w, surfBottom)

        buttonClipPath.reset()
        buttonClipPath.addRoundRect(buttonRect, cornerRadius, cornerRadius, Path.Direction.CW)

        canvas.save()
        canvas.clipPath(buttonClipPath)

        // Base 4-stop horizontal gradient
        canvas.drawRect(buttonRect, buttonSurfacePaint)

        // Press darkening overlay (up to 10% black)
        if (pressProgress > 0f) {
            pressDarkenPaint.color = Color.argb((pressProgress * 0.10f * 255).toInt(), 0, 0, 0)
            canvas.drawRect(buttonRect, pressDarkenPaint)
        }

        // Static Gentle Satin Sheen at top
        sheenRect.set(0f, surfTop, w, surfTop + 18.dpToPx())
        canvas.drawRect(sheenRect, sheenPaint)

        // D. Animated Satin Sweep (Behind typography and arrow)
        val bandWidth = w * 0.42f
        val totalTravel = w + h * 2.5f + bandWidth
        val currentTravel = -bandWidth + sweepProgress * totalTravel

        canvas.save()
        canvas.translate(currentTravel - w * 0.2f, surfTop)
        canvas.rotate(40f, 0f, 0f)
        canvas.drawRect(-bandWidth, -h * 2f, bandWidth, h * 3f, sweepPaint)
        canvas.restore()

        canvas.restore() // End button surface clipping

        // E. Typography and Arrow Icon Group (Top Layer)
        val textStr = "START"
        val textWidth = textPaint.measureText(textStr)
        val totalGroupWidth = textWidth + textArrowGap + arrowSize

        val groupStartX = (w - totalGroupWidth) / 2f

        val fontMetrics = textPaint.fontMetrics
        val surfCenterY = surfTop + (buttonHeight / 2f)
        val textBaselineY = surfCenterY - (fontMetrics.descent + fontMetrics.ascent) / 2f

        canvas.drawText(textStr, groupStartX, textBaselineY, textPaint)

        // Slim Arrow Icon with +4dp press shift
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
        // Horizontal shaft line
        arrowPath.moveTo(startX, midY)
        arrowPath.lineTo(endX, midY)
        // Upper wing
        arrowPath.moveTo(endX - wingLenX, midY - wingLenY)
        arrowPath.lineTo(endX, midY)
        // Lower wing
        arrowPath.lineTo(endX - wingLenX, midY + wingLenY)

        canvas.drawPath(arrowPath, arrowPaint)
    }

    /**
     * Responds to system & user press state lifecycle (Short press, Long press, Drag, Focus lost).
     */
    override fun dispatchSetPressed(pressed: Boolean) {
        super.dispatchSetPressed(pressed)
        if (pressed) {
            animatePress(1.0f)
        } else {
            animatePress(0.0f)
        }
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
        val defaultHeight = (48f * density).toInt()
        val h = resolveSize(defaultHeight, heightMeasureSpec)
        setMeasuredDimension(resolveSize(0, widthMeasureSpec), h)
    }

    private fun resumeSweepAnimation() {
        if (isSweepIdleWaiting) {
            mainHandler.postDelayed(sweepRunnable, 1000L)
        } else if (sweepAnimator?.isStarted != true && isAttachedToWindow && visibility == VISIBLE) {
            startSweepAnimation()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (visibility == VISIBLE) {
            startSweepAnimation()
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        mainHandler.removeCallbacks(sweepRunnable)
        sweepAnimator?.cancel()
        pressAnimator?.cancel()
    }

    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, visibility)
        if (visibility == VISIBLE && isAttachedToWindow) {
            resumeSweepAnimation()
        } else {
            mainHandler.removeCallbacks(sweepRunnable)
            sweepAnimator?.pause()
        }
    }

    private fun Int.dpToPx(): Float = this * density
    private fun Float.dpToPx(): Float = this * density
}
