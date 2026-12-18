# Light Doze v1.1 for V1.2 (Magisk module `appllp7_light_doze_persist`)

Download: [APPLLP7PRO-Light-Doze-Magisk-Module-v1.1.zip](APPLLP7PRO-Light-Doze-Magisk-Module-v1.1.zip). Install it from the Magisk app (Modules → Install from storage), then reboot.

After each boot it turns Light Doze on and Deep Doze off, checks the result, and checks again 20 seconds later. The log is written to `/data/adb/modules/appllp7_light_doze_persist/boot-status.log`.

## What changed from v1.0

v1.0 stopped with `ABORT: device guard mismatch ... slot=_b` because it only allowed slot A. The V1.2 OTA moved the watch to slot B. v1.1 accepts slot A or slot B. The device and Android version checks are unchanged.

## Check

```powershell
adb shell dumpsys deviceidle | findstr Enabled
```

Expected: `mLightEnabled=true  mDeepEnabled=false`.

## Rollback

Remove the module in Magisk and reboot. Android's default Doze settings come back.

Battery savings have not been measured.
