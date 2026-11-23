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

class OnboardingActivity : AppCompatActivity() {

    private var player: ExoPlayer? = null
    private lateinit var videoBackground: PlayerView
    private lateinit var btnStart: StartButton
    private lateinit var rootLayout: View
    private lateinit var contentContainer: View
    private lateinit var tvVersionBuild: TextView

    private val mainHandler = Handler(Looper.getMainLooper())

    private var savedPosition: Long = 0L
    private var isFirstFrameRendered = false
    private var hasAttemptedRecovery = false
    private var isRecovering = false
    private var isAudioFocused = false

    private lateinit var audioManager: AudioManager
    private var audioFocusRequest: AudioFocusRequest? = null

    private val recoveryTimeoutRunnable = Runnable {
        if (isRecovering && !isFirstFrameRendered) {
            // Recovery failed to render frame in 2 seconds -> Stay in Silent Dark Hold
            isRecovering = false
            videoBackground.alpha = 0f
            player?.volume = 0f
        }
    }

    private val audioFocusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                // Adaptive Audio Ducking: reduce to 5%
                player?.volume = 0.05f
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                // Restore normal 30% volume
                isAudioFocused = true
                player?.volume = 0.30f
            }
            AudioManager.AUDIOFOCUS_LOSS, AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                // Permanent/temporary loss: mute audio (video continues playing)
                isAudioFocused = false
                player?.volume = 0f
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Dark system bars with light icons (#191817)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.parseColor("#191817")),
            navigationBarStyle = SystemBarStyle.dark(Color.parseColor("#191817"))
        )
        setContentView(R.layout.activity_onboarding)

        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager

        initViews()
        setupWindowInsets()
        setupVersionInfo()
        setupVideo()
        setupButtons()
    }

    private fun initViews() {
        rootLayout = findViewById(R.id.rootLayout)
        contentContainer = findViewById(R.id.contentContainer)
        videoBackground = findViewById(R.id.videoBackground)
        btnStart = findViewById(R.id.btnStart)
        tvVersionBuild = findViewById(R.id.tvVersionBuild)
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

    private fun setupVersionInfo() {
        tvVersionBuild.text = getString(R.string.onboarding_version_build)
    }

    private fun setupVideo() {
        val exoPlayer = ExoPlayer.Builder(this).build()
        val videoUri = "android.resource://$packageName/${R.raw.intro}".toUri()
        exoPlayer.setMediaItem(MediaItem.fromUri(videoUri))
        exoPlayer.repeatMode = Player.REPEAT_MODE_ALL
        exoPlayer.playbackParameters = exoPlayer.playbackParameters.withSpeed(1.0f)
        exoPlayer.volume = 0.30f // Approved 30% volume

        exoPlayer.addListener(object : Player.Listener {
            override fun onRenderedFirstFrame() {
                if (!isFirstFrameRendered || isRecovering) {
                    isFirstFrameRendered = true
                    isRecovering = false
                    mainHandler.removeCallbacks(recoveryTimeoutRunnable)

                    // Soft Reveal: 250ms fade in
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
                // Loop transition animation: Fade out 150ms -> Hold 80ms -> Fade in 150ms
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
        // Visual loop transition: only video background transitions (150ms fade out, 80ms dark hold, 150ms fade in)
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
            // Automatic Recovery: Attempt 1 retry after 500ms delay
            hasAttemptedRecovery = true
            isRecovering = true
            isFirstFrameRendered = false

            videoBackground.alpha = 0f
            player?.volume = 0f

            // Save position
            savedPosition = player?.currentPosition ?: 0L

            mainHandler.postDelayed({
                player?.let { p ->
                    p.seekTo(savedPosition)
                    p.prepare()
                    p.play()
                }
                // Set 2-second timeout for first frame rendering
                mainHandler.postDelayed(recoveryTimeoutRunnable, 2000L)
            }, 500L)
        } else {
            // Recovery failed -> Silent Dark Hold
            isRecovering = false
            videoBackground.alpha = 0f
            player?.volume = 0f
        }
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

    private fun setupButtons() {
        btnStart.setOnClickListener {
            // Prevent repeated taps
            btnStart.isEnabled = false

            // 1. Immediately stop audio
            player?.volume = 0f

            // 2. Perform 200ms screen fade-out animation and navigate to MainActivity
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

    override fun onPause() {
        super.onPause()
        // Save position & pause video/audio on foreground loss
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
