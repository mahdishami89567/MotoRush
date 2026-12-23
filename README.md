# MotoRush (موتوراش)

2D motorcycle stunt racing game for Android — custom physics, 30 levels across 6 biomes,
15 motorcycles, including two free starter bikes, garage/upgrades, daily rewards, missions and achievements. Fully offline.
Built with Kotlin + Jetpack Compose + custom Canvas renderer.

**Package:** `ir.MotoRush` or `com.aistudio.motorush.kxmpzq` with `-PlegacyPackage=true` · **Version:** 1.2 (versionCode 3) · **minSdk 24 / targetSdk 36**

## Repository layout

```
app/                 Android app source code (Kotlin, Compose, custom game engine)
store-assets/        Icons (FA/EN), 3 gameplay screenshots, store description (FA+EN)
releases/            Prebuilt signed APK (MotoRush-v1.0-release.apk)
my-upload-key.jks    Release signing keystore
scripts/             Helper scripts (faithful game-renderer screenshot generator)
BUILD.md             Detailed build/run guide for humans and AI assistants
```

## Quick install

Archived English version 1.0: [`releases/MotoRush-v1.0-release.apk`](releases/MotoRush-v1.0-release.apk)
Build 1.2 below for the Persian interface, Myket actions and redesigned motorcycles.

## نسخهٔ ۱.۲

در گاراژ با کشیدن انگشت یا دکمه‌های دو طرف نام موتور، بین ۱۵ مدل جابه‌جا شوید.
کویر ۴۵۰ و MT-09 رایگان هستند. شاهین ۸۰۰ با ۱۶۰ سکه و آذرخش E با ۳۰۰ سکه باز می‌شوند.
برای دیدن راننده، زبانهٔ «لباس و جلوه‌ها» را انتخاب کنید.
دوربین در سرعت بالا و هنگام پرش عقب می‌رود تا مسیر بیشتری دیده شود.

## Quick build (summary)

```bash
export ANDROID_HOME=/path/to/android-sdk
export JAVA_HOME=/path/to/jdk-21          # must include javac (full JDK)
export KEYSTORE_PATH=$PWD/my-upload-key.jks
# Set STORE_PASSWORD and KEY_PASSWORD in a private environment.
# For an unsigned APK use -PlocalSigning=true.
# To update the original com.aistudio.motorush.kxmpzq APK add -PlegacyPackage=true.
./gradlew assembleRelease --no-daemon
# output: app/build/outputs/apk/release/app-release.apk
```

See [BUILD.md](BUILD.md) for the full guide, SDK versions, and troubleshooting notes.
