# Prefer File Manager Plus for opening files

Android 15 on the APPLLP Pro watches can launch an unsuitable **music/audio browser** or an unintended handler when apps ask you to choose a file. For supported **Open document** intents, use **File Manager Plus** as the preferred picker. This changes Android's *preferred-activity mapping*, not a setting in HeliBoard.

## Requirements

- File Manager Plus installed (`com.alphainventor.filemanager`).
- The app requesting the file must issue an intent compatible with File Manager Plus, such as `android.intent.action.OPEN_DOCUMENT`.

## Set the default

1. Open any app that uses **Open / Import file**. On HeliBoard 4.2 the reproducible path is **Settings → Secondary layouts → Functional keys → Load file** (also available via the custom layout's **Load file** control).
2. When Android displays **Complete action using**, select **File Manager +**, **not** the OEM **File Manager** or music app.
3. Tap **Always**, not **Just once**.
4. Open the file browser again. File Manager Plus should appear immediately for the same type of file-opening request.

If another app or picker has already been selected by default, clear the relevant application's *Open by default / Clear defaults* entry in Android's App settings, then repeat the chooser selection. An advanced alternative is `adb shell cmd package clear-package-preferred-activities PACKAGE_NAME` (this clears **all** preferred-activity assignments for that package, not just file opening).

## Verify

With ADB available, run:

```sh
adb shell dumpsys package preferred-xml
```

Find an item for `com.alphainventor.filemanager/.activity.PickerActivity` whose filter contains `android.intent.action.OPEN_DOCUMENT` and `android.intent.category.OPENABLE`. This confirms an Android preferred-activity entry, not that every app must use that handler.

## Scope and limitations

- **OPEN_DOCUMENT**: chooser selection can prefer File Manager Plus when offered. Some apps use Android's built-in DocumentsUI for the Storage Access Framework and need its URI-permission flow.
- **GET_CONTENT**: a separate action; it may still show DocumentsUI or a different chooser, and the preference above does not override it.
- **ACTION_PICK**, photo pickers, SAF provider APIs, and app-specific browsing interfaces may behave differently. Do not disable or uninstall Android DocumentsUI or MediaProvider: those are core storage interfaces and removal can break file selection.
- No root, Vector, Magisk, reboot, or system APK modification is needed for the preference change.

**Verification:** The default-choice action and preferred-activity XML were tested on the **APPLLP 5 Pro** on December 17, 2026. On the **APPLLP 7 Pro**, the same Android procedure is documented here but the preferred rule has **not** been independently applied or verified on that watch as part of this release.
