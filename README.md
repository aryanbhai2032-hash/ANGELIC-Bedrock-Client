<div align="center">

<img src="assets/branding/angelic_logo.png" width="132" alt="ANGELIC Logo" />

# ANGELIC

**Minecraft Bedrock Edition Client & Launcher for Android**

[![License: Apache 2.0](https://img.shields.io/badge/License-Apache%202.0-A78BFA.svg)](LICENSE)
[![Android](https://img.shields.io/badge/Android-9.0%2B%20(API%2028%2B)-C4B5FD.svg)](docs/COMPATIBILITY.md)
[![Architecture](https://img.shields.io/badge/ABI-arm64--v8a-7C5CFF.svg)](docs/COMPATIBILITY.md)
[![Rust](https://img.shields.io/badge/Core-Rust%20%2B%20JNI-E9D5FF.svg)](docs/ARCHITECTURE.md)

</div>

---

## Overview

**ANGELIC** is a modular, customizable Minecraft: Bedrock Edition (Pocket Edition) client and launcher for Android featuring a **Heavenly Dark Glass** interface, an animated winged opening splash screen, and a hybrid **Rust + Kotlin/Jetpack Compose + C++** architecture.

ANGELIC is a derivative project built on top of [LiteLDev/LeviLauncher-Android](https://github.com/LiteLDev/LeviLauncher-Android) (Apache-2.0), preserving its working Minecraft installation/version management, Play Store license verification, Xbox/Microsoft authentication, world/resource-pack tools, native mod loader, and `:pojav_controls` integration while introducing a redesigned interface and Rust core engine.

> **Legitimate Ownership Required:** ANGELIC requires a legitimate, licensed copy of Minecraft: Bedrock Edition installed from Google Play (`com.mojang.minecraftpe`). It never downloads or redistributes Minecraft APKs and does not bypass authentication or licensing.

---

## Key Features

- **Heavenly Dark Glass UI (Jetpack Compose):** Responsive desktop-inspired rail navigation & two-panel Settings on landscape/tablets, single-panel drill-down & bottom navigation on portrait phones, plus Light Glass theme option.
- **Animated Opening Splash:** Winged emblem scale/reveal, pulsing halo ring, drifting feather/starlight particles, metallic wordmark sheen sweep, tap-to-skip, and Performance Mode toggle.
- **Hybrid Rust Core (`libangelic_core.so`):** Dedicated Cargo workspace (`angelic-core`, `angelic-config`, `angelic-modules`, `angelic-profiles`, `angelic-performance`, `angelic-android-bridge`) with atomic JSON saves, backup/corruption recovery, and batched JNI dispatch.
- **Searchable Module Library:** 9 categories (`Combat`, `Movement`, `Player`, `Render`, `World`, `Utility`, `HUD`, `Performance`, `Misc`), favorites, inline settings, compatibility badges, and reset controls.
- **Touch HUD Editor:** Live drag-and-drop preview canvas, scale/opacity/text-size sliders, color swatches, lock toggle, reset, and named HUD layout profiles synced to real in-game overlays.
- **Profile Manager:** Create, rename, duplicate, delete, activate, set default, import/export validated JSON, auto-save, and restore previous configuration backups.
- **Real In-Game Overlays:** ANGELIC Watermark, Custom Crosshair (`cross`, `dot`, `halo`, `diamond`), Session Timer, and live Rust `/proc/meminfo` RAM telemetry rendered inside Minecraft via `TYPE_APPLICATION_PANEL`.
- **Preserved LeviLauncher Power Tools:** Multi-version APK import with version isolation, Google Play verification, Xbox/Microsoft account management, World/LevelDB/NBT editor, Resource/Behavior Pack manager, `lip` package catalog, native `.so` mod loader, and inbuilt mods (FPS, CPS, Zoom, Auto Sprint, Snaplook, Gyro, Virtual Cursor, More Buttons, Hotbar Slot, PojavControls).
- **Offline-First & Honest Telemetry:** Works without Firebase credentials or Discord SDK AAR. No fabricated FPS or fake features; pack-dependent or version-sensitive modules are clearly labeled.

---

## Requirements

- **OS:** Android 9.0 (API 28) or higher
- **Architecture:** `arm64-v8a` (64-bit ARM)
- **Minecraft:** Legitimate Google Play installation of Minecraft: Bedrock Edition `1.21.80` or later
- **RAM:** 2 GB minimum (4 GB+ recommended for modded instances)

---

## Building From Source

See [docs/BUILDING.md](docs/BUILDING.md) for complete setup instructions. Quick start:

```bash
# 1. Host Rust unit tests
cargo test --workspace --manifest-path rust/Cargo.toml

# 2. Cross-compile Rust core (requires Android NDK 28.2 + aarch64-linux-android target)
NDK_BIN="$ANDROID_HOME/ndk/28.2.13676358/toolchains/llvm/prebuilt/linux-x86_64/bin"
CARGO_TARGET_AARCH64_LINUX_ANDROID_LINKER="$NDK_BIN/aarch64-linux-android28-clang" \
CC_aarch64_linux_android="$NDK_BIN/aarch64-linux-android28-clang" \
AR_aarch64_linux_android="$NDK_BIN/llvm-ar" \
RUSTFLAGS="-C link-arg=-Wl,-z,max-page-size=16384" \
cargo build --manifest-path rust/Cargo.toml --package angelic-android-bridge --target aarch64-linux-android --release
cp rust/target/aarch64-linux-android/release/libangelic_core.so app/src/main/jniLibs/arm64-v8a/

# 3. Android unit tests & debug APK
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

---

## Documentation

- [Architecture](docs/ARCHITECTURE.md)
- [Building](docs/BUILDING.md)
- [Features & Limitations](docs/FEATURES.md)
- [Flarial & Atlas Comparison](docs/FEATURE_COMPARISON.md)
- [Compatibility Matrix](docs/COMPATIBILITY.md)
- [Contributing](CONTRIBUTING.md)
- [Changelog](CHANGELOG.md)

---

## Known Limitations

- Features requiring unrestricted game-memory access (e.g., Fullbright, Coordinates, Armor/Potion HUD) are explicitly marked **Pack / Script Required** unless a compatible Resource Pack, Behavior Pack, or Script API add-on is used.
- Prebuilt native hooks in `libinbuiltmods.so` (`Zoom`, `Snaplook`, `FpsUnlocker`, `HotbarSlot`, `AutoSprint`, `Gyro`) are version-sensitive to Minecraft updates.
- Discord Rich Presence is cleanly disabled unless `discord_partner_sdk.aar` and a numeric `discord.application_id` are provided at build time.
- Firebase Analytics/Crashlytics/Messaging are optional and disabled unless `app/google-services.json` is provided. Automatic local crash & startup logging (`AngelicCrashLogger` + `xCrash`) saves reports to `Downloads/ANGELIC_Logs/` without requiring storage permissions on Android 10+.
- Cheats, hitboxes, packet manipulation, and anti-cheat bypasses are intentionally excluded.

---

## License & Attribution

ANGELIC is distributed under the **Apache License, Version 2.0** — see [LICENSE](LICENSE) and [NOTICE](NOTICE).

Special thanks to **LeviMC** and contributors of [LiteLDev/LeviLauncher-Android](https://github.com/LiteLDev/LeviLauncher-Android). Third-party components retain their original licenses:
- `:pojav_controls` — LGPL-3.0-or-later (`pojav_controls/LICENSE`, `pojav_controls/NOTICE`)
- `worldtools` NBT & BinaryStream — MPL-2.0 (`app/src/main/assets/worldtools/mpl-source.zip`)
- `worldtools` LevelDB, Snappy, Zstd — BSD-3-Clause
- `libHttpClient` — MIT License (`app/src/main/cpp/libHttpClient/LICENSE.md`)

Minecraft is a trademark of Mojang Synergies AB / Microsoft Corporation. ANGELIC is not an official Minecraft product and is not approved by or associated with Mojang or Microsoft.
