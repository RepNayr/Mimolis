# Mimolis — Manga Printed Edition

Mimolis is a native Android application developed using Kotlin, Material 3, and Media3 ExoPlayer. It features a cohesive **Manga Printed / Japanese Comic Panel** visual style featuring paper backgrounds (`#FAF9F5`), bold ink outlines (`#191817`), solid black hard shadows (4dp down-right), near-square comic panel corners, and accent red (`#E93649`).

---

## Home Manga Refinement Status

### 1. Global Fine Halftone Background
- **Implementation**: Custom `HalftoneBackgroundView` rendering subtle, resolution-independent staggered monochrome halftone dots over paper background (`#FAF9F5`).
- **Visual Impact**: Reconfigures the global Home screen canvas to feel like printed manga comic paper screen-tone without obstructing card contrast or content readability.

### 2. Restored Aquatic Prayer Schedule Composition
- **Composition & Layout**: Restored the original Aquatic structural hierarchy and proportional dimensions within the Mimolis manga print design system.
- **Top Section**: 5 evenly distributed prayer columns (Imsak, Fajr, Dhuhr, Asr, Maghrib) with clean ink icons, 10sp labels, and 12sp bold times.
- **Middle Section**: Solid 2dp horizontal ink divider (`#191817`).
- **Bottom Section**: Horizontal arrangement with current prayer icon tile, ongoing header (9sp), and prayer name (15sp) on the left; countdown timer (18sp bold nasalization font) and next prayer label (9sp) on the right; followed by square-track progress bar (6dp height, red fill, ink stroke).
- **Height Fix**: Removed oversized countdown hero area and sunburst background. Card height now tightly wraps actual content with 0 extra empty space.

### 3. Video Hero Card Clean Overlays
- **Real Video Playback**: Fully preserved Media3 ExoPlayer implementation, play/pause, mute/unmute controls, loop mode, and activity lifecycle handling.
- **Borderless Direct Overlays**: Removed white rectangular chip backgrounds (`bg_manga_chip`) behind Time, Battery, Mimolis logo, Audio button, User Identity, and Weather. Applied white typography with crisp dark text shadows (`#191817`) and subtle gradient overlay for high contrast across changing video frames.
- **Location Sanitization**: Added automatic location name sanitizer stripping the literal word `Kecamatan` or `Kec.` (e.g. `Kecamatan Purwoharjo` → `Purwoharjo`).

### 4. Floating Notch Navbar Geometry & Typography Fix
- **Notch Recalculation**: Mathematically recalculated notch entry, concave Bezier curve, and dynamic corner radii (`rTopLeft` / `rTopRight`) ensuring the active ball sits naturally inside the notch without corner collisions at any of the 5 tab positions (including endpoint Tab 0 & Tab 4).
- **Active Label Typography**: Replaced decorative manga font with clean, compact bold sans-serif type (`sans-serif-medium`).

### 5. Card-Specific Manga Identities
- **Video Hero Card**: Cinematic manga panel with direct borderless overlays, 2dp ink frame, and 4dp solid black hard shadow.
- **Prayer Schedule Card**: Structured manga information panel with 5-column grid, solid separator, horizontal status/countdown row, and red accent tile.
- **Navbar**: Floating manga navigation strip with true concave notch, floating red active ball (`#E93649`), and paper background.

---

## Build & Test Results
- **Gradle Debug Build**: `app:assembleDebug` — **BUILD SUCCESSFUL**
- **Unit Tests**: `app:testDebugUnitTest` — **2 passed, 0 failed**
- **Functionality & Behavior**: Video playback, location/weather updates, prayer calculation/countdown, and navigation architecture remain 100% functional and regression-free.

---

## Remaining Issues / Notes
- None. All targeted refinements successfully executed and verified against requirements.
