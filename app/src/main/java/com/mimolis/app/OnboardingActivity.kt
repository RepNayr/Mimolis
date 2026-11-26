package com.mimolis.app

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.TextView
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.net.toUri
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

/**
 * OnboardingActivity for Mimolis.
 * Coordinates System Boot Emblem, Soft Center Spotlight, Cinematic Typography, and Media3 ExoPlayer background.
 */
class OnboardingActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_FROM_INTRO = "extra_from_intro"
    }

    private var player: ExoPlayer? = null
    private lateinit var videoBackground: PlayerView
    private lateinit var rootLayout: View
    private lateinit var contentContainer: View
    private lateinit var spotlightView: SpotlightView

    private lateinit var bootEmblem: SystemBootEmblemView
    private lateinit var tvLabel: TextView
    private lateinit var tvJapanese: TextView
    private lateinit var tvTitle: GradientTextView
    private lateinit var tvSubtitle: GradientTextView
    private lateinit var tvDescription: TextView
    private lateinit var tvVersionBuild: TextView
    private lateinit var tvFooterStatus: TextView
    private lateinit var btnStart: StartButton

    private val mainHandler = Handler(Looper.getMainLooper())
    private val easeOutInterpolator = DecelerateInterpolator()

    private var savedPosition: Long = 0L
    private var isFirstFrameRendered = false
    private var hasAttemptedRecovery = false
    private var isRecovering = false
    private var isAudioFocused = false

    private lateinit var audioManager: AudioManager
    private var audioFocusRequest: AudioFocusRequest? = null

    private val recoveryTimeoutRunnable = Runnable {
        if (isRecovering && !isFirstFrameRendered) {
            isRecovering = false
            videoBackground.alpha = 0f
            player?.volume = 0f
        }
    }

    private val audioFocusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> player?.volume = 0.05f
            AudioManager.AUDIOFOCUS_GAIN -> {
                isAudioFocused = true
                player?.volume = 0.30f
            }
            AudioManager.AUDIOFOCUS_LOSS, AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                isAudioFocused = false
                player?.volume = 0f
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.parseColor("#191817")),
            navigationBarStyle = SystemBarStyle.dark(Color.parseColor("#191817"))
        )
        setContentView(R.layout.activity_onboarding)

        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager

        initViews()
        if (intent.getBooleanExtra(EXTRA_FROM_INTRO, false)) {
            rootLayout.alpha = 0f
        }
        setupWindowInsets()
        setupVideo()
        setupButtons()
        setupLayoutListenerAndStartSequence()
    }

    private fun initViews() {
        rootLayout = findViewById(R.id.rootLayout)
        contentContainer = findViewById(R.id.contentContainer)
        videoBackground = findViewById(R.id.videoBackground)
        spotlightView = findViewById(R.id.spotlightView)
        spotlightView.alpha = 0f

        bootEmblem = findViewById(R.id.bootEmblem)
        tvLabel = findViewById(R.id.tvLabel)
        tvJapanese = findViewById(R.id.tvJapanese)
        tvTitle = findViewById(R.id.tvTitle)
        tvSubtitle = findViewById(R.id.tvSubtitle)
        tvDescription = findViewById(R.id.tvDescription)
        tvVersionBuild = findViewById(R.id.tvVersionBuild)
        tvFooterStatus = findViewById(R.id.tvFooterStatus)
        btnStart = findViewById(R.id.btnStart)
    }

    private fun setupWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(rootLayout) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            contentContainer.setPadding(
                24.dpToPx(),
                systemBars.top,
                24.dpToPx(),
                systemBars.bottom
            )
            insets
        }
    }

    private fun setupVideo() {
        val exoPlayer = ExoPlayer.Builder(this).build()
        val videoUri = "android.resource://$packageName/${R.raw.intro}".toUri()
        exoPlayer.setMediaItem(MediaItem.fromUri(videoUri))
        exoPlayer.repeatMode = Player.REPEAT_MODE_ALL
        exoPlayer.playbackParameters = exoPlayer.playbackParameters.withSpeed(1.0f)
        exoPlayer.volume = 0.30f

        exoPlayer.addListener(object : Player.Listener {
            override fun onRenderedFirstFrame() {
                if (!isFirstFrameRendered || isRecovering) {
                    isFirstFrameRendered = true
                    isRecovering = false
                    mainHandler.removeCallbacks(recoveryTimeoutRunnable)

                    videoBackground.animate()
                        .alpha(1f)
                        .setDuration(250L)
                        .start()

                    if (isAudioFocused) {
                        exoPlayer.volume = 0.30f
                    }
                }
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int
            ) {
                if (reason == Player.DISCONTINUITY_REASON_AUTO_TRANSITION) {
                    performLoopTransition()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                handlePlayerError()
            }
        })

        exoPlayer.prepare()
        videoBackground.player = exoPlayer
        player = exoPlayer
    }

    private fun performLoopTransition() {
        videoBackground.animate()
            .alpha(0f)
            .setDuration(150L)
            .withEndAction {
                mainHandler.postDelayed({
                    if (isFirstFrameRendered) {
                        videoBackground.animate()
                            .alpha(1f)
                            .setDuration(150L)
                            .start()
                    }
                }, 80L)
            }
            .start()
    }

    private fun handlePlayerError() {
        if (!hasAttemptedRecovery) {
            hasAttemptedRecovery = true
            isRecovering = true
            isFirstFrameRendered = false
            videoBackground.alpha = 0f
            player?.volume = 0f
            savedPosition = player?.currentPosition ?: 0L

            mainHandler.postDelayed({
                player?.let { p ->
                    p.seekTo(savedPosition)
                    p.prepare()
                    p.play()
                }
                mainHandler.postDelayed(recoveryTimeoutRunnable, 2000L)
            }, 500L)
        } else {
            isRecovering = false
            videoBackground.alpha = 0f
            player?.volume = 0f
        }
    }

    private fun setupLayoutListenerAndStartSequence() {
        contentContainer.post {
            if (isFinishing || isDestroyed) return@post

            if (intent.getBooleanExtra(EXTRA_FROM_INTRO, false)) {
                rootLayout.animate()
                    .alpha(1f)
                    .setDuration(400L)
                    .start()
            }

            // Anchor Spotlight to Brand Group bounds (tvTitle + tvSubtitle)
            val brandCenterX = (tvTitle.left + tvTitle.right) / 2f
            val brandCenterY = (tvTitle.top + tvSubtitle.bottom) / 2f
            val brandWidth = maxOf(tvTitle.width.toFloat(), tvSubtitle.width.toFloat())
            val brandHeight = (tvSubtitle.bottom - tvTitle.top).toFloat()

            spotlightView.anchorToBrandBounds(brandCenterX, brandCenterY, brandWidth, brandHeight)

            // Start System Boot Emblem Animation Sequence
            bootEmblem.setOnAnimationCompleteListener {
                // Breathing Space Delay: 150ms after light sweep afterglow
                mainHandler.postDelayed({
                    startCinematicTypographySequence()
                }, 150L)
            }

            bootEmblem.startBootSequence()
        }
    }

    private fun startCinematicTypographySequence() {
        // Group 1 — Label Sequence
        animatePrimaryElement(tvLabel, 8.dpToPx().toFloat(), 400L) {
            animateCompanionElement(tvJapanese, 4.dpToPx().toFloat(), 300L)
        }

        // Group 1 duration = 450ms. Wait 200ms -> Group 2 starts at 650ms
        mainHandler.postDelayed({
            // Group 2 — Brand Sequence (MIMOLIS & Soft Center Spotlight fade in simultaneously)
            spotlightView.animate()
                .alpha(1f)
                .setDuration(400L)
                .setInterpolator(easeOutInterpolator)
                .start()

            tvTitle.startLightShineAnimation(650L)
            animatePrimaryElement(tvTitle, 8.dpToPx().toFloat(), 400L) {
                animateCompanionElement(tvSubtitle, 4.dpToPx().toFloat(), 300L)
            }
        }, 650L)

        // Group 2 duration = 450ms. Wait 200ms -> Group 3 starts at 1300ms
        mainHandler.postDelayed({
            // Group 3 — Information Sequence
            animatePrimaryElement(tvDescription, 8.dpToPx().toFloat(), 400L) {
                animateCompanionElement(tvVersionBuild, 4.dpToPx().toFloat(), 300L)
            }
        }, 1300L)

        // Group 3 duration = 450ms. Wait 200ms -> Group 4 starts at 1950ms
        mainHandler.postDelayed({
            // Group 4 — Entry Sequence (ACCESS GRANTED first)
            animatePrimaryElement(tvFooterStatus, 8.dpToPx().toFloat(), 400L) {
                // Wait 200ms after ACCESS GRANTED finishes (400ms + 200ms = 600ms) -> START enters
                mainHandler.postDelayed({
                    animatePrimaryElement(btnStart, 8.dpToPx().toFloat(), 400L) {
                        // Start START Satin Sweep after entrance
                        btnStart.startSatinSweepAfterEntrance()
                    }
                }, 200L)
            }
        }, 1950L)
    }

    private fun animatePrimaryElement(
        view: View,
        riseDistance: Float,
        duration: Long,
        onCompanionStart: (() -> Unit)? = null
    ) {
        view.translationY = riseDistance
        view.alpha = 0f
        view.animate()
            .translationY(0f)
            .alpha(1f)
            .setDuration(duration)
            .setInterpolator(easeOutInterpolator)
            .start()

        if (onCompanionStart != null) {
            mainHandler.postDelayed({
                onCompanionStart.invoke()
            }, 150L) // Companion starts 150ms after primary begins
        }
    }

    private fun animateCompanionElement(
        view: View,
        riseDistance: Float,
        duration: Long
    ) {
        view.translationY = riseDistance
        view.alpha = 0f
        view.animate()
            .translationY(0f)
            .alpha(1f)
            .setDuration(duration)
            .setInterpolator(easeOutInterpolator)
            .start()
    }

    private fun setupButtons() {
        btnStart.setOnClickListener {
            btnStart.isEnabled = false
            player?.volume = 0f

            contentContainer.animate()
                .alpha(0f)
                .setDuration(200L)
                .withEndAction {
                    navigateToMain()
                }
                .start()
        }
    }

    private fun navigateToMain() {
        player?.stop()
        player?.release()
        player = null
        abandonAudioFocus()

        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private fun requestAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val attr = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                .build()

            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(attr)
                .setOnAudioFocusChangeListener(audioFocusChangeListener)
                .build()

            audioFocusRequest = req
            val res = audioManager.requestAudioFocus(req)
            isAudioFocused = (res == AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
        } else {
            @Suppress("DEPRECATION")
            val res = audioManager.requestAudioFocus(
                audioFocusChangeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
            )
            isAudioFocused = (res == AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
        }

        if (isAudioFocused) {
            player?.volume = 0.30f
        } else {
            player?.volume = 0f
        }
    }

    private fun abandonAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(audioFocusChangeListener)
        }
        isAudioFocused = false
    }

    override fun onPause() {
        super.onPause()
        player?.let { p ->
            savedPosition = p.currentPosition
            p.pause()
        }
        abandonAudioFocus()
    }

    override fun onResume() {
        super.onResume()
        requestAudioFocus()
        player?.let { p ->
            if (savedPosition > 0) {
                p.seekTo(savedPosition)
            }
            p.play()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        mainHandler.removeCallbacksAndMessages(null)
        abandonAudioFocus()
        player?.release()
        player = null
    }

    private fun Int.dpToPx(): Int = (this * resources.displayMetrics.density).toInt()
}
