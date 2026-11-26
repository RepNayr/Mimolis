package com.mimolis.app

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.view.animation.LinearInterpolator

/**
 * Controller managing the synchronized time-based intro animation sequence:
 * 1. Entrance + Organic Morph: 0ms -> 800ms
 * 2. Breathing Hold: 800ms -> 3800ms (3000ms duration)
 * 3. Logo Dissolve: 3800ms -> 4200ms (400ms duration)
 * 4. Background Fade: 3900ms -> 4300ms (400ms duration)
 * 5. Black Hold: 4300ms -> 4500ms (200ms duration)
 * 6. Onboarding Launch: 4500ms
 */
class IntroAnimationController(
    private val introView: IntroAnimationView,
    private val onIntroComplete: () -> Unit,
    private val onError: (String) -> Unit
) {

    companion object {
        const val ENTRANCE_DURATION = 800L
        const val HOLD_DURATION = 3000L
        const val DISSOLVE_DURATION = 400L
        const val BG_FADE_START_OFFSET = 100L
        const val BG_FADE_DURATION = 400L
        const val BLACK_HOLD_DURATION = 200L

        const val TOTAL_DURATION = 4500L
    }

    private var animator: ValueAnimator? = null
    private var isPaused = false

    fun start() {
        if (!introView.loadLogoAsset()) {
            onError("Failed to load intro logo asset")
            return
        }

        cancel()

        animator = ValueAnimator.ofFloat(0f, TOTAL_DURATION.toFloat()).apply {
            duration = TOTAL_DURATION
            interpolator = LinearInterpolator()

            addUpdateListener { anim ->
                val timeMs = anim.animatedValue as Float
                updateTimeline(timeMs)
            }

            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (!isPaused) {
                        introView.animationPhase = IntroAnimationView.Phase.COMPLETED
                        onIntroComplete()
                    }
                }
            })

            start()
        }
    }

    private fun updateTimeline(timeMs: Float) {
        when {
            timeMs < ENTRANCE_DURATION -> {
                introView.animationPhase = IntroAnimationView.Phase.ENTRANCE
                introView.entranceProgress = (timeMs / ENTRANCE_DURATION).coerceIn(0f, 1f)
            }
            timeMs < ENTRANCE_DURATION + HOLD_DURATION -> {
                introView.animationPhase = IntroAnimationView.Phase.HOLD
                introView.entranceProgress = 1.0f
                val holdTime = timeMs - ENTRANCE_DURATION
                introView.holdProgress = (holdTime / HOLD_DURATION).coerceIn(0f, 1f)
            }
            timeMs < TOTAL_DURATION - BLACK_HOLD_DURATION -> {
                introView.animationPhase = IntroAnimationView.Phase.EXIT
                introView.entranceProgress = 1.0f
                introView.holdProgress = 1.0f

                val exitTime = timeMs - (ENTRANCE_DURATION + HOLD_DURATION)
                introView.dissolveProgress = (exitTime / DISSOLVE_DURATION).coerceIn(0f, 1f)

                val bgTime = exitTime - BG_FADE_START_OFFSET
                introView.bgFadeProgress = if (bgTime > 0) (bgTime / BG_FADE_DURATION).coerceIn(0f, 1f) else 0f
            }
            else -> {
                introView.animationPhase = IntroAnimationView.Phase.BLACK_HOLD
                introView.dissolveProgress = 1.0f
                introView.bgFadeProgress = 1.0f
            }
        }
        introView.invalidate()
    }

    fun pause() {
        isPaused = true
        animator?.pause()
    }

    fun resume() {
        if (isPaused) {
            isPaused = false
            animator?.resume()
        }
    }

    fun cancel() {
        isPaused = false
        animator?.cancel()
        animator = null
    }
}
