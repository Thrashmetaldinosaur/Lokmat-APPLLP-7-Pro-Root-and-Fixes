# APPLLP 7 Pro fixes for firmware V1.2 (`LOKMAT_APPLLP_7_PRO_C30_EN_V1.2_20261201`)

These are the fixes running on the reference watch after the official V1.2 OTA (installed 18 December 2026). Every folder here was checked on the watch on V1.2. For the older V1.0 firmware, use [Firmware-V1.0-20260921](../Firmware-V1.0-20260921/README.md) instead.

Check your firmware first:

```powershell
adb shell getprop ro.build.display.id
adb shell getprop ro.boot.slot_suffix
```

**Updating a rooted watch from V1.0?** Follow [Update to V1.2 and keep root](Update-to-V1.2-Keeping-Root/README.md) first.

## What the OTA changed for these fixes

- **The OEM launcher (`MtkLauncher3QuickStep`) was replaced.** It has a redesigned swipe-down panel (music tile, vertical sliders, calendar card, tiles laid out from the bottom up) and every resource id was renumbered.
- **The firmware string changed** from `..._V1.0_20260921` to `..._V1.2_20261201`. Several V1.0 modules refuse to run on any other string as a safety guard, so after the OTA they loaded but did nothing.
- **The watch now runs from slot B** (`_b`). The V1.0 Light Doze module only allowed slot A.
- **The watch-face engine fixed LOKMAT's month-off-by-one bug**, so the old `month.xml` workaround now shows the month one too high.
- Root survived as Magisk 31.1 on slot B. Vector (LSPosed) kept all modules enabled with the same scopes.

The root guide in the main [README](../README.md) was written for V1.0 on slot A. Its "never switch to slot B" warning applied to that firmware, where slot B was empty. After the V1.2 OTA, slot B is the active, complete slot. **Do not switch slots manually.**

## New on V1.2 (22 and 23 December 2026)

| What it does | Folder |
| --- | --- |
| App drawer folders, a Close all apps button that force stops apps and clears their caches, a fix for notifications that close to the watch face instead of opening the app, and a Stay on charging tile. Replaces the v1.9.1 and [v2.2](App-Drawer-Folders-StayOn-NotificationTap-v2.2/README.md) drawer modules. v2.4 opens folders right away; the [v2.3.3 page](App-Drawer-Folders-CloseAll-StayOn-NotificationTap-v2.3.3/README.md) describes the other features. | [App-Drawer-Folders-CloseAll-StayOn-NotificationTap-v2.4](App-Drawer-Folders-CloseAll-StayOn-NotificationTap-v2.4/README.md) |
| Shows the incoming call screen when the watch only rings and vibrates | [Incoming-Call-Screen-Fix](Incoming-Call-Screen-Fix/README.md) |
| Turns off DuraSpeed, the built-in cleaner that very likely force stops WhatsApp and other background apps | [Turn-Off-DuraSpeed](Turn-Off-DuraSpeed/README.md) |
| Runs the apps you pick at a lower DPI so more fits on the screen, and makes Mureka's player controls fit | [App-DPI-Lower-DPI-Per-App-v1.6](App-DPI-Lower-DPI-Per-App-v1.6/README.md) |
| Which T-Mobile Visual Voicemail version works, tested with a Mint SIM | [T-Mobile-Visual-Voicemail](T-Mobile-Visual-Voicemail/README.md) |
| Every app follows the square and rectangle modes, including Chrome, Settings and recents, and both shapes fit the round screen, and YouTube's bottom icons respond to taps (27 December 2026, v1.9 on 31 December, which also fixes taps in tilt: app drawer taps, long press and buttons just above the keyboard, such as WhatsApp's send). Replaces Square Scale. | [Square-and-Rectangle-Modes](Square-and-Rectangle-Modes/README.md) |

## Updated for V1.2

| What it does | Folder | What changed for V1.2 |
| --- | --- | --- |
| Fahrenheit on watch faces, Wireless ADB tile in the swipe-down panel, VLC cover-art crash guard, watch-face null guard, panel tile order | [OEM-Launcher-Weather-QuickSettings-v6.2](OEM-Launcher-Weather-QuickSettings-v6.2/README.md) | Accepts V1.2. Adds a second Fahrenheit hook that V1.2's face needs. Puts Wireless ADB in the top-right tile and lets you pin the bottom tiles. |
| App drawer: 10 icons per page, no clock, favorites row and fifth favorite | [App-Drawer-10-Icons-No-Clock-v1.9.1](App-Drawer-10-Icons-No-Clock-v1.9.1/README.md) | Accepts V1.2. Same behavior as v1.9. Newer version: v2.2 above. |
| Smaller notification cards | [Smaller-Notification-Cards-v3.4](Smaller-Notification-Cards-v3.4/README.md) | Accepts V1.2, finds the card's views by name instead of V1.0's fixed ids, and hooks the card holder directly. |
| Light Doze after every boot | [Enable-Light-Doze-Mode](Enable-Light-Doze-Mode/README.md) | v1.1 runs on slot A or slot B. |
| Minimal black watch face | [Minimal-Black-Watch-Face](Minimal-Black-Watch-Face/README.md) | `month.xml` no longer shifts the month (V1.2 already counts months correctly). |

## Work unchanged on V1.2 (same files as V1.0)

| What it does | Folder | Checked on V1.2 |
| --- | --- | --- |
| Raise your wrist to see a large clock | [Wrist-Raise-Clock-Auto-v1.2.3](Wrist-Raise-Clock-Auto-v1.2.3/README.md) | Service running after the OTA |
| Hide the Glance overlay notifications | [Hide-Glance-Notifications](Hide-Glance-Notifications/README.md) | Channel settings survived |
| Tilt tile, global tilt and All Apps touch fix | [System-Wide-Tilt-and-AllApps-Touch-Fix](System-Wide-Tilt-and-AllApps-Touch-Fix/README.md) | Hooks load; Tilt tile shows in the new panel |
| Bigger square-screen apps | [Make-Square-Apps-Larger](Make-Square-Apps-Larger/README.md) | Hook loads. Replaced by Square-and-Rectangle-Modes above. |
| Disable the stock fitness apps | [Disable-Stock-Fitness-Apps](Disable-Stock-Fitness-Apps/README.md) | Still disabled |
| RoundCascade circular keyboard | [RoundCascade-Circular-Keyboard](RoundCascade-Circular-Keyboard/README.md) | HeliBoard still default |
| Round heads-up notifications | [Round-Screen-HeadsUp-Notifications](Round-Screen-HeadsUp-Notifications/README.md) | Targets a third-party app the OTA didn't touch; not re-tested by hand |
| Tap to dismiss the charging screen | [Charging-Screen-Tap-to-Dismiss](Charging-Screen-Tap-to-Dismiss/README.md) | The charging app is unchanged by the OTA; not re-tested by hand |
| Hold the watch face to open Recents | [Home-LongPress-Opens-Recents](Home-LongPress-Opens-Recents/README.md) | Hook loads and its target class exists in V1.2; not re-tested by hand |

## Installing on V1.2

- Vector modules: `adb install -r --no-incremental <apk>`, keep the scope at `com.android.launcher3` only unless the module's page says otherwise, then reboot. All APKs here are signed with the same key as the earlier releases, so they update in place.
- After any OTA, the Wireless ADB listener is off again. Re-enable it over USB with `adb tcpip 5555`.

Personal device logs, serial numbers and firmware images are not published.
