# ANGELIC Architecture

## High-Level System Map

```mermaid
flowchart TB
  subgraph UI["UI Layer (Kotlin + Jetpack Compose + Preserved XML Activities)"]
    SPLASH["AngelicSplashActivity\nOpening Animation"]
    MAIN["AngelicMainActivity\nHome | Modules | HUD Editor | Profiles | Settings | About"]
    LEGACY["Preserved LeviLauncher Activities\nInstances | Content | Accounts | Worlds | Packages | Mods"]
  end

  subgraph BRIDGE["Bridge & Sync Layer (com.angelic.core)"]
    JB["AngelicBridge.kt (JNI facade)"]
    SYNC["AngelicSync.kt\nFeatureSettings / InbuiltModManager / VersionManager"]
    OVERLAY["AngelicInGameOverlays.kt\nWatermark | Crosshair | Session Timer | RAM"]
  end

  subgraph RUST["Rust Core Workspace (rust/ -> libangelic_core.so)"]
    CORE["angelic-core\nAngelicEngine, Events, Snapshot/Dispatch"]
    CFG["angelic-config\nSerde JSON, Clamping, Atomic Save, Backup"]
    MODS["angelic-modules\n9-Category Registry & Compatibility Rules"]
    PROF["angelic-profiles\nCRUD, Import/Export, Recovery"]
    PERF["angelic-performance\n/proc/meminfo, VmRSS, LoadAvg, FPS Ring"]
    JNI["angelic-android-bridge\nMinimal unsafe JNI cdylib"]
  end

  subgraph BASE["Preserved LeviLauncher Engine (org.levimc.launcher + C/C++)"]
    MC["MinecraftLauncher / RuntimePreparer / MinecraftActivity"]
    INBUILT["InbuiltOverlayManager + libinbuiltmods.so"]
    CPP["preloader + worldtools (LevelDB/NBT) + libHttpClient"]
    SUB[":minecraft Shims & :pojav_controls (LGPL-3.0)"]
  end

  SPLASH --> MAIN
  MAIN --> LEGACY
  MAIN <--> JB
  MAIN --> SYNC
  JB <--> JNI
  JNI --> CORE
  CORE --> CFG
  CORE --> MODS
  CORE --> PROF
  CORE --> PERF
  SYNC --> INBUILT
  SYNC --> MC
  INBUILT --> OVERLAY
  MC --> CPP
  MC --> SUB
```

## Directory Layout

- `app/src/main/java/com/angelic/` — New Compose UI, Heavenly Dark Glass theme, opening splash animation, in-game overlays, and Rust JNI bridge.
- `app/src/main/java/org/levimc/launcher/` — Preserved LeviLauncher-Android launcher engine, version manager, Microsoft auth, content/world editors, package engine, and inbuilt mod wrappers.
- `rust/` — Modular Rust Cargo workspace compiled to `app/src/main/jniLibs/arm64-v8a/libangelic_core.so`.
- `minecraft/` — Compatibility Java shims required to host the user's legitimate `libminecraftpe.so`.
- `pojav_controls/` — Isolated LGPL-3.0-or-later custom touch controls library.
- `app/src/main/cpp/` — Native C++ `preloader` (submodule), `libHttpClient` (submodule), and `worldtools` (LevelDB/NBT/Snappy/Zstd).
- `docs/` — Architecture, build guide, feature matrix, comparison, and compatibility docs.

## JNI Safety & ABI Lock

1. **Batched JSON Bridge (`com.angelic.core.AngelicBridge`)**: Only 5 `extern "system"` JNI entrypoints (`nativeInit`, `nativeGetSnapshot`, `nativeDispatch`, `nativeGetPerformanceJson`, `nativeShutdown`) exchange validated JSON payloads. This minimizes JNI chatter and isolates all `unsafe` surface to `rust/angelic-android-bridge/src/lib.rs`.
2. **Locked Upstream Packages**: Prebuilt `app/src/main/jniLibs/arm64-v8a/libinbuiltmods.so` binds directly to `Java_org_levimc_launcher_core_mods_inbuilt_nativemod_*`, and `libgxcore.so` enforces `FNV1a-64("org.levimc.launcher")` in `JNI_OnLoad`. Those package names, `org.levimc.launcher.preloader.*`, `com.mojang.minecraftpe.*`, and the Android `applicationId` (`org.levimc.launcher`) must remain intact.

## Data Persistence & Recovery

- Files stored under `<filesDir>/angelic_core/`:
  - `angelic_config.json` (+ `.tmp` atomic staging, `.bak` backup, `.corrupt` quarantine)
  - `angelic_profiles.json` (+ `.tmp`, `.bak`, `.corrupt`)
- Every config and profile mutation validates/clamps ranges and hex colors before atomically replacing the previous file.
