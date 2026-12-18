# App drawer: 10 icons, no clock, v1.9.1 for V1.2 (`com.appllp7.fullfirstpage`)

Vector module, scope `com.android.launcher3` only. Download: [APPLLP7-App-Drawer-v1.9.1.apk](APPLLP7-App-Drawer-v1.9.1.apk) ([SHA-256](SHA256SUMS.txt)).

## What it does

- Removes the large clock and date from the OEM Style 5 app menu (`settings get system app_list_style` must be `5`).
- Shows 10 regular icons per page (5 × 2) and keeps the favorites row.
- Includes the unified favorites from v1.9: a fifth favorite in the right-swipe QuickCenter panel and optional extra favorite rows, all inside this one module (no separate favorites app).
  - Fifth favorite: `adb shell settings put global appllp7_qc_fifth_app_v1 <package>/<activity>`
  - Extra favorites: semicolon-separated components in `appllp7_qc_extra_favorites_v1`.

## What changed from v1.9

Only the firmware guard: it accepts V1.2 as well as V1.0. On V1.2 without this update, the clock came back and the drawer fell back to LOKMAT's layout.

Tested on V1.2 (18 Dec 2026): no clock, 10 icons per page, favorites row present.

## Install

```powershell
adb install -r --no-incremental APPLLP7-App-Drawer-v1.9.1.apk
adb reboot
```

Install it as an update of the existing module. **Do not install a second drawer module.**

## Rollback

Disable the module in Vector and reboot. The V1.0 releases are in [Firmware-V1.0-20260921](../../Firmware-V1.0-20260921/App-Drawer-10-Icons-No-Clock/README.md).
