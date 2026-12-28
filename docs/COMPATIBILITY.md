# ANGELIC Compatibility Matrix

## Android OS & Hardware

| Requirement | Minimum | Recommended | Notes |
| --- | --- | --- | --- |
| Android Version | 9.0 (API 28) | 12+ (API 31+) | API 31+ enables hardware `RenderEffect` blur; API 28–30 uses lightweight translucent glass fallback |
| CPU ABI | `arm64-v8a` | `arm64-v8a` | Matches bundled `libgxcore.so`, `libinbuiltmods.so`, `libPlayFabMultiplayer.so`, `libangelic_core.so` |
| Page Size | 4 KB / 16 KB | 16 KB ready | Both CMake and Rust link with `-Wl,-z,max-page-size=16384` |
| RAM | 2 GB | 4 GB+ | Use Performance Mode → Lightweight on low-RAM phones |
| Orientation | Portrait & Landscape | Landscape tablet / phone | Settings switches between two-panel (wide) and single-panel (portrait) automatically |

## Minecraft: Bedrock Edition

| Minecraft Version | Status | Notes |
| --- | --- | --- |
| `< 1.21.80` | Unsupported | Rejected by `MinecraftLauncher` version guard |
| `1.21.80+` | Supported | Requires legitimate Google Play installation (`com.mojang.minecraftpe`) |
| Latest Beta / Preview | Partial | Prebuilt `libinbuiltmods.so` hooks may lag behind brand-new engine updates |

## Feature Compatibility

- **Pure Android overlays & launcher tools** (Watermark, Crosshair, Session Timer, RAM Telemetry, Profiles, HUD Editor, Content/World Manager): Compatible across all supported Android & Minecraft versions.
- **Prebuilt native hooks** (`Zoom`, `Snaplook`, `FpsDisplay`, `FpsUnlocker`, `AutoSprint`, `Gyro`, `HotbarSlot`): Version-sensitive; graceful fallback if a hook fails to resolve.
- **External `.so` mods**: Loaded via `preloader` (`LiteLDev/preloader-android`) when compatible with the selected Minecraft version.
