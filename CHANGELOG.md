# Changelog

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
