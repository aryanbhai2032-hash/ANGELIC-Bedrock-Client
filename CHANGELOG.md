# Changelog

## [v.1.1.1] - 2026-12-28

### Changed
- Public launcher release (`v.1.1.1`) consolidating all Minecraft: Bedrock Edition / Pocket Edition (`1.26.71.1`) launch fixes, `PlayGamesInitializer`, `libgxcore.so` `JNI_ERR`/`__emutls_get_address` fixes, JNI pending-exception guards, landscape UI, Flarial-style in-world HUD editor, and `Downloads/ANGELIC_Logs/` crash logging.
- Rewrote `README.md`, `docs/COMPATIBILITY.md`, `CONTRIBUTING.md`, and GitHub repository metadata/topics for full launcher documentation and discoverability.
- Updated `getGitTag()` in `app/build.gradle` to strip an optional dot after `v` so tag `v.1.1.1` builds cleanly with `versionName "1.1.1"`.

## [0.1.3] - 2026-12-28

### Fixed
- **Google Play Games SDK Initialization Crash (`PlayGamesSdk has not been initialized`):** Added idempotent, `Throwable`-guarded `PlayGamesInitializer` called from `LauncherApplication.onCreate()` and `MinecraftActivity.onCreate()` before `super.onCreate(savedInstanceState)` so `libminecraftpe.so`'s `PlayGames.getAchievementsClient(activity)` JNI calls no longer throw `IllegalStateException` (keeping `PlayGamesInitProvider` suppressed so startup failures are logged cleanly via `AngelicCrashLogger`).
- **JNI Pending-Exception Guards:** Guarded `SetClipboardTextImpl` in `preloader/JavaRuntime.cpp` and `NetworkObserver.Initialize`/`Cleanup` in `libHttpClient/PlatformComponents_Android.cpp` (applied reproducibly in CI via `scripts/apply_submodule_jni_guards.py`).
- **Minecraft 1.26.71.1 `libgxcore.so` `JNI_ERR` Fix (`applicationId`):** Disassembly of prebuilt `libgxcore.so` (`JNI_OnLoad` at `0x29b050` → `0x1a7654` → `0x1aa83c`) proved it checks `/proc/self/cmdline` and `ActivityThread.currentApplication().getPackageName()` length (`0x13` = 19) and `FNV1a-64 == 0xe3478b51a51fa9a3` (`"org.levimc.launcher"`). Restored `applicationId "org.levimc.launcher"` while keeping all visible branding (`app_name`, launcher icon, splash, UI) as `ANGELIC`.
- **Minecraft 1.26.71.1 `libgxcore.so` TLS Fix (`__emutls_get_address`):** Extracted and exported NDK compiler-rt's real `emutls.c.o` (`__emutls_get_address`) from `libdiscord_partner_sdk.so`, fixing `dlopen failed: cannot locate symbol "__emutls_get_address" referenced by libgxcore.so`.

## [0.1.2] - 2026-12-28

### Fixed
- **Minecraft 1.26.71.1 Launch Fix (`libgxcore.so`):** Built clean, 16 KB-aligned Apache-2.0 `libdiscord_partner_sdk.so` ABI stub (`app/src/main/cpp/discord_stub/`) when `discord_partner_sdk.aar` is absent, resolving `Failed to prepare libc++_shared.so: Failed to load native image preparation`.
- **Error Diagnostics:** Surfaced real `dlopen` / `Throwable` errors in `NativeBridgeHelper` and `NativeImageGuard` with `AngelicCrashLogger` recording.
- **Landscape Lock:** Locked `AngelicSplashActivity`, `AngelicMainActivity`, and `AngelicEmergencyCrashActivity` to `sensorLandscape`.
- **Removed LeviLauncher UI, EULA & Updater Redirects:** Redirected `MainActivity`, `SplashActivity`, `BaseActivity` launch tab, `CrashActivity`, `IntentHandler`, `InstanceShortcutManager`, `MinecraftProcessRestarter`, and `AngelicEmergencyCrashActivity` straight to `AngelicMainActivity`; removed LeviLauncher License Agreement dialog and `LiteLDev/LeviLauncher-Android` auto-updater; replaced `Classic UI` button with `Mods`; swapped leaf icons in layouts/overlays/notifications for `angelic_emblem`; rebranded user-facing strings, `news.json`, backup folders, and User-Agents to `ANGELIC`.
- **Updater Asset Fix:** Fixed `GithubReleaseUpdater` to skip `-unsigned` APKs and prefer `ANGELIC_V1.apk`.

