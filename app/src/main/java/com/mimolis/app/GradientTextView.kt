package com.mimolis.app

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.LinearGradient
import android.graphics.Shader
import android.util.AttributeSet
import android.view.animation.AccelerateDecelerateInterpolator
import androidx.appcompat.widget.AppCompatTextView

/**
 * Custom TextView for text glyph gradient rendering and light shine animation in Mimolis onboarding.
 */
class GradientTextView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : AppCompatTextView(context, attrs, defStyleAttr) {

    private var startColor: Int = 0xFFFFFFFF.toInt()
    private var centerColor: Int = 0xFFD8D8D8.toInt()
    private var endColor: Int = 0xFFFFFFFF.toInt()

    private var shineProgress = 0f
    private var isShining = false
    private var shineAnimator: ValueAnimator? = null

    init {
        setSingleLine(true)
        maxLines = 1

        if (attrs != null) {
            val a = context.obtainStyledAttributes(attrs, R.styleable.GradientTextView, defStyleAttr, 0)
            startColor = a.getColor(R.styleable.GradientTextView_gtv_startColor, startColor)
            centerColor = a.getColor(R.styleable.GradientTextView_gtv_centerColor, centerColor)
            endColor = a.getColor(R.styleable.GradientTextView_gtv_endColor, endColor)
            a.recycle()
        }
    }

    fun setGradientColors(start: Int, center: Int, end: Int) {
        this.startColor = start
        this.centerColor = center
        this.endColor = end
        updateShader()
        invalidate()
    }

    fun startLightShineAnimation(duration: Long = 650L) {
        shineAnimator?.cancel()
        isShining = true
        shineProgress = 0f

        shineAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            this.duration = duration
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener { anim ->
                shineProgress = anim.animatedValue as Float
                updateShader()
                invalidate()
            }
            start()
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        updateShader()
    }

    override fun onTextChanged(text: CharSequence?, start: Int, lengthBefore: Int, lengthAfter: Int) {
        super.onTextChanged(text, start, lengthBefore, lengthAfter)
        updateShader()
    }

    private fun updateShader() {
        val textStr = text?.toString() ?: return
        if (textStr.isEmpty()) return

        val textWidth = paint.measureText(textStr)
        if (textWidth <= 0f) return

        val viewWidth = width.toFloat()
        val startX = if (viewWidth > textWidth) (viewWidth - textWidth) / 2f else 0f
        val endX = startX + textWidth

        val shader = if (isShining) {
            val totalSpan = textWidth * 2.2f
            val currentOffset = -textWidth * 0.6f + (shineProgress * totalSpan)
            LinearGradient(
                startX + currentOffset, 0f, startX + currentOffset + textWidth * 0.8f, 0f,
                intArrayOf(startColor, 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), centerColor, endColor),
                floatArrayOf(0.0f, 0.35f, 0.65f, 0.85f, 1.0f),
                Shader.TileMode.CLAMP
            )
        } else {
            LinearGradient(
                startX, 0f, endX, 0f,
                intArrayOf(startColor, centerColor, endColor),
                floatArrayOf(0.0f, 0.5f, 1.0f),
                Shader.TileMode.CLAMP
            )
        }

        paint.shader = shader
    }
}
