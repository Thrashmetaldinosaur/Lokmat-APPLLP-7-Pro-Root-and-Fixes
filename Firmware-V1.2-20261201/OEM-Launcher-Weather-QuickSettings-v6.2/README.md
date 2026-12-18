# OEM launcher fixes v6.2 for V1.2 (`com.appllp7.watchfacefahrenheit`)

Vector module, scope `com.android.launcher3` only. Download: [APPLLP7-Launcher-Weather-QS-v6.2.apk](APPLLP7-Launcher-Weather-QS-v6.2.apk) ([SHA-256](SHA256SUMS.txt)).

It updates the V1.0 [v6 module](../../Firmware-V1.0-20260921/OEM-Launcher-Media-and-Wireless-ADB-v6/README.md) in place (same package and signing key).

## What it does

- **Fahrenheit on watch faces.** Keep the system setting at Fahrenheit (`settings put system step_user_metric 0`). The launcher process alone is told the unit is metric, and the face's Celsius reading is converted to Fahrenheit in memory. Nothing is written to settings or weather data.
- **Wireless ADB tile** in the OEM swipe-down panel. On V1.2 it is placed last, which the new bottom-up panel shows in the top-right corner.
- **Bottom tile order (optional).** Set a comma-separated list of OEM tile names and those tiles are placed first, in the bottom rows:

  ```powershell
  adb shell settings put global appllp7_qs_bottom mobile_data,flashlight,wifi,app_screen_type,bluetooth,appllp_tilt
  ```

  V1.2 tile names: `bluetooth`, `do_not_disturb`, `mobile_data`, `appllp_tilt`, `wifi`, `app_screen_type`, `flashlight`, `airplane_mode`, `gps`, `brightness_slider`. Delete the setting to keep LOKMAT's order. To put the Wireless ADB tile at a fixed position instead of last, set `appllp7_qs_adb_index` to a number.
- **VLC cover-art crash guard** and **watch-face null guard**, unchanged from v6.

## What changed from v6

- The firmware guard accepts V1.2 as well as V1.0.
- V1.2's face engine reads the unit through `Settings.System.getStringForUser`, which skipped the old hook and left the temperature blank. v6.2 hooks that call too.
- Tile placement and the optional tile order, described above.

## Install

```powershell
adb install -r --no-incremental APPLLP7-Launcher-Weather-QS-v6.2.apk
adb reboot
```

Tested on the reference APPLLP 7 Pro on V1.2 (18 Dec 2026): the face shows °F, Wireless ADB sits top right, and the bottom rows show Data, Flashlight, Wi-Fi, Aspect ratio, Bluetooth and Tilt.

## Rollback

Disable the module in Vector and reboot, or reinstall the v6 APK.

## Build

JDK 17, Gradle 8.9, Android SDK 35: `gradle --offline --no-daemon :app:assembleDebug`. `stubs/` holds compile-only Xposed API stand-ins.
