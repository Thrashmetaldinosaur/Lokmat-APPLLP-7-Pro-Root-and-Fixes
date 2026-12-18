# APPLLP 7 Pro — Charging-screen tap to dismiss (v0.1)

**Tested on December 14, 2026** on the rooted LOKMAT APPLLP 7 Pro running Android 15.

A short tap on the stock green charging animation dismisses it to the normal watch face while **USB charging continues**. Swipes, long presses, and physical buttons retain their original behavior.

## Installation

This is a separate Vector/LSPosed module, not a modified OEM system APK.

1. Install the [signed APK](APPLLP-ChargeTap-v0.1.apk) using `adb install -r APPLLP-ChargeTap-v0.1.apk`.
2. Enable `com.appllp7.chargetap` in Vector, scoped **only** to `com.wiite.power` (user 0).
3. Restart the charging app or reboot the watch to load the hook.
4. Enable tap dismissal:

```sh
adb shell settings put global appllp7_charging_tap_dismiss_enabled 1
```

If multiple devices are connected, use `adb -s YOUR_WATCH_SERIAL`.

## Immediate rollback

This restores original tap handling without restarting or uninstalling anything:

```sh
adb shell settings put global appllp7_charging_tap_dismiss_enabled 0
```

To uninstall completely, disable the custom Vector module and uninstall package `com.appllp7.chargetap`. **Do not uninstall the OEM charger application `com.wiite.power`.** The included [rollback script](rollback.sh) supports an optional ADB serial and the `--uninstall` option.

## Implementation

[ChargeTapDismiss.java](ChargeTapDismiss.java) hooks `com.wiiter.power.activity.MainActivity.dispatchTouchEvent(MotionEvent)`. It recognizes a single-finger down/up tap lasting at most 800 ms, with movement no more than 36 density-adjusted pixels, then calls `Activity.finish()`. Other touch events pass through to the original handler. The hook reads `Settings.Global.appllp7_charging_tap_dismiss_enabled` and defaults to disabled.

The module affects only the **charging animation displayed within Android**. It does not alter any offline/bootloader charging screen, boot partition, OEM charging APK or power-management service.

## Verified on the watch

- A stock charger-screen tap did not dismiss the animation; Back did.
- Vector loaded this module after a watch reboot (confirmed by its initialization log).
- With the module enabled, an ADB-simulated tap closed the charger screen to the OEM launcher, and USB charging and the charger service continued.
- With the module disabled, an ADB tap did nothing. With it enabled, a swipe remained on the charging screen; a tap dismissed it.
- The home screen remained visible three seconds after dismissal.
- The 25° target tilt, 100% tilt zoom, home-long-press Recents fix and original 15-second screen timeout were retained.

**Testing limitation:** This was tested with injected touch events on the physical watch, not independently with a finger or through a full unplug/replug charging cycle.

## Release files

- [Signed APK](APPLLP-ChargeTap-v0.1.apk)
- [Java module source](ChargeTapDismiss.java)
- [Android manifest](AndroidManifest.xml)
- [Portable rollback script](rollback.sh)

APK SHA-256: `b2a7c238df79389171314716d642a4c66bb69571384aff0276deadfa069af053`

The original proprietary OEM charging APK, private signing materials, personal device information and diagnostic captures are intentionally excluded.
