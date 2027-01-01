<div align="center">

<img src="assets/branding/angelic_logo.png" width="136" alt="ANGELIC — Minecraft Bedrock Pocket Edition Launcher Logo" />

# ANGELIC — Minecraft Bedrock & Pocket Edition Launcher

**Free, open-source Minecraft: Bedrock Edition (MCPE / Pocket Edition) launcher and modular client for Android (`arm64-v8a`).**

[![Latest Release](https://img.shields.io/github/v/release/aryanbhai2032-hash/ANGELIC-Bedrock-Client?label=Release&color=A78BFA)](https://github.com/aryanbhai2032-hash/ANGELIC-Bedrock-Client/releases/latest)
[![License: Apache 2.0](https://img.shields.io/badge/License-Apache%202.0-7C5CFF.svg)](LICENSE)
[![Android](https://img.shields.io/badge/Android-9.0%2B%20(API%2028%2B)-C4B5FD.svg)](docs/COMPATIBILITY.md)
[![ABI](https://img.shields.io/badge/ABI-arm64--v8a-9333EA.svg)](docs/COMPATIBILITY.md)
[![CI](https://github.com/aryanbhai2032-hash/ANGELIC-Bedrock-Client/actions/workflows/angelic-ci.yml/badge.svg)](https://github.com/aryanbhai2032-hash/ANGELIC-Bedrock-Client/actions/workflows/angelic-ci.yml)

[Download `ANGELIC_V2.apk`](https://github.com/aryanbhai2032-hash/ANGELIC-Bedrock-Client/releases/latest) · [Features](docs/FEATURES.md) · [Compatibility](docs/COMPATIBILITY.md) · [Architecture](docs/ARCHITECTURE.md) · [Build Guide](docs/BUILDING.md) · [Changelog](CHANGELOG.md)

</div>

---

## About ANGELIC Launcher

**ANGELIC** is an advanced, open-source **Minecraft Bedrock Pocket Edition launcher for Android** designed for players who want fast multi-version launching, native mod management, clean world and pack tools, and an **Obsidian-Violet Dark Glass** responsive interface inspired by modern desktop Minecraft clients.

Powered by a hybrid **Rust core (`libangelic_core.so`) + Kotlin / Jetpack Compose + C++ / JNI** engine and built on top of [LiteLDev/LeviLauncher-Android](https://github.com/LiteLDev/LeviLauncher-Android) (Apache-2.0), ANGELIC preserves proven Bedrock Edition launch infrastructure while adding a custom visual identity, animated opening splash, live in-world HUD customization, guarded SDK initialization, and automatic mobile-storage crash logging.

> **Legitimate Copy Required:** ANGELIC requires a legitimate, licensed installation of **Minecraft: Bedrock Edition** from Google Play (`com.mojang.minecraftpe`). It never downloads or redistributes copyrighted Minecraft APKs, never bypasses Xbox/Play licensing, and intentionally excludes cheats or anti-cheat bypasses.

---

## Download & Install (`ANGELIC_V2.apk`)

1. Open the [**Latest GitHub Release**](https://github.com/aryanbhai2032-hash/ANGELIC-Bedrock-Client/releases/latest) and download **`ANGELIC_V2.apk`** (arm64-v8a).
2. **Important:** If you already have **LeviLauncher** installed, uninstall it first. Prebuilt `libgxcore.so` requires the `org.levimc.launcher` Android package ID (`FNV1a-64` check inside `JNI_OnLoad`), so Android will reject an install over a differently signed build. All visible branding, icons, splash screen, and UI are **ANGELIC**.
3. Install `ANGELIC_V2.apk` and grant permission to install unknown apps if prompted.
4. Make sure a legitimate copy of Minecraft: Bedrock Edition (`1.21.80+`, including `1.26.71.1`) is installed from Google Play, then launch **ANGELIC**.

---

## Everything Included in the Launcher

### Core Launcher & Minecraft Management
- **Multi-Version Launcher:** Detect installed Minecraft Bedrock / Pocket Edition versions, import isolated APK builds safely, and launch directly into the game with real version and installation checks.
- **Minecraft `1.26.71.1` Launch Fixes:** Includes `preloader` signature rule support, NDK `28.2` `emutls.c.o` (`__emutls_get_address`) symbol resolution, `org.levimc.launcher` `applicationId` compatibility for `libgxcore.so`, guarded `PlayGamesInitializer` (`PlayGamesSdk.initialize()` before `libminecraftpe.so`), and C++ JNI pending-exception guards.
- **Worlds, Packs & Backups:** Manage worlds (LevelDB / NBT inspector & custom flat worlds), resource packs, behavior packs, servers, screenshots, structures, `options.txt`, and local backups (`Downloads/ANGELIC/Backups`).
- **Native Mod Loader & Catalog:** Load compatible ARM64 `.so` mods via `preloader`, browse the community package catalog, and toggle inbuilt utility mods (`FPS`, `CPS`, `Zoom`, `Auto Sprint`, `Snaplook`, `Gyro`, `Virtual Cursor`, `More Buttons`, `Hotbar Slot`, and `:pojav_controls`).
- **Xbox / Microsoft Account Support:** Sign in and manage accounts through preserved authentication helpers without bypassing official checks.

### Client Interface & Customization (v2.7.1)
- **Obsidian-Violet Dark Glass UI (Responsive Landscape + Portrait):** Redesigned Jetpack Compose launcher with celestial winged-`A` halo branding, hero banner, Quick Launch orb card, Client Status ring, bottom changelog viewer, 7-tab navigation (`Home`, `Modules`, `HUD Editor`, `Profiles`, `Tools`, `Settings`, `About`), and 7-category Settings built to avoid clipping on compact landscape phones (including LAVA devices).
- **Persistent Glass Blur & Bloom:** Mounted hardware `RenderEffect` blur (API 31+) with frosted gradient fallback (API 28–30) outside the navigation `Crossfade` so blur never resets across screens, complete with Blur/Bloom ON/OFF, intensity sliders, Transparency, and Low Performance Mode.
- **6-Stage Opening Animation & Adaptive Icon:** Midnight-black → violet glow → winged-`A` materialize → lavender light sweep → `ANGELIC / BEDROCK CLIENT` reveal (honoring Reduced Motion) plus matching `ANGELIC CLIENT` adaptive launcher icons.
- **Repaired Module & Widget HUD Editors (Full Edge-to-Edge Movement):** Opened explicitly via **Floating Menu → HUD Editor** inside a Minecraft world (no automatic top-center `EDIT HUD` pill). Drag freely edge-to-edge (no hidden cutout/system-bar barriers), select, resize (`20–100 dp`), Reset (staggered non-overlapping layout), Cancel (snapshot revert), and Save every module button (`Auto Sprint`, `FPS`, `CPS`, `Cursor`, `Hotbar 1–9`, `Hide HUD`, `Zoom`, `Snaplook`, `Quick Drop`, `Camera Perspective`) even while paused — plus a **`Widgets`** switcher inside the toolbar for ANGELIC widgets (`Clock`, `Compass`, `Session`, `RAM`, `Crosshair`, optional branding).
- **Persistent Bidirectional Sync:** Settings, module toggles, `inbuilt:<id>` favorites, in-game menu appearance, and HUD layouts persist reliably across client restarts and Minecraft relaunches via `AngelicSyncPolicy` delta updates and synchronous `.commit()` writes (seeds once on genuine fresh installs only).
- **Independent In-Game Branding Controls (`Settings → General → In-Game Appearance`):** `Show ANGELIC Watermark`, `Show ANGELIC Logo`, and `Show Floating Branding Badge` all default to **OFF** and toggle independently with instant live refresh.
- **Floating-Window Visibility System:** Circular `ANGELIC CLIENT` draggable access icon with saved normalized coordinates that stays reachable when the expandable menu is hidden, Master ON/OFF, Auto-Pause Visibility (via real `PreloaderInput.isPauseMenuOpen()`), and in-menu **Hide Menu**.
- **Searchable Module Library & Launcher Tools Hub:** 9 module categories with favorites, settings, compatibility badges, and a dedicated **Tools** tab for Versions, Worlds & Packs, Packages, Accounts, Native Mods, Updates, Engine Settings, and Crash Logs.
- **Profile Manager:** Create, rename, duplicate, delete, activate, set default, auto-save, backup-restore, and import/export validated JSON profiles.

### Stability, Rust Engine & Crash Diagnostics
- **Hybrid Rust Core (`libangelic_core.so`):** Modular Cargo workspace (`angelic-core`, `angelic-config`, `angelic-modules`, `angelic-profiles`, `angelic-performance`, `angelic-android-bridge`) handling config validation, module state, profiles, atomic writes, corruption recovery, and real telemetry over batched JNI calls with `catch_unwind` safety.
- **Automatic Crash Logger (`AngelicCrashLogger` + `xCrash`):** Early startup breadcrumbs and full Java/native/ANR crash reports are automatically saved to `Downloads/ANGELIC_Logs/` (plus app-specific media/data folders) with no storage permission prompt on Android 10+.
- **Emergency Crash Viewer:** Zero-dependency `:crash` process activity with Copy, Share, and quick relaunch controls, plus a manual **Save Log** button under **About**.
- **Offline-First Design:** Core launcher, modules, HUD, profiles, and settings work completely offline without requiring Firebase credentials or an account.

---

## Requirements

| Requirement | Minimum | Recommended |
| --- | --- | --- |
| **Operating System** | Android 9.0 (API 28) | Android 12+ (API 31+) |
| **CPU Architecture** | `arm64-v8a` (64-bit ARM) | `arm64-v8a` |
| **Page Size** | 4 KB or 16 KB | 16 KB aligned |
| **Minecraft Edition** | Bedrock / Pocket Edition `1.21.80+` | Latest Play Store release (`1.26.71.1` tested in build) |
| **Memory** | 2 GB RAM | 4 GB+ RAM |

See [docs/COMPATIBILITY.md](docs/COMPATIBILITY.md) for full details.

---

## Project Architecture

```text
ANGELIC/
├── android / app/              # Kotlin + Jetpack Compose UI, launcher activities, overlays, CMake/JNI
│   ├── src/main/java/com/angelic/   # Heavenly Dark Glass UI, splash, crash logger, in-game overlays
│   ├── src/main/java/org/levimc/    # Preserved launcher engine, mod loader, PlayGamesInitializer
│   └── src/main/cpp/                # preloader, libHttpClient, worldtools, discord_stub (ABI shim)
├── minecraft/                  # Preserved Mojang/Xbox Android bridge module
├── pojav_controls/             # Virtual/keyboard/mouse control layer (LGPL-3.0-or-later)
├── rust/                       # Cargo workspace -> 16 KB-aligned libangelic_core.so
├── resources/                  # Launcher catalog, changelog.json, preloader signature rules
├── scripts/                    # Release content validator & submodule JNI guard patcher
├── docs/                       # Architecture, building, features, comparison, compatibility
└── .github/workflows/          # Automated Rust + Android tests, APK builds & tagged releases
```

---

## Building From Source

See [docs/BUILDING.md](docs/BUILDING.md) for full environment setup. Quick start:

```bash
# 1. Clone recursively (includes preloader and libHttpClient submodules)
git clone --recursive https://github.com/aryanbhai2032-hash/ANGELIC-Bedrock-Client.git
cd ANGELIC-Bedrock-Client

# 2. Apply ANGELIC's JNI pending-exception guards to C++ submodules
python3 scripts/apply_submodule_jni_guards.py

# 3. Run Rust workspace tests & cross-compile ARM64 libangelic_core.so (NDK 28.2)
cargo test --workspace --manifest-path rust/Cargo.toml
NDK_BIN="$ANDROID_HOME/ndk/28.2.13676358/toolchains/llvm/prebuilt/linux-x86_64/bin"
CARGO_TARGET_AARCH64_LINUX_ANDROID_LINKER="$NDK_BIN/aarch64-linux-android28-clang" \
CC_aarch64_linux_android="$NDK_BIN/aarch64-linux-android28-clang" \
AR_aarch64_linux_android="$NDK_BIN/llvm-ar" \
RUSTFLAGS="-C link-arg=-Wl,-z,max-page-size=16384" \
cargo build --manifest-path rust/Cargo.toml --package angelic-android-bridge --target aarch64-linux-android --release
cp rust/target/aarch64-linux-android/release/libangelic_core.so app/src/main/jniLibs/arm64-v8a/

# 4. Validate release metadata, run Android unit tests, and build debug APK
python3 scripts/validate_release_content.py
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

---

## Known Limitations & Transparency

- **Shared Package ID (`org.levimc.launcher`):** Prebuilt `libgxcore.so` verifies the process name/package hash (`FNV1a-64("org.levimc.launcher") == 0xe3478b51a51fa9a3`) in `JNI_OnLoad`. Uninstall LeviLauncher before installing `ANGELIC_V1.apk`.
- **`libdiscord_partner_sdk.so` ABI Shim:** Because upstream's proprietary Discord Social SDK AAR requires a private token, open-source builds compile a 16 KB-aligned Apache-2.0 ABI shim exporting no-op `Discord_*` symbols (Discord Rich Presence stays off) plus real NDK `28.2` `emutls.c.o` (`__emutls_get_address`). Dropping the official `app/libs/discord_partner_sdk.aar` automatically disables the shim.
- **Optional Firebase:** Analytics/Crashlytics/Messaging are disabled unless `app/google-services.json` is supplied.
- **Memory-Restricted Features:** Bedrock features requiring unrestricted internal memory access (such as Fullbright, Armor/Potion HUD, or Coordinates without a pack/script) are clearly labeled **Pack / Script Required** rather than faked.
- **Version-Sensitive Native Hooks:** Hooks in prebuilt `libinbuiltmods.so` (`Zoom`, `Snaplook`, `FpsUnlocker`, `AutoSprint`, `Gyro`, `HotbarSlot`) may need updates when Mojang ships new Bedrock builds.
- **No Cheats or Piracy:** Hitboxes, kill-aura, reach, packet manipulation, anti-cheat bypasses, and pirated APK downloads are strictly excluded.

---

## Documentation

- [Architecture](docs/ARCHITECTURE.md)
- [Building Guide](docs/BUILDING.md)
- [Features & Limitations](docs/FEATURES.md)
- [Flarial & Atlas Comparison](docs/FEATURE_COMPARISON.md)
- [Compatibility Matrix](docs/COMPATIBILITY.md)
- [Contributing](CONTRIBUTING.md)
- [Changelog](CHANGELOG.md)

---

## License & Attribution

**ANGELIC** is licensed under the **Apache License, Version 2.0** — see [LICENSE](LICENSE) and [NOTICE](NOTICE).

Built with respect and attribution to **LeviMC** and contributors of [LiteLDev/LeviLauncher-Android](https://github.com/LiteLDev/LeviLauncher-Android). Third-party components retain their original licenses:
- `:pojav_controls` — LGPL-3.0-or-later (`pojav_controls/LICENSE`, `pojav_controls/NOTICE`)
- `worldtools` NBT & BinaryStream — MPL-2.0 (`app/src/main/assets/worldtools/mpl-source.zip`)
- `worldtools` LevelDB, Snappy, Zstd — BSD-3-Clause
- `libHttpClient` — MIT License (`app/src/main/cpp/libHttpClient/LICENSE.md`)

Minecraft is a trademark of Mojang Synergies AB / Microsoft Corporation. ANGELIC is an independent open-source launcher and is not an official Minecraft product, nor approved by or associated with Mojang or Microsoft.

<details>
<summary>Search Keywords</summary>
Minecraft Bedrock Edition launcher Android, Minecraft Pocket Edition launcher, MCPE launcher Android, Bedrock client Android, modular MCPE client, Minecraft Bedrock mod loader Android, ARM64 Minecraft launcher, open source MCPE launcher, dark glass Minecraft launcher, in-world HUD editor Minecraft Bedrock, LeviLauncher derivative, ANGELIC Bedrock Client.
</details>
