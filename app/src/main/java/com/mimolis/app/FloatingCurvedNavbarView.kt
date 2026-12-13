package com.mimolis.app

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.res.ResourcesCompat
import java.util.Locale

class FloatingCurvedNavbarView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    data class NavItem(
        val label: String,
        val outlineIconRes: Int,
        val filledIconRes: Int
    )

    private val navItems = listOf(
        NavItem("Home", R.drawable.ic_home_outline, R.drawable.ic_home_filled),
        NavItem("Search", R.drawable.ic_search_outline, R.drawable.ic_search_outline),
        NavItem("History", R.drawable.ic_history_outline, R.drawable.ic_history_outline),
        NavItem("About", R.drawable.ic_about_outline, R.drawable.ic_about_outline),
        NavItem("Settings", R.drawable.ic_settings_outline, R.drawable.ic_settings_outline)
    )

    private var selectedIndex = 0
    private var notchCenterX = 0f
    private var ballX = 0f
    private var ballYOffset = 0f

    private val navBarHeight = 56
    private val ballSize = 44
    private val defaultCornerRadius = 22f

    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#191817")
        style = Paint.Style.FILL
    }

    private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FAF9F5") // Ivory Paper background
        style = Paint.Style.FILL
    }

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#191817") // Ink outline
        style = Paint.Style.STROKE
        strokeWidth = dpToPx(2).toFloat()
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }

    private val backgroundPath = Path()
    private val shadowPath = Path()

    private val tabsContainer: LinearLayout
    private val ballView: FrameLayout
    private val ballIconView: ImageView
    private val activeLabelView: TextView
    private var currentAnimator: ValueAnimator? = null

    var onTabSelectedListener: ((Int) -> Unit)? = null

    init {
        setWillNotDraw(false)
        clipChildren = false
        clipToPadding = false

        tabsContainer = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            weightSum = navItems.size.toFloat()
            clipChildren = false
            clipToPadding = false
            layoutParams = LayoutParams(
                LayoutParams.MATCH_PARENT,
                dpToPx(navBarHeight)
            ).apply {
                gravity = Gravity.BOTTOM
            }
        }
        addView(tabsContainer)

        // Active label view inside navbar body, positioned directly under notch
        activeLabelView = TextView(context).apply {
            layoutParams = LayoutParams(
                LayoutParams.WRAP_CONTENT,
                LayoutParams.WRAP_CONTENT
            )
            typeface = ResourcesCompat.getFont(context, R.font.manga_style)
            textSize = 10f
            setTextColor(Color.parseColor("#191817"))
            paint.isFakeBoldText = true
            paint.textSkewX = -0.25f
            visibility = View.VISIBLE
        }
        addView(activeLabelView)

        // Floating Ball view (floating partially inside concave notch)
        ballIconView = ImageView(context).apply {
            layoutParams = LayoutParams(dpToPx(22), dpToPx(22)).apply {
                gravity = Gravity.CENTER
            }
            setColorFilter(Color.WHITE)
        }

        val ballBg = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.parseColor("#E93649"))
            setStroke(dpToPx(2), Color.parseColor("#191817"))
        }

        ballView = FrameLayout(context).apply {
            val sizePx = dpToPx(ballSize)
            layoutParams = LayoutParams(sizePx, sizePx)
            background = ballBg
            elevation = 0f
            addView(ballIconView)
        }
        addView(ballView)

        setupTabs()
    }

    private fun setupTabs() {
        tabsContainer.removeAllViews()
        navItems.forEachIndexed { index, item ->
            val tabView = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LayoutParams.MATCH_PARENT,
                    1f
                )
                isClickable = true
                isFocusable = true
                contentDescription = item.label

                val icon = ImageView(context).apply {
                    layoutParams = LinearLayout.LayoutParams(dpToPx(22), dpToPx(22))
                    setImageResource(item.outlineIconRes)
                    setColorFilter(Color.parseColor("#191817"))
                }

                addView(icon)

                setOnClickListener {
                    if (index == selectedIndex) return@setOnClickListener
                    if (index != 0) {
                        Toast.makeText(context, "${item.label} coming soon", Toast.LENGTH_SHORT).show()
                    } else {
                        selectTab(index, true)
                        onTabSelectedListener?.invoke(index)
                    }
                }
            }
            tabsContainer.addView(tabView)
        }
    }

    fun selectTab(index: Int, animate: Boolean = true) {
        if (index !in navItems.indices) return
        selectedIndex = index

        updateTabVisibilities()

        post {
            val tabWidth = width.toFloat() / navItems.size
            val targetX = (selectedIndex + 0.5f) * tabWidth

            if (animate) {
                animateHop(targetX)
            } else {
                currentAnimator?.cancel()
                notchCenterX = targetX
                ballX = targetX
                ballYOffset = 0f
                updateBallAndLabelPositions()
                invalidate()
            }
        }
    }

    private fun updateTabVisibilities() {
        for (i in 0 until tabsContainer.childCount) {
            val tabView = tabsContainer.getChildAt(i) as? LinearLayout ?: continue
            val icon = tabView.getChildAt(0) as? ImageView

            if (i == selectedIndex) {
                icon?.visibility = View.INVISIBLE
            } else {
                icon?.visibility = View.VISIBLE
            }
        }

        ballIconView.setImageResource(navItems[selectedIndex].filledIconRes)
        activeLabelView.text = navItems[selectedIndex].label.uppercase(Locale.ROOT)
        activeLabelView.measure(
            MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED),
            MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        )
        updateBallAndLabelPositions()
    }

    private fun animateHop(targetX: Float) {
        currentAnimator?.cancel()
        val startX = notchCenterX
        val distance = targetX - startX

        currentAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 320L
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener { animation ->
                val fraction = animation.animatedValue as Float
                notchCenterX = startX + distance * fraction
                ballX = notchCenterX
                // Hop parabola curve
                ballYOffset = -dpToPx(14) * (1f - (2f * fraction - 1f) * (2f * fraction - 1f))
                updateBallAndLabelPositions()
                invalidate()
            }
        }
        currentAnimator?.start()
    }

    private fun updateBallAndLabelPositions() {
        val ballSizePx = dpToPx(ballSize)
        val bodyH = dpToPx(navBarHeight).toFloat()
        val barTop = height - dpToPx(4) - bodyH

        // Ball X, Y
        // Ball center Y is at barTop - 6dp. Top of ball is at barTop - 28dp.
        val left = ballX - ballSizePx / 2f
        val top = barTop - dpToPx(28) + ballYOffset
        ballView.x = left
        ballView.y = top

        // Active label X, Y
        val labelW = activeLabelView.measuredWidth.takeIf { it > 0 } ?: dpToPx(40)
        activeLabelView.x = notchCenterX - labelW / 2f
        activeLabelView.y = barTop + dpToPx(34).toFloat()
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        if (changed || notchCenterX == 0f) {
            val tabWidth = width.toFloat() / navItems.size
            notchCenterX = (selectedIndex + 0.5f) * tabWidth
            ballX = notchCenterX
            updateTabVisibilities()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val w = width.toFloat()
        val h = height.toFloat()
        val bodyW = w - dpToPx(4)
        val bodyH = dpToPx(navBarHeight).toFloat()
        val barTop = h - dpToPx(4) - bodyH
        val defaultR = dpToPx(defaultCornerRadius.toInt()).toFloat()

        backgroundPath.reset()

        val cx = notchCenterX
        val nw = dpToPx(33).toFloat() // 66dp total notch width (ball is 44dp, leaving clear gap on sides)
        val nd = dpToPx(20).toFloat() // 20dp notch depth (ball bottom enters 16dp, leaving 4dp gap at bottom)

        // Responsive top corner radii calculation for endpoint tabs (Tab 0 & Tab 4)
        val leftSpace = cx
        val rightSpace = bodyW - cx

        val rTopLeft = if (leftSpace - nw < defaultR) {
            (leftSpace - nw).coerceAtLeast(dpToPx(4).toFloat())
        } else {
            defaultR
        }

        val rTopRight = if (rightSpace - nw < defaultR) {
            (rightSpace - nw).coerceAtLeast(dpToPx(4).toFloat())
        } else {
            defaultR
        }

        val rBottom = defaultR

        // Top-left corner start
        backgroundPath.moveTo(rTopLeft, barTop)

        // Line to notch entry
        val leftX = cx - nw
        val rightX = cx + nw
        backgroundPath.lineTo(leftX, barTop)

        // Smooth cubic Bezier curve for true concave notch
        backgroundPath.cubicTo(
            cx - nw * 0.55f, barTop,
            cx - nw * 0.45f, barTop + nd,
            cx, barTop + nd
        )
        backgroundPath.cubicTo(
            cx + nw * 0.45f, barTop + nd,
            cx + nw * 0.55f, barTop,
            rightX, barTop
        )

        // Top edge to top-right corner
        backgroundPath.lineTo(bodyW - rTopRight, barTop)
        backgroundPath.arcTo(RectF(bodyW - 2 * rTopRight, barTop, bodyW, barTop + 2 * rTopRight), 270f, 90f)
        // Right edge to bottom-right corner
        backgroundPath.lineTo(bodyW, h - dpToPx(4) - rBottom)
        backgroundPath.arcTo(RectF(bodyW - 2 * rBottom, h - dpToPx(4) - 2 * rBottom, bodyW, h - dpToPx(4)), 0f, 90f)
        // Bottom edge to bottom-left corner
        backgroundPath.lineTo(rBottom, h - dpToPx(4))
        backgroundPath.arcTo(RectF(0f, h - dpToPx(4) - 2 * rBottom, 2 * rBottom, h - dpToPx(4)), 90f, 90f)
        // Left edge to top-left corner
        backgroundPath.lineTo(0f, barTop + rTopLeft)
        backgroundPath.arcTo(RectF(0f, barTop, 2 * rTopLeft, barTop + 2 * rTopLeft), 180f, 90f)

        backgroundPath.close()

        // 1. Draw hard black shadow (offset 4dp down-right) clipped outside body so it DOES NOT bleed into notch
        shadowPath.reset()
        shadowPath.addPath(backgroundPath)
        shadowPath.offset(dpToPx(4).toFloat(), dpToPx(4).toFloat())
        shadowPath.op(backgroundPath, Path.Op.DIFFERENCE)
        canvas.drawPath(shadowPath, shadowPaint)

        // 2. Draw paper background fill (#FAF9F5)
        canvas.drawPath(backgroundPath, backgroundPaint)

        // 3. Draw solid ink outline (2dp, #191817)
        canvas.drawPath(backgroundPath, strokePaint)
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * context.resources.displayMetrics.density).toInt()
    }
}
