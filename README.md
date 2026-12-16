# MotoRush (موتوراش)

2D motorcycle stunt racing game for Android — custom physics, 30 levels across 6 biomes,
8 unlockable bikes, garage/upgrades, daily rewards, missions and achievements. Fully offline.
Built with Kotlin + Jetpack Compose + custom Canvas renderer.

**Package:** `com.aistudio.motorush.kxmpzq` · **Version:** 1.0 (versionCode 1) · **minSdk 24 / targetSdk 36**

## Repository layout

```
app/                 Android app source code (Kotlin, Compose, custom game engine)
store-assets/        Icons (FA/EN), 3 gameplay screenshots, store description (FA+EN)
releases/            Prebuilt signed APK (MotoRush-v1.0-release.apk)
my-upload-key.jks    Release signing keystore (see Build section for credentials)
scripts/             Helper scripts (faithful game-renderer screenshot generator)
BUILD.md             Detailed build/run guide for humans and AI assistants
```

## Quick install

Grab the ready APK: [`releases/MotoRush-v1.0-release.apk`](releases/MotoRush-v1.0-release.apk)
and install it on any Android 7.0+ device.

## Quick build (summary)

```bash
export ANDROID_HOME=/path/to/android-sdk
export JAVA_HOME=/path/to/jdk-21          # must include javac (full JDK)
export KEYSTORE_PATH=$PWD/my-upload-key.jks
export STORE_PASSWORD=motorush2026
export KEY_PASSWORD=motorush2026
./gradlew assembleRelease --no-daemon
# output: app/build/outputs/apk/release/app-release.apk
```

See [BUILD.md](BUILD.md) for the full guide, SDK versions, and troubleshooting notes.
