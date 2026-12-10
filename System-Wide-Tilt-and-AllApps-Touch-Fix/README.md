# APPLLP 7 Pro — system-wide display tilt and correct app-drawer touch targets

**Status (2026-12-09):** Global 20° compositor rotation, native video rendering and app drawer touch selection verified on the tested Android 15 watch. **The lower-left / edge clipping on the circular screen is NOT yet fully solved.**

This is for the rooted LOKMAT APPLLP 7 Pro / DW Watch (product `WP_C30_VP69_OLED`, Android 15, native 466 × 466 circular panel) using Magisk + Vector/LSPosed. Do not assume other watches or firmware builds are compatible.

## What this fixes

The watch is physically round, but its Android display buffer is a 466 × 466 square. A slight rotation makes the interface easier to read with the wrist straight out. Ordinary app-level view hooks rotated some controls but **did not rotate native SurfaceView/game/video graphics consistently**.

The global controller now hooks `WindowManagerService` in System Framework and applies a centered `SurfaceControl.Transaction` matrix to the display root. It observes `Settings.Global.appllp7_tilt_angle`, supporting 0°, 15°, 20°, 30° and 45°. Descendant content and ordinary touch targets follow the same transform.

**Second critical fix:** the vendor's custom *All Apps* drawer passed `MotionEvent.getRawX/getRawY` directly to `AbsAllAppsBoardUnity.openAppAtPos`. That bypassed the compositor's corrected local input coordinates; visible icons missed taps or launched the wrong app at 20°. The separate launcher-scoped module uses `MotionEvent.getX/getY` in `openAppAtPos` and swipe origins, but only when tilt is active.

A user-confirmed physical touch test of this launcher fix passed after initial raw-touch regression tests failed without it.

## Modules and verified versions

| Component | Package | Files | Notes |
| --- | --- | --- | --- |
| Global root display transform, **v1.0** | `com.appllp7.privilegedrootprobe` | [source](GlobalDisplayTilt/v1.0/RootProbe.java) · [manifest](GlobalDisplayTilt/v1.0/AndroidManifest.xml) · [APK](GlobalDisplayTilt/v1.0/Privileged-Root-Probe-v1.0-stable.apk) | Known-good compositor 20° transform, 1.00 scale; native video/input verified. |
| Global root display transform, **v1.1** | same package | [source](GlobalDisplayTilt/v1.1/RootProbe.java) · [manifest](GlobalDisplayTilt/v1.1/AndroidManifest.xml) · [APK](GlobalDisplayTilt/v1.1/Privileged-Root-Probe-v1.1-stable.apk) | Installed during experimental clipping investigation; includes optional 88–100% scaling; **not validated as complete clipping fix**. Replaces v1.0, not a second module. |
| All Apps coordinate fix, **v1.0** | `com.appllp7.allappscoordfix` | [source](AllAppsCoordinateFix/v1.0/AllAppsFix.java) · [manifest](AllAppsCoordinateFix/v1.0/AndroidManifest.xml) · [APK](AllAppsCoordinateFix/v1.0/AllApps-Coordinate-Fix-v1.0-stable.apk) | Corrects raw-vs-local icon hit testing and drawer movement; confirmed with user's finger. |
| OEM Quick Settings Tilt tile | `com.appllp7.oemtilttile` | [source](OEMTiltTile/TileHook.java) · [manifest](OEMTiltTile/AndroidManifest.xml) · [APK](OEMTiltTile/APPLLP-OEM-Tilt-Tile.apk) | Toggles existing global Tilt setting (0°/20°) in the OEM panel. |

This is not the older `com.appllp7.tiltmodule` view-rotation hook or the experimental `com.appllp7.drawertapfix`. Those earlier hooks should remain **disabled** to avoid overlapping behavior. The old Tilt selector *app* can remain installed if desired.

## Setup on this watch

