# OEM launcher media-broadcast fix and Wireless ADB shortcut — v6

**For the LOKMAT APPLLP 7 Pro only:** Android 15, WP_C30_VP69_OLED, firmware LOKMAT_APPLLP_7_PRO_C30_EN_V1.0_20260921. Requires Magisk root and the Zygisk Vector Xposed-compatible framework.

This is an **upgrade of the existing com.appllp7.watchfacefahrenheit module**. Preserve Vector scope as **com.android.launcher3 only**. Do not install or enable a separate copy with broader scope.

## Fixes included

### Prevent Home / Launcher3 restart loops during VLC playback

The OEM launcher LocalNotificationService forwards unscaled album artwork in its UPDATE_MEDIA_INFO broadcast. With artwork around 364 x 364 pixels, Android rejected a roughly 530 KB binder parcel (TransactionTooLargeException), repeatedly killing com.android.launcher3.

The hook intercepts only the album-art bitmap argument of broadcastMediaInfoToWatchFace, scales it to a maximum 128 x 128 pixels / 65,536 bytes and preserves title and artist. A failed scaling operation falls back to text-only metadata. It does not patch VLC, stock launcher binaries, or the entire notification stack.

### Protect the watch-face null-view path

Retains the prior guard against a screen-off WatchFaceView.setVisible null-pointer exception. Retains the narrowly scoped Fahrenheit display hooks.

### Add a real Wireless ADB shortcut to the watch panel

The LOKMAT swipe-down panel is implemented by OEM Launcher3 StatusPanelContentView and StatusPanelAdapter. It is **not** Android SystemUI Quick Settings.

The module injects an in-memory **Wireless ADB** item first in the OEM tile list. It uses the existing Settings icon, opens the native Android Wireless Debugging screen, and preserves all other OEM panel items and preferences. No service, polling loop, radio change, or persistent ADB enablement is required.

**v6 specifically repairs v5's dead shortcut:** v5 erroneously cast the OEM controller to android.view.View and threw ClassCastException whenever tapped. v6 invokes the controller's own activity launcher to open the Wireless Debugging fragment. The owner confirmed this works on the watch.

## Install

1. Verify the supported model, exact firmware, Magisk, Vector and existing single launcher-scoped module.
2. Back up the installed previous APK before upgrading and verify the signing certificate.
3. Download [APPLLP7-Media-Wireless-ADB-v6.apk](APPLLP7-Media-Wireless-ADB-v6.apk) and compare to [SHA256SUMS.txt](SHA256SUMS.txt).
4. Run: adb install -r APPLLP7-Media-Wireless-ADB-v6.apk
5. Confirm Vector still scopes only to com.android.launcher3. **Fully reboot the watch** before testing: Vector/Zygisk can keep loading the old APK location after a package update even if Launcher3 is restarted.
6. Swipe down in the watch OEM panel and tap Wireless ADB (top of panel). Confirm it opens native Wireless Debugging and lets you see the connection port or toggle debugging. Disable debugging when not needed.
7. Verify Home remains stable during VLC music, and the watch face resumes correctly through screen off/on.

The included source is original hook code and minimal compile stubs. OEM launcher decompiled sources, private logs, user data and device pairing records are **not included**.

## Rollback

Reinstall your previously backed-up version of the same package and reboot. If Vector is disabled entirely, all module hooks disappear, including the cover-art safety guard, null-view fix and Fahrenheit behavior. The original OEM APK and launcher data are never replaced.

## Verification

- v6 compiled and installed with the same signer as v5.
- After reboot, the owner confirmed Wireless ADB opens the intended settings.
- v4's media-artwork guard previously logged successful 364 x 364 to 128 x 128 resizing, and Launcher3 stayed stable in a short VLC/Home/screen-cycle retest.
- Longer audio endurance and overall battery improvements are not yet proven by this module.
