# ANGELIC Features & Status

## Implemented (Pure Android / Rust / Compose)

- **Animated Opening Splash** — Winged crest reveal, pulsing halo, feather/starlight particles, metallic wordmark shimmer sweep, tap-to-skip, Performance Mode gating.
- **Heavenly Dark Glass UI** — Responsive landscape rail & two-panel Settings (matching `ANGELIC_UI.png`), portrait single-panel drill-down & bottom nav, Light Glass theme, custom accent colors, glow/opacity/animation controls.
- **Home Dashboard** — Real Minecraft installation status, Google Play verification status, detected version, active/total module count, real RAM & refresh-rate telemetry, quick toggles, recent profiles, glowing Launch button.
- **Module Framework (Rust)** — 9 categories, search, category chips, favorites, inline settings, compatibility badges, validation, clamping, reset.
- **HUD Editor** — Live touch drag-and-drop canvas, scale/opacity/text-size sliders, color swatches, lock, reset, named HUD profiles.
- **Profile Manager (Rust)** — Create, rename, duplicate, delete (protects last), activate, set default, validate/import/export JSON, backup recovery.
- **ANGELIC In-Game Overlays** — Watermark, Custom Crosshair (`cross`, `dot`, `halo`, `diamond`), Session Timer, real RAM/RSS telemetry.
- **Preserved Launcher Features** — Multi-version APK import & isolation, `PlayStoreValidator`, Xbox/Microsoft accounts, Worlds/LevelDB/NBT editor, Resource/Behavior Pack manager, `lip` packages, native `.so` mod loader, `:pojav_controls`.

## Native-Hook / Version-Sensitive (Inherited `libinbuiltmods.so`)

- FPS Counter (`fps_display`)
- CPS Counter (`cps_display` — pure touch/button counting)
- Zoom (`zoom`)
- Auto Sprint (`auto_sprint`)
- Snaplook (`snaplook`)
- Gyro Aim (`gyro`)
- FPS Unlocker (`fps_unlocker` — experimental)
- Hotbar Slot Overlay (`hotbar_slot`)
- Perspective Toggle (`camera_perspective`) & Quick Drop (`quick_drop`)

> Note: Native hooks rely on prebuilt signatures from `LeviLauncher-Android`. Minecraft updates may require updated signatures; ANGELIC marks these modules honestly and handles missing hooks gracefully.

## Pack / Script API Required (Cannot Enable Safely on Unmodded Stock MC)

- Coordinates / Biome HUD (`coordinates_hud`) — Use Minecraft's built-in "Show Coordinates" toggle or a Script API Behavior Pack.
- Armor & Potion Status HUD (`armor_status_hud`) — Requires a Resource/Behavior Pack or compatible native mod.
- Fullbright / Night Vision (`fullbright_pack`) — Requires a Resource Pack or Deferred shader.

## Planned

- Built-in ANGELIC Resource Pack generator for custom crosshairs and minimal HUD tweaks.
- Hardware keybind remapping UI wired directly to `InbuiltModManager` keycodes.
- Localized string packs for additional UI languages beyond English.

## Explicitly Excluded / Unsupported

- Hitbox expanders, reach modifiers, killaura, speed/fly hacks, anti-cheat bypasses, packet manipulation, or anything compromising fair multiplayer gameplay.
- Downloading/distributing copyrighted Minecraft APKs or bypassing Play Store/Xbox licensing.