1. **Back up the existing Vector/LSPosed module state and APKs.** Read the [root guide](../README.md#rooting-guide-for-the-tested-firmware). Only proceed on an already-rooted compatible firmware.
2. Install the global transform APK (**choose v1.0 or v1.1, not both**), the All Apps fix APK, and optionally the OEM Tilt tile APK.
3. In Vector, enable and scope Global Display Tilt to **System Framework / android** and All Apps Coordinate Fix to **com.android.launcher3**. Scope the OEM tile to the OEM launcher, `com.android.launcher3`. Do not scope arbitrary third-party apps.
4. Disable the legacy per-app view-rotation module and the unsuccessful QuickCenter tap-tolerance module. Reboot to load the framework/launcher hooks.
5. Start with angle 0°, then select 20° from the custom OEM Tilt tile. The angle selector (if already installed) can choose 15°, 20°, 30° and 45°.

### ADB controls

```sh
adb shell settings put global appllp7_tilt_angle 20  # global tilt on
adb shell settings put global appllp7_tilt_angle 0   # restores normal orientation
adb shell settings put global appllp7_allapps_touchfix_enabled 1
adb shell settings put global appllp7_allapps_touchfix_enabled 0  # immediately disable drawer correction
adb shell settings put global appllp7_allapps_debug_enabled 0     # disable verbose logging
```

**v1.1 only**, optional scale (default 100; 88–100 accepted):

```sh
adb shell settings put global appllp7_tilt_scale_percent 100 # normal size
adb shell settings put global appllp7_tilt_scale_percent 92  # experimental shrink
```

On the tested watch, v1.1 was installed with a **92% scale** while investigating clipping. Do **not** infer that 92% fully preserves all corner content; current real-watch photographs still show cut-off bottom-left Quick Settings/Spotify content.

On this device a boot-time safety script resets the rotation angle to 0. A [template guard](GlobalDisplayTilt/tilt_boot_reset.sh) is included for inspection; review scripts carefully before using them.

## What was actually tested

- 20° native Godot game / SurfaceView graphics.
- Calculator on-screen taps at rotated positions.
- VLC native MP4 playback at 20°, with moving frames captured over multiple seconds.
- YouTube ReVanced video playback and opening the video while already tilted.
- Emby full-screen **UI** at 20°. **A personal-library movie was not tested.**
- OEM Tilt tile on/off, angle selector, sleep/wake and launcher transitions.
- All Apps drawer: same physical point initially failed to launch Activity Launcher with the coordinate fix off, then launched it with the fix on. At 20°, Settings, AIDA64, Audible, and YouTube ReVanced icons were tested from current visible pages. Page swipes remained functional. A user subsequently confirmed the drawer works physically.

## Outstanding issue: circular-edge clipping

The global transform rotates a **square** 466 × 466 surface within a **round** physical window. Content along the perimeter, especially the bottom-left after a clockwise 20° tilt, can be outside the visible circle. A simple shrink changes the tradeoff between clipping and usable UI size; v1.1 adds a scale control but **is not a verified complete fix**.

The next work item is testing round-aware safe content bounds and interactions with the preexisting square/aspect-ratio module, while preserving media, touch, and the All Apps fix. Do not publish v1.1 as a solved aspect-ratio fix.

## Rollback

- Disable the All Apps correction instantly with `adb shell settings put global appllp7_allapps_touchfix_enabled 0`.
- Reset global angle with `adb shell settings put global appllp7_tilt_angle 0`. For v1.1, reset optional scale to 100.
- If the framework module misbehaves, disable its Vector scope / module, then reboot; retain a known-good APK and USB ADB access.
- The original setup may require re-enabling the older app-view tilt module, but do so **only after disabling** the new global one.

## APK SHA-256 (tested files)

| File | SHA-256 |
| --- | --- |
| Global v1.0 | `8a87ab721012fca99399c509456111d8397ecabaf2b15ae5e36b07990f4a0b79` |
| Global v1.1 | `5b434d4565c2c6a1bc1778774970e76dff65cc1eb9160c990ee6c245213186bf` |
| All Apps v1.0 | `ca58018d6355145a1a43bf9721f16d5429a5be8cd3300542728954cbc4f1b67a` |
| OEM Tilt tile | `6de654e11e5762186943aab6244b252fa1143c652bc83ede2880f36c3638ecf2` |

**Privacy:** This public release intentionally excludes device identifiers, host/user paths, ADB Wi-Fi addresses, private touch recordings, raw screenshots, and the private conversation handoff ZIP.
