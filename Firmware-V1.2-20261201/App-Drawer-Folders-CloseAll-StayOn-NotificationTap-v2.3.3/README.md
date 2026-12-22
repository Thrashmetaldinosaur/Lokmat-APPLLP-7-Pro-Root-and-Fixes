# App drawer folders, Close all apps button, notification tap fix and Stay on charging tile, v2.3.3 for V1.2 (`com.appllp7.fullfirstpage`)

Vector module, scope `com.android.launcher3` only. Download: [APPLLP7-App-Drawer-v2.3.3.apk](APPLLP7-App-Drawer-v2.3.3.apk) ([SHA-256](SHA256SUMS.txt)).

This is the next version of the [v1.9.1 drawer module](../App-Drawer-10-Icons-No-Clock-v1.9.1/README.md) and includes everything in it: 10 icons per page, no clock, favorites row and fifth favorite. `app_list_style` must still be `5`.

## What's new

### Close all apps tile (v2.3)

Closing recents doesn't force stop apps or clear their caches. This adds a **Close all apps** tile to the swipe-down panel, next to Stay on charging. One tap:

- force stops every non-essential app that is running or in recents, and removes it from recents
- clears the cache of every non-essential app, open or not

App data and logins are not touched, and there is no root prompt. **Cache can include things you want to keep.** Suno, for example, seems to keep songs saved for offline use there.

Long press opens **Keep running**, where you tick the apps the button should leave alone.

- **Always left alone:** system apps except Chrome and Google Maps, Magisk, Vector and every Xposed or Vector module, the `com.appllp7.*` fix apps, enabled keyboards, accessibility services and notification listeners.
- **Left alone until you untick them:** WhatsApp, Phone, Messages, T-Mobile Visual Voicemail, Heads-up and AdAway.

Good to know:

- A VPN app that isn't ticked disconnects.
- A force stop cancels an app's alarms, so calendar reminders may not go off until you open the calendar again.
- Android normally blocks push notifications to a force stopped app. The module lifts that block again for apps that weren't already stopped.
- The tile is hidden while you edit the panel.

To list what a tap would close and clear, without doing it:

```powershell
adb shell am broadcast -a com.appllp7.closeall.RUN -p com.android.launcher3 --ez dry true
```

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

### Optional: brightness bar below the other top icons

This needs the [launcher module v6.2](../OEM-Launcher-Weather-QuickSettings-v6.2/README.md), which reads the setting. The list runs from the bottom of the panel up, and tiles not in it go above. Close and reopen the panel to see the change.

```powershell
adb shell settings put global appllp7_qs_bottom mobile_data,flashlight,wifi,app_screen_type,bluetooth,appllp_tilt,brightness_slider,gps
```

Leave out `brightness_slider,gps` to go back.

## Install

```powershell
adb install -r --no-incremental APPLLP7-App-Drawer-v2.3.3.apk
adb shell pm grant com.appllp7.fullfirstpage android.permission.WRITE_SECURE_SETTINGS
adb reboot
```

Install it as an update of the existing module. **Do not install a second drawer module.** Folders can't be saved without the `pm grant` step.

If you restart only the launcher instead of rebooting, wait a few seconds after installing. Otherwise Vector can load the previous version. The Vector log should show `APPLLP7Folders: ready`, `APPLLP7NotifTap: ready`, `APPLLP7StayOn: ready` and `APPLLP7CloseAll: tile ready`.

## Tested on V1.2 (22 December 2026)

- Folders: created, opened, and apps launched from them.
- Notification fix: Emby opened from its card on all five tries while playing.
- Stay on charging tile: on, off, updating when the setting changes elsewhere, and long press.

- Close all apps: one full run (on v2.3) closed 16 apps and cleared 83 MB; WhatsApp, the app data checked and the Suno cache (still excluded in v2.3) were unaffected. The later keep list changes were checked with the dry run.
- Brightness bar: new order shown after reopening the panel.

Not tested: a push notification arriving after Close all apps, folders with the OEM App Lock turned on, and V1.0 firmware.

## Known issue

The 10-icon layout draws the four apps that come right after the favorites row on the last page instead of the first. This was already in v1.9.1.

## Build

Android Gradle project, `compileSdk 35`, Java 17: `gradle :app:assembleDebug`. The published APK is signed with the same key as the earlier releases. Your own build will have a different key, so uninstall the module before installing it.

## Rollback

```powershell
adb install -r -d ../App-Drawer-Folders-StayOn-NotificationTap-v2.2/APPLLP7-App-Drawer-v2.2.apk
adb reboot
```

That removes only the Close all apps tile. To remove the folders, notification fix and Stay on charging tile too, install [v1.9.1](../App-Drawer-10-Icons-No-Clock-v1.9.1/README.md) the same way; apps in folders return to the main list.
