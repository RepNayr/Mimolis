package com.mimolis.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.RenderEffect
import android.graphics.Shader
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

/**
 * VideoHeroCardView for Mimolis Homepage.
 * Encapsulates the Video Hero Card component: 16:9 ExoPlayer background video,
 * glassmorphic overlay chips (Time, Battery, Mimolis badge, Weather), audio control,
 * and User Identity (logo_apk, display name, date).
 */
@OptIn(UnstableApi::class)
class VideoHeroCardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    companion object {
        private const val TAG = "VideoHeroCardView"
        private const val DEFAULT_VOLUME = 0.80f
        private const val WEATHER_REFRESH_INTERVAL_MS = 30 * 60 * 1000L // 30 minutes
        private const val PREFS_NAME = "mimolis_hero_card_prefs"
        private const val KEY_DISPLAY_NAME = "user_display_name"
        private const val KEY_CACHED_TEMP = "cached_temp"
        private const val KEY_CACHED_CITY = "cached_city"
        private const val KEY_CACHED_CODE = "cached_weather_code"
        private const val KEY_CACHED_TIME = "cached_weather_timestamp"
    }

    private val playerView: PlayerView
    private val ivPosterFallback: ImageView
    private val tvTime: TextView
    private val ivBatteryIcon: ImageView
    private val tvBatteryPct: TextView
    private val btnAudioControl: View
    private val ivAudioIcon: ImageView
    private val tvMimolisBadge: TextView
    private val ivUserLogo: ImageView
    private val tvDisplayName: TextView
    private val tvDate: TextView
    private val ivWeatherIcon: ImageView
    private val tvTemperature: TextView
    private val tvCity: TextView

    private val chipTime: View
    private val chipBattery: View
    private val chipMimolis: View
    private val chipWeather: View

    private var player: ExoPlayer? = null
    private var isMuted = false
    private var savedPlaybackPosition: Long = 0L
    private var isFirstFrameRendered = false
    private var isAttachedToWindow = false

    private val mainHandler = Handler(Looper.getMainLooper())
    private val executor = Executors.newSingleThreadExecutor()

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            updateBatteryStatus(intent)
        }
    }

    private val timeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            updateTimeAndDate()
        }
    }

    init {
        val root = LayoutInflater.from(context).inflate(R.layout.view_video_hero_card, this, true)

        playerView = root.findViewById(R.id.playerView)
        ivPosterFallback = root.findViewById(R.id.ivPosterFallback)
        tvTime = root.findViewById(R.id.tvTime)
        ivBatteryIcon = root.findViewById(R.id.ivBatteryIcon)
        tvBatteryPct = root.findViewById(R.id.tvBatteryPct)
        btnAudioControl = root.findViewById(R.id.btnAudioControl)
        ivAudioIcon = root.findViewById(R.id.ivAudioIcon)
        tvMimolisBadge = root.findViewById(R.id.tvMimolisBadge)
        ivUserLogo = root.findViewById(R.id.ivUserLogo)
        tvDisplayName = root.findViewById(R.id.tvDisplayName)
        tvDate = root.findViewById(R.id.tvDate)
        ivWeatherIcon = root.findViewById(R.id.ivWeatherIcon)
        tvTemperature = root.findViewById(R.id.tvTemperature)
        tvCity = root.findViewById(R.id.tvCity)

        chipTime = root.findViewById(R.id.chipTime)
        chipBattery = root.findViewById(R.id.chipBattery)
        chipMimolis = root.findViewById(R.id.chipMimolis)
        chipWeather = root.findViewById(R.id.chipWeather)

        setupAudioControl()
        setupFrostedGlassEffect()
        loadDisplayName()
        updateTimeAndDate()
        loadCachedWeather()
    }

    private fun setupAudioControl() {
        btnAudioControl.setOnClickListener {
            isMuted = !isMuted
            val newVolume = if (isMuted) 0f else DEFAULT_VOLUME
            player?.volume = newVolume
            ivAudioIcon.setImageResource(
                if (isMuted) R.drawable.ic_volume_off else R.drawable.ic_volume_up
            )
        }
    }

    private fun setupFrostedGlassEffect() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                val blurEffect = RenderEffect.createBlurEffect(4f, 4f, Shader.TileMode.CLAMP)
                chipTime.setRenderEffect(blurEffect)
                chipBattery.setRenderEffect(blurEffect)
                chipMimolis.setRenderEffect(blurEffect)
                chipWeather.setRenderEffect(blurEffect)
            } catch (e: Exception) {
                Log.w(TAG, "RenderEffect fallback to glass background", e)
            }
        }
    }

    fun loadDisplayName() {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val name = prefs.getString(KEY_DISPLAY_NAME, "User") ?: "User"
        tvDisplayName.text = name
    }

    private fun updateTimeAndDate() {
        val now = Date()
        val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
        tvTime.text = timeFormat.format(now)

        val dateFormat = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.ENGLISH)
        tvDate.text = dateFormat.format(now)
    }

    @SuppressLint("SetTextI18n")
    private fun updateBatteryStatus(intent: Intent) {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)

        if (level >= 0 && scale > 0) {
            val pct = (level * 100f / scale).toInt()
            tvBatteryPct.text = "$pct%"

            val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL

            val batteryIconRes = when {
                isCharging -> R.drawable.ic_battery_charging
                pct >= 80 -> R.drawable.ic_battery_full
                pct >= 20 -> R.drawable.ic_battery_medium
                else -> R.drawable.ic_battery_low
            }
            ivBatteryIcon.setImageResource(batteryIconRes)
        }
    }

    // --- Media3 ExoPlayer Lifecycle & Management ---

    fun setupPlayer() {
        if (player != null) return

        playerView.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        val exoPlayer = ExoPlayer.Builder(context).build()
        val videoUri = "android.resource://${context.packageName}/${R.raw.intro}".toUri()

        exoPlayer.setMediaItem(MediaItem.fromUri(videoUri))
        exoPlayer.repeatMode = Player.REPEAT_MODE_ALL
        exoPlayer.volume = if (isMuted) 0f else DEFAULT_VOLUME

        exoPlayer.addListener(object : Player.Listener {
            override fun onRenderedFirstFrame() {
                isFirstFrameRendered = true
                ivPosterFallback.visibility = GONE
            }

            override fun onPlayerError(error: PlaybackException) {
                Log.e(TAG, "Video Hero Card playback error: ${error.message}. Enabling poster fallback & retrying.", error)
                ivPosterFallback.visibility = VISIBLE
                scheduleVideoRetry()
            }
        })

        exoPlayer.prepare()
        playerView.player = exoPlayer
        player = exoPlayer
    }

    private fun scheduleVideoRetry() {
        mainHandler.postDelayed({
            player?.let { p ->
                if (savedPlaybackPosition > 0) {
                    p.seekTo(savedPlaybackPosition)
                }
                p.prepare()
                p.play()
            }
        }, 1500L)
    }

    fun onHostResume() {
        setupPlayer()
        player?.let { p ->
            if (savedPlaybackPosition > 0) {
                p.seekTo(savedPlaybackPosition)
            }
            p.play()
        }

        updateTimeAndDate()
        checkAndRefreshWeatherIfNeeded()
    }

    fun onHostPause() {
        player?.let { p ->
            savedPlaybackPosition = p.currentPosition
            p.pause()
        }
    }

    fun releasePlayer() {
        player?.stop()
        player?.release()
        player = null
        isFirstFrameRendered = false
    }

    // --- Window & Receiver Registration ---

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isAttachedToWindow = true

        try {
            val batteryFilter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            val stickyBatteryIntent = context.registerReceiver(batteryReceiver, batteryFilter)
            stickyBatteryIntent?.let { updateBatteryStatus(it) }

            val timeFilter = IntentFilter().apply {
                addAction(Intent.ACTION_TIME_TICK)
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
            }
            context.registerReceiver(timeReceiver, timeFilter)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to register receivers", e)
        }

        checkAndRefreshWeatherIfNeeded()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        isAttachedToWindow = false
        mainHandler.removeCallbacksAndMessages(null)

        try {
            context.unregisterReceiver(batteryReceiver)
            context.unregisterReceiver(timeReceiver)
        } catch (e: Exception) {
            // Receiver might not be registered
        }

        releasePlayer()
    }

    // --- Weather & Location Management ---

    fun checkAndRefreshWeatherIfNeeded() {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastTime = prefs.getLong(KEY_CACHED_TIME, 0L)
        val now = System.currentTimeMillis()

        if (now - lastTime >= WEATHER_REFRESH_INTERVAL_MS || !prefs.contains(KEY_CACHED_TEMP)) {
            fetchWeatherAndLocation()
        }
    }

    @SuppressLint("SetTextI18n")
    private fun loadCachedWeather() {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.contains(KEY_CACHED_TEMP)) {
            val temp = prefs.getInt(KEY_CACHED_TEMP, 0)
            val city = prefs.getString(KEY_CACHED_CITY, "--") ?: "--"
            val code = prefs.getInt(KEY_CACHED_CODE, -1)

            tvTemperature.text = "${temp}°C"
            tvCity.text = city
            updateWeatherIcon(code)
        }
    }

    fun fetchWeatherAndLocation() {
        if (ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            Log.d(TAG, "ACCESS_COARSE_LOCATION permission not granted.")
            return
        }

        executor.execute {
            try {
                val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
                val location = getLastCoarseLocation(locationManager)

                if (location != null) {
                    val lat = location.latitude
                    val lon = location.longitude

                    val city = getCityNameFromLocation(lat, lon)
                    fetchOpenMeteoWeather(lat, lon, city)
                } else {
                    Log.w(TAG, "Could not obtain coarse device location.")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error obtaining location or weather", e)
            }
        }
    }

    private fun getLastCoarseLocation(locationManager: LocationManager): Location? {
        val providers = listOf(
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER,
            LocationManager.GPS_PROVIDER
        )
        for (provider in providers) {
            if (locationManager.isProviderEnabled(provider)) {
                try {
                    val loc = locationManager.getLastKnownLocation(provider)
                    if (loc != null) return loc
                } catch (e: SecurityException) {
                    Log.e(TAG, "SecurityException fetching location from $provider", e)
                }
            }
        }
        return null
    }

    @Suppress("DEPRECATION")
    private fun getCityNameFromLocation(lat: Double, lon: Double): String {
        return try {
            val geocoder = Geocoder(context, Locale.getDefault())
            val addresses = geocoder.getFromLocation(lat, lon, 1)
            addresses?.firstOrNull()?.let {
                it.locality ?: it.subAdminArea ?: it.adminArea ?: it.countryName
            } ?: "Unknown"
        } catch (e: Exception) {
            Log.e(TAG, "Geocoder failed to resolve city", e)
            "Unknown"
        }
    }

    @SuppressLint("SetTextI18n")
    private fun fetchOpenMeteoWeather(lat: Double, lon: Double, cityName: String) {
        val urlString = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current_weather=true"
        var connection: HttpURLConnection? = null
        try {
            val url = URL(urlString)
            connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = 8000
            connection.readTimeout = 8000

            if (connection.responseCode == 200) {
                val reader = BufferedReader(InputStreamReader(connection.inputStream))
                val response = StringBuilder()
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    response.append(line)
                }
                reader.close()

                val json = JSONObject(response.toString())
                if (json.has("current_weather")) {
                    val currentWeather = json.getJSONObject("current_weather")
                    val rawTemp = currentWeather.getDouble("temperature")
                    val roundedTemp = Math.round(rawTemp).toInt()
                    val weatherCode = currentWeather.getInt("weathercode")

                    // Save to SharedPreferences
                    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    prefs.edit {
                        putInt(KEY_CACHED_TEMP, roundedTemp)
                        putString(KEY_CACHED_CITY, cityName)
                        putInt(KEY_CACHED_CODE, weatherCode)
                        putLong(KEY_CACHED_TIME, System.currentTimeMillis())
                    }

                    mainHandler.post {
                        tvTemperature.text = "${roundedTemp}°C"
                        tvCity.text = cityName
                        updateWeatherIcon(weatherCode)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to fetch weather from Open-Meteo", e)
        } finally {
            connection?.disconnect()
        }
    }

    private fun updateWeatherIcon(weatherCode: Int) {
        val iconRes = when (weatherCode) {
            0 -> R.drawable.ic_weather_clear
            1, 2, 3, 45, 48 -> R.drawable.ic_weather_cloudy
            51, 53, 55, 61, 63, 65, 80, 81, 82 -> R.drawable.ic_weather_rain
            71, 73, 75, 77, 85, 86 -> R.drawable.ic_weather_snow
            95, 96, 99 -> R.drawable.ic_weather_thunder
            else -> R.drawable.ic_weather_unknown
        }
        ivWeatherIcon.setImageResource(iconRes)
    }
}
