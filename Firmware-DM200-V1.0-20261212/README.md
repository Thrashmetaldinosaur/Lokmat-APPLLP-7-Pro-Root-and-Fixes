# Fixes for the unbranded DM200 firmware (`DM200_C30_EN_C_V1.0_20261212`)

DM200 is an unbranded firmware for the same `WP_C30_VP69_OLED` board as the APPLLP 7 Pro. It is Android 15 with a newer launcher than V1.2. The firmware itself is not published here.

Check your firmware first: `adb shell getprop ro.build.display.id`

## Rebuilt for DM200

| What it does | Folder |
| --- | --- |
| App drawer with 10 icons, folders that open right away, Close all apps, Stay on charging, notification tap fix | [App-Drawer-Folders-CloseAll-StayOn-NotificationTap-v2.4.1](App-Drawer-Folders-CloseAll-StayOn-NotificationTap-v2.4.1/README.md) |
| Fahrenheit on watch faces, Wireless ADB tile, tile order | [OEM-Launcher-Weather-QuickSettings-v6.3](OEM-Launcher-Weather-QuickSettings-v6.3/README.md) |
| Smaller notification cards | [Smaller-Notification-Cards-v3.5](Smaller-Notification-Cards-v3.5/README.md) |

The V1.2 versions of these three check the firmware name and do nothing on DM200. All three were tested on the watch.

## Same files as V1.2

| What it does | Folder | Checked on DM200 |
| --- | --- | --- |
| Hold the watch face to open Recents | [Home-LongPress-Opens-Recents](../Firmware-V1.2-20261201/Home-LongPress-Opens-Recents/README.md) | Tested, opens Recents |
| Bigger square-screen apps | [Make-Square-Apps-Larger](../Firmware-V1.2-20261201/Make-Square-Apps-Larger/README.md) | Tested, the 0.72 scale becomes 0.85. Replaced by Square and rectangle modes below. |
| Every app follows square and rectangle; better app drawer taps, also in tilt | [Square-and-Rectangle-Modes](../Firmware-V1.2-20261201/Square-and-Rectangle-Modes/README.md) | v1.8 tested after a restart: Chrome in square, drawer taps and long press in tilt |
| Tilt tile, global tilt and All Apps touch fix | [System-Wide-Tilt-and-AllApps-Touch-Fix](../Firmware-V1.2-20261201/System-Wide-Tilt-and-AllApps-Touch-Fix/README.md) | Tilt and the tile tested; the touch fix loads |
| Minimal black watch face | [Minimal-Black-Watch-Face](../Firmware-V1.2-20261201/Minimal-Black-Watch-Face/README.md) | Tested, date and Fahrenheit are right |
| Lower DPI in chosen apps | [App-DPI-Lower-DPI-Per-App-v1.6](../Firmware-V1.2-20261201/App-DPI-Lower-DPI-Per-App-v1.6/README.md) | Log shows 150 DPI applied to Spotify and Suno |
| Light Doze after every boot | [Enable-Light-Doze-Mode](../Firmware-V1.2-20261201/Enable-Light-Doze-Mode/README.md) | v1.1 tested after a restart, slot B |
| Incoming call screen | [Incoming-Call-Screen-Fix](../Firmware-V1.2-20261201/Incoming-Call-Screen-Fix/README.md) | Same setting is 0 by default; set to 1, no test call made |
| Turn off DuraSpeed | [Turn-Off-DuraSpeed](../Firmware-V1.2-20261201/Turn-Off-DuraSpeed/README.md) | Tested, engine reports off |
| RoundCascade circular keyboard | [RoundCascade-Circular-Keyboard](../Firmware-V1.2-20261201/RoundCascade-Circular-Keyboard/README.md) | HeliBoard is the default keyboard; layout not checked by hand |
| Tap to dismiss the charging screen | [Charging-Screen-Tap-to-Dismiss](../Firmware-V1.2-20261201/Charging-Screen-Tap-to-Dismiss/README.md) | Tested by hand, a tap dismisses it |
| Round heads-up notifications | [Round-Screen-HeadsUp-Notifications](../Firmware-V1.2-20261201/Round-Screen-HeadsUp-Notifications/README.md) | Seen working on the watch |
| Raise your wrist to see a large clock | [Wrist-Raise-Clock-Auto-v1.2.3](../Firmware-V1.2-20261201/Wrist-Raise-Clock-Auto-v1.2.3/README.md) | Tested with real wrist raises, off the charger |

## DM200 notes

- In Vector 2.2, modules that hook the system framework need the scope `system`. With only `android` ticked they don't load.
- Don't disable the update app `com.wiite.update` with `pm disable-user`. It is always running and crashes in a loop. `adb shell pm uninstall -k --user 0 com.wiite.update` works, and `adb shell cmd package install-existing com.wiite.update` brings it back.
- `heads_up_notifications_enabled` is 0 and DuraSpeed is on by default, as on V1.2, so the V1.2 fixes for both apply.
- After changing apps or modules with `adb`, wait about 15 seconds before restarting, or Android may not have saved the change.
- The 10-second lift-to-wake cooldown app (Wake Cooldown Beta v3.1, not published here yet) works together with the wrist-raise clock. Its installer refuses anything but V1.0, so it was installed by hand.
- These stock apps can be removed with `adb shell pm uninstall --user 0 <package>`: App Freeze (`com.wiite.freezeapp`), Face Unlock (`com.wiite.faceunlocklauncher`), Themes (`com.wiite.wiitetheme`), Calendar (`com.wiite.mycalender`) and Messages (`com.android.mms`). Install another calendar and make another app the default for texts first. The launcher and Settings still work without them, and `adb shell cmd package install-existing <package>` brings one back.
- Powered-off charging was tested by hand on DM200: with the watch turned off and plugged in, it shows the charging screen and stays off. The test watch has a modified bootloader, which is not published here, so this says nothing about DM200 with the stock bootloader.
