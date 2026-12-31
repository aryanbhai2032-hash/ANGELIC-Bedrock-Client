# ANGELIC Compatibility Matrix

## Android OS & Hardware

| Requirement | Minimum | Recommended | Notes |
| --- | --- | --- | --- |
| Android Version | 9.0 (API 28) | 12+ (API 31+) | API 31+ enables hardware `RenderEffect` blur; API 28–30 uses lightweight translucent glass fallback |
| CPU ABI | `arm64-v8a` | `arm64-v8a` | Matches bundled `libgxcore.so`, `libinbuiltmods.so`, `libPlayFabMultiplayer.so`, `libdiscord_partner_sdk.so`, `libangelic_core.so` |
| Page Size | 4 KB / 16 KB | 16 KB ready | Both CMake and Rust link with `-Wl,-z,max-page-size=16384` |
| Package ID | `org.levimc.launcher` | — | Required by prebuilt `libgxcore.so` `JNI_OnLoad` (`FNV1a-64` package check); uninstall LeviLauncher before installing `ANGELIC_V1.apk` |
| RAM | 2 GB | 4 GB+ | Use Settings → Performance → Low Performance Mode on low-RAM phones |
| Display / Orientation | Compact landscape (`~640×360 dp`+) & adaptive portrait | Landscape phone / tablet | Responsive rail & scrollable panels designed for LAVA phones and larger displays; rotation recalculates floating button & HUD bounds |

## Minecraft: Bedrock Edition / Pocket Edition

| Minecraft Version | Status | Notes |
| --- | --- | --- |
| `< 1.21.80` | Unsupported | Rejected by `MinecraftLauncher` version guard |
| `1.21.80+` | Supported | Requires legitimate Google Play installation (`com.mojang.minecraftpe`) |
| `1.26.71.1` | Supported (build & launch fixes) | Includes `preloader_signature_rules_source.json` rev 7, `__emutls_get_address` export, `org.levimc.launcher` `applicationId`, guarded `PlayGamesInitializer`, and C++ JNI guards |
| Latest Beta / Preview | Partial | Prebuilt `libinbuiltmods.so` hooks may lag behind brand-new engine updates |

## Feature Compatibility

- **Pure Android overlays & launcher tools** (Watermark, Crosshair, Session Timer, RAM Telemetry, Profiles, Unified In-World HUD Editor, Content/World Manager, Crash Logger, Floating Window Visibility): Compatible across all supported Android & Minecraft versions.
- **Auto-Pause Floating Window Detection:** Reads native `PreloaderInput.isPauseMenuOpen()` / `isShowingMenu()` / `isHudScreenOpen()` directly — no arbitrary timers. If a future Bedrock update shifts those hook signatures, switch Auto-Pause OFF and use Manual Hide/Show.
- **Prebuilt native hooks** (`Zoom`, `Snaplook`, `FpsDisplay`, `FpsUnlocker`, `AutoSprint`, `Gyro`, `HotbarSlot`): Version-sensitive; graceful fallback if a hook fails to resolve.
- **External `.so` mods**: Loaded via `preloader` (`LiteLDev/preloader-android`) when compatible with the selected Minecraft version.
- **Optional Integrations**: Discord Rich Presence requires `app/libs/discord_partner_sdk.aar`; Firebase requires `app/google-services.json`. Play Games SDK initializes safely via `PlayGamesInitializer` before `libminecraftpe.so` runs.
