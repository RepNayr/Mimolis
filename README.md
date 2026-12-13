# Mimolis — Everyday Useful Tools App

Mimolis adalah aplikasi Android native yang dikembangkan dengan Kotlin, Material 3, dan Media3 ExoPlayer. Aplikasi ini didesain dengan konsep minimalis, elegan, modern, dan clean dengan tema utama Warm Cream (`#F4F2ED`) dan aksen Graphite (`#191817`).

---

## Ringkasan Perubahan (Homepage Redesign & Prayer Schedule Adaptation)

Homepage Mimolis telah diperbarui dengan mengadaptasi struktur layout dan konsep komponen dari repository **Aquatic Reminez Tools**, tetapi disesuaikan secara 1:1 ke dalam identitas visual dan arsitektur native Mimolis.

### Fitur & Komponen Homepage
1. **Header Identitas Mimolis**:
   - Judul utama **MIMOLIS** di tengah (Font Proxime, dominan, warna Graphite).
   - Subtitle **BY REEP** tepat di bawah judul.
   - Tagline: `A simple app packed with useful tools for everyday needs.`.
2. **Video Hero Card**:
   - Menggunakan kembali `VideoHeroCardView` (ExoPlayer background video 16:9, kontrol audio, frosted glass chips waktu/baterai/cuaca, dan identitas user).
   - Corner radius diperbarui menjadi `12dp` dengan bingkai stroke beige.
3. **Widget Jadwal Salat (Prayer Schedule 1:1 Aquatic Adaptation)**:
   - Adaptasi layout 1:1 dari `view_prayer_schedule.xml` Aquatic.
   - Section header dengan ikon header, judul "JADWAL SHALAT", subtitle "ACCURATE TIMES · QIBLA & ADHAN", summary, dan tombol refresh.
   - Single card dengan grid 5 kolom (Imsak, Subuh, Dzuhur, Ashar, Maghrib).
   - Panel ongoing prayer & countdown timer ("HH:mm:ss"), direction label ("MENUJU SUBUH"), serta progress bar durasi salat.
   - Integrasi REST API Aladhan (`https://api.aladhan.com/v1/timings/`) melalui Retrofit 2 & Gson.
   - Dukungan deteksi lokasi otomatis (`ACCESS_COARSE_LOCATION`) & offline cache fallback.
4. **Floating Curved Navbar**:
   - Custom view `FloatingCurvedNavbarView` berwarna graphite solid (`#191817`) mengambang di bagian bawah layar.
   - Active indicator bola mengambang dengan animasi *hop* dan lekukan *semicircular notch*.
   - Tab label aktif disembunyikan, tab label tidak aktif terlihat dengan ikon outline.

---

## File yang Dibuat & Diubah

### File Dibuat (New Files)
- `app/src/main/java/com/mimolis/app/data/model/PrayerSchedule.kt`
- `app/src/main/java/com/mimolis/app/data/remote/prayer/AladhanApiService.kt`
- `app/src/main/java/com/mimolis/app/data/remote/prayer/AladhanModels.kt`
- `app/src/main/java/com/mimolis/app/data/repository/PrayerRepository.kt`
- `app/src/main/java/com/mimolis/app/core/settings/PrayerPreferences.kt`
- `app/src/main/java/com/mimolis/app/core/util/PrayerCalculator.kt`
- `app/src/main/java/com/mimolis/app/presentation/prayer/PrayerViewModel.kt`
- `app/src/main/java/com/mimolis/app/FloatingCurvedNavbarView.kt`
- `app/src/main/res/layout/view_prayer_schedule.xml`
- Vector Drawables: `ic_prayer_header.xml`, `ic_prayer_imsak.xml`, `ic_prayer_subuh.xml`, `ic_prayer_dzuhur.xml`, `ic_prayer_ashar.xml`, `ic_prayer_maghrib.xml`, `ic_prayer_isya.xml`, `ic_refresh.xml`, `ic_home_filled.xml`, `ic_home_outline.xml`, `ic_search_outline.xml`, `ic_history_outline.xml`, `ic_about_outline.xml`, `ic_settings_outline.xml`.
- Shape & Overlay Drawables: `bg_prayer_card_clip.xml`, `bg_prayer_icon_tile.xml`, `bg_prayer_progress.xml`, `bg_prayer_card_overlay.xml`.

### File Diubah (Modified Files)
- `gradle/libs.versions.toml`: Menambahkan versi & library Retrofit, Converter Gson, dan Gson.
- `app/build.gradle.kts`: Menambahkan dependency `libs.retrofit`, `libs.retrofit.converter.gson`, dan `libs.gson`.
- `app/src/main/res/values/colors.xml`: Menambahkan palet warna Warm Cream (`#F4F2ED`), Card Warm (`#EFECE6`), Border Beige (`#D8D2C6`), dan Graphite (`#191817`).
- `app/src/main/res/values/strings.xml`: Menambahkan string resource untuk tagline dan jadwal salat.
- `app/src/main/res/layout/view_video_hero_card.xml`: Mengubah corner radius menjadi `12dp` dan stroke border beige.
- `app/src/main/res/layout/activity_main.xml`: Memperbarui susunan homepage (Background `#F4F2ED`, Header MIMOLIS, BY REEP, Tagline, Video Card, Prayer Schedule, dan Floating Navbar).
- `app/src/main/java/com/mimolis/app/MainActivity.kt`: Mengintegrasikan `PrayerViewModel`, penanganan izin lokasi, update jadwal salat & countdown ticker, serta edge-to-edge light status bar.

---

## Dependency Baru
- `com.squareup.retrofit2:retrofit:2.11.0`
- `com.squareup.retrofit2:converter-gson:2.11.0`
- `com.google.code.gson:gson:2.11.0`

---

## Hasil Build & Verification
- **Gradle Build**: `./gradlew app:assembleDebug` — **SUCCESSFUL**
- **Unit Tests**: `./gradlew testDebugUnitTest` — **2 Passed, 0 Failed**
- **Lifecycle & Memory**: Video player dan timer handler dihentikan dengan aman pada `onPause`/`onDestroy`.

---

## Masalah / Keterbatasan & Pekerjaan yang Belum Dikerjakan
- **Calendar, Market, dan News**: Belum dikerjakan sesuai batasan scope pekerjaan tahap ini.
- **Halaman Navigasi Lain (Search, History, About, Settings)**: Belum memiliki Activity/Fragment tujuan (menampilkan notice Toast saat tab diklik sesuai instruksi agar tidak membuat navigasi palsu).
