# APPLLP 7 Pro fixes for firmware V1.0 (`LOKMAT_APPLLP_7_PRO_C30_EN_V1.0_20260921`)

These are the original fixes, tested on V1.0 from slot A. Several of them refuse to run on other firmware. If your watch has taken the V1.2 OTA, use [Firmware-V1.2-20261201](../Firmware-V1.2-20261201/README.md). The root guide is in the main [README](../README.md).

## Find a fix (V1.0)

**Pick what you want the watch to do.** These are separate fixes; you do not need to install everything. Read each guide's model requirements and rollback instructions first.

| What you want to change | Guide / download | Status |
| --- | --- | --- |
| **Raise your wrist to see a large clock**; tap to dismiss; automatically rearm, optionally after reboot | [Automatic wrist-raise clock v1.2.3 (current)](Wrist-Raise-Clock-Auto-v1.2.3/README.md) Â· [APK](Wrist-Raise-Clock-Auto-v1.2.3/Glance-Auto-v1.2.3.apk) | No media controls; gesture clock/brightness/boot behavior preserved |
| **Stop Home crashing during VLC playback and add Wireless ADB to the watch swipe-down panel** | [OEM Launcher + Wireless ADB v6](OEM-Launcher-Media-and-Wireless-ADB-v6/README.md) Â· [APK](OEM-Launcher-Media-and-Wireless-ADB-v6/APPLLP7-Media-Wireless-ADB-v6.apk) | Verified first-position OEM shortcut, launcher cover-art cap and existing watch-face guards |
| **Hide the persistent Glance clock notifications** without removing its overlay permission | [Hide overlay warning and snooze ongoing notification](Hide-Glance-Notifications/README.md) | Rooted per-channel importance=None fix; optional one-year foreground-service snooze |
| **Show 10 app icons per page, remove the giant clock/date, and retain four favorites** | [App drawer: 10 icons, no clock (current v1.7)](App-Drawer-10-Icons-No-Clock/README.md) | Verified Vector module; current v1.7 [source and release notes](App-Drawer-10-Icons-v1.7-Current/README.md) |
| **Make top notification banners fit the circular screen** (without changing scaling or tilt) | [Round-screen heads-up notifications v0.1](Round-Screen-HeadsUp-Notifications/README.md) Â· [Signed APK](Round-Screen-HeadsUp-Notifications/APPLLP-Round-HeadsUp-v0.1.apk) | Tested on 466 Ã— 466 APPLLP 7 Pro; scoped only to Heads-up notifications app; reversible |
| **Make notification cards more compact** | [Smaller notification cards](Smaller-Notification-Cards/README.md) | v2 verified; denser v3 experimental |
| **Dismiss the green charging animation with a tap** | [Charging-screen tap-to-dismiss v0.1](Charging-Screen-Tap-to-Dismiss/README.md) Â· [Signed APK](Charging-Screen-Tap-to-Dismiss/APPLLP-ChargeTap-v0.1.apk) | Tested with ADB touch on the watch; charging continues; instant rollback |
| **Open native Recents by holding the watch face** instead of changing faces | [Home long-press opens Recents v0.2](Home-LongPress-Opens-Recents/README.md) Â· [Signed APK](Home-LongPress-Opens-Recents/APPLLP-Home-LongPress-Recents-v0.2.apk) | Tested after reboot; toggle instantly restores original face picker; launcher-only Vector module |
| **Rotate the watch interface 25 degrees clockwise with video-friendly tilt zoom** | [System-wide Tilt + All Apps coordinate fix](System-Wide-Tilt-and-AllApps-Touch-Fix/README.md) | User-approved 25-degree Tilt tile v0.2, tilt-only 100% zoom; long/square-aspect diagonal cutoff remains an accepted limitation |
| **Make apps bigger in square-screen mode** on the round display | [Larger square-screen apps](Make-Square-Apps-Larger/README.md) | Verified Vector module |
| **Show Fahrenheit in OEM weather and on watch faces** | [Standalone historical fix](Fahrenheit-on-Weather-and-Watchfaces/README.md) | Launcher-scoped Fahrenheit behavior is also retained by the current v6 module |
| **Disable unwanted factory fitness/health apps** | [Disable seven stock fitness apps](Disable-Stock-Fitness-Apps/README.md) | Verified, reversible; removes fitness functions |
| **Enable Light Doze but leave Deep Doze off** | [Light Doze mode](Enable-Light-Doze-Mode/README.md) | Verified after full reboot; battery savings not quantified |
| **Install a minimal black digital watch face** | [Minimal black watch face guide](Minimal-Black-Watch-Face/README.md) | Installation confirmed; watch-face assets are **not** hosted here |
| **Mirror sign-in and other "secure" screens in scrcpy** instead of a black screen | [No FLAG_SECURE v1.0](Show-Secure-Screens-in-scrcpy/README.md) · [Signed APK](Show-Secure-Screens-in-scrcpy/APPLLP5-No-Flag-Secure-v1.0.apk) | Verified on the 5 Pro (Audible sign-in captured); **untested on the 7 Pro**; System Framework-only Vector module, reversible |

### Older versions and alternative approaches

| Older option | Why it is here |
| --- | --- |
| [Automatic wrist-raise clock v1.1](Wrist-Raise-Clock-Auto-v1.1/README.md) | Historical first release; current clock is v1.2.3 |
| [Automatic wrist-raise clock v1.2.2](Wrist-Raise-Clock-Auto-v1.2.2/README.md) | Historical media guard release; v1.2.3 supersedes it |
| [10-icon app drawer v1.6](App-Drawer-10-Icons-v1.6-Previous/README.md) | Previous working version; superseded by v1.7. **Do not install as a second module.** |
| [Previous Fahrenheit weather polling script](Old-Fahrenheit-Weather-Script/README.md) | Historical workaround with double-conversion risks; use the current Fahrenheit fix above instead |
| [YouTube/ReVanced automatic fullscreen v6.2](Auto-Fullscreen-YouTube-v6.2/README.md) | Previously verified Magisk approach; later disabled as redundant when ReVanced's own fullscreen setting worked |