### Changed
- **Flarial-Style In-World HUD Editor:** Replaced the launcher preview canvas with a live interactive in-world editor inside `AngelicInGameOverlays` (`EDIT HUD` pill or Mod Menu → HUD Editor) featuring touch drag-and-drop over the Minecraft world, alignment grid, scale/opacity/color/visibility toolbar, Reset, and Done (saved directly to Rust core). Kept Heavenly Dark Glass UI theme intact.

## [0.1.1] - 2026-12-28

### Fixed
- Aligned `activity-ktx` (`1.12.2` → `1.10.1`) and `lifecycle` (`2.10.0` → `2.9.0`) with `composeBom` (`2025.05.00`) to prevent Compose UI/foundation runtime version skew crashes on launch.
- Switched Rust release profile panic strategy from `abort` to `unwind` and wrapped all 5 JNI entrypoints in `std::panic::catch_unwind` to prevent native `SIGABRT` crashes.
- Guarded `AngelicBridge` against all `Throwable` errors during native loading and JNI calls.
- Replaced raw `enableEdgeToEdge()` calls in `AngelicSplashActivity` and `AngelicMainActivity` with guarded `WindowCompat.setDecorFitsSystemWindows(window, false)`.
- Removed unused `FirebaseInitProvider` and `PlayGamesInitProvider` auto-init providers from the merged manifest so they do not run before `LauncherApplication.onCreate()`.
- Moved `PreloaderSignatureRulesManager.refreshOnLauncherStart()` onto a background daemon thread guarded against failures.

### Added
- `AngelicCrashLogger`: early startup exception & breadcrumb logger installed in `LauncherApplication.attachBaseContext()` that automatically saves crash reports (`ANGELIC_crash_<timestamp>.txt`, `ANGELIC_latest_crash.txt`) and startup traces to `Downloads/ANGELIC_Logs/` (no runtime storage permission prompt on Android 10+), `Android/media/<pkg>/ANGELIC_Logs/`, `Android/data/<pkg>/files/ANGELIC_Logs/`, and internal app storage.
- `AngelicEmergencyCrashActivity`: zero-dependency emergency crash viewer (`:crash` process, plain Android widgets with Copy, Share, and Classic UI fallback) wired to both `AngelicCrashLogger` and `CrashReporter` (`xCrash` Java/native/ANR callbacks).
- `"Save Log"` diagnostic export button in `About` → `Maintenance & Diagnostics`.

### Changed
- Renamed published release APK download asset to `ANGELIC_V1.apk`.

## [0.1.0] - 2026-12-28

### Added
- Audited and forked foundation from `LiteLDev/LeviLauncher-Android` (`b2be0e4`, Apache-2.0) with full attribution in `NOTICE`.
- Hybrid Rust core workspace (`angelic-config`, `angelic-modules`, `angelic-profiles`, `angelic-performance`, `angelic-core`, `angelic-android-bridge`) compiled to 16 KB-aligned ARM64 `libangelic_core.so`.
- Animated opening splash screen (`AngelicSplashActivity`) featuring winged crest reveal, halo pulse, drifting feathers/starlight, and wordmark sheen sweep.
- Heavenly Dark Glass Jetpack Compose UI (`Home`, `Modules`, `HUD Editor`, `Profiles`, `Settings`, `About`) with responsive landscape two-panel Settings and portrait single-panel navigation.
- Real ANGELIC in-game overlays (`AngelicInGameOverlays`): Watermark, Custom Crosshair, Session Timer, and `/proc/meminfo` RAM telemetry.
- Comprehensive documentation (`README.md`, `docs/ARCHITECTURE.md`, `docs/BUILDING.md`, `docs/FEATURES.md`, `docs/FEATURE_COMPARISON.md`, `docs/COMPATIBILITY.md`).
- Automated GitHub Actions workflow (`.github/workflows/angelic-ci.yml`) for Rust tests, ARM64 cross-compile, Android unit tests, APK builds, and tagged releases.

### Changed
- Changed `applicationId` to `com.angelic.client` while keeping internal JNI-locked packages intact.
- Made Firebase plugins and Discord Social SDK AAR cleanly optional for offline-first builds.
- Removed upstream `app/curseforge-debug-apikey.bin`.
