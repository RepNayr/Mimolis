# Mimolis — Everyday Useful Tools App

Mimolis is a native Android application developed using Kotlin, Material 3, and Media3 ExoPlayer. It features a clean, modern, elegant, minimalist, and restrained futuristic UI design adhering to a Warm Cream (`#F4F2ED`) background and Graphite (`#191817`) accent palette.

---

## Refinement Summary & Feature Highlights

### 1. Typography System Correction
- **Proxime Font Restriction**: Restricted strictly to the **MIMOLIS** title and **BY REEP** subtitle.
- **UI Elements Typography**: Updated all section headings, prayer labels, prayer times, status indicators, and navbar labels to Android system sans-serif families (`sans-serif-medium` / `sans-serif` bold / `@font/nasalization_rg`).

### 2. 100% English UI Text Conversion
- Converted all application UI text to English across XML layout files, `strings.xml`, `PrayerCalculator.kt`, `PrayerRepository.kt`, `PrayerViewModel.kt`, and `MainActivity.kt`.
- Examples: `PRAYER SCHEDULE`, `ACCURATE TIMES · QIBLA & ADHAN`, `CURRENTLY ONGOING`, `UP NEXT: %1$s`, `Imsak`, `Fajr`, `Dhuhr`, `Asr`, `Maghrib`, `Isha`.

### 3. Prayer Schedule Component (Aquatic 1:1 Structural Adaptation)
- **5 Visible Prayer Columns**: Imsak, Fajr, Dhuhr, Asr, Maghrib (Isha preserved in backend data and countdown calculations).
- **Exact Reference Dimensions**:
  - Section Title: 12.5sp (`sans-serif` bold)
  - Subtitle: 10.5sp (`sans-serif-medium`)
  - Summary: 11sp (`sans-serif`)
  - Prayer Labels: 10sp (`sans-serif-medium`)
  - Prayer Times: 12sp (`sans-serif` bold)
  - Current Status Label: 9sp (`sans-serif-medium`)
  - Current Prayer Name: 15sp (`sans-serif` bold)
  - Countdown: 18sp (`@font/nasalization_rg`)
  - Next Prayer Label: 9sp (`sans-serif-medium`)
  - Offline Status: 9sp (`sans-serif`)
- **API & Caching**: Integrates Aladhan REST API with Retrofit 2 & Gson, automatic GPS/network location detection, and local offline cache fallback.

### 4. Floating Curved Navbar Repair
- **Notch Path Geometry**: Replaced open arc operations with a smooth cubic Bezier concave notch path (`moveTo` -> `cubicTo` -> `cubicTo` -> `close`).
- **Floating Hop Ball**: Medium-sized graphite ball floating directly above the concave notch, animated with a smooth parabolic arc.
- **Label Typography**: Uses `sans-serif-medium` font for all 5 navbar labels (Home, Search, History, About, Settings).

---

## File Audit & Modifications

### New Files Created
- `app/src/main/java/com/mimolis/app/data/model/PrayerSchedule.kt`
- `app/src/main/java/com/mimolis/app/data/remote/prayer/AladhanApiService.kt`
- `app/src/main/java/com/mimolis/app/data/remote/prayer/AladhanModels.kt`
- `app/src/main/java/com/mimolis/app/data/repository/PrayerRepository.kt`
- `app/src/main/java/com/mimolis/app/core/settings/PrayerPreferences.kt`
- `app/src/main/java/com/mimolis/app/core/util/PrayerCalculator.kt`
- `app/src/main/java/com/mimolis/app/presentation/prayer/PrayerViewModel.kt`
- `app/src/main/java/com/mimolis/app/FloatingCurvedNavbarView.kt`
- `app/src/main/res/layout/view_prayer_schedule.xml`
- Vector & Shape Drawables: `ic_prayer_header.xml`, `ic_prayer_imsak.xml`, `ic_prayer_subuh.xml`, `ic_prayer_dzuhur.xml`, `ic_prayer_ashar.xml`, `ic_prayer_maghrib.xml`, `ic_prayer_isya.xml`, `ic_refresh.xml`, `ic_home_filled.xml`, `ic_home_outline.xml`, `ic_search_outline.xml`, `ic_history_outline.xml`, `ic_about_outline.xml`, `ic_settings_outline.xml`, `bg_prayer_card_clip.xml`, `bg_prayer_icon_tile.xml`, `bg_prayer_progress.xml`, `bg_prayer_card_overlay.xml`.

### Modified Files
- `gradle/libs.versions.toml` & `app/build.gradle.kts` (Retrofit & Gson dependencies)
- `app/src/main/res/values/colors.xml` (Warm cream `#F4F2ED` & graphite `#191817` palette)
- `app/src/main/res/values/strings.xml` (100% English UI text)
- `app/src/main/res/layout/view_video_hero_card.xml` (12dp corner radius, beige stroke)
- `app/src/main/res/layout/activity_main.xml` (Homepage layout structure & scroll padding)
- `app/src/main/java/com/mimolis/app/MainActivity.kt` (Edge-to-edge light status bar, ViewModel binding, location & countdown ticker)

---

## Dependencies
- `com.squareup.retrofit2:retrofit:2.11.0`
- `com.squareup.retrofit2:converter-gson:2.11.0`
- `com.google.code.gson:gson:2.11.0`

---

## Build & Test Results
- **Gradle Debug Build**: `./gradlew app:assembleDebug` — **BUILD SUCCESSFUL**
- **Unit Tests**: `./gradlew testDebugUnitTest` — **2 Passed, 0 Failed**
- **Lifecycle & Memory**: Video player and timer handler safely released on `onPause`/`onDestroy`.

---

## Limitations & Unfinished Work
- **Calendar, Market, News**: Deferred for future development as specified in task scope.
- **Unfinished Navigation Destinations**: Non-Home tabs display Toast coming-soon feedback without navigating to fake screens.
