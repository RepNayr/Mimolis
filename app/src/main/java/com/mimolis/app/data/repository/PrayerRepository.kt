package com.mimolis.app.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.mimolis.app.core.settings.PrayerPreferences
import com.mimolis.app.data.model.PrayerSchedule
import com.mimolis.app.data.remote.prayer.AladhanApiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PrayerRepository private constructor(context: Context) {

    private val applicationContext = context.applicationContext
    private val prefs: SharedPreferences = applicationContext.getSharedPreferences(CACHE_PREFS, Context.MODE_PRIVATE)

    suspend fun getPrayerSchedule(
        context: Context,
        dateKey: String,
        latitude: Double,
        longitude: Double,
        cityName: String,
        method: Int = 20
    ): Result<PrayerSchedule> = withContext(Dispatchers.IO) {
        val safeCity = cityName.ifEmpty { PrayerPreferences.getLastCity(context) }

        try {
            // 1. Fetch from Aladhan REST API
            val response = AladhanApiClient.service.getTimings(
                date = dateKey,
                latitude = latitude,
                longitude = longitude,
                method = method
            )

            if (response.isSuccessful && response.body()?.code == 200) {
                val timings = response.body()?.data?.timings
                if (timings != null) {
                    val imsak = cleanTime(timings.imsak) ?: "04:41"
                    val subuh = cleanTime(timings.fajr) ?: "04:51"
                    val dzuhur = cleanTime(timings.dhuhr) ?: "11:56"
                    val ashar = cleanTime(timings.asr) ?: "15:18"
                    val maghrib = cleanTime(timings.maghrib) ?: "17:55"
                    val isya = cleanTime(timings.isha) ?: "19:05"

                    val schedule = PrayerSchedule(
                        dateKey = dateKey,
                        cityName = safeCity,
                        latitude = latitude,
                        longitude = longitude,
                        imsak = imsak,
                        subuh = subuh,
                        dzuhur = dzuhur,
                        ashar = ashar,
                        maghrib = maghrib,
                        isya = isya,
                        isCached = false,
                        updatedAt = System.currentTimeMillis()
                    )

                    // Persist to local cache and update last location
                    saveToCache(schedule)
                    PrayerPreferences.saveLastLocation(context, latitude, longitude, safeCity)

                    return@withContext Result.success(schedule)
                }
            }
        } catch (e: Exception) {
            // Network or parsing error, proceed to fallback cache
        }

        // 2. Fallback to cached schedule
        val cached = getCachedSchedule(dateKey, safeCity)
        if (cached != null) {
            return@withContext Result.success(cached.copy(isCached = true))
        }

        return@withContext Result.failure(Exception("Tidak dapat mengambil jadwal salat (Offline)"))
    }

    private fun saveToCache(schedule: PrayerSchedule) {
        prefs.edit()
            .putString(KEY_CACHE_DATE, schedule.dateKey)
            .putString(KEY_CACHE_CITY, schedule.cityName)
            .putFloat(KEY_CACHE_LAT, schedule.latitude.toFloat())
            .putFloat(KEY_CACHE_LON, schedule.longitude.toFloat())
            .putString(KEY_IMSAK, schedule.imsak)
            .putString(KEY_SUBUH, schedule.subuh)
            .putString(KEY_DZUHUR, schedule.dzuhur)
            .putString(KEY_ASHAR, schedule.ashar)
            .putString(KEY_MAGHRIB, schedule.maghrib)
            .putString(KEY_ISYA, schedule.isya)
            .putLong(KEY_UPDATED_AT, schedule.updatedAt)
            .apply()
    }

    private fun getCachedSchedule(dateKey: String, city: String): PrayerSchedule? {
        val cachedDate = prefs.getString(KEY_CACHE_DATE, null) ?: return null
        val imsak = prefs.getString(KEY_IMSAK, "04:41") ?: "04:41"
        val subuh = prefs.getString(KEY_SUBUH, "04:51") ?: "04:51"
        val dzuhur = prefs.getString(KEY_DZUHUR, "11:56") ?: "11:56"
        val ashar = prefs.getString(KEY_ASHAR, "15:18") ?: "15:18"
        val maghrib = prefs.getString(KEY_MAGHRIB, "17:55") ?: "17:55"
        val isya = prefs.getString(KEY_ISYA, "19:05") ?: "19:05"

        return PrayerSchedule(
            dateKey = cachedDate,
            cityName = prefs.getString(KEY_CACHE_CITY, city) ?: city,
            latitude = prefs.getFloat(KEY_CACHE_LAT, -6.2088f).toDouble(),
            longitude = prefs.getFloat(KEY_CACHE_LON, 106.8456f).toDouble(),
            imsak = imsak,
            subuh = subuh,
            dzuhur = dzuhur,
            ashar = ashar,
            maghrib = maghrib,
            isya = isya,
            isCached = true,
            updatedAt = prefs.getLong(KEY_UPDATED_AT, System.currentTimeMillis())
        )
    }

    private fun cleanTime(raw: String?): String? {
        if (raw == null) return null
        val timePart = raw.trim().split(" ")[0]
        return if (timePart.matches(Regex("""\d{1,2}:\d{2}"""))) timePart else null
    }

    companion object {
        private const val CACHE_PREFS = "mimolis_prayer_cache"
        private const val KEY_CACHE_DATE = "cache_date"
        private const val KEY_CACHE_CITY = "cache_city"
        private const val KEY_CACHE_LAT = "cache_lat"
        private const val KEY_CACHE_LON = "cache_lon"
        private const val KEY_IMSAK = "cache_imsak"
        private const val KEY_SUBUH = "cache_subuh"
        private const val KEY_DZUHUR = "cache_dzuhur"
        private const val KEY_ASHAR = "cache_ashar"
        private const val KEY_MAGHRIB = "cache_maghrib"
        private const val KEY_ISYA = "cache_isya"
        private const val KEY_UPDATED_AT = "cache_updated_at"

        @Volatile
        private var INSTANCE: PrayerRepository? = null

        fun getInstance(context: Context): PrayerRepository {
            return INSTANCE ?: synchronized(this) {
                val instance = PrayerRepository(context.applicationContext)
                INSTANCE = instance
                instance
            }
        }
    }
}
