# OEM Tilt tile v0.2 — configurable angle

**User-accepted setting (December 10, 2026): 25° clockwise at 100% compositor scale while Tilt is ON.** This replaces the fixed-20° v0.1 tile. The unchanged GlobalDisplayTilt v1.1 module handles the display rotation; the tile only switches its angle setting.

This release targets the rooted APPLLP 7 Pro (DW Watch, Android 15, 466×466 display), using Vector/LSPosed. It is an in-place update of package **com.appllp7.oemtilttile**, scoped to **com.android.launcher3**. It should not be installed alongside v0.1; archive copies of v0.1 are under [v0.1](v0.1/).

## Installation

Back up your working watch/modules, install [the signed v0.2 APK](APPLLP-OEM-Tilt-Tile.apk), retain its launcher-only Vector scope, and restart the OEM launcher or reboot to load the updated hook. Keep GlobalDisplayTilt v1.1 scoped to Android/System Framework and All Apps Coordinate Fix enabled. No changes to native resolution, density, or OEM aspect-mode factors are necessary.

~~~sh
adb install -r APPLLP-OEM-Tilt-Tile.apk
adb shell settings put global appllp7_tilt_target_angle 25
adb shell settings put global appllp7_tilt_scale_percent 100
adb shell settings put global appllp7_tilt_angle 25
~~~

Tap **Tilt** in the OEM Quick Settings to toggle between 0° and the configured target angle. To experiment with 23°, 25°, or 27°, change only the target setting (valid values 1–45) and toggle Tilt OFF and ON. The target defaults to 25° in v0.2 if unset. Boot safety may reset the *active* angle to 0°, without changing the target.

**Normal orientation stays normal-sized.** The global v1.1 transform uses 100% at 0° regardless of the tilt scale setting; 100% is also now the selected tilt-on zoom. Relative to the former 92%-tilt configuration, other interfaces become approximately 8.7% larger only while tilted.

## Verification and limitations

- The new tile was installed on the watch and directly tested toggling **0° → 25° → 0° → 25°**, with matching Android compositor logs.
- VLC video-coverage tests (color-pattern test video, fraction of circular display with colored pixels) at 20°/100% matched the same video at 0° in both OEM aspect modes: **86.15% vs 86.16% in Square**, and **98.58% vs 98.82% in Normal**. The 100% zoom setting survived a full reboot; 25° was subsequently user-approved visually.
- The 25° tile version was not separately reboot-tested, and no claim is made about every video service or codec. The user has accepted the remaining **long/square aspect-ratio diagonal edge cutoff**; it is not repaired.
- This is **system-wide** tilt zoom, not a video-app-specific crop. Some content or controls may still meet the physical bezel.

## Reversal

To return to the previous 20°/92% setting without changing APKs:

~~~sh
adb shell settings put global appllp7_tilt_target_angle 20
adb shell settings put global appllp7_tilt_scale_percent 92
adb shell settings put global appllp7_tilt_angle 20
~~~

If you specifically need the old fixed-20° tile implementation, install the archived [v0.1 APK](v0.1/APPLLP-OEM-Tilt-Tile.apk) as an in-place downgrade (uninstall/reinstall may be necessary because v0.1 has a lower version code), retain the same Vector launcher scope and restart the launcher. Keep a working ADB connection.

## Files

- [TileHook.java](TileHook.java): source for the configurable target-angle hook.
- [AndroidManifest.xml](AndroidManifest.xml): version code 2, version name 0.2.
- [Signed APK](APPLLP-OEM-Tilt-Tile.apk): SHA-256 `5d4d6a341ba16c03faec0321052022f58395811d51e1d88496471098b88f2b29`.

No private device identifiers, local host paths, personal test media, or screenshots are included.
