# StreamSphere TV (Android TV, Google TV & Android Mobile)

Native **Android TV, Google TV, and Android phone/tablet** live television application powered by [`iptv-org/iptv`](https://github.com/iptv-org/iptv), created as the mobile & TV companion to the [StreamSphere IPTV](https://github.com/nasir473/iptv) web application.

It runs **completely standalone** on your TV or phone (syncing and enriching playlists directly on-device) and optionally integrates with a self-hosted **StreamSphere IPTV** backend server for pre-checked catalogs and `/api/proxy` stream fallback.

---

## Features

- **11,458+ Live Channels Worldwide**: Bundles an offline-ready catalog snapshot (`app/src/main/assets/catalog.json`) for instant cold start, plus live on-device sync from `iptv-org`.
- **Works on Both Android TV & Phones**:
  - **TV & Tablets (`>= 700dp`)**: Persistent left navigation sidebar (`TvSidebar`), D-pad focus glow/scale, and full remote shortcuts (`▲`/`▼` or `CH+`/`CH-` channel zapping, `◀` Channel Guide overlay, `OK` OSD controls).
  - **Phones (`< 700dp`)**: Compact bottom navigation bar (`PhoneBottomNav`), adaptive 2-column portrait grid, tap-to-toggle OSD controls, and **true immersive landscape fullscreen** (automatically hides the notification/status bar and navigation bar when rotated to landscape).
- **StreamSphere Light Theme + Crisp Broadcaster Logos**: Clean light-mode UI (`#F4F6FB` canvas, `#FFFFFF` cards, `#4F46E5` indigo accents) paired with dark-slate logo containers (`#253044` → `#161E2E`) so white and transparent channel PNGs remain sharp and legible.
- **16 Curated Collections & Multi-Facet Filtering**:
  - *Indian & Spotlight*: Indian Music, Bollywood, Hollywood, Hindi, Telugu, Tamil, Indian Regional, Indian News, Indian Entertainment.
  - *Global & Genres*: English, Movies & Series, Live Sports, Global News, Global Music, Kids & Family, Docs & Science.
  - Filter by Collection, Language, Country, Region, Category, `Active Only`, `HD+ (720p+)`, `Clean Only` (hide geo-blocked), and Sort (`Featured & India`, `Highest Quality`, `Name A–Z`).
- **Media3 ExoPlayer Engine**: Hardware-accelerated HLS (`.m3u8`), DASH (`.mpd`), and progressive/TS playback with permissive SSL for legacy broadcaster certs, per-channel `User-Agent`/`Referer`/`Origin` headers, automatic progressive & proxy error fallbacks, video quality track selector, and aspect ratio toggle (`Fit` / `Zoom` / `Stretch`).
- **On-Device Stream Health Check**: Probe up to 60 visible channels in parallel (`Check Live (Top 60)`) directly from the Browse screen.

---

## Upstream Data Sources

| Source | Purpose |
| :--- | :--- |
| `https://iptv-org.github.io/iptv/index.m3u` | Master M3U playlist (stream URLs, `tvg-id`, `tvg-logo`, `group-title`, `http-referrer`, `http-user-agent`) |
| `https://iptv-org.github.io/api/channels.json` | Channel country, categories, and broadcast network metadata |
| `https://iptv-org.github.io/api/feeds.json` | Per-feed ISO 639-3 language codes |
| `https://iptv-org.github.io/api/countries.json` | Country names and flag emojis |
| `https://iptv-org.github.io/api/languages.json` | Language display names |
| `https://iptv-org.github.io/api/categories.json` | Genre/category labels |
| `https://iptv-org.github.io/api/regions.json` | Regional groupings (South Asia, Europe, North America, etc.) |
| Optional: `<serverUrl>/api/catalog` & `/api/proxy` | Optional self-hosted [StreamSphere IPTV](https://github.com/nasir473/iptv) backend |

---

## Architecture Overview

```text
+------------------------------+         +-----------------------------------+
|     iptv-org GitHub Feeds    |         |    Optional StreamSphere Server   |
|  index.m3u + api/*.json      |         |  GET /api/catalog & /api/proxy    |
+--------------+---------------+         +-----------------+-----------------+
               | (Direct on-device sync)                   | (Optional server sync
               v                                           v  & proxy fallback)
+----------------------------------------------------------------------------+
|                   StreamSphere TV Android App (Kotlin)                     |
|                                                                            |
|  assets/catalog.json ──► CatalogRepository ◄──► filesDir/catalog.json.gz   |
|  (bundled snapshot)        │    ▲                                          |
|                            │    └── IptvOrgParser (M3U + metadata + 16 cols)|
|                            ▼                                               |
|                       MainViewModel (StateFlow, filtering, zapping, prefs) |
|                            │                                               |
|            ┌───────────────┴───────────────┐                               |
|            ▼                               ▼                               |
|  Responsive Jetpack Compose UI     Media3 ExoPlayer (PlayerScreen)         |
|  - TvSidebar (>=700dp) /           - OkHttpDataSource (custom UA/Referer)  |
|    PhoneBottomNav (<700dp)         - Permissive SSL + redirect handling    |
|  - Unified Touch + D-pad Controls  - Immersive landscape fullscreen        |
+----------------------------------------------------------------------------+
```

For full technical documentation—including package layout, data pipeline details, UI design decisions, and test coverage—see [PROJECT_CONTEXT.md](PROJECT_CONTEXT.md).

---

## Prerequisites & Building

### Option A: Docker Build (Recommended — No Local JDK or Android SDK Needed)
**Prerequisites**: Docker Engine (`docker`) and `bash`.

1. Build the APK (compiles inside `eclipse-temurin:17-jdk-jammy` + Android SDK 35 + Gradle 8.9):
   ```bash
   ./build-apk.sh
   ```
   Output APK: `dist/StreamSphereTV-debug.apk`  
   *(Subsequent runs reuse the `streamsphere_gradle_cache` Docker volume for fast incremental builds.)*

2. Run the automated unit & Robolectric Compose UI test suite inside Docker:
   ```bash
   docker run --rm -v "$PWD:/workspace" -v streamsphere_gradle_cache:/root/.gradle -w /workspace \
     streamsphere-android-builder:latest bash -c "gradle --no-daemon testDebugUnitTest"
   ```

### Option B: Android Studio / Local Gradle
**Prerequisites**:
- JDK 17
- Android Studio (Ladybug or newer) or Android SDK with **Platform 35** and **Build Tools 35.0.0**
- Gradle 8.9 (or open directly in Android Studio and let it sync)

Run locally:
```bash
gradle assembleDebug
gradle testDebugUnitTest
```

---

## Installing on Devices

### Google TV / Android TV (ADB over Wi-Fi)
1. Enable Developer Options on the TV (**Settings → System → About → Android TV OS build** × 7), then enable **USB / Network debugging**.
2. Connect and install:
   ```bash
   adb connect <TV_IP>:5555
   adb install -r dist/StreamSphereTV-debug.apk
   ```
   Alternatively, copy `dist/StreamSphereTV-debug.apk` to a USB drive and install via a TV file manager.

### Android Phones & Tablets
Transfer `dist/StreamSphereTV-debug.apk` to your phone and open it to install (allow **Install unknown apps** when prompted), or install via `adb install -r dist/StreamSphereTV-debug.apk`.

---

## Controls Cheat Sheet

### TV Remote (D-Pad)
| Button | Action |
| :--- | :--- |
| **D-Pad / Arrows** | Navigate sidebar, swimlanes, grids, and filters |
| **OK / Center** | Play channel / Show player OSD controls |
| **Up / CH+** | Next channel (during playback) |
| **Down / CH-** | Previous channel (during playback) |
| **Left** | Open Channel Guide overlay (during playback) |
| **Play / Pause** | Pause or resume stream |
| **Back** | Close overlay / Exit player |

### Phone Touchscreen
- **Tap** any channel card, collection pill, filter picker, or chip to open/play.
- **Tap anywhere on the video** to show or hide player controls.
- **Rotate to landscape** while playing for true edge-to-edge immersive fullscreen (notification bar and navigation bar auto-hide).
