package com.mimolis.app

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.graphics.toColorInt
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.ViewModelProvider
import com.mimolis.app.presentation.prayer.PrayerUiState
import com.mimolis.app.presentation.prayer.PrayerViewModel
import java.util.Locale
import java.util.concurrent.Executors

/**
 * MainActivity for Mimolis Homepage.
 * Features MIMOLIS Header, BY REEP, Tagline, Video Hero Card,
 * Aquatic-adapted Prayer Schedule Widget, and Floating Curved Navbar.
 */
class MainActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "MainActivity"
    }

    private lateinit var videoHeroCard: VideoHeroCardView
    private lateinit var floatingNavbar: FloatingCurvedNavbarView
    private lateinit var prayerViewModel: PrayerViewModel

    // Prayer Schedule UI Elements
    private lateinit var ivCurrentPrayerIcon: ImageView
    private lateinit var tvCurrentPrayer: TextView
    private lateinit var tvImsakTime: TextView
    private lateinit var tvSubuhTime: TextView
    private lateinit var tvDzuhurTime: TextView
    private lateinit var tvAsharTime: TextView
    private lateinit var tvMaghribTime: TextView
    private lateinit var tvNextPrayer: TextView
    private lateinit var tvCountdown: TextView
    private lateinit var pbPrayerProgress: ProgressBar
    private lateinit var tvPrayerStatusIndicator: TextView

    private val countdownHandler = Handler(Looper.getMainLooper())
    private val countdownRunnable = object : Runnable {
        override fun run() {
            if (::prayerViewModel.isInitialized) {
                prayerViewModel.tickCountdown()
            }
            countdownHandler.postDelayed(this, 1000L)
        }
    }

    private val executor = Executors.newSingleThreadExecutor()

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            videoHeroCard.fetchWeatherAndLocation()
            fetchLocationForPrayer()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light("#F4F2ED".toColorInt(), "#191817".toColorInt()),
            navigationBarStyle = SystemBarStyle.light("#F4F2ED".toColorInt(), "#191817".toColorInt())
        )
        setContentView(R.layout.activity_main)

        prayerViewModel = ViewModelProvider(this)[PrayerViewModel::class.java]

        bindViews()
        setupEdgeToEdgeInsets()
        setupPrayerSchedule()
        checkLocationPermission()

        prayerViewModel.loadSchedule(this)
        countdownHandler.post(countdownRunnable)
    }

    private fun bindViews() {
        videoHeroCard = findViewById(R.id.videoHeroCard)
        floatingNavbar = findViewById(R.id.floatingNavbar)

        val tvHeaderTitle = findViewById<TextView>(R.id.tvAppHeaderTitle)
        tvHeaderTitle?.paint?.textSkewX = -0.15f

        val prayerInclude = findViewById<View>(R.id.prayerScheduleInclude)
        ivCurrentPrayerIcon = prayerInclude.findViewById(R.id.ivCurrentPrayerIcon)
        tvCurrentPrayer = prayerInclude.findViewById(R.id.tvCurrentPrayer)
        tvImsakTime = prayerInclude.findViewById(R.id.tvImsakTime)
        tvSubuhTime = prayerInclude.findViewById(R.id.tvSubuhTime)
        tvDzuhurTime = prayerInclude.findViewById(R.id.tvDzuhurTime)
        tvAsharTime = prayerInclude.findViewById(R.id.tvAsharTime)
        tvMaghribTime = prayerInclude.findViewById(R.id.tvMaghribTime)
        tvNextPrayer = prayerInclude.findViewById(R.id.tvNextPrayer)
        tvCountdown = prayerInclude.findViewById(R.id.tvCountdown)
        pbPrayerProgress = prayerInclude.findViewById(R.id.pbPrayerProgress)
        tvPrayerStatusIndicator = prayerInclude.findViewById(R.id.tvPrayerStatusIndicator)

        prayerInclude.findViewById<View>(R.id.btnPrayerRefresh)?.setOnClickListener {
            Toast.makeText(this, "Refreshing prayer schedule...", Toast.LENGTH_SHORT).show()
            fetchLocationForPrayer()
        }
    }

    private fun setupEdgeToEdgeInsets() {
        val contentContainer = findViewById<View>(R.id.contentContainer)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            contentContainer.setPadding(
                0,
                systemBars.top,
                0,
                systemBars.bottom
            )
            insets
        }
    }

    private fun setupPrayerSchedule() {
        prayerViewModel.uiState.observe(this) { state ->
            when (state) {
                is PrayerUiState.Loading -> {
                    tvPrayerStatusIndicator.visibility = View.GONE
                }
                is PrayerUiState.Success -> {
                    val schedule = state.schedule
                    tvImsakTime.text = schedule.imsak
                    tvSubuhTime.text = schedule.subuh
                    tvDzuhurTime.text = schedule.dzuhur
                    tvAsharTime.text = schedule.ashar
                    tvMaghribTime.text = schedule.maghrib

                    val nextInfo = state.nextPrayerInfo
                    ivCurrentPrayerIcon.setImageResource(nextInfo.currentPrayerIconRes)
                    tvCurrentPrayer.text = nextInfo.currentPrayerName
                    tvNextPrayer.text = getString(R.string.prayer_towards_prefix, nextInfo.prayerName.uppercase(Locale.ROOT))
                    tvCountdown.text = nextInfo.countdownText

                    if (nextInfo.hasValidProgress) {
                        pbPrayerProgress.visibility = View.VISIBLE
                        pbPrayerProgress.progress = nextInfo.progressPercent
                    } else {
                        pbPrayerProgress.visibility = View.GONE
                    }

                    tvPrayerStatusIndicator.visibility = View.GONE
                }
                is PrayerUiState.Error -> {
                    val cached = state.cachedSchedule
                    if (cached != null) {
                        tvImsakTime.text = cached.imsak
                        tvSubuhTime.text = cached.subuh
                        tvDzuhurTime.text = cached.dzuhur
                        tvAsharTime.text = cached.ashar
                        tvMaghribTime.text = cached.maghrib

                        val nextInfo = state.nextPrayerInfo
                        if (nextInfo != null) {
                            ivCurrentPrayerIcon.setImageResource(nextInfo.currentPrayerIconRes)
                            tvCurrentPrayer.text = nextInfo.currentPrayerName
                            tvNextPrayer.text = getString(R.string.prayer_towards_prefix, nextInfo.prayerName.uppercase(Locale.ROOT))
                            tvCountdown.text = nextInfo.countdownText

                            if (nextInfo.hasValidProgress) {
                                pbPrayerProgress.visibility = View.VISIBLE
                                pbPrayerProgress.progress = nextInfo.progressPercent
                            } else {
                                pbPrayerProgress.visibility = View.GONE
                            }
                        }
                        tvPrayerStatusIndicator.text = getString(R.string.prayer_offline_notice, cached.cityName)
                        tvPrayerStatusIndicator.visibility = View.VISIBLE
                    } else {
                        tvPrayerStatusIndicator.text = getString(R.string.prayer_error_notice)
                        tvPrayerStatusIndicator.visibility = View.VISIBLE
                    }
                }
            }
        }
    }

    private fun checkLocationPermission() {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            videoHeroCard.fetchWeatherAndLocation()
            fetchLocationForPrayer()
        } else {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    private fun fetchLocationForPrayer() {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            prayerViewModel.loadSchedule(this)
            return
        }

        executor.execute {
            try {
                val locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
                val providers = listOf(
                    LocationManager.NETWORK_PROVIDER,
                    LocationManager.PASSIVE_PROVIDER,
                    LocationManager.GPS_PROVIDER
                )
                var lastLoc: Location? = null
                for (provider in providers) {
                    if (locationManager.isProviderEnabled(provider)) {
                        try {
                            val loc = locationManager.getLastKnownLocation(provider)
                            if (loc != null) {
                                lastLoc = loc
                                break
                            }
                        } catch (e: SecurityException) {
                            Log.e(TAG, "Location permission error", e)
                        }
                    }
                }

                if (lastLoc != null) {
                    val lat = lastLoc.latitude
                    val lon = lastLoc.longitude
                    val city = getCityName(lat, lon)
                    runOnUiThread {
                        prayerViewModel.loadSchedule(this, lat, lon, city)
                    }
                } else {
                    runOnUiThread {
                        prayerViewModel.loadSchedule(this)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error resolving location for prayer", e)
                runOnUiThread {
                    prayerViewModel.loadSchedule(this)
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun getCityName(lat: Double, lon: Double): String {
        return try {
            val geocoder = Geocoder(this, Locale.getDefault())
            val addresses = geocoder.getFromLocation(lat, lon, 1)
            val rawCity = addresses?.firstOrNull()?.let {
                it.locality ?: it.subAdminArea ?: it.adminArea ?: it.countryName
            } ?: "Jakarta"
            sanitizeCityName(rawCity)
        } catch (e: Exception) {
            "Jakarta"
        }
    }

    private fun sanitizeCityName(city: String): String {
        return city.replace(Regex("(?i)\\bkecamatan\\b\\s*"), "")
            .replace(Regex("(?i)\\bkec\\.\\s*"), "")
            .trim()
    }

    override fun onResume() {
        super.onResume()
        videoHeroCard.onHostResume()
    }

    override fun onPause() {
        super.onPause()
        videoHeroCard.onHostPause()
    }

    override fun onDestroy() {
        super.onDestroy()
        countdownHandler.removeCallbacks(countdownRunnable)
        videoHeroCard.releasePlayer()
    }
}
