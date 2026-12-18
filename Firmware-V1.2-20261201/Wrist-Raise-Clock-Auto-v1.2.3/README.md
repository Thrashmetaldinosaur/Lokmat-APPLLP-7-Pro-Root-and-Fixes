# Automatic wrist-raise clock v1.2.3 — no media control

**Current release: v1.2.3.** Same Glance Auto app and signing certificate as v1.2.2; media-control functionality has been removed completely.

Tested: LOKMAT APPLLP 7 Pro, Android 15, model WP_C30_VP69_OLED, firmware LOKMAT_APPLLP_7_PRO_C30_EN_V1.0_20260921, Magisk root. This is not a generic Android/Wear OS package.

## What changed

The v1.2.2 "Prevent Paused Video Resume" feature could dispatch system-wide MEDIA_PAUSE commands when the gesture clock appeared and re-send them while polling playback. It sometimes interfered with VLC and other players.

**v1.2.3 removes the feature at source:** no AudioManager, media-session polling, playback detection, media keys, re-pausing callbacks, or media-guard toggle. Prior "prevent_video_resume" preferences are ignored. Glance does not start, pause, resume, mute, or control media, and does not request audio focus.

When the opaque clock overlay is up, the underlying video/audio app is left alone. Android or the media app may *independently* pause video on screen-off; that behavior is outside Glance.

The lift-to-wake clock/shield, tap-to-dismiss, automatic re-arm, power-button bypass, prearmed brightness limitation and optional boot-start behavior remain intact. Glance reacts to the OEM's screen-on events and does not register its own accelerometer listener.

## Install / update

1. Verify the exact model/firmware and working root.
2. Download [Glance-Auto-v1.2.3.apk](Glance-Auto-v1.2.3.apk), then verify the SHA-256 in [SHA256SUMS.txt](SHA256SUMS.txt).
3. Back up the currently installed APK and app preferences.
4. Use: adb install -r Glance-Auto-v1.2.3.apk
5. Open Glance Auto normally to start the private service. Verify overlay permission, reboot-start option, brightness limit, wrist raise, tapping out of the clock, power-button wake, and media continuity.

The published APK was built with the same existing signing certificate as v1.2.2. **An APK you compile with another machine's debug keystore will have a different signature** and may be rejected as an upgrade. Do not uninstall/clear data just to force an update.

## Source / build

The full Java source, Gradle files and policy stress tests are included. Recommended: JDK 17, Android SDK 35 and Gradle 8.x. From this folder, run gradle :app:assembleDebug. The output is app/build/outputs/apk/debug/app-debug.apk.

Verify installation using adb shell dumpsys package com.appllp7.glanceauto. Expected versionName is 1.2.3-no-media-control. Event logs after service startup should include "SERVICE_CREATED auto_beta=1.2.3 no_media_interaction=true".

Rollback: keep the old [v1.2.2 APK](../../Firmware-V1.0-20260921/Wrist-Raise-Clock-Auto-v1.2.2/Glance-Auto-v1.2.2.apk) and restore it if needed, respecting Android signing/downgrade rules. Downgrading restores v1.2.2's media guard unless disabled.

## Status

Compiled and installed on the tested watch on 28 November 2026. Wake clock startup and screen-off VLC playback have been observed. **Battery savings are not yet quantified**; a separate audio battery test is being conducted. Do not publish private logs, pairing data, or device identifiers.
