package com.mimolis.app

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.view.animation.AnticipateOvershootInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat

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
    private val ballSize = 48
    private val notchRadius = 36f // 72dp notch width
    private val cornerRadius = 24f

    private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#191817") // Graphite solid
        style = Paint.Style.FILL
    }

    private val backgroundPath = Path()

    private val tabsContainer: LinearLayout
    private val ballView: FrameLayout
    private val ballIconView: ImageView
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

        // Floating Ball view (floating above concave notch)
        ballIconView = ImageView(context).apply {
            layoutParams = LayoutParams(dpToPx(24), dpToPx(24)).apply {
                gravity = Gravity.CENTER
            }
            setColorFilter(Color.WHITE)
        }

        ballView = FrameLayout(context).apply {
            val sizePx = dpToPx(ballSize)
            layoutParams = LayoutParams(sizePx, sizePx)
            background = ContextCompat.getDrawable(context, R.drawable.bg_user_logo)?.apply {
                setTint(Color.parseColor("#191817"))
            }
            elevation = dpToPx(6).toFloat()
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

                val icon = ImageView(context).apply {
                    layoutParams = LinearLayout.LayoutParams(dpToPx(20), dpToPx(20))
                    setImageResource(item.outlineIconRes)
                    setColorFilter(Color.parseColor("#8A847C"))
                }

                val label = TextView(context).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        LayoutParams.WRAP_CONTENT,
                        LayoutParams.WRAP_CONTENT
                    ).apply {
                        topMargin = dpToPx(18) // Positioned nicely in bottom half of active notch slot
                    }
                    text = item.label
                    textSize = 9.5f
                    setTextColor(Color.WHITE)
                    typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                }

                addView(icon)
                addView(label)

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
                updateBallPosition()
                invalidate()
            }
        }
    }

    private fun updateTabVisibilities() {
        for (i in 0 until tabsContainer.childCount) {
            val tabView = tabsContainer.getChildAt(i) as? LinearLayout ?: continue
            val icon = tabView.getChildAt(0) as? ImageView
            val label = tabView.getChildAt(1) as? TextView

            if (i == selectedIndex) {
                // ACTIVE TAB: Active icon inside floating ball, Active label VISIBLE
                icon?.visibility = View.INVISIBLE
                label?.visibility = View.VISIBLE
            } else {
                // INACTIVE TAB: Outline icon VISIBLE, Inactive label HIDDEN
                icon?.visibility = View.VISIBLE
                label?.visibility = View.GONE
            }
        }

        ballIconView.setImageResource(navItems[selectedIndex].filledIconRes)
    }

    private fun animateHop(targetX: Float) {
        currentAnimator?.cancel()
        val startX = notchCenterX
        val distance = targetX - startX

        currentAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 350L
            interpolator = AnticipateOvershootInterpolator(0.8f)
            addUpdateListener { animation ->
                val fraction = animation.animatedValue as Float
                notchCenterX = startX + distance * fraction
                ballX = notchCenterX
                // Hop parabola curve
                ballYOffset = -dpToPx(16) * (1f - (2f * fraction - 1f) * (2f * fraction - 1f))
                updateBallPosition()
                invalidate()
            }
        }
        currentAnimator?.start()
    }

    private fun updateBallPosition() {
        val ballSizePx = dpToPx(ballSize)
        val left = ballX - ballSizePx / 2f
        val barTop = height - dpToPx(navBarHeight)
        val top = barTop - ballSizePx / 2f + dpToPx(4) + ballYOffset
        ballView.x = left
        ballView.y = top
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        if (changed || notchCenterX == 0f) {
            val tabWidth = width.toFloat() / navItems.size
            notchCenterX = (selectedIndex + 0.5f) * tabWidth
            ballX = notchCenterX
            updateBallPosition()
            updateTabVisibilities()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val w = width.toFloat()
        val h = height.toFloat()
        val barTop = h - dpToPx(navBarHeight)
        val rPx = dpToPx(cornerRadius.toInt()).toFloat()

        backgroundPath.reset()

        val cx = notchCenterX
        val cy = barTop
        val nw = dpToPx(notchRadius.toInt()).toFloat()
        val nd = dpToPx(16).toFloat()

        // Top horizontal line start
        backgroundPath.moveTo(rPx, barTop)

        if (cx > 0) {
            val leftX = (cx - nw).coerceAtLeast(rPx)
            val rightX = (cx + nw).coerceAtMost(w - rPx)

            backgroundPath.lineTo(leftX, barTop)

            // Cubic Bezier curve for smooth concave notch
            backgroundPath.cubicTo(
                cx - nw * 0.5f, barTop,
                cx - nw * 0.5f, barTop + nd,
                cx, barTop + nd
            )
            backgroundPath.cubicTo(
                cx + nw * 0.5f, barTop + nd,
                cx + nw * 0.5f, barTop,
                rightX, barTop
            )
        }

        // Top edge to top right corner
        backgroundPath.lineTo(w - rPx, barTop)
        backgroundPath.arcTo(RectF(w - 2 * rPx, barTop, w, barTop + 2 * rPx), 270f, 90f)
        // Right edge to bottom right corner
        backgroundPath.lineTo(w, h - rPx)
        backgroundPath.arcTo(RectF(w - 2 * rPx, h - 2 * rPx, w, h), 0f, 90f)
        // Bottom edge to bottom left corner
        backgroundPath.lineTo(rPx, h)
        backgroundPath.arcTo(RectF(0f, h - 2 * rPx, 2 * rPx, h), 90f, 90f)
        // Left edge to top left corner
        backgroundPath.lineTo(0f, barTop + rPx)
        backgroundPath.arcTo(RectF(0f, barTop, 2 * rPx, barTop + 2 * rPx), 180f, 90f)

        backgroundPath.close()

        canvas.drawPath(backgroundPath, backgroundPaint)
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * context.resources.displayMetrics.density).toInt()
    }
}
