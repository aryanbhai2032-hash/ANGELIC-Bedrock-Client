# Feature Comparison: Flarial Client vs Atlas Client vs ANGELIC

| Feature | Flarial / Atlas Concept | Android Bedrock Feasibility | ANGELIC Implementation |
| --- | --- | --- | --- |
| Custom HUD Editor | Drag/resize/color overlays | Supported (app overlay) | Implemented (`HudEditorScreen` + Rust JSON layouts) |
| Client Watermark & Toasts | Branded overlay & toggle alerts | Supported | Implemented (`AngelicInGameOverlays` + Compose toasts) |
| Custom Crosshair | Style/size/color reticle | Supported (translucent panel) | Implemented (`cross`, `dot`, `halo`, `diamond`) |
| FPS Counter | Frame-rate readout | Native hook (version-sensitive) | Reused `FpsDisplayOverlay` + `FpsMod` |
| CPS Counter | Clicks/taps per second | Supported (input events) | Reused `CpsDisplayOverlay` |
| FPS Unlocker | High refresh cap | Experimental hook | Reused `FpsUnlockerMod` (labeled experimental) |
| Zoom | Smooth FOV zoom | Native hook (version-sensitive) | Reused `ZoomOverlay` + `ZoomMod` |
| Auto Sprint | Automatic sprint | Native hook (version-sensitive) | Reused `AutoSprintOverlay` + `AutoSprintMod` |
| Snaplook / Freelook | Rear/free camera | Native hook (version-sensitive) | Reused `SnaplookOverlay` + `SnaplookMod` |
| Keystrokes HUD | WASD/mouse display | Hardware/virtual keys only | Registered (`hardware_key_only`) |
| Session Timer & RAM Stats | Play timer & memory | Supported (Android / Linux `/proc`) | Implemented in Rust `angelic-performance` |
| Profiles (CRUD/JSON) | Multiple saved setups | Supported | Implemented in Rust `angelic-profiles` |
| Coordinates / Biome / Armor / Potion HUD | Live game telemetry | Requires Script API / Pack / Native Mod | Honestly flagged `pack_or_script_required` |
| Fullbright / Sky / Motion Blur | World visuals | Resource Pack / Deferred only | Honestly flagged `pack_or_script_required` |
| Cheats / Exploits / Packet Hacks | Excluded | Prohibited | Never implemented |

> Zero source code, proprietary branding, or assets were copied from Flarial Client or Atlas Client.
