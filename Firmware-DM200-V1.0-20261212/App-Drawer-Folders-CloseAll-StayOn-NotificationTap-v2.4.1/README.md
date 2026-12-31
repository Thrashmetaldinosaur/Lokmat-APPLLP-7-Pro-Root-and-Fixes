# App drawer module v2.4.1 for DM200: folders open right away

Vector module `com.appllp7.fullfirstpage`, scope `com.android.launcher3` only. Download: [APPLLP7-App-Drawer-v2.4.1.apk](APPLLP7-App-Drawer-v2.4.1.apk) ([SHA-256](SHA256SUMS.txt)).

[v2.4 for V1.2](../../Firmware-V1.2-20261201/App-Drawer-Folders-CloseAll-StayOn-NotificationTap-v2.4/README.md) with the DM200 changes from [v2.3.5](../App-Drawer-Folders-CloseAll-StayOn-NotificationTap-v2.3.5/README.md). Folders open in the home screen itself instead of starting a separate app first. The v2.4 page explains how.

This build accepts both firmwares, but it has only been run on DM200.

## Install

```powershell
adb install -r --no-incremental APPLLP7-App-Drawer-v2.4.1.apk
adb shell pm grant com.appllp7.fullfirstpage android.permission.WRITE_SECURE_SETTINGS
adb reboot
```

Turn the module on in Vector if it wasn't already. To go back, install v2.3.5 with `adb install -r -d` and restart.

## Tested on DM200 (31 December 2026)

After a restart: folders opened one after another, with the watch upright and tilted. Taps were sent by command.
