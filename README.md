<h1 align="center">Scrolless (Instagram Reels Edition)</h1>
<h3 align="center">Offline Instagram Reels Blocker with 15-Minute Auto-Resuming Pause</h3>

<p align="center"><img src="art/app_logo.png" alt="Scrolless" height="256"></p>
<p align="center">
  <br/>
  <a href="https://opensource.org/license/gpl-3"><img src="https://img.shields.io/badge/License-GPL_3.0-blue.svg?color=3F51B5&style=for-the-badge&label=License&logoColor=000000&labelColor=ececec" alt="License: GPL-3.0"></a>
  <br/>
</p>

**Scrolless (Instagram Reels Edition)** is a modified, offline-only fork of [Scrolless](https://github.com/DuarteBarbosaDev/Scrolless) focused specifically on blocking **Instagram Reels** while keeping direct messages usable and providing a **15-minute auto-resuming pause toggle**.

Using Android's accessibility permissions, the app detects and closes Reels whenever they appear on screen. Because accessibility access is sensitive, this project is 100% open-source under **GNU GPL-3.0** and removes all network permissions (`INTERNET` and `ACCESS_NETWORK_STATE`).

## Attribution & License Notice (GNU GPL-3.0)

This repository is a modified derivative work licensed under the **GNU General Public License v3.0** ([LICENSE](LICENSE)):

- **Original upstream project:** [DuarteBarbosaDev/Scrolless](https://github.com/DuarteBarbosaDev/Scrolless)
- **Instagram Reels fork base:** [kaanbynd/Scrolless](https://github.com/kaanbynd/Scrolless) (`instagram-reels-only` branch)
- **Modified by this fork (`2026-12-13`, `audit-fixes`):** Hardened accessibility/backup security, fixed Instagram Reels & DM exemption edge cases, restored unit test compatibility, and added a 15-minute auto-resuming Pause/Resume toggle.

## Features

- **Instagram Reels Blocker (`Block All`)**
  Automatically exits Instagram Reels using Android's Accessibility Service while ignoring normal feed/explore browsing.
- **15-Minute Auto-Resuming Pause Toggle**
  Temporarily pauses blocking for 15 minutes with a live countdown (`Resume` / `Pause`), then automatically re-enables `Block All` when the timer expires (or immediately if you tap `Resume`).
- **Keep Videos Sent in DMs**
  Exempts Reels opened directly inside Instagram DMs (enabled by default), including when the soft keyboard is open to type a reply.
- **Optional Stories Blocking**
  Allows optionally including Instagram Stories in blocking via Settings.
- **Offline & Privacy-Focused**
  - `INTERNET` and `ACCESS_NETWORK_STATE` permissions removed at manifest level (`tools:node="remove"`).
  - Accessibility Service `packageNames` permanently scoped to `com.instagram.android`.
  - Android Backup disabled (`android:allowBackup="false"`).
- **Local Usage Tracking**
  Tracks Reels session durations locally on-device with Room (no telemetry, no ads, no analytics).

## Changes Over Upstream & `kaanbynd/Scrolless` (`2026-12-13`)

- **Security & Privacy Hardening:**
  - Permanently restricted `ScrollessBlockAccessibilityService` `packageNames` to `BlockableApp.ENABLED` (`com.instagram.android`) and guarded foreground activity tracking against non-target packages.
  - Set `android:allowBackup="false"` in `app/src/main/AndroidManifest.xml`.
  - Fixed `android:settingsActivity` in `accessibility_service_config.xml` to `com.scrolless.app.ui.MainActivity`.
  - Updated `.github/workflows/instagram-apk.yaml` to run `./gradlew spotlessCheck test` and reject APKs containing either `INTERNET` or `ACCESS_NETWORK_STATE`.
- **Instagram Reels Reliability Fixes:**
  - Kept `BlockableApp.resolvePackage()` pure and moved `BlockableApp.ENABLED` filtering into `ContentScanner` so existing domain/scanner unit tests continue passing.
  - Tied `SessionTracker` open/close boundaries to `contentSession` lifecycle, added `BlockAll` fast-path without pre-block SQLite lag, and re-scheduled periodic checks after `GLOBAL_ACTION_BACK` for reliable retry/backoff.
  - Fixed DM Reels cold-start race in `UserSettingsStoreImpl` and preserved DM exemption while the soft keyboard (`TYPE_INPUT_METHOD`) is open.
  - Added Room `MIGRATION_12_13` and cleaned up disabled `Daily Limit` / `Time Interval` UI controls and EN/TR strings.
- **15-Minute Auto-Resuming Pause Toggle:**
  - Added a `Pause` / `Resume` toggle in `TodayBlockingControls`, `HomeViewModel`, `HomeScreen`, and `ScrollessBlockAccessibilityService` with a 15-minute automatic re-enable countdown.

## Building from Source

Requirements: JDK 17+ (or Android Studio bundled JBR) and Android SDK.

```bash
./gradlew spotlessCheck test :app:assembleOssRelease
```

The unsigned/debug-signed OSS release APK is generated at `app/build/outputs/apk/oss/release/app-oss-release.apk` (`applicationId`: `com.kaanbynd.reelsblock`). For personal long-term installs, sign the release build with your own keystore via Android Studio or `ANDROID_RELEASE_KEYSTORE_*` environment variables.

## Troubleshooting

**Scrolless stops working or Android says the service is "not working"**

Some phones stop apps running in the background when you clear them from recent apps. This takes the accessibility service down with them. Scrolless shows a warning when this happens. To fix it:

1. Open Accessibility settings, then turn Scrolless off and on again.
2. Tap **Allow background activity** in Scrolless and confirm the system popup. On some phones you also need to allow background activity in the phone's own settings:
   - **Xiaomi / Redmi / POCO (MIUI, HyperOS):** turn on **Autostart** and set Battery saver to **No restrictions**.
   - **Huawei / Honor:** in App launch, set Scrolless to **Manage manually** with Auto-launch and Run in background turned on.
   - **Oppo / Realme / OnePlus:** turn on **Allow auto launch** and **Allow background activity**.
   - **Vivo / iQOO:** turn on **Auto-start** and **Allow high background power consumption**.
   - **Samsung:** set battery usage to **Unrestricted** and remove Scrolless from **Sleeping apps**.

More device-specific tips are at [dontkillmyapp.com](https://dontkillmyapp.com).

## Architecture & Credits

- Scrolless app architecture is inspired by the Google open source project [Jetcaster](https://github.com/android/compose-samples/tree/main/Jetcaster), published under the [Apache License](https://github.com/android/compose-samples/blob/main/LICENSE).
- Some icons used in this app are obtained from [Icons8](https://icons8.com).
