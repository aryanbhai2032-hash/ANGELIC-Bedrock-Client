# Feature Comparison: Flarial Client vs Atlas Client vs ANGELIC (v2.1.0)

Honest comparison of publicly documented features from **Flarial Client** and **Atlas Client** versus what is technically supported, safe, and implemented on **Minecraft: Bedrock Edition / Pocket Edition for Android (`arm64-v8a`)** in **ANGELIC v2.1.0**.

| Feature | Flarial / Atlas Concept | Android Bedrock Feasibility | ANGELIC v2.1.0 Status |
| --- | --- | --- | --- |
| **In-World HUD Editor** | Live drag, resize, opacity, color & toggle over gameplay | Supported (app overlay) | **Repaired & Unified** (`AngelicInGameOverlays` IDLE/EDITING state machine, Undo/Redo, Cancel revert, Save, Done, Reset, Reset All, element selector strip) |
| **Floating Menu & Button** | Compact draggable in-game button & module drawer | Supported (app overlay) | **Upgraded** (dark-glass violet emblem, saved normalized position surviving rotation, Master ON/OFF, Auto-Pause via `PreloaderInput`, Manual Hide/Show) |
| **Persistent Glass Blur & Bloom** | Modern translucent client shell with lighting accents | API 31+ `RenderEffect` blur / API 28–30 frosted fallback | **Implemented** (`AngelicPersistentBackdrop` mounted outside tab `Crossfade`, with Blur/Bloom ON/OFF, intensity sliders, Transparency, Low Perf Mode) |
| **Startup Branding & Icon** | Cohesive splash sequence & adaptive icon | Supported | **Implemented** (6-stage winged-`A` halo splash obeying Reduced Motion, adaptive round/square icon) |
| **Client Watermark & Toasts** | Branded overlay & toggle notifications | Supported | **Implemented** (`AngelicInGameOverlays` + Compose toasts) |
| **Custom Crosshair** | Style, size, opacity, color & position | Supported (translucent panel) | **Implemented** (`cross`, `dot`, `halo`, `diamond`; draggable + Center button in HUD Editor) |
| **FPS Counter** | Live frame-rate readout | Native hook (version-sensitive) | **Reused & Synced** (`FpsDisplayOverlay` + `FpsMod`, editable position/opacity/toggle in HUD Editor) |
| **CPS Counter** | Clicks/taps per second readout | Supported (input events) | **Reused & Synced** (`CpsDisplayOverlay`, editable position/opacity/toggle in HUD Editor) |
| **FPS Unlocker** | High refresh-rate cap unlock | Experimental native hook | **Reused** (`FpsUnlockerMod`, labeled experimental) |
| **Zoom** | Smooth FOV camera zoom | Native hook (version-sensitive) | **Reused** (`ZoomOverlay` + `ZoomMod`) |
| **Auto Sprint** | Toggleable sprint assist | Native hook (version-sensitive) | **Reused** (`AutoSprintOverlay` + `AutoSprintMod`) |
| **Snaplook / Freelook** | Quick rear/free camera look | Native hook (version-sensitive) | **Reused** (`SnaplookOverlay` + `SnaplookMod`) |
| **Keystrokes HUD** | WASD / mouse click display | Hardware / virtual keys only | **Registered** (`hardware_key_only`) |
| **Session Timer & RAM Telemetry** | Play duration & memory readout | Supported (Android / Linux `/proc`) | **Implemented** in Rust `angelic-performance` |
| **Profiles (CRUD / JSON)** | Multiple saved module + HUD setups | Supported | **Implemented** in Rust `angelic-profiles` with schema validation & backup restore |
| **Module Library & Settings** | Searchable categories, favorites, responsive settings | Supported | **Upgraded** (7-tab shell, 7 Settings categories, compact LAVA-phone responsive layout) |
| **Coordinates / Biome / Armor / Potion HUD** | Live internal player/world telemetry | Requires Script API / Resource Pack / Native Mod | **Honestly Flagged** (`pack_or_script_required` — no fake values) |
| **Fullbright / Sky / Motion Blur** | World shader/lighting tweaks | Resource Pack / Deferred Rendering only | **Honestly Flagged** (`pack_or_script_required`) |
| **Cheats / Exploits / Packet Hacks** | Excluded | Prohibited | **Never Implemented** |

> Zero proprietary source code, branding, or assets were copied from Flarial Client or Atlas Client. All third-party open-source attributions are preserved in `NOTICE` and `LICENSE`.
