# Building ANGELIC

## Prerequisites

- **Git** (with recursive submodules)
- **JDK 21** (OpenJDK / Temurin)
- **Android SDK** (`compileSdk 36`, `targetSdk 35`, `build-tools;35.0.0`)
- **Android NDK** `28.2.13676358`
- **CMake** `3.22.1` or newer
- **Rust stable** + `aarch64-linux-android` target (`rustup target add aarch64-linux-android`)

## Clone

```bash
git clone --recurse-submodules https://github.com/aryanbhai2032-hash/ANGELIC-Bedrock-Client.git
cd ANGELIC-Bedrock-Client
```

## Build Steps

### 1. Run Rust Host Tests

```bash
cargo test --workspace --manifest-path rust/Cargo.toml
```

### 2. Cross-Compile `libangelic_core.so` (ARM64, 16 KB page-aligned)

```bash
NDK_BIN="$ANDROID_HOME/ndk/28.2.13676358/toolchains/llvm/prebuilt/linux-x86_64/bin"
CARGO_TARGET_AARCH64_LINUX_ANDROID_LINKER="$NDK_BIN/aarch64-linux-android28-clang" \
CC_aarch64_linux_android="$NDK_BIN/aarch64-linux-android28-clang" \
AR_aarch64_linux_android="$NDK_BIN/llvm-ar" \
RUSTFLAGS="-C link-arg=-Wl,-z,max-page-size=16384" \
cargo build --manifest-path rust/Cargo.toml --package angelic-android-bridge --target aarch64-linux-android --release

cp rust/target/aarch64-linux-android/release/libangelic_core.so \
   app/src/main/jniLibs/arm64-v8a/libangelic_core.so
```

### 3. Configure `local.properties`

```properties
sdk.dir=/path/to/android-sdk
# Optional: supply your own CurseForge API key
# curseforge.api_key=YOUR_KEY
```

### 4. Build & Test Android App

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

Optional release build (unsigned unless keystore signing is configured):

```bash
./gradlew :app:assembleRelease
```

## Optional Third-Party SDKs

- **Firebase** (`google-services` + Crashlytics + Messaging): Place your own `app/google-services.json` (package name `org.levimc.launcher`) to enable Firebase plugins. When absent, ANGELIC builds cleanly offline and uses local `xCrash` crash logs.
- **Discord Social SDK**: Place `discord_partner_sdk.aar` in `app/libs/` and set `application_id` in `discord.properties`. When absent, Discord Rich Presence reports unavailable cleanly.

## Troubleshooting

- **`libangelic_core.so` missing**: Run step 2 above.
- **CMake `FetchContent` fails**: The first native build of `preloader` downloads `nlohmann_json`, `boost_pfr`, `magic_enum`, `fmt`, and `lunasvg` from GitHub. Ensure outbound HTTPS access on the first build.
- **Missing NDK / CMake**: Install `ndk;28.2.13676358` and `cmake;3.22.1` via Android Studio SDK Manager or `sdkmanager`.
