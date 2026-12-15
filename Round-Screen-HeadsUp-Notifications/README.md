# APPLLP 7 Pro — Round-screen heads-up notifications (v0.1)

**Status:** Verified on LOKMAT APPLLP 7 Pro (DW Watch / WP_C30_VP69_OLED), Android 15, December 14, 2026. The watch owner confirmed that the result looks good.

## What this fixes

On this watch, `scrcpy` shows the complete **466 × 466 square framebuffer**, but the physical display is **circular**. The third-party [Heads-up notifications](https://github.com/SimenCodes/heads-up) app (`codes.simen.l50notifications`, tested v1.14) creates a full-width rectangular notification at the top. Its sides and upper corners are therefore invisible on the round screen, even though the popup looks correct in `scrcpy`.

This independent Vector/LSPosed module adjusts **only that app's popup overlay**, leaving Android's rotation, density, scaling, aspect modes, touch mapping, SystemUI and other apps unchanged.

| Measured popup geometry | Before | With this module |
| --- | ---: | ---: |
| Width | 466 px (full screen) | **345 px** |
| Top offset | 0 px | **89 px** |
| Horizontal alignment | Center | Center |
| Watch display framebuffer | 466 × 466 | Unchanged |

The corrected banner fits inside the physical circular display. It retains the original notification style, icon, text, animation, tap and swipe behaviors of the Heads-up app.

## Download and install

- [Signed v0.1 APK](APPLLP-Round-HeadsUp-v0.1.apk) — SHA-256: `600d6661d29eeafb0ec8c05ce1f393531cb7afe2e81393b041635438425f2d84`.
- Requires a **rooted** APPLLP 7 Pro, **Vector/LSPosed** active, and the separate **Heads-up notifications** app installed with notification-listener and overlay access. This is not a standalone notification app.

1. Install the APK on the watch: `adb install -r APPLLP-Round-HeadsUp-v0.1.apk`.
2. Open Vector/LSPosed and enable **APPLLP Round Heads-Up** (`com.appllp7.roundheadsup`).
3. Scope it **only** to **Heads-up notifications** (`codes.simen.l50notifications`). Do **not** enable System Framework or other packages.
4. Restart the Heads-up notifications app/process (or reboot the watch) to load the module. Normal new notifications use the adjusted popup.

The module's feature toggle defaults to **on**. To explicitly enable:

```sh
adb shell settings put global appllp7_round_headsup_enabled 1
```

### Rollback

To restore full-width, top-aligned popup geometry without uninstalling:

```sh
adb shell settings put global appllp7_round_headsup_enabled 0
```

Restart the Heads-up notifications app/process so its next popup is created with the original parameters. To remove completely, disable the module in Vector/LSPosed, uninstall `com.appllp7.roundheadsup`, and restart the Heads-up app. This fix does not alter display settings, OEM notification panels, or existing tilt modules.

## Technical implementation

`RoundHeadsUp.java` hooks `codes.simen.l50notifications.OverlayServiceCommon.onCreate()` in the target package using Xposed. After the app initializes its `WindowManager.LayoutParams`, the hook changes only the popup window's `width`, `height`, `gravity`, `x`, and `y`. A defensive display-size check limits the hook to round-watch-sized screens (360–650 px); the **466 × 466** watch is the tested target.

The target source code hard-codes `MATCH_PARENT` for the popup's width and top-center gravity. With this module, the 466px screen uses:

- popup width = `round(min(width, height) * 0.74)` → **345 px**;
- top inset = `round(min(width, height) * 0.19)` → **89 px**;
- gravity = `TOP | CENTER_HORIZONTAL`.

The window manager reported `mAttrs={(0,89)(345xwrap) gr=TOP CENTER ...}` and the Xposed log reported `Round safe geometry width=345 topInset=89 display=466`. A test popup rendered fully inside the round display's safe area. The owner subsequently confirmed that the notification looked good on the physical watch.

## Build from source

Included files: `RoundHeadsUp.java`, `AndroidManifest.xml`, `build.ps1` and the signed APK. On Windows install JDK 17 and Android SDK build-tools **35.0.0** plus platform **android-35**. Place an Xposed API stub JAR named `xposed-api.jar` alongside the source, then run:

```powershell
powershell -ExecutionPolicy Bypass -File .\build.ps1
```

The build script uses the local Android SDK at `%LOCALAPPDATA%\Android\Sdk` and signs with the local `%USERPROFILE%\.android\debug.keystore`. The private key and Xposed API JAR are **not** distributed. A rebuild signed with another key will not update the existing installed module in place unless the old package is removed.

**Scope and limitations:** Tested on the specific APPLLP 7 Pro and Heads-up notifications v1.14, not all watch firmwares or Android SystemUI heads-up banners. Because it is an Xposed hook targeting a third-party app's internals, a future Heads-up app update may require revalidation. Personal device logs, screenshots, and backups are not published.
