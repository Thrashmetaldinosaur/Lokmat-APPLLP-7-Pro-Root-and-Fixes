# App drawer folders, notification tap fix and Stay on charging tile, v2.2 for V1.2 (`com.appllp7.fullfirstpage`)

Vector module, scope `com.android.launcher3` only. Download: [APPLLP7-App-Drawer-v2.2.apk](APPLLP7-App-Drawer-v2.2.apk) ([SHA-256](SHA256SUMS.txt)).

This is the next version of the [v1.9.1 drawer module](../App-Drawer-10-Icons-No-Clock-v1.9.1/README.md) and includes everything in it: 10 icons per page, no clock, favorites row and fifth favorite. `app_list_style` must still be `5`.

## What's new

### App drawer folders (v2.0)

- Up to 8 folders, each shown as a normal drawer icon with a preview of its apps.
- Open the **Folders** app in the drawer to create, edit or delete a folder. Apps in a folder leave the main list, and deleting the folder puts them back.
- If the folder code hits an error, the drawer shows the unmodified app list, so apps don't get lost.

### Notification "View details" fix (v2.1)

Tapping **View details** on Emby's now playing notification closed the card and left you on the watch face. Emby cancels and recreates its notification link every second while playing, and the launcher's card kept the old, dead link. The module now sends the newest link and retries for up to 1.5 seconds. This applies to every app's notification card, not only Emby's.

### Stay on charging tile (v2.2)

The Do Not Disturb tile in the swipe-down panel becomes a toggle for the developer option that keeps the screen on while charging (`stay_on_while_plugged_in`).

- Tap turns it on or off. Long press opens Developer options.
- Do Not Disturb no longer has a tile. It is still in Settings.

## Install

```powershell
adb install -r --no-incremental APPLLP7-App-Drawer-v2.2.apk
adb shell pm grant com.appllp7.fullfirstpage android.permission.WRITE_SECURE_SETTINGS
adb reboot
```

Install it as an update of the existing module. **Do not install a second drawer module.** Folders can't be saved without the `pm grant` step.

If you restart only the launcher instead of rebooting, wait a few seconds after installing. Otherwise Vector can load the previous version. The Vector log should show `APPLLP7Folders: ready`, `APPLLP7NotifTap: ready` and `APPLLP7StayOn: ready`.

## Tested on V1.2 (22 December 2026)

- Folders: created, opened, and apps launched from them.
- Notification fix: Emby opened from its card on all five tries while playing.
- Tile: on, off, updating when the setting changes elsewhere, and long press.

Not tested: folders with the OEM App Lock turned on, and V1.0 firmware.

## Known issue

The 10-icon layout draws the four apps that come right after the favorites row on the last page instead of the first. This was already in v1.9.1.

## Build

Android Gradle project, `compileSdk 35`, Java 17: `gradle :app:assembleDebug`. The published APK is signed with the same key as the earlier releases. Your own build will have a different key, so uninstall the module before installing it.

## Rollback

```powershell
adb install -r -d ../App-Drawer-10-Icons-No-Clock-v1.9.1/APPLLP7-App-Drawer-v1.9.1.apk
adb reboot
```

Apps in folders return to the main list.
