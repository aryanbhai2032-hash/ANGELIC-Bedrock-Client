# Changelog

## [2.7.1] - 2027-01-01

### Fixed
- **Free Edge-to-Edge HUD Movement (Invisible Barrier Removed):** Removed `getInsetsIgnoringVisibility(displayCutout() | systemBars())` clamping from `OverlayBounds.clampPosition()` so all module buttons, `FPS`, `CPS`, and the floating access icon can be dragged freely across the full display (`0..width-btnW`, `0..height-btnH`) including hidden status-bar, navigation-bar, and camera-cutout edges.
- **Cutout Window Support:** Added `OverlayBounds.allowEdgeToEdgeCutout()` (`FLAG_LAYOUT_IN_SCREEN | FLAG_LAYOUT_NO_LIMITS` + `LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS` on API 30+ / `SHORT_EDGES` on API 28–29) to `BaseOverlayButton`, `FpsDisplayOverlay`, `CpsDisplayOverlay`, `ModMenuButton`, and `AngelicInGameOverlays`. Kept `clampSafePosition()` strictly for auto-centering the HUD editor toolbar clear of notches.
- **Widened Normalized Edge Clamps:** Updated floating button coordinates to `0.0..1.0` (`InbuiltModManager`, `ModMenuButton`, `rust/angelic-config`) and widget drag/sync clamps to `0f..0.99f` (`custom_crosshair`: `0f..1f`).
- Verified with **`364/364`** passing Android unit tests (`OverlayBoundsTest`: `3/3`, `AngelicSyncPolicyTest`: `7/7`, `FloatingOverlayPolicyTest`: `6/6`) and **`16/16`** passing Rust workspace tests.

## [2.7] - 2026-12-31

### Fixed
- **Settings, Modules, Favorites & HUD Persistence Across Restarts:** Replaced the unconditional one-way startup/launch overwrite (`AngelicSync.syncSnapshotToLauncher`) with `AngelicSyncPolicy` + bidirectional non-clobbering sync: seeds once on a genuine fresh install only, imports saved launcher/in-game prefs back into Rust on restarts and `onResume()`, applies per-field / per-key delta updates (toggling `Enable Client` no longer wipes modules), normalizes inbuilt favorites to `inbuilt:<id>`, keeps `pause_menu_only` and `floating_auto_pause_visibility` in sync, switches discrete `InbuiltModManager` and `ModMenuPreferences` writes to synchronous `.commit()`, serializes background Rust write-backs, and stops `AngelicInGameOverlays` from clobbering unchanged `FPS`/`CPS` positions.
- **Module HUD Editor Restored:** Re-enabled `setHudEditorMode(true)` on all `BaseOverlayButton` overlays (`Auto Sprint`, `Virtual Cursor`, `Hotbar Slot 1–9`, `Hide HUD`, `Zoom`, `Snaplook`, `Camera Perspective`, `Quick Drop`), `FpsDisplayOverlay`, `CpsDisplayOverlay`, and `HudOverlay` so every in-game module button can be selected, dragged, resized (`20–100 dp`), reset, canceled (with snapshot revert), and saved.
- **HUD Editor Open Crash Fixed (`NullPointerException`):** Kept `ModMenuOverlay` open while it hosts the compact draggable `hud_editor_tools` bar via `FloatingOverlayPolicy.shouldCloseFloatingMenu(showAccessIcon, manualHidden, editingModuleHud)`, and captured `rootToFade` in `ModMenuOverlay.hide()` so synchronous `performHide.run()` never calls `overlayView.animate()` on `null`.
- **Paused-Screen Module Editing:** Added `FloatingOverlayPolicy.shouldShowLegacyModuleOverlay(...)` so module overlays stay visible and draggable during Module HUD Editor mode even while Minecraft is paused, hiding only when the separate ANGELIC **Widgets** editor owns touch input.
- **Non-Overlapping Default Positions:** Updated `InbuiltOverlayManager.showModOverlay()` and `resetAllPositionsToCenter()` to spread active modules cleanly into staggered slots via `computeDefaultOverlayPosition(...)` instead of stacking every overlay at the exact same center pixel.
- **Background Preservation & Selection Outlines:** Preserved original pill/button drawables on `BaseOverlayButton`, `FpsDisplayOverlay`, and `CpsDisplayOverlay` across editor entry/exit, and added crisp violet/white selected outlines.

