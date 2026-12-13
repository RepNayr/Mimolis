# Mimolis — Everyday Useful Tools App

Mimolis is a native Android application developed using Kotlin, Material 3, and Media3 ExoPlayer. It features a clean, modern, elegant, minimalist, and restrained futuristic UI design adhering to a Warm Cream (`#F4F2ED`) background and Graphite (`#191817`) accent palette.

---

## Refinement Summary & Targeted Fixes

### 1. Prayer Schedule Card Height Fix
- Removed redundant `match_parent` overlay child View and `FrameLayout` wrapper in `view_prayer_schedule.xml`.
- Applied background overlay directly to the content `LinearLayout` and added bottom constraint to ensure the card's measured height wraps tightly around actual content without excessive empty space.

### 2. Floating Curved Navbar Repair
- **Notch Geometry**: Upgraded to 72dp width (`notchRadius = 36dp`) with 16dp depth, drawn as a continuous closed silhouette `Path` using smooth cubic Bezier curves in `onDraw`.
- **Label Visibility Rules**:
  - **Active Tab**: Active icon inside floating ball, **Active label VISIBLE** (`View.VISIBLE`).
  - **Inactive Tab**: Outline icon VISIBLE, **Inactive label HIDDEN** (`View.GONE`).
- **Animation**: Smooth parabolic hop animation with `AnticipateOvershootInterpolator` and in-flight animator cancellation.

### 3. Video Hero Card Clarity Fix
- Removed incorrect `RenderEffect` blur effects applied directly to chip containers in `VideoHeroCardView.kt`, restoring 100% sharp readability for time, battery percentage, temperature, and location text & icons.
- Restricted `Proxime` font strictly to the **MIMOLIS** badge and header title.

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
- `app/src/main/res/layout/view_video_hero_card.xml` & `VideoHeroCardView.kt` (Removed blur RenderEffect, sharp text)
- `app/src/main/res/layout/view_prayer_schedule.xml` (Fixed height wrap_content)
- `app/src/main/java/com/mimolis/app/FloatingCurvedNavbarView.kt` (Continuous notch path, corrected active/inactive label rules)
- `app/src/main/res/layout/activity_main.xml` (ClipChildren="false", scroll padding)
- `app/src/main/java/com/mimolis/app/MainActivity.kt` (Edge-to-edge light status bar, ViewModel binding, location & countdown ticker)

---

## Build & Test Results
- **Gradle Debug Build**: `./gradlew app:assembleDebug` — **BUILD SUCCESSFUL**
- **Unit Tests**: `./gradlew testDebugUnitTest` — **2 Passed, 0 Failed**
