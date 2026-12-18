# APPLLP 7 Pro — system-wide display tilt and correct app-drawer touch targets

**Status (2026-12-10):** User-accepted 25-degree clockwise tilt with 100% compositor zoom only while tilted. OEM Tilt tile v0.2 supports a configurable target angle; the stable GlobalDisplayTilt v1.1 and All Apps touch correction are preserved. VLC video coverage matches the un-tilted round viewport closely in both Normal and Square aspect modes. **The long/square-aspect diagonal clipping is not fixed and remains a known, user-accepted limitation.**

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
| OEM Quick Settings Tilt tile **v0.2** (accepted) | com.appllp7.oemtilttile | [source](OEMTiltTile/TileHook.java) / [manifest](OEMTiltTile/AndroidManifest.xml) / [signed APK](OEMTiltTile/APPLLP-OEM-Tilt-Tile.apk) / [guide](OEMTiltTile/README.md) | 0/target-degree toggle; configurable target 25 degrees on this watch. The old fixed-20-degree APK/source are in [v0.1](OEMTiltTile/v0.1/). |

This is not the older `com.appllp7.tiltmodule` view-rotation hook or the experimental `com.appllp7.drawertapfix`. Those earlier hooks should remain **disabled** to avoid overlapping behavior. The old Tilt selector *app* can remain installed if desired.

## Setup on this watch

1. **Back up the existing Vector/LSPosed module state and APKs.** Read the [root guide](../../README.md#rooting-guide-for-the-tested-firmware). Only proceed on an already-rooted compatible firmware.
2. Install the global transform APK (**choose v1.0 or v1.1, not both**), the All Apps fix APK, and optionally the OEM Tilt tile APK.
3. In Vector, enable and scope Global Display Tilt to **System Framework / android** and All Apps Coordinate Fix to **com.android.launcher3**. Scope the OEM tile to the OEM launcher, `com.android.launcher3`. Do not scope arbitrary third-party apps.
4. Disable the legacy per-app view-rotation module and the unsuccessful QuickCenter tap-tolerance module. Reboot to load the framework/launcher hooks.
5. Start with angle 0 degrees, then use the updated OEM Tilt tile to select the saved target (25 degrees on the user-approved watch). The angle selector (if already installed) can choose 15°, 20°, 30° and 45°.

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

Historically, v1.1 was tested at a **92% scale** while investigating clipping; the accepted 2026-12-10 setup uses **100% tilt zoom**. Do **not** infer that 92% fully preserves all corner content; current real-watch photographs still show cut-off bottom-left Quick Settings/Spotify content.

On this device a boot-time safety script resets the rotation angle to 0. A [template guard](GlobalDisplayTilt/tilt_boot_reset.sh) is included for inspection; review scripts carefully before using them.

## Accepted 25-degree tilt and tilt-only video zoom (December 10, 2026)

GlobalDisplayTilt v1.1 is unchanged. Its scale-setting observer allows a nonzero-angle compositor zoom; at angle 0 it uses native 100% regardless of this setting. The updated OEM Tilt tile v0.2 (same application package, upgrading v0.1) reads the configurable target angle instead of always setting 20 degrees.

On the compatible rooted Android 15 watch, keep GlobalDisplayTilt v1.1 scoped to Android/System Framework, All Apps touch correction enabled, and OEM Tilt tile v0.2 scoped to the OEM launcher. Restart the launcher or reboot after installing the updated tile.

~~~sh
adb shell settings put global appllp7_tilt_target_angle 25
adb shell settings put global appllp7_tilt_scale_percent 100
adb shell settings put global appllp7_tilt_angle 25
~~~

Tapping the tile turns tilt OFF (0 degrees) or ON (the saved target, default 25 degrees in v0.2). Setting a target from 1 to 45 degrees allows fine-tuning without rebuilding the APK. See [OEM tile instructions](OEMTiltTile/README.md) for installation and rollback.

**Observed VLC video coverage within the round screen**: Square mode at 0 degrees, 86.16%; at 20 degrees and old 92% tilt scale, 76.16%; at 20 degrees and new 100% tilt scale, 86.15%. Normal mode at 0 degrees, 98.82%; at 20 degrees/100%, 98.58%. The 100% zoom persisted through a full reboot, and 25 degrees was then selected and approved on the watch. The v0.2 tile was directly tested OFF/ON/OFF/ON at 0/25 degrees, but not reboot-tested separately.

**Limitations:** The new zoom affects the whole interface while tilted, increasing displayed size by approximately 8.7% compared with 92% tilt scale. It does not change size at angle 0. The long/square-aspect diagonal edge cutoff persists and is accepted rather than repaired. Some video-player overlays can still reach the round bezel. Results do not guarantee compatibility with all video players.

To reverse the chosen angle and tilt zoom without reinstalling anything:

~~~sh
adb shell settings put global appllp7_tilt_target_angle 20
adb shell settings put global appllp7_tilt_scale_percent 92
adb shell settings put global appllp7_tilt_angle 20
~~~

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
| OEM Tilt tile v0.1 (archived) | `6de654e11e5762186943aab6244b252fa1143c652bc83ede2880f36c3638ecf2` |
| OEM Tilt tile v0.2 (accepted) | `5d4d6a341ba16c03faec0321052022f58395811d51e1d88496471098b88f2b29` |

**Privacy:** This public release intentionally excludes device identifiers, host/user paths, ADB Wi-Fi addresses, private touch recordings, raw screenshots, and the private conversation handoff ZIP.
