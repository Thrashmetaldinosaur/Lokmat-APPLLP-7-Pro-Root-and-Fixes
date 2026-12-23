# App drawer, folders, Close all apps and Stay on charging, v2.3.5 for DM200

Vector module `com.appllp7.fullfirstpage`, scope `com.android.launcher3` only. It does the same as [v2.3.3 for V1.2](../../Firmware-V1.2-20261201/App-Drawer-Folders-CloseAll-StayOn-NotificationTap-v2.3.3/README.md), where every feature is described.

Changes for DM200:

- Accepts the firmware name `DM200_C30_EN_C_V1.0_20261212`.
- The DM200 launcher added a second argument to `drawTimeWidget`, so the older module stopped before setting up the 10 icon grid. This version accepts both forms.

Install with `adb install -r --no-incremental`, run `adb shell pm grant com.appllp7.fullfirstpage android.permission.WRITE_SECURE_SETTINGS`, turn the module on in Vector and restart.
