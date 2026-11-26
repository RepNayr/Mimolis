package com.mimolis.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.util.AttributeSet
import android.util.Log
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * Native Custom Rendering View for Mimolis Intro Animation.
 * 
 * Features:
 * - Soft Monochrome Radial Background (#343331 to #000000) with radial breathing.
 * - Mesh-based Procedural Organic Morphing logo reveal.
 * - Entrance Scale (85%->100%), Alpha (0%->100%), and Focus Blur (4dp->0dp).
 * - 3-second Breathing Hold (100%->104% scale) with synchronized Brightness Pulse (100%->106%).
 * - Smooth Exit Logo Dissolve and Background Fade to black.
 * - Reduced Motion Accessibility support.
 */
class IntroAnimationView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    companion object {
        private const val TAG = "IntroAnimationView"

        private const val MESH_WIDTH = 16
        private const val MESH_HEIGHT = 16
        private const val VERT_COUNT = (MESH_WIDTH + 1) * (MESH_HEIGHT + 1)
    }

    private var logoBitmap: Bitmap? = null
    private var isAssetLoaded = false

    var entranceProgress = 0f    // 0f to 1f (0ms to 800ms)
    var holdProgress = 0f        // 0f to 1f (800ms to 3800ms)
    var dissolveProgress = 0f    // 0f to 1f (3800ms to 4200ms)
    var bgFadeProgress = 0f      // 0f to 1f (3900ms to 4300ms)

    var isReducedMotion = false
    var animationPhase = Phase.IDLE

    enum class Phase {
        IDLE,
        ENTRANCE,
        HOLD,
        EXIT,
        BLACK_HOLD,
        COMPLETED
    }

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)
    private val logoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val colorMatrix = ColorMatrix()

    private val easeInOutInterpolator = AccelerateDecelerateInterpolator()

    private val origVerts = FloatArray(VERT_COUNT * 2)
    private val verts = FloatArray(VERT_COUNT * 2)

    private val baseLogoBounds = RectF()
    private val drawLogoBounds = RectF()

    init {
        loadLogoAsset()
    }

    fun loadLogoAsset(): Boolean {
        if (isAssetLoaded && logoBitmap != null && !logoBitmap!!.isRecycled) {
            return true
        }
        return try {
            val bitmap = BitmapFactory.decodeResource(resources, R.drawable.logo_intro)
            if (bitmap != null) {
                logoBitmap = bitmap
                isAssetLoaded = true
                if (width > 0 && height > 0) {
                    calculateLayoutBounds(width, height)
                }
                invalidate()
                true
            } else {
                Log.e(TAG, "Failed to decode R.drawable.logo_intro")
                isAssetLoaded = false
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error loading intro logo asset: ${e.message}", e)
            isAssetLoaded = false
            false
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        calculateLayoutBounds(w, h)
    }

    private fun calculateLayoutBounds(w: Int, h: Int) {
        if (w <= 0 || h <= 0) return
        val bmp = logoBitmap ?: return

        val targetWidth = (w * 0.32f).coerceIn(w * 0.25f, w * 0.40f)
        val aspectRatio = bmp.width.toFloat() / bmp.height.toFloat()
        val targetHeight = targetWidth / aspectRatio

        val left = (w - targetWidth) / 2f
        val top = (h - targetHeight) / 2f
        val right = left + targetWidth
        val bottom = top + targetHeight

        baseLogoBounds.set(left, top, right, bottom)
        initMeshVertices(baseLogoBounds)
    }

    private fun initMeshVertices(bounds: RectF) {
        var index = 0
        val w = bounds.width()
        val h = bounds.height()

        for (y in 0..MESH_HEIGHT) {
            val fy = bounds.top + h * (y.toFloat() / MESH_HEIGHT)
            for (x in 0..MESH_WIDTH) {
                val fx = bounds.left + w * (x.toFloat() / MESH_WIDTH)
                origVerts[index * 2] = fx
                origVerts[index * 2 + 1] = fy
                verts[index * 2] = fx
                verts[index * 2 + 1] = fy
                index++
            }
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0 || h <= 0) return

        if (animationPhase == Phase.BLACK_HOLD || animationPhase == Phase.COMPLETED) {
            canvas.drawColor(Color.BLACK)
            return
        }

        // 1. Draw Soft Radial Background
        drawRadialBackground(canvas, w, h)

        // 2. Draw Logo
        val bmp = logoBitmap
        if (bmp != null && !bmp.isRecycled && isAssetLoaded) {
            drawLogo(canvas, bmp)
        }
    }

    private fun drawRadialBackground(canvas: Canvas, w: Float, h: Float) {
        val bgAlpha = 1f - bgFadeProgress.coerceIn(0f, 1f)
        if (bgAlpha <= 0f) {
            canvas.drawColor(Color.BLACK)
            return
        }

        var radialScale = 1.0f
        if (animationPhase == Phase.HOLD && !isReducedMotion) {
            val cycle = sin(holdProgress * 4.0 * Math.PI).toFloat()
            radialScale = 1.0f + 0.05f * max(0f, cycle)
        }

        val centerX = w / 2f
        val centerY = h / 2f
        val baseRadius = h * 0.55f * radialScale

        val centerColor = Color.argb((0.15f * 255 * bgAlpha).toInt(), 0x34, 0x33, 0x31)
        val edgeColor = Color.argb((255 * bgAlpha).toInt(), 0, 0, 0)

        val gradient = RadialGradient(
            centerX,
            centerY,
            baseRadius,
            intArrayOf(centerColor, edgeColor),
            floatArrayOf(0.0f, 1.0f),
            Shader.TileMode.CLAMP
        )

        bgPaint.shader = gradient
        canvas.drawRect(0f, 0f, w, h, bgPaint)
    }

    private fun drawLogo(canvas: Canvas, bitmap: Bitmap) {
        var alpha = 1.0f
        var scale = 1.0f
        var brightness = 1.0f

        when (animationPhase) {
            Phase.ENTRANCE -> {
                val t = easeInOutInterpolator.getInterpolation(entranceProgress.coerceIn(0f, 1f))
                alpha = t
                scale = 0.85f + 0.15f * t

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val blurRadius = (1f - t) * 4f * resources.displayMetrics.density
                    if (blurRadius > 0.1f) {
                        setRenderEffect(RenderEffect.createBlurEffect(blurRadius, blurRadius, Shader.TileMode.CLAMP))
                    } else {
                        setRenderEffect(null)
                    }
                }
            }
            Phase.HOLD -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setRenderEffect(null)
                }
                alpha = 1.0f
                if (!isReducedMotion) {
                    val cycle = sin(holdProgress * 4.0 * Math.PI).toFloat()
                    val posCycle = max(0f, cycle)
                    scale = 1.0f + 0.04f * posCycle
                    brightness = 1.0f + 0.06f * posCycle
                }
            }
            Phase.EXIT -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setRenderEffect(null)
                }
                alpha = 1.0f - dissolveProgress.coerceIn(0f, 1f)
                scale = 1.0f
                brightness = 1.0f
            }
            else -> return
        }

        if (alpha <= 0f) return

        logoPaint.alpha = (alpha.coerceIn(0f, 1f) * 255).toInt()

        if (brightness != 1.0f) {
            colorMatrix.setScale(brightness, brightness, brightness, 1.0f)
            logoPaint.colorFilter = ColorMatrixColorFilter(colorMatrix)
        } else {
            logoPaint.colorFilter = null
        }

        val cx = baseLogoBounds.centerX()
        val cy = baseLogoBounds.centerY()

        if (animationPhase == Phase.ENTRANCE && !isReducedMotion) {
            computeOrganicMesh(entranceProgress, scale)
            canvas.drawBitmapMesh(
                bitmap,
                MESH_WIDTH,
                MESH_HEIGHT,
                verts,
                0,
                null,
                0,
                logoPaint
            )
        } else {
            canvas.save()
            canvas.scale(scale, scale, cx, cy)
            drawLogoBounds.set(
                cx - baseLogoBounds.width() / 2f,
                cy - baseLogoBounds.height() / 2f,
                cx + baseLogoBounds.width() / 2f,
                cy + baseLogoBounds.height() / 2f
            )
            canvas.drawBitmap(bitmap, null, drawLogoBounds, logoPaint)
            canvas.restore()
        }
    }

    private fun computeOrganicMesh(t: Float, currentScale: Float) {
        val normT = t.coerceIn(0f, 1f)
        val envelope = sin(normT * Math.PI).toFloat()

        val cx = baseLogoBounds.centerX()
        val cy = baseLogoBounds.centerY()
        val baseW = baseLogoBounds.width()
        val baseH = baseLogoBounds.height()

        var index = 0
        for (y in 0..MESH_HEIGHT) {
            for (x in 0..MESH_WIDTH) {
                val origX = origVerts[index * 2]
                val origY = origVerts[index * 2 + 1]

                val nx = if (baseW > 0) (origX - cx) / (baseW / 2f) else 0f
                val ny = if (baseH > 0) (origY - cy) / (baseH / 2f) else 0f
                val rSq = nx * nx + ny * ny

                val bulgeFactor = currentScale + 0.04f * (1f - rSq.coerceAtMost(1f)) * envelope

                val phase = nx * 0.8f + ny * 0.6f
                val staggeredT = (normT - phase * 0.1f).coerceIn(0f, 1f)
                val localEnv = sin(staggeredT * Math.PI).toFloat()

                val flexX = baseW * 0.03f * sin((ny * 2f + phase) * Math.PI).toFloat() * localEnv
                val flexY = baseH * 0.03f * cos((nx * 2f + phase) * Math.PI).toFloat() * localEnv

                val finalX = cx + (origX - cx) * bulgeFactor + flexX * envelope
                val finalY = cy + (origY - cy) * bulgeFactor + flexY * envelope

                verts[index * 2] = finalX
                verts[index * 2 + 1] = finalY
                index++
            }
        }
    }

    fun releaseResources() {
        logoBitmap?.recycle()
        logoBitmap = null
        isAssetLoaded = false
    }
}
