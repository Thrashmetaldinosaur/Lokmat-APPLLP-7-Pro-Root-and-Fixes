# APPLLP 5 Pro and 7 Pro: show "secure" screens in scrcpy and screenshots (No FLAG_SECURE v1.0)

**Tested on December 17, 2026** on the rooted LOKMAT APPLLP 5 Pro (`YZL_C30_GD13_OLED_JL`), Android 15, build `LOKMAT_APPLLP_5_PRO_EN_20261017`, Magisk + Zygisk Vector.

> **APPLLP 7 Pro status: not yet tested on the 7 Pro.** This module was built and verified on the APPLLP 5 Pro (same Android 15 / Vector setup). It hooks only generic Android framework code in system_server, with nothing 5 Pro specific, so it is expected to work on the 7 Pro, but that has not been confirmed. The package name `com.appllp5.noflagsecure` is the same on both watches.

Some apps mark sign-in and payment screens with Android's `FLAG_SECURE`. The watch still shows them, but scrcpy, `adb screencap` and screenshots record them as a black screen (for example, Audible's Amazon sign-in). This Vector module stops the system from marking those windows' surfaces as secure, so they can be mirrored and captured on every app.

**Privacy trade-off:** with this module enabled, passwords, payment screens and other sensitive pages can be captured by anything that can record the screen. Only use it on a watch you control. Hardware-DRM protected video may still show black.

## Installation

This is a separate Vector/LSPosed module. It does not change any OEM APK or firmware.

1. Install the [signed APK](APPLLP5-No-Flag-Secure-v1.0.apk). **Use `--no-incremental`:** with an incremental install, Vector couldn't read the APK at boot and the module silently didn't load.

   ```sh
   adb install -r --no-incremental APPLLP5-No-Flag-Secure-v1.0.apk
   ```

2. Enable `com.appllp5.noflagsecure` in Vector, scoped **only** to **System Framework**. With the Vector CLI (root), System Framework is the `system` entry; `android` alone did not load into system_server:

   ```sh
   adb shell su -c "/data/adb/lspd/cli scope set com.appllp5.noflagsecure system/0 android/0"
   adb shell su -c "/data/adb/lspd/cli modules enable com.appllp5.noflagsecure"
   ```

3. Reboot the watch. A system_server hook only loads at boot.

If multiple devices are connected, use `adb -s YOUR_WATCH_SERIAL`.

## Rollback

```sh
adb shell su -c "/data/adb/lspd/cli modules disable com.appllp5.noflagsecure"
adb reboot
```

Optionally uninstall it afterwards with `adb uninstall com.appllp5.noflagsecure`. The [rollback script](rollback.sh) does both.

## Implementation

[Hook.java](src/app/src/main/java/com/appllp5/noflagsecure/Hook.java) runs only in system_server:

- `com.android.server.wm.WindowState.isSecureLocked()` returns `false`.
- `SurfaceControl.Transaction.setSecure(sc, true)` is changed to `false`.
- `SurfaceControl.Builder.setSecure(true)` is changed to `false`, and `Builder.setFlags(int)` drops the `SECURE` (0x80) bit.

Apps still request `FLAG_SECURE` (`dumpsys window` still shows `fl=... SECURE`), but the surface isn't marked secure, so SurfaceFlinger no longer blanks it in mirrors and screenshots.

## Verified on the watch

- After reboot, the Vector log showed the module loading in system_server with all four hooks installed (`isSecureLocked=1`, `Transaction.setSecure=1`, `Builder.setSecure=1`, `Builder.setFlags=2`).
- Audible's Amazon sign-in (`com.amazon.identity.auth.device.AuthPortalUIActivity`) still had `fl=... SECURE`, and `adb screencap` captured the full page instead of black. scrcpy was then connected to the watch for live mirroring.
- The other Vector modules (10-icon drawer, Fahrenheit watch face) still loaded normally.

## Build from source

`src/` contains the hook, manifest, scope resource, Xposed init and minimal Xposed API stubs. [build.py](build.py) builds without Gradle, using JDK 17, Android SDK build-tools 35.0.0, the `android-35` platform jar and a debug keystore. Edit the paths at the top for your PC.

## Release files

- [Signed APK](APPLLP5-No-Flag-Secure-v1.0.apk)
- [Source](src/)
- [Build script](build.py)
- [Rollback script](rollback.sh)

APK SHA-256: `a04e241bc9f8c4bc0ed9dac90e166399b69c4afbbc8bc5c2f1dbfff929d566ea`