### Changed
- Added a **`Widgets`** switcher inside `hud_editor_tools` to jump directly into the ANGELIC widget editor (`Clock`, `Compass`, `Session`, `RAM`, `Crosshair`, and optional branding overlays).
- Replaced the hardcoded `Bedrock • v2.0.0` label in `overlay_mod_menu.xml` with dynamic `BuildConfig.VERSION_NAME` and compacted sidebar nav item heights so `Hide Menu` fits on shorter landscape screens.
- Verified with **`361/361`** passing Android unit tests (`FloatingOverlayPolicyTest`: `6/6`, `AngelicSyncPolicyTest`: `7/7`) and **`16/16`** passing Rust workspace tests.

## [2.1.3] - 2026-12-31

### Fixed
- **Automatic `EDIT HUD` Pill Completely Removed:** Deleted `editPillView`, `attachOrUpdateEditPill()`, and all automatic top-center `EDIT HUD` pill injection from `AngelicInGameOverlays.kt`. Updated `FloatingOverlayPolicy.shouldShowEditHudPill(...)` to always return `false`, defaulted `show_edit_hud_pill` to `false` in Rust and `InbuiltModManager`, and removed `(or the EDIT HUD pill)` from `HudEditorScreen`. HUD Editor now opens only when explicitly selected via the floating menu inside a Minecraft world.
- **In-Game Branding Overlays OFF by Default:** Set `show_watermark`, `show_logo_overlay`, and `show_branding_badge` to `false` by default in `GeneralConfig` (Rust + Kotlin), disabled `angelic_watermark` default in `angelic-modules` and `default_hud_layout()`, and added a one-time `branding_migrated_v211` migration preserving HUD layouts, profiles, modules, and all existing Floating Window preferences.
- **Independent Branding Controls (`Settings → General → In-Game Appearance`):** Added independent `Show ANGELIC Watermark` (text-only), `Show ANGELIC Logo` (circular emblem), and `Show Floating Branding Badge` (`ANGELIC CLIENT` badge) toggles with live refresh via `AngelicSync`. Preserved the `Floating Window` settings block untouched.

### Changed
- Updated GitHub repository README header logo (`assets/branding/angelic_logo.png`) to the transparent circular `ANGELIC CLIENT` emblem.
- Rebuilt 16 KB-aligned `arm64-v8a` `libangelic_core.so` (`15/15` Rust tests, `352/352` Android unit tests passing).

## [2.1.2] - 2026-12-31

### Fixed
- **Edit HUD Visibility Scope:** Stopped `AngelicInGameOverlays` from showing the floating `EDIT HUD` pill outside active Minecraft gameplay (no longer appears on launcher screens, Minecraft main menu, world selection screen, loading screens, or paused menu). Added `FloatingOverlayPolicy` checks inside `ModMenuOverlay.openUnifiedHudEditor()`, `InbuiltOverlayManager.setHudEditorMode(true)`, and `AngelicInGameOverlays.setEditMode(true)` requiring an active world (`PreloaderInput.isHudScreenOpen() || isPauseMenuOpen()`), and auto-exits the editor if the player leaves the world.
- **Persistent Floating Access Icon:** Separated the expandable Floating Menu (`ModMenuOverlay`) from the draggable Floating Access Icon (`ModMenuButton`). Hiding the floating menu (`manualHidden = true` or in-menu `Hide Menu`) now collapses only the menu while keeping the access icon visible and tappable to reopen it. Added `WindowInsets` cutout/system-bar clamping in `OverlayBounds`, `LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES`, scaled touch slop, and `bringToFront()` safeguards.
- **Floating Window Settings Preserved:** Kept all existing Floating Window settings options, labels, order, defaults, and preference keys 100% unchanged (`SettingsScreen.kt` untouched).

### Changed
- **New Official Application & Floating Icon Branding:** Replaced adaptive launcher icons (`ic_launcher`, `ic_launcher_foreground`, `ic_launcher_round` across `mdpi`–`xxxhdpi` + midnight-obsidian `ic_launcher_background.xml`) and the circular in-game floating access icon (`angelic_client_floating_icon.png`) directly from the supplied `ANGELIC CLIENT` circular emblem with subtle silver-gold halo glow.
- Added unit tests in `FloatingOverlayPolicyTest.kt` verifying Edit HUD non-game gating and floating access icon separation.

## [2.1.0] - 2026-12-31

