# Contributing to ANGELIC

Thank you for helping improve **ANGELIC**!

## Guidelines

1. Respect Apache-2.0 (`LICENSE` / `NOTICE`), LGPL-3.0-or-later (`pojav_controls/`), and MPL-2.0 (`worldtools/`).
2. Keep `applicationId "org.levimc.launcher"` (required by prebuilt `libgxcore.so` `JNI_OnLoad`) and keep `org.levimc.launcher.core.mods.inbuilt.nativemod.*`, `org.levimc.launcher.preloader.*`, and `com.mojang.minecraftpe.*` package names unchanged so prebuilt native JNI symbols stay valid.
3. Never commit API keys, keystores, `google-services.json`, or copyrighted Minecraft APKs.
4. No cheats, exploits, packet manipulation, or anti-cheat bypasses.
5. Do not add fake buttons, stub toggles, or fabricated telemetry.
6. Verify your changes before opening a pull request:
   - `python3 scripts/apply_submodule_jni_guards.py`
   - `python3 scripts/validate_release_content.py`
   - `cargo test --workspace --manifest-path rust/Cargo.toml`
   - `./gradlew :app:testDebugUnitTest :app:assembleDebug`
