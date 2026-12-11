# Twinstall

[![CI](https://github.com/poudigne/Twinstall/actions/workflows/ci.yml/badge.svg)](https://github.com/poudigne/Twinstall/actions/workflows/ci.yml)

A curated downloader and installer for games and apps recompiled for the **Retroid Pocket Duo** (Android 16), with a focus on titles that use its second screen.

Think [Obtainium](https://github.com/ImranR98/Obtainium), but with a curated catalog, built for a dual-screen handheld and a controller.

> **Status:** early development. The app currently shows a launch screen only. See the [project plan](docs/PROJECT_PLAN.md) for the roadmap.

## Building

Requirements: Android Studio (it bundles the JDK) with the Android SDK installed. `JAVA_HOME` and `ANDROID_HOME` must be set, or a `local.properties` file must contain `sdk.dir`.

```sh
./gradlew assembleDebug        # APK in app/build/outputs/apk/debug/
./gradlew testDebugUnitTest    # unit tests
./gradlew lint                 # Android lint
```

Install on a connected device or emulator:

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Contributing

Features are planned with [OpenSpec](https://github.com/Fission-AI/OpenSpec). See `openspec/` and the [project plan](docs/PROJECT_PLAN.md).

Twinstall never distributes ROMs, BIOS files or copyrighted game assets. Catalog entries only describe what you need to supply yourself.
