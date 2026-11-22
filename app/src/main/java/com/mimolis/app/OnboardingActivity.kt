package com.mimolis.app

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.net.toUri
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

class OnboardingActivity : AppCompatActivity() {

    private var player: ExoPlayer? = null
    private lateinit var videoBackground: PlayerView
    private lateinit var btnStart: StartButton
    private lateinit var rootLayout: View

    private var wasStopped = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContentView(R.layout.activity_onboarding)

        initViews()
        setupWindowInsets()
        setupVideo()
        setupButtons()
    }

    private fun initViews() {
        rootLayout = findViewById(R.id.rootLayout)
        videoBackground = findViewById(R.id.videoBackground)
        btnStart = findViewById(R.id.btnStart)
    }

    private fun setupWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(rootLayout) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
    }

    private fun setupVideo() {
        val exoPlayer = ExoPlayer.Builder(this).build()
        val videoUri = "android.resource://$packageName/${R.raw.intro}".toUri()
        exoPlayer.setMediaItem(MediaItem.fromUri(videoUri))
        exoPlayer.repeatMode = Player.REPEAT_MODE_ALL
        exoPlayer.volume = 1.0f
        exoPlayer.playWhenReady = true
        exoPlayer.prepare()

        videoBackground.player = exoPlayer
        player = exoPlayer
    }

    private fun setupButtons() {
        btnStart.setOnClickListener {
            // Prevent repeated taps
            btnStart.isEnabled = false

            // 1. Immediately stop video and audio
            player?.stop()

            // 2. Perform 200ms screen fade-out animation and navigate to MainActivity
            rootLayout.animate()
                .alpha(0f)
                .setDuration(200L)
                .withEndAction {
                    navigateToMain()
                }
                .start()
        }
    }

    private fun navigateToMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    override fun onPause() {
        super.onPause()
        player?.pause()
    }

    override fun onStop() {
        super.onStop()
        wasStopped = true
    }

    override fun onResume() {
        super.onResume()
        player?.let { p ->
            if (wasStopped) {
                p.seekTo(0)
                wasStopped = false
            }
            p.play()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        player?.release()
        player = null
    }
}
