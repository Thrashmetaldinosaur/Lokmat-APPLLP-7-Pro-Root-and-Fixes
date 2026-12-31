# App drawer module v2.4 for V1.2: folders open right away (`com.appllp7.fullfirstpage`)

Vector module, scope `com.android.launcher3` only. Download: [APPLLP7-App-Drawer-v2.4.apk](APPLLP7-App-Drawer-v2.4.apk) ([SHA-256](SHA256SUMS.txt)).

It includes everything in [v2.3.3](../App-Drawer-Folders-CloseAll-StayOn-NotificationTap-v2.3.3/README.md), where the other features are described: 10 icons per page, folders, Close all apps, the notification tap fix and Stay on charging.

## What's new

Opening a folder used to start the module's own app. The first open after a restart, or after Android had closed that app, took 0.9 to 1.3 seconds on the 7 Pro. The home screen now shows the folder itself, which takes about 0.13 seconds, also the first time.

- No extra app has to start or stay running, so there is nothing to exempt from battery optimization.
- Tap an app to open it. Tap outside the folder, press Back or press Home to close it.
- If the new window can't be shown, the folder opens the old way.

## How the fast folders work

The module already runs inside the launcher. It catches the launcher's call to open a folder icon (`LauncherApps.startMainActivity`) and shows the folder in a window of the launcher instead. When the folder closes it calls the drawer's own `backFromApp()`. Without that the drawer thinks an app is still opening and ignores the next tap. The code is in `FolderWindow.java` and `FolderPopup.java`.

## Install

```powershell
adb install -r --no-incremental APPLLP7-App-Drawer-v2.4.apk
adb shell pm grant com.appllp7.fullfirstpage android.permission.WRITE_SECURE_SETTINGS
adb reboot
```

Install it as an update of the existing module. Your folders are kept. `app_list_style` must be `5`, as before.

## Tested on V1.2 (30 December 2026)

Several folders opened one after another, closing with Back, Home and a tap outside, opening an app from a folder, editing a folder, and a restart. Taps were sent by command.

## Build

Android Gradle project, `compileSdk 35`, Java 17: `gradle :app:assembleDebug`. Same signing key as the earlier releases.

## Rollback

```powershell
adb install -r -d ../App-Drawer-Folders-CloseAll-StayOn-NotificationTap-v2.3.3/APPLLP7-App-Drawer-v2.3.3.apk
adb reboot
```
