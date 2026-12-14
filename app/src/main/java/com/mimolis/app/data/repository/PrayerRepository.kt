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
                    val imsak = cleanTime(timings.imsak)
                    val subuh = cleanTime(timings.fajr)
                    val dzuhur = cleanTime(timings.dhuhr)
                    val ashar = cleanTime(timings.asr)
                    val maghrib = cleanTime(timings.maghrib)
                    val isya = cleanTime(timings.isha)

                    if (imsak != null && subuh != null && dzuhur != null && ashar != null && maghrib != null && isya != null) {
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
            }
        } catch (e: Exception) {
            // Network or parsing error, proceed to fallback cache
        }

        // 2. Fallback to cached schedule matching dateKey
        val cached = getCachedSchedule(dateKey, safeCity)
        if (cached != null) {
            return@withContext Result.success(cached.copy(isCached = true))
        }

        return@withContext Result.failure(Exception("Unable to fetch prayer schedule (Offline or invalid data)"))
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
        if (cachedDate != dateKey) return null // Reject cache from a different date

        val imsak = prefs.getString(KEY_IMSAK, null) ?: return null
        val subuh = prefs.getString(KEY_SUBUH, null) ?: return null
        val dzuhur = prefs.getString(KEY_DZUHUR, null) ?: return null
        val ashar = prefs.getString(KEY_ASHAR, null) ?: return null
        val maghrib = prefs.getString(KEY_MAGHRIB, null) ?: return null
        val isya = prefs.getString(KEY_ISYA, null) ?: return null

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
