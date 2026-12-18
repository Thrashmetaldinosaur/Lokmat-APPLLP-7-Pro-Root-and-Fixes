# APPLLP 7 Pro — Long-press home to open Recents (v0.2)

**Verified on the APPLLP 7 Pro / DW Watch (Android 15), December 14, 2026.**

On a stationary long press of the active watch face, the OEM watch-face engine sends a long-click edit event to the launcher. The launcher normally calls `WatchFaceView.jumpToSelectView("watch face")` and opens the watch-face gallery. This Vector/LSPosed module intercepts only that reason and opens the same launcher's private native `com.android.quickstep.RecentsActivity` instead.

- The original quick-tap, swipe, watch face, All Apps touch-fix, and 25°/100% tilt modules are untouched.
- Only package `com.android.launcher3` is scoped; no System Framework hooks are added.
- The existing watch-face editor is accessible again immediately by disabling the toggle.
- The signed v0.2 APK is `APPLLP-Home-LongPress-Recents-v0.2.apk`, SHA-256 `69c2d3568210c9b261493318d27ec9e62c6f48fbce7fbc968e991ab94375b44c`.
- A full watch reboot was required to refresh the upgraded Vector class during testing.

## Installation

Install the signed APK with `adb install -r`, enable `com.appllp7.homerecents` in Vector, and scope it exclusively to `com.android.launcher3` (user 0). Restart the launcher or reboot the watch to load the hook.

Turn on the behavior:

```sh
adb shell settings put global appllp7_home_longpress_recents_enabled 1
```

**Instant rollback**, restoring the original watch-face gallery:

```sh
adb shell settings put global appllp7_home_longpress_recents_enabled 0
```

For full removal, run the included `rollback.sh` using ADB, or disable the Vector module, uninstall `com.appllp7.homerecents`, and restart the OEM launcher. No watch-face selection or display-mode settings are modified.

## Verified test sequence

1. The native `KEYCODE_APP_SWITCH` key event and private Recents activity were individually confirmed to display the watch's Recents UI.
2. A stationary ADB pointer DOWN, held approximately 2.8 seconds, then UP on the home face reproduced the OEM watch-face editor.
3. First hook v0.1 failed because the OEM WatchFaceView is a fragment-like object, **not** an Android View. Its fallback left the editor working.
4. v0.2 uses the launcher object's own `getContext()` method, with a feature flag and an exception-safe fallback.
5. A reboot loaded the updated bytecode; the same stationary press opened the native Recents activity, confirmed by WindowManager focus and the `APPLLP7HomeRecents` success log.
6. With the flag disabled, the same hold opened the original face picker; using Back returned to the home face; the flag was restored to 1.
7. Restored the pre-existing 15-second screen timeout and removed the temporary stay-awake setting. Both USB and Wi-Fi ADB were verified online.

## Technical implementation

The module hooks `WatchFaceView.jumpToSelectView(String)`, checks that the reason is exactly `"watch face"`, reads `Settings.Global.appllp7_home_longpress_recents_enabled`, then starts `com.android.quickstep.RecentsActivity` through the OEM launcher's own context. Only after the launch call succeeds does it suppress the normal editor callback. Other reasons and errors retain stock behavior.

Compiled with Android 35 SDK, JDK 17 and an Xposed API stub JAR, then APK-signed. The private signing key is not distributed. This source and signed APK should be treated as device-specific; do not install on unrelated firmware.

The source and signed APK are included. Raw screenshots, ADB logs, and device-specific backups remain local and are not published.
