package com.mimolis.app

import android.content.Context
import android.graphics.LinearGradient
import android.graphics.Shader
import android.util.AttributeSet
import androidx.appcompat.widget.AppCompatTextView

/**
 * Custom TextView for static horizontal text glyph gradient rendering in Mimolis onboarding.
 */
class GradientTextView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : AppCompatTextView(context, attrs, defStyleAttr) {

    private var startColor: Int = 0xFFFFFFFF.toInt()
    private var centerColor: Int = 0xFFD8D8D8.toInt()
    private var endColor: Int = 0xFFFFFFFF.toInt()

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

        val shader = LinearGradient(
            startX, 0f, endX, 0f,
            intArrayOf(startColor, centerColor, endColor),
            floatArrayOf(0.0f, 0.5f, 1.0f),
            Shader.TileMode.CLAMP
        )
        paint.shader = shader
    }
}
