# StreamSphere TV — Complete Project Context & Architecture

> **Purpose of this document**: Comprehensive technical reference for the **StreamSphere TV** Android application (`live_tv_app`) so anyone (or any AI assistant) inspecting or extending this repository has full context on every source file, upstream feed, data pipeline, UI architecture decision, playback mechanism, build setup, and test suite.

---

## 1. Project Overview & Origin

**StreamSphere TV** is a native Kotlin / Jetpack Compose Android application built as the TV and mobile companion to the [StreamSphere IPTV](https://github.com/nasir473/iptv) web app.

It targets **Android TV, Google TV, Android phones, and Android tablets** (`minSdk 23`, `targetSdk 35`, `compileSdk 35`) from a single unified APK (`com.streamsphere.tv`):
- **Completely standalone**: Bundles a pre-built 11,458-channel catalog (`app/src/main/assets/catalog.json`) and can refresh playlists directly on-device from `iptv-org` without requiring any external backend.
- **Optional backend integration**: Can optionally connect to a self-hosted **StreamSphere IPTV** Python/Docker server (`/api/catalog` for server-checked statuses and `/api/proxy` as an optional or error-fallback stream proxy).
- **Dual input & responsive UI**: Responds cleanly to both **touchscreen taps** and **TV remote D-pad** navigation (`DPAD_CENTER` / `ENTER` / `CHANNEL_UP` / `CHANNEL_DOWN`).

### Runtime Stack
- **Language**: Kotlin `2.0.21` (JVM target `17`)
- **Build System**: Android Gradle Plugin `8.7.2`, Gradle `8.9`, Android SDK `35` (`buildToolsVersion "35.0.0"`)
- **UI**: Jetpack Compose BOM `2024.10.01` (`material3`, `material-icons-extended`, `foundation`), Coil `2.7.0`
- **Media Playback**: AndroidX Media3 `1.4.1` (`media3-exoplayer`, `media3-exoplayer-hls`, `media3-exoplayer-dash`, `media3-datasource-okhttp`, `media3-ui`)
- **Networking & Serialization**: OkHttp `4.12.0`, `kotlinx-serialization-json` `1.7.3`
- **Testing**: JUnit `4.13.2`, Robolectric `4.13`, `androidx.compose.ui:ui-test-junit4`

---

## 2. File & Directory Inventory

| Path | Role & Responsibility |
| :--- | :--- |
| `app/src/main/AndroidManifest.xml` | Declares `INTERNET`, `ACCESS_NETWORK_STATE`, `usesCleartextTraffic="true"`, `networkSecurityConfig`, `touchscreen` (`required="false"`), `leanback` (`required="false"`), `tv_banner`, and both `LAUNCHER` + `LEANBACK_LAUNCHER` intent filters on `MainActivity` (no fixed orientation lock). |
| `app/src/main/assets/catalog.json` | Bundled snapshot of the enriched StreamSphere catalog (11,458 channels, 16 curated collections, pre-checked active/offline statuses, ~6.6 MB uncompressed / ~1.0 MB deflated inside the APK). |
| `app/src/main/java/com/streamsphere/tv/model/CatalogModels.kt` | `@Serializable` data models (`Catalog`, `CatalogMeta`, `Channel`, `CollectionDef`, `FacetItem`, `CountryFacet`, `AppSettings`), enums (`DataSourceMode`, `SortOrder`, `NavTab`), `FilterState`, and lazy lowercase `searchBlob` indexing. |
| `app/src/main/java/com/streamsphere/tv/data/IptvOrgParser.kt` | Kotlin port of `build_catalog.py`: downloads/parses `index.m3u` and `iptv-org/api/*.json`, runs quote-aware `#EXTINF` parsing, extracts `#EXTVLCOPT` headers, enriches language/country/region/category metadata, and computes the 16 curated collections. |
| `app/src/main/java/com/streamsphere/tv/data/CatalogRepository.kt` | Loads `filesDir/catalog.json.gz` (or falls back to `assets/catalog.json` via `Json.decodeFromStream`), persists synced catalogs as gzipped JSON, syncs from `iptv-org` or a StreamSphere server, and performs parallel 16-concurrency stream health probing (`probeChannels`). |
| `app/src/main/java/com/streamsphere/tv/data/PreferencesStore.kt` | `SharedPreferences` (`streamsphere_tv_prefs`) wrapper storing Favorites (`favorites_v1`), Recently Watched up to 40 IDs (`recent_v1`), and `AppSettings` (`settings_v1`). |
| `app/src/main/java/com/streamsphere/tv/player/PlayerNetwork.kt` | Builds a permissive-SSL `OkHttpClient` (for legacy broadcaster certs + HTTP/HTTPS redirects), per-channel `OkHttpDataSource.Factory` (`User-Agent`, `Referer`, `Origin`), `/api/proxy` URL builder, and Media3 `MediaItem` MIME resolution (`hls`, `dash`, extensionless HLS vs raw binary). |
| `app/src/main/java/com/streamsphere/tv/MainViewModel.kt` | Central `AndroidViewModel` exposing `StateFlow<MainUiState>`. Runs filtering/sorting (`featured`, `hd`, `az`) and home swimlane generation on `Dispatchers.Default`, manages `PlayerContext` playlist zapping, favorites, recents, sync, and live probing. |
| `app/src/main/java/com/streamsphere/tv/MainActivity.kt` | Single-activity Compose host calling `enableEdgeToEdge` (light system bars), `safeDrawingPadding()`, and `BoxWithConstraints` to switch between `PhoneBottomNav` (`< 700dp`) and `TvSidebar` (`>= 700dp`), plus fullscreen `PlayerScreen` overlay and toast banner. |
| `app/src/main/java/com/streamsphere/tv/ui/theme/Theme.kt` | StreamSphere light-first palette (`TvColors` + `lightColorScheme`) plus preserved dark-slate logo stage colors (`#253044` → `#161E2E`) and cinema-dark player overlay tokens (`PlayerSurface`, `PlayerCard`, `PlayerText`). |
| `app/src/main/java/com/streamsphere/tv/ui/components/TvTouchComponents.kt` | Unified `AppCard`, `AppButton`, `AppFilterChip`, and `AppListItem` built on Compose `focusable` + `clickable` so every control works seamlessly with both touchscreen taps and TV D-pad keys. |
| `app/src/main/java/com/streamsphere/tv/ui/components/ChannelCard.kt` | Channel card with dark-slate logo box (keeping white/transparent PNG logos visible in Light Mode), Coil `SubcomposeAsyncImage` + deterministic monogram fallback, `LIVE`/`OFF` pill, resolution badge, and favorite indicator. |
| `app/src/main/java/com/streamsphere/tv/ui/components/FilterPickerDialog.kt` | Searchable modal picker dialog (`usePlatformDefaultWidth = false`, `92%` width up to `500dp`) for Collection, Language, Country, Region, Category, and Sort. |
| `app/src/main/java/com/streamsphere/tv/ui/screens/HomeScreen.kt` | Hero header, quick collection pill strip, and horizontal swimlanes (*Recently Watched*, *Favorite Channels*, and all 16 curated collections) with `"See All"` cards. |
| `app/src/main/java/com/streamsphere/tv/ui/screens/BrowseScreen.kt` | Adaptive channel grid (`156dp` min on phones, `210dp` on wide/TV) with filter bar, picker dialogs, toggle chips (`Active Only`, `HD+`, `Clean Only`), `Check Live (Top 60)`, and `Reset Filters`. |
| `app/src/main/java/com/streamsphere/tv/ui/screens/SearchScreen.kt` | Live multi-term search bar + 13 one-tap preset chips + adaptive results grid. |
| `app/src/main/java/com/streamsphere/tv/ui/screens/SettingsScreen.kt` | Standalone `iptv-org` sync button, optional StreamSphere Server URL + sync + proxy fallback toggles, default filter toggles, and maintenance actions (`Restore Bundled Catalog`, `Clear Watch History`). |
| `app/src/main/java/com/streamsphere/tv/ui/screens/PlayerScreen.kt` | Fullscreen Media3 `ExoPlayer` UI with `WindowInsetsControllerCompat` immersive landscape fullscreen, tap-to-toggle OSD, D-pad channel zapping, Channel Guide drawer, video track quality picker, aspect ratio switcher, and automatic progressive/proxy fallbacks. |
| `app/src/main/res/drawable/` | Adaptive launcher icon (`ic_launcher.xml`) and 320×180 Android TV launcher banner (`tv_banner.xml`). |
| `app/src/main/res/xml/network_security_config.xml` | Permits cleartext (`http://`) IPTV streams and trusts system + user certificates. |
| `app/src/test/java/com/streamsphere/tv/` | Unit & Robolectric Compose UI test suite (`CatalogAssetTest`, `IptvOrgParserTest`, `PlayerNetworkTest`, `TouchAndDpadUiTest`). |
| `docker/Dockerfile.android-builder` | Self-contained build image (`eclipse-temurin:17-jdk-jammy`, Gradle `8.9`, Android SDK `35`, Build Tools `35.0.0`). |
| `build-apk.sh` | Builds the Docker builder image, runs `gradle --no-daemon assembleDebug` using cached volume `streamsphere_gradle_cache`, and copies output to `dist/StreamSphereTV-debug.apk`. |

---

## 3. High-Level Architecture & Data Flows

### 3.1 Catalog Loading & Sync Flow

```text
App Launch
   │
   ▼
CatalogRepository.loadCatalog() [Dispatchers.IO]
   ├──► If filesDir/catalog.json.gz exists & non-empty ──► GZIPInputStream + Json.decodeFromStream
   └──► Else (cold start) ──► assets/catalog.json ──► Json.decodeFromStream
                                       │
                                       ▼
                     MainViewModel.applyLoadedCatalog() [Dispatchers.Default]
                        ├──► Build channelsById map
                        ├──► Compute filteredChannels (tab + FilterState + SortOrder)
                        └──► Compute homeRows (Recents + Favorites + 16 collections)

Manual Sync Options (SettingsScreen / HomeScreen):
   1) Direct iptv-org Sync:
      Downloads 7 sources from iptv-org.github.io ──► IptvOrgParser.buildCatalog()
      (preserves prior active/offline status by URL) ──► saves filesDir/catalog.json.gz
   2) Optional StreamSphere Server Sync:
      GET <serverUrl>/api/catalog ──► parses Catalog JSON ──► saves filesDir/catalog.json.gz
   3) Restore Bundled Catalog:
      Deletes filesDir/catalog.json.gz ──► reloads assets/catalog.json
```

### 3.2 Playback & Error Fallback Flow (`PlayerScreen.kt` + `PlayerNetwork.kt`)

```text
User selects channel (from Home row, Browse grid, Favorites, Recents, or Search)
   │
   ▼
MainViewModel.playChannel(channel, activePlaylist)
   ├──► Prepends channel.id to recentIds (max 40, persisted in SharedPreferences)
   └──► Sets PlayerContext(channel, playlist, currentIndex) for ▲/▼ zapping
   │
   ▼
PlayerScreen LaunchedEffect(channel.id, usingProxy, forceProgressive, retryNonce)
   │
   ├──► Non-HTTP(S) URL (rtmp/srt) ──► Shows clear unsupported-protocol error card
   │
   └──► HTTP/HTTPS URL:
         1. Build OkHttpDataSource.Factory (permissive SSL, User-Agent, Referer, Origin)
         2. Build MediaItem (forceProgressive? -> sniff; dash -> MPD; hls/extensionless -> M3U8)
         3. exoPlayer.setMediaSource(...) + prepare()
                │
                ▼ (onPlayerError)
         Fallback 1: If streamType == "stream" & not triedProgressiveFallback
                     ──► Retry once with forceProgressive = true (handles raw MPEG-TS/MP4)
         Fallback 2: If serverUrl configured & useProxyOnError & not triedAutoProxyFallback
                     ──► Retry via <serverUrl>/api/proxy?url=...&ref=...&ua=...
         Otherwise   ──► Show Error Overlay (Retry / Try Proxy / Next Channel / Exit)
```

---

## 4. Data Pipeline & Collection Engine (`IptvOrgParser.kt`)

`IptvOrgParser.kt` mirrors `iptv/build_catalog.py` so playlists synced directly on the TV match the StreamSphere web app:
- **Quote-aware `#EXTINF` parsing (`parseExtinf`)**: Scans character-by-character tracking `inQuotes` before splitting attributes from the channel title, preventing commas inside `http-user-agent="(KHTML, like Gecko)"` from corrupting channel names.
- **Per-channel VLC headers**: Extracts `#EXTVLCOPT:http-referrer=` and `#EXTVLCOPT:http-user-agent=` lines following `#EXTINF`.
- **Metadata joins**: Splits `tvg-id` on `@` into `(channelId, feedId)`:
  - `channelId` joins `channels.json` → `country`, `categories`, `network`.
  - `(channelId, feedId)` joins `feeds.json` → ISO 639-3 `languages` (mapped via `languages.json` and `LANG_ALIASES`, e.g., `Panjabi → Punjabi`, `Oriya (macrolanguage) → Odia`).
  - `country` joins `countries.json` (name + flag) and `regions.json` (`PRIMARY_REGIONS`: South Asia, East Asia, Southeast Asia, Middle East & North Africa, Europe, North America, Latin America & Caribbean, Africa, Oceania).
- **Display cleanup**: Strips `[Geo-blocked]` and `[Not 24/7]` tags into boolean flags and extracts resolution (`1080p`, `720p`, etc.) and numeric `resNum`.
- **16 Curated Collections (`computeCollections`)**:
  - `indian-music`, `bollywood`, `hollywood`, `hindi`, `telugu`, `tamil`, `indian-regional`, `indian-news`, `indian-entertainment`, `english`, `movies-series`, `sports`, `global-news`, `global-music`, `kids`, `documentary`.

---

## 5. Key UI & Engineering Decisions

### 5.1 Why `androidx.tv:tv-material` Was Replaced (`TvTouchComponents.kt`)
During device testing on Android 16, inspecting `androidx.tv.material3.SurfaceKt.tvClickable` bytecode revealed that `tv-material:1.0.0` interactive components (`Card`, `Button`, `FilterChip`, `ListItem`) delegate exclusively to `handleDPadEnter` and do not handle touchscreen pointer taps.
- **Solution**: Removed `androidx.tv:tv-material` and implemented `AppCard`, `AppButton`, `AppFilterChip`, and `AppListItem` using Compose Foundation `focusable` + `clickable`. This single code path responds to **both touchscreen taps** (with Material 3 ripple) and **TV D-pad keys** (`DPAD_CENTER` / `ENTER`, with focus border + scale animation).

### 5.2 Light Theme + Dark-Slate Logo Boxes (`Theme.kt`, `ChannelCard.kt`)
- The browsing UI uses StreamSphere's light theme (`#F4F6FB` background, `#FFFFFF` cards, `#E2E8F0` borders, `#0F172A` text, `#4F46E5` indigo accent).
- Channel logo containers (`ChannelCard` logo stage and `ChannelOsdLogo`) retain a dark-slate gradient (`#253044` → `#161E2E`) so white and transparent broadcaster logos remain crisp in Light Mode.
- `PlayerScreen` and its overlays (`ChannelGuideOverlay`, `Stream Quality` dialog, Error dialog) use cinema-dark surfaces (`PlayerSurface`, `PlayerCard`) so video playback isn't surrounded by bright chrome.

### 5.3 True Immersive Landscape Fullscreen (`PlayerScreen.kt`)
- `AndroidManifest.xml` leaves `screenOrientation` unspecified so phones browse naturally in portrait and rotate freely to landscape, while Android TVs run landscape by default.
- In `PlayerScreen.kt`, a `DisposableEffect(view, isLandscape)` watches `LocalConfiguration.current.orientation`:
  - **Landscape**: Sets `LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES`, configures `BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE`, and hides `WindowInsetsCompat.Type.systemBars()` so the notification/status tray and navigation bar disappear completely.
  - **Portrait / Exit**: Restores `systemBars()` and resets status bar appearance back to light mode (`isAppearanceLightStatusBars = true`).
- `PlayerView` sets `isClickable = false`, `isFocusable = false`, and `setOnTouchListener { _, _ -> false }` so screen taps always bubble up to Compose `detectTapGestures` to toggle the OSD.

### 5.4 Responsive Breakpoint (`MainActivity.kt`)
- `< 700.dp` width (portrait phones): Renders `PhoneBottomNav` + `safeDrawingPadding()`.
- `>= 700.dp` width (Android TV, Google TV, tablets, landscape): Renders the persistent `204.dp` left `TvSidebar`.

---

## 6. Automated Test Suite

Located in `app/src/test/java/com/streamsphere/tv/`:

| Test File | Coverage |
| :--- | :--- |
| `CatalogAssetTest.kt` | Decodes the real bundled `app/src/main/assets/catalog.json` and verifies all 11,458 channels, 16 collections, and active/country metadata parse cleanly. |
| `IptvOrgParserTest.kt` | Tests quote-aware `#EXTINF` parsing (commas inside `http-user-agent`), `#EXTVLCOPT` extraction, metadata joins, resolution/geo-blocked flags, and collection tagging. |
| `PlayerNetworkTest.kt` | Robolectric test verifying direct vs `/api/proxy` URL encoding (`url`, `ref`, `ua`) and `MediaItem` MIME mapping (`hls`, `dash`, extensionless streams, `.ts` progressive). |
| `TouchAndDpadUiTest.kt` | Robolectric Compose UI tests verifying touch `performClick()` on `HomeScreen` buttons, collection pills, `BrowseScreen` filter pickers (`FilterPickerDialog`), `ToggleChip`, and `ChannelCard`, plus TV D-pad `Key.Enter` input on `AppButton`. |

Run all tests in Docker:
```bash
docker run --rm -v "$PWD:/workspace" -v streamsphere_gradle_cache:/root/.gradle -w /workspace \
  streamsphere-android-builder:latest bash -c "gradle --no-daemon testDebugUnitTest"
```

---

## 7. Maintenance Workflows

### Refresh the Bundled Catalog from `StreamSphere IPTV`
If you regenerate and health-check `catalog.json` in the sibling `iptv` repository:
```bash
cp ../iptv/data/catalog.json app/src/main/assets/catalog.json
./build-apk.sh
```
*(Note: Keep the asset named `catalog.json`, not `catalog.json.gz`, because `aapt2` automatically strips `.gz` extensions during APK packaging and deflates `catalog.json` inside the APK archive.)*

### Clean Build & Test Together
```bash
docker run --rm -v "$PWD:/workspace" -v streamsphere_gradle_cache:/root/.gradle -w /workspace \
  streamsphere-android-builder:latest bash -c "gradle --no-daemon testDebugUnitTest assembleDebug"
cp app/build/outputs/apk/debug/app-debug.apk dist/StreamSphereTV-debug.apk
```