### Added
- **Complete Obsidian-Violet Dark Glass Redesign:** Rebuilt the launcher UI around a midnight-black and neon-violet glass identity featuring the celestial winged-`A` halo emblem, winged voxel hero banner, glowing `Launch Game` card with orbiting grass block orb, live Client Status check ring, 4 quick-shortcut feature cards, bottom changelog banner with interactive viewer, and 7-tab navigation (`Home`, `Modules`, `HUD Editor`, `Profiles`, `Tools`, `Settings`, `About`).
- **Launcher Tools Hub (`LauncherToolsScreen`):** Dedicated responsive grid organizing real preserved tools (`Versions & APKs`, `Worlds & Packs`, `Packages`, `Accounts`, `Native Mods`, `Check Updates`, `Engine Settings`, `Save Crash Log`).
- **Persistent Glass Blur & Bloom System:** Mounted `AngelicPersistentBackdrop` above the navigation `Crossfade` so hardware `RenderEffect` blur (API 31+) and frosted fallback gradients (API 28–30) never reset across tabs, dialogs, categories, or back navigation, with user controls for Blur ON/OFF & intensity, Bloom ON/OFF & intensity, Transparency, and Low Performance Mode.
- **Floating-Window Visibility Management (`FloatingWindowConfig`):** Added Master ON/OFF, Auto-Pause Visibility (using real `PreloaderInput.isPauseMenuOpen()`), Manual Hide/Show (including an in-menu `Hide Button` action), `Show EDIT HUD Pill` toggle, button size/opacity sliders, and normalized `(x, y)` position persistence in both `InbuiltModManager` and Rust core (`angelic-config` v2.1.0).
- **7-Category Settings Screen:** Expanded Settings into `General`, `Performance`, `Floating Window`, `HUD Editor`, `Appearance`, `Animations`, and `Advanced` with independent scrolling and responsive widths for compact landscape phones (including LAVA devices).
- **New 6-Stage Opening Animation & Adaptive Icon:** Replaced startup splash with midnight-black → violet glow → winged-`A` materialize → lavender light sweep → `ANGELIC / BEDROCK CLIENT` → fade sequence (obeying reduced-motion & Low Performance Mode) and generated square/round adaptive launcher icons.

### Fixed
- **HUD Editor Repair (Root Causes Eliminated):**
  - Removed dual conflicting editor activation between `ModMenuOverlay`'s legacy `hud_editor_tools` bar and `AngelicInGameOverlays`; tapping `HUD Editor` now cleanly hides the floating menu and opens the single unified in-world editor.
  - Fixed `ModMenuOverlay.restoreLastSection()` reopening directly into `HUD_EDITOR` after closing the menu; `activeSection` now always resets to `MODULES` on hide/exit.
  - Added an explicit `IDLE` / `EDITING` state machine with pre-edit layout snapshot (`Cancel` reverts cleanly), Undo/Redo stacks, per-element Reset, Reset All, Save, and Done that synchronously tears down editor overlays with zero stuck state.
  - Added scrollable element selector chips and toolbar rows so every element (`Watermark`, `FPS Counter`, `CPS Counter`, `Session Timer`, `RAM Telemetry`, draggable `Crosshair` + `Center`) is selectable and editable on compact landscape screens, syncing `FPS`/`CPS` back to `InbuiltModManager`.
- **Floating Button Drag Persistence & Race Fix:** Fixed `ModMenuButton` losing dragged position on restart, replaced plain white square styling with an obsidian-violet dark-glass emblem button, made main-thread `hide()` synchronous to prevent duplicate/dropped overlays, and added `onConfigurationChanged()` repositioning on rotation/DPI changes.
- **Compact Phone Clipping Fixes:** Adjusted sidebar rail (`150/178/198 dp`), Settings left-pane widths (`158/192/226 dp`), drill-down mode (`< 500 dp`), and scrollable header/choice/color rows across `ModulesScreen` and `ProfilesScreen`.

### Changed
- Defaulted in-game `ModMenuTheme` (`amethyst`) and `ModMenuPreferences` to the ANGELIC obsidian-violet dark-glass palette (`#0C0818` / `#9B5CFF` / `#E2D4FF`).
- Updated Rust workspace version to `2.1.0` with backward-compatible serde defaults verified by unit tests (`deserializes_v1_config_with_v21_defaults`).
- Updated `docs/FEATURE_COMPARISON.md`, `docs/COMPATIBILITY.md`, and `README.md` for `v2.1.0`.

## [2.0.0] - 2026-12-29

### Added
- Cosmic Bloom Reborn theme variants, `ModMenuSurface` ambient neon-violet glow, `ModMenuToggle` glow toggles, and `ModMenuSettingsView` glow/border/orb controls.
- Four new real Rust modules & overlays: **Clock HUD** (`clock_hud`), **Direction HUD** (`direction_hud` via Android `SensorManager`), **Player Info HUD** (`player_info` via `MsftAccountStore`), and **Screenshot Mode** (`screenshot_mode`).
- Updated `docs/ARCHITECTURE.md` and `docs/BUILDING.md` with `org.levimc.launcher` `applicationId` notes, and updated CI release asset naming to `ANGELIC_V2.apk` / `ANGELIC_V2-unsigned-release.apk`.

### Removed
- Removed legacy `ChickPetOverlay` (`chick_pet`) companion module and unused sprite drawables.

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
