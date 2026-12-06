# Ultimate Settings

**A transparent Android control center for the framework values your phone already owns.**

Curated settings, reviewed tweaks, reversible presets, live system telemetry and a real privilege model — built with Kotlin, Jetpack Compose and Material 3 Expressive.

[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)](#requirements)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

<table>
  <tr>
    <td><img src="docs/screenshots/home.png" width="250" alt="Home screen"></td>
    <td><img src="docs/screenshots/explore.png" width="250" alt="Curated settings explorer"></td>
    <td><img src="docs/screenshots/tweaks.png" width="250" alt="Tweak studio"></td>
  </tr>
  <tr>
    <td><img src="docs/screenshots/developer-sheet.png" width="250" alt="Developer options editor with direct write access"></td>
    <td><img src="docs/screenshots/monitor.png" width="250" alt="Live monitor"></td>
    <td><img src="docs/screenshots/access.png" width="250" alt="Shizuku and ADB access screen"></td>
  </tr>
</table>

> Tested on an Android 14 (SDK 34) Pixel emulator. Compiled against SDK 36, minimum SDK 26.
> This is a working control surface, not a design mockup. Unsupported keys say so; failed writes stay failed.

---

## Why this exists

Android exposes hundreds of framework keys, but most of them are buried, renamed by OEMs, or write-protected. Existing tools often fall into two camps: rooted kernel editors that are risky and device-specific, or clean-looking mockups that toggle a local boolean and call it a feature.

Ultimate Settings takes a narrower, verifiable path:

- **Curated, not scraped.** 79 high-value framework keys with namespaces, types, ranges, choices, risk, warnings and API-level support.
- **Verified, not optimistic.** Every write is read back from the content provider. A shell exit code alone is never treated as success.
- **Reversible by default.** Successful writes capture the previous value in a local Room history and can be restored.
- **Honest about access.** Shizuku and a one-time ADB grant are separate, clearly explained paths. Root is detected and never requested.

## What is real

| Claim | How it is enforced |
| --- | --- |
| Live values | Read from `Settings.System`, `Settings.Global` and `Settings.Secure` through the content resolver. Absent keys display as **Not set**, not as invented defaults. |
| Successful writes | The value is read again and compared with the requested value, including boolean/numeric normalization. |
| Failure reporting | Permission errors, unavailable hardware, absent keys and OEM-protected values are surfaced as failures or skips with a reason. |
| Presets | Every action is previewed with its current value, target, risk, writability and whether it is already at target. No-op writes are marked and skipped. |
| Undo | Every successful change stores its previous value; History offers a one-tap restore through the same verified write path. |
| Access status | Shizuku binder state, UID, version and permission state are read from the Shizuku API, not hard-coded. |
| Monitor | CPU, RAM, storage, battery, thermal, uptime and network counters come from public Android frameworks. Metrics the kernel withholds are shown as **Restricted**. |

## Features

### Explore
- Search across titles, keys, descriptions and keywords, with exact/prefix ranking.
- Category chips, **On this device** and **Hidden gems** filters, favorites and risk labels.
- Per-setting editor with typed controls, current value, framework key, access method and API requirements.
- Read-only catalog entries remain readable and explain why they cannot be changed.

### Tweak Studio
- 40 purpose-built adjustments across Display, Animation, Performance, Battery, Network and UI.
- **For you**, **Available** and **Applied** views, powered by live values rather than local toggles.
- Apply sheet shows current → target and risk, warns when already applied and disables a no-op write.
- Nothing is written until the reviewed action is explicitly confirmed.

### Presets
- 8 built-in profiles: Ultimate Smooth, Performance Mode, Battery Saver, Gaming Mode, Privacy Mode, Minimal UI, Developer Setup and Original Android.
- Preview reports exactly what will change, what is already at target and what this device cannot expose.
- Custom presets built from reviewed catalog settings.
- High-risk presets inherit the highest risk of their actions and require confirmation.

### Laboratories
- **Display lab:** resolution, density, night mode, refresh-rate readings and verified overrides where the device allows them.
- **Motion studio:** animation scales and reduced-motion controls.
- **Performance lab:** RAM, storage, thermal state, CPU time where available, and rendering hints.
- **Battery lab:** battery state, saver controls and power-related framework keys.
- **Network lab:** transport state, DNS mode, private DNS and radio diagnostics.
- **Sound lab:** stream volumes/routing and DND-related settings.
- **Notification center:** listener health, channel activity and notification-related framework keys.
- **Developer lab:** developer options, animation scales, pointer location, show taps and shell output.

### System tools
- **App manager:** query installed packages, disable/enable and force-stop with Shizuku, with explicit confirmations.
- **Firmware scanner:** reports which namespace keys this OEM build exposes and whether root binaries exist (without using them).
- **Privacy center:** sensors, device admins, accessibility services and notification access.
- **Automation:** WorkManager-backed rules evaluated at Android's periodic minimum, with the same verified write path and an audit trail.
- **History & backup:** Room-backed change history, JSON backup via the system document picker, import preview and verified restore.

### Appearance and navigation
- Ten themes: Dynamic, Light, Dark, Pure Black AMOLED, Midnight, Graphite, Ocean, Violet, Emerald and Custom accent.
- Material 3 Expressive typography, cards, pills and motion; reduced-motion preference respected.
- Adaptive `NavigationBar` on phones and `NavigationRail` on wider windows.
- Global search across settings, tweaks and presets.

## Architecture

```text
app/
  Compose UI, navigation, AppViewModel, manual AppContainer
core/designsystem/
  Material 3 theme, expressive components, formatters
core/model/
  Setting catalog, tweak database, presets, backup/automation models
core/system/
  ContentResolver settings access, Shizuku manager/service, device, app, privacy and lab providers
core/data/
  Room database, repositories, preset engine, backup manager, WorkManager automation
```

- **Pattern:** MVVM with a single `AppViewModel`, repository interfaces and `StateFlow` UI state.
- **DI:** manual `AppContainer`; no annotation-processing DI framework.
- **Persistence:** Room for history, presets and automation rules; DataStore for appearance preferences.
- **Privilege:** Shizuku UserService over a small AIDL interface, or direct writes with `WRITE_SECURE_SETTINGS` + `WRITE_SETTINGS` app-op.
- **Background work:** WorkManager periodic worker; no foreground daemon and no boot receiver.
- **Local only:** the app declares no `INTERNET` permission and makes no network requests.

## Requirements

- Android 8.0 (API 26) or newer.
- Android Studio with JDK 17, Android SDK 36 and platform tools for building.
- For privileged writes: Shizuku **or** a one-time ADB grant. Root is not required or used.

## Build

```bash
git clone https://github.com/realeo1704-a11y/ultimate-settings.git
cd ultimate-settings
./gradlew :app:assembleDebug
```

On Windows use `gradlew.bat`. The APK is written to:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Install it with:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

A prebuilt **debug-signed** APK is attached to the GitHub Releases page. Debug builds are installable but not Play Store release artifacts.

## Access setup

### Shizuku (recommended for app control and shell-backed labs)

1. Install [Shizuku](https://shizuku.rikka.app/) from its official site.
2. Start Shizuku using wireless debugging or ADB. Follow its [setup guide](https://shizuku.rikka.app/guide/setup/).
3. Open **Ultimate Settings → More → Privileged access**.
4. Grant the Shizuku permission request when prompted.
5. Tap **Start shell service**. The app binds its own user service; Shizuku keeps running independently.
6. The access screen should show **READY**, UID 2000 and the live Shizuku version. Use **Verify with id** for a shell round-trip.

Shizuku is optional, user-installed and never bundled with this app.

### One-time ADB grant (settings writes without Shizuku)

```bash
adb shell pm grant com.ultimate.settings android.permission.WRITE_SECURE_SETTINGS
adb shell appops set com.ultimate.settings android:write_settings allow
```

Both lines are required: the first unlocks Global/Secure namespace writes, the second unlocks `Settings.System`. Return to the access screen and tap **Recheck access**.

This grant survives app updates and reboots until the app is uninstalled or the permission is revoked. It does **not** unlock package management, display overrides or shell commands — those need Shizuku. You can use both paths at once.

### No privilege

Without either path the app still reads and explains the catalog, but protected namespace writes remain read-only. The UI shows the actual writability instead of pretending every row is editable.

## Verification model

1. Validate the target against the catalog type, range and choices.
2. Capture the previous value.
3. Write through Shizuku when connected, otherwise through the direct permission path.
4. Read the key back from the framework.
5. Compare using normalized boolean/numeric equivalence.
6. Record the verified result and previous value in History.

Some keys are writable in principle but the framework may ignore or clamp them. In that case the app reports the mismatch and does not claim success.

## Tests

```bash
./gradlew :core:model:test
```

20 JVM unit tests cover catalog uniqueness, preset references and ranges, automation model behavior and normalized setting-value comparison.

Emulator verification performed for this release:

- Developer options toggled Off → On through Shizuku and read back from `Settings.Global`.
- Screen timeout preset action applied and verified (`1800000` → `60000`).
- Preset preview reported `1 of 5 actions will change · 3 already at target · 1 unavailable`; apply reported `1 applied, 4 skipped, 0 failed`.
- Backup saved as a 30 KB JSON document through the system picker; import previewed 55 compatible settings and recorded verified restore entries.
- No-op tweak apply blocked with **Already applied**.
- Live monitor correctly reports CPU as **Restricted** on the emulator because SELinux blocks `/proc/stat`.

## Known limitations

- **Firmware variance is real.** OEMs hide, rename or protect keys. The catalog marks unsupported entries read-only; it does not guess values.
- **No root features.** Root binaries are detected for the firmware report, but never executed. No partitions, boot images, kernel governors or SELinux changes.
- **Shizuku is required for package control and shell-backed overrides.** It is a separate app and must be started after each reboot (unless its own setup says otherwise).
- **Automation is periodic.** Android WorkManager enforces a minimum interval of roughly 15 minutes; rules are not real-time daemons.
- **The monitor cannot invent missing telemetry.** On the test emulator the kernel blocks `/proc/stat`, so CPU shows **Restricted**. RAM, battery, thermal and traffic still use public APIs.
- **Absent keys may be accepted but ignored.** The app can create some missing keys if the catalog marks them writable; read-back is the source of truth.
- **Debug APK.** Release artifacts are not Play-signed. Build from source or use the attached debug APK.
- **Backups contain settings, not app data.** Notification contents, passwords, accounts and app databases are not included.
- **Notification access is manual.** Android requires the user to enable the listener in system settings; contents stay in memory and are never uploaded.

## Privacy

- No analytics, ads, trackers or telemetry.
- No `INTERNET` permission.
- History, presets, appearance preferences and automation rules stay in the app's private storage.
- Backups are written only where the user chooses through the Storage Access Framework.
- Shizuku commands are limited to operations initiated by the UI; the app does not run a background shell daemon.

## License

MIT. See [LICENSE](LICENSE).

Shizuku is a separate project by RikkaApps and is not included in this repository. Android, Jetpack Compose and Material 3 are trademarks of their respective owners.

## Contributing

Issues and pull requests are welcome. Please include the Android version, device/OEM, whether Shizuku or the ADB grant is active, and the exact key that failed. "It did not work" is not reproducible; a key and a read-back value are.
