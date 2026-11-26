package com.mimolis.app

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity

/**
 * Dedicated Intro Activity for Mimolis.
 * Launches custom IntroAnimationView and transitions cleanly into OnboardingActivity.
 */
class IntroActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "IntroActivity"
    }

    private lateinit var introAnimationView: IntroAnimationView
    private var animationController: IntroAnimationController? = null
    private var isNavigatingToOnboarding = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContentView(R.layout.activity_intro)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // Ignore back button press during intro sequence
            }
        })

        introAnimationView = findViewById(R.id.introAnimationView)

        val animScale = Settings.Global.getFloat(
            contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1.0f
        )
        introAnimationView.isReducedMotion = (animScale == 0f)

        setupController()
    }

    private fun setupController() {
        animationController = IntroAnimationController(
            introView = introAnimationView,
            onIntroComplete = {
                navigateToOnboarding()
            },
            onError = { errorMsg ->
                Log.e(TAG, "Intro animation failed: $errorMsg. Safe fallback to Onboarding.")
                navigateToOnboarding()
            }
        )
    }

    override fun onStart() {
        super.onStart()
        if (!isNavigatingToOnboarding) {
            animationController?.start()
        }
    }

    override fun onPause() {
        super.onPause()
        animationController?.pause()
    }

    override fun onResume() {
        super.onResume()
        animationController?.resume()
    }

    private fun navigateToOnboarding() {
        if (isNavigatingToOnboarding) return
        isNavigatingToOnboarding = true

        animationController?.cancel()
        introAnimationView.releaseResources()

        val intent = Intent(this, OnboardingActivity::class.java).apply {
            putExtra(OnboardingActivity.EXTRA_FROM_INTRO, true)
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
        overridePendingTransition(0, 0)
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        animationController?.cancel()
        animationController = null
        introAnimationView.releaseResources()
    }
}
