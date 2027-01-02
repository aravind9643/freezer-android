# Freezer: App Freezer for Android

<p align="center">
  <img src="store-assets/icon.png" alt="Freezer app icon" width="128" />
</p>

![Freezer feature graphic](store-assets/feature-graphic.png)

Freezer puts the apps you rarely use on ice. They stay installed and keep their data, but they can't run, notify you or use battery until you open them. Built with **Jetpack Compose** and **Material 3 Expressive**. No ads, no tracking, and it goes online only when you check for an update.

## Screenshots

| Home | Add apps | Auto-freeze | Access | Dark theme |
| :---: | :---: | :---: | :---: | :---: |
| ![Home](store-assets/screenshot-1-home.png) | ![Add apps](store-assets/screenshot-2-add.png) | ![Auto-freeze](store-assets/screenshot-3-auto-freeze.png) | ![Access](store-assets/screenshot-4-access.png) | ![Dark theme](store-assets/screenshot-5-home-dark.png) |

The apps in the screenshots are made up.

## Features

- **A short tour**: the first start shows how Freezer works, with an app you can freeze and defrost right there, and leads into setting up access. **Settings > Show the tour again** replays it
- **Freeze and defrost**: one app at a time, or everything with one tap
- **Tap to open**: a frozen app is defrosted and opened in one step
- **Auto-freeze**: apps freeze again after the screen turns off, with a delay you choose
  - Can skip while charging, apps with notifications, and the app you were just using
  - Starts again by itself after a restart
- **Three ways in**: Shizuku, root or device owner
- **Home screen shortcuts**: for single apps, "Freeze all" and "Defrost all", with optional double-tap actions
- **Safer with system apps**: marks the ones your phone is likely to need and asks before freezing them
- **Backup and restore**: save your app list to a file
- **App lock** (optional): fingerprint, face or screen lock before Freezer opens. While it's on, launcher shortcuts and the recent apps screen don't show which apps are frozen
- **Material 3 Expressive**: the same look as my other apps through [android-core](https://github.com/aravind9643/android-core), with light, dark and black themes, accents, palettes, fonts, wallpaper colors on Android 12+, reduce motion, a themed icon, and layouts for phones and tablets
- **Updates in the app**: **Settings > Updates** checks this repository's releases and installs the APK for your phone's processor

## Installation

Download `Freezer-<version>-universal.apk` from the [Releases](https://github.com/aravind9643/freezer-android/releases) page. It runs on Android 8.0 (API 26) and newer, on every processor type. If you'd rather have an APK for one architecture, `arm64-v8a` fits almost every current phone, but it's only slightly smaller.

> **Coming from an older build (app ID dev.aravind.freezer)?** This one is `io.aravind9643.freezer`, so it installs as a separate app and can't take over the old one's list or settings. Apps stay frozen even after the old Freezer is uninstalled, so first open the old Freezer and use **Settings > Defrost all apps** (and, if you set it as device owner, **Settings > Uninstall Freezer**, which gives that up). Then install this one, set up access again, and uninstall the old one.

## Setup

Android only lets trusted tools disable apps, so Freezer needs one of these. Open **Settings > Access** in the app to set it up.

### Shizuku (best for most phones)

1. Install [Shizuku](https://shizuku.rikka.app/) and start its service.
2. In Freezer, open **Access** and tap **Allow Freezer**.

### Root

Allow Freezer when your root manager asks.

### Device owner

1. Remove every account in **Settings > Accounts**. You can add them back afterwards.
2. Turn on USB debugging and connect the phone to a computer.
3. Run:

   ```bash
   adb shell dpm set-device-owner io.aravind9643.freezer/.admin.FreezerDeviceAdminReceiver
   ```

> To remove Freezer, use **Settings > Uninstall Freezer** in the app. It defrosts everything first. Uninstalling another way can leave apps frozen.

## Tech stack

| Layer | Technology |
| :--- | :--- |
| UI | Jetpack Compose (BOM `2026.12.00`), Material 3 Expressive (`1.5.0`), Navigation Compose, [android-core](https://github.com/aravind9643/android-core) `1.1.0` (theme, components, motion, intro, app lock, formatting, updater) |
| Architecture | ViewModel, Kotlin Coroutines and StateFlow |
| Freezing | `DevicePolicyManager`, root shell, Shizuku `13.1.5` |
| Tests | JUnit, Robolectric, Roborazzi |
| Build | android-core's `io.aravind9643.android-app` Gradle plugin and `core` version catalog (AGP `9.5.3`, Kotlin `2.5.0`, `compileSdk 37.2`, `targetSdk 36`, R8), Gradle `9.9.4` |

## Project structure

The code follows [android-core's app structure](https://github.com/aravind9643/android-core#app-structure), shared by all my apps:

```
io.aravind9643.freezer/
  FreezerApplication.kt   makes the AppGraph
  MainActivity.kt         theme, app lock, AppRoot
  ShortcutActivity.kt     runs home screen shortcuts
  admin/                  the device-owner receiver
  app/                    AppGraph, AppRoot (navigation and the tour), FreezerViewModel
  data/                   model/, prefs/, local/ (backups), repository/ (AppManager: freezing, access, app lists)
  feature/                home, add, access, autofreeze, shortcuts, settings, help, intro
  ui/components/          AppTile, FrostIcon, PageColumn
  service/                auto-freeze service, boot receiver, notification listener
  util/                   Shizuku, shell, shortcuts, package names, system settings
```

`ShortcutActivity`, `admin.FreezerDeviceAdminReceiver` and `service.FreezerNotificationListener` keep their names: Android stores them in pinned shortcuts, the device-owner setting and notification access.

## Building

You need JDK 21 or newer and the Android 37.2 SDK platform.

```bash
./gradlew testDebugUnitTest assembleDebug
```

APKs land in `app/build/outputs/apk` as `Freezer-<version>-<architecture>.apk`, for release builds. The architecture is `arm64-v8a`, `armeabi-v7a`, `x86_64`, `x86`, or `universal` for all of them.

### Signing a release

Create `keystore.properties` in the project folder. Git ignores it.

```properties
storeFile=app/release-key.jks
storePassword=...
keyAlias=...
keyPassword=...
```

On GitHub Actions, set the secrets `RELEASE_KEYSTORE_BASE64`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS` and `RELEASE_KEY_PASSWORD`. Pushing a tag like `v1.0.0` then builds, tests and publishes the APKs through [android-core's shared release workflow](https://github.com/aravind9643/android-core#releases), with notes from `.github/release-notes/v<version>.md`. Without the secrets, nothing is published.

## Privacy

Everything stays on your phone. Freezer only contacts GitHub when you check for an update. See the [privacy policy](PRIVACY_POLICY.md).
