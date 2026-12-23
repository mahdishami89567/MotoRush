# MotoRush — Build & Run Guide

This file is written so a human OR an AI assistant can rebuild, sign and run the project
from scratch without any extra context.

## 1. Requirements

| Tool | Version | Notes |
|---|---|---|
| JDK | 21 (full JDK, must contain `javac`) | A JRE-only Java will fail `compileReleaseJavaWithJavac` |
| Android SDK | Platform **android-36**, Build-Tools **36.0.0**, Platform-Tools | `sdkmanager "platforms;android-36" "build-tools;36.0.0" "platform-tools"` |
| Gradle | 9.3.1 (via included wrapper `./gradlew`) | No local install needed |
| Kotlin | 2.3.21 (already pinned in `gradle/libs.versions.toml`) | The original `2.4.21` does not exist on Maven yet |

## 2. Environment variables

```bash
export ANDROID_HOME=/path/to/android-sdk     # SDK location
export JAVA_HOME=/path/to/jdk-21             # full JDK with javac
export KEYSTORE_PATH=$PWD/my-upload-key.jks  # release keystore (committed to this repo)
# Set STORE_PASSWORD and KEY_PASSWORD in a private environment.
# For an unsigned APK use -PlocalSigning=true.
# To update the original com.aistudio.motorush.kxmpzq APK add -PlegacyPackage=true.
# key alias is fixed in app/build.gradle.kts: "upload"
```

## 3. Build

```bash
./gradlew assembleRelease --no-daemon
# -> app/build/outputs/apk/{myket,bazaar}/release/
```

Debug build (signs with the repo-free debug config; no env vars needed):

```bash
./gradlew assembleDebug --no-daemon
# -> app/build/outputs/apk/{myket,bazaar}/debug/
```

Unit tests: `./gradlew test` · Install on a connected device: `./gradlew installDebug`

## 4. Notes for AI assistants / CI

- Dependencies resolve from Google and Maven Central.
- The `com.google.devtools.ksp` plugin was removed (it was unused — Room/Moshi are
  commented out) because its pinned version was not resolvable.
- The `google-services` plugin uses `MissingGoogleServicesStrategy.WARN` and
  `googleServices.missing.passthrough=true`, so no `google-services.json` is required.
- The secrets plugin reads `.env` (an empty `.env` works; see `.env.example`).
- Signing: `signingConfigs.release` reads the env vars above. **`my-upload-key.jks` is the
  store signing key — never lose it**, otherwise stores (Myket/CafeBazaar) will reject
  updates. Keep signing credentials private.
- If Maven Central rate-limits you (429), retry with backoff or re-enable the mirrors.

## 5. Verify a built APK

```bash
$ANDROID_HOME/build-tools/36.0.0/apksigner verify --print-certs app-release.apk
# expected signer CN: MotoRush, OU: Game, O: MotoRush, L: Tehran
$ANDROID_HOME/build-tools/36.0.0/aapt dump badging app-release.apk | head -3
# expected package: ir.MotoRush (or com.aistudio.motorush.kxmpzq with -PlegacyPackage=true) versionCode=5 versionName=2.0
```

## 6. Store screenshots (no emulator needed)

`scripts/render_real_game.py` is a faithful Python port of `GameRenderer.kt` +
`TrackBuilder.kt` + `GameCamera.kt` (real terrain math, real colors from
`LevelEnvironment.kt`, real bike drawing, real HUD design). It reproduces pixel-accurate
in-game frames:

```bash
pip install pillow numpy arabic-reshaper python-bidi
python3 scripts/render_real_game.py
```

For *real* device captures, install `app-debug.apk` on a device/emulator and screenshot
while playing — the game renders the same shapes as the script.

## 7. Game facts (for store listing)

- 130 levels / 6 biomes: Green Hills, Desert Ride, Snow Mountains, Sunset Valley,
  Forest Adventure, Neon City (5 levels each)
- 16 motorcycles including the Kavir 450, Shahin 800 and Azarakhsh E.
- Render the catalog and check camera framing with
  `./gradlew :app:testMyketDebugUnitTest -PlocalSigning=true --tests com.example.BikeRenderTest`.
  The output image is written to `app/build/bikes.png`.
- Controls: hold right half = gas, left half = brake (GameScreen touch zones)
- Save/progress: DataStore (`PlayerDataStore`), leaderboard repository included
