# Square and rectangle modes that work in every app

One Vector (LSPosed) module for both the APPLLP 5 Pro and the APPLLP 7 Pro: `com.appllp5.screenmodes`, **APPLLP Screen Modes v1.9**. It replaces [Square Scale](../Make-Square-Apps-Larger/README.md).

APK SHA-256: `c0becec503c8e40968a0316566aa45423b54f8c8a0e8c4d87b27446706f5ec50`

## What was wrong

The Aspect ratio tile in the swipe-down panel cycles through off, square and rectangle. Three things didn't work well:

- **Some apps ignored it.** The firmware has a built-in list of apps that never shrink. It matches any package with `com.android` in its name, so Chrome was on it, along with Settings, Clock and most of the watch's own apps. Chrome ignored square completely. In rectangle it got the taller screen but wasn't shrunk to fit it.
- **Parts were cut off.** The corners of both shapes, and the buttons in them, ended up outside the round glass.
- **YouTube's bottom icons ignored taps** in both modes. YouTube ReVanced's did too.

## What the module does

- **Every app follows the tile**, including Chrome, Settings and the watch's own apps.
- **Recents follows it too.** The cards and the two buttons under them shrink together.
- **Taps land where they should** in apps that use a tap's real screen position, such as YouTube (new in v1.6).
- **App drawer taps are more forgiving**, tilted or not (new in v1.8). The stock drawer ignored a tap if the finger slid even 2 pixels or stayed down longer than 0.35 seconds. Now it can slide up to 12 pixels and stay down up to 0.5 seconds.
- **Long press in the app drawer works while the watch is tilted** (new in v1.8). Before, it did nothing with [system-wide tilt](../System-Wide-Tilt-and-AllApps-Touch-Fix/README.md) on.
- **Buttons just above the keyboard work while the watch is tilted** (new in v1.9). Before, the keyboard took the tap. WhatsApp's send button did nothing, for example.
- **Sizes that fit the round screen:**

| Mode | Stock | Module |
| --- | --- | --- |
| Square | 0.72 | 0.74 |
| Rectangle | 0.86 | 0.83 |

  At 0.74 only the bare tips of the square's corners touch the edge. The largest square with nothing cut off at all is 0.707, and the largest rectangle is 0.832.
- **These stay full size:** the home screen, app drawer, side panels, charging screen, ambient clock and the Glance Auto wrist-raise clock (added in v1.7).

## Known limits

- **Quick settings, notifications and the wrist-raise clock look smaller when opened over an app in rectangle.** That is stock behavior. Rectangle switches the whole display to 1.5 times its height (480x720 on the 5 Pro, 466x699 on the 7 Pro), so everything drawn over the app shrinks as well. Versions 1.3 and 1.4 switched the display back while a panel was open, but the visible jump was worse, so it was removed.
- Apps made for a short round screen, such as Calculator and Files, sit in the top part of the rectangle with empty space below. They look better in square.
- **The touch correction only works in apps in the module's scope.** Newly installed apps have to be added: tick them in Vector, or run `scope-all-apps.sh` again.

## Install

```
adb install -r --no-incremental APPLLP5-Screen-Modes-v1.9.apk
adb push scope-all-apps.sh /data/local/tmp/
adb shell su -c "sh /data/local/tmp/scope-all-apps.sh"
adb shell su -c "/data/adb/lspd/cli modules enable com.appllp5.screenmodes"
adb shell su -c "/data/adb/lspd/cli modules disable com.zvi.squarescale"
adb shell su -c "setprop persist.sys.square_scale 0.74"
adb reboot
```

The scope needs **System Framework** (both `android` and `system`), the **launcher** (`com.android.launcher3`), and each app whose taps should be corrected. [scope-all-apps.sh](scope-all-apps.sh) adds all of these, with every app that has an icon. It replaces the module's current scope. Skip the Square Scale line if you never installed it. The `setprop` line matters if you did, because the module reads the same property and would keep your old size.

After the reboot, tap the Aspect ratio tile to pick a mode. If one is already on, cycle through to it again so the new size is saved.

## Change the sizes

```
adb shell su -c "setprop persist.sys.square_scale 0.78"
adb shell su -c "setprop persist.sys.rect_scale 0.80"
```

Range 0.5 to 1.0. Applies the next time you pick that mode from the tile.

## Testing

- **7 Pro, v1.9** (Dec 31, 2026), on V1.2, tilted 25 degrees: WhatsApp's send button, confirmed by hand. Also, with taps sent by command: typing, buttons beside the keyboard in YouTube ReVanced at full size and in square, YouTube ReVanced's bottom icons, and Settings. On DM200: a button beside the keyboard in YouTube ReVanced's search. Not tested: tilt with rectangle.
- **7 Pro, v1.8** (Dec 30 and 31, 2026), on V1.2 and DM200, upright and tilted 25 degrees: drawer taps that hold still, slide or last 0.38 seconds, long press and folders. Page swipes and quick settings were also checked on V1.2, and Chrome in square on DM200. Taps were sent by command.
- **7 Pro, v1.7** (Dec 30, 2026): after a reboot, the wrist-raise clock's window covers the full screen with YouTube in square behind it, and YouTube's bottom icons still work. The clock wasn't checked in rectangle.
- **7 Pro, v1.6** (Dec 30, 2026): YouTube 21.45.82 bottom icons in square and rectangle, YouTube ReVanced bottom icons, Play Store and Settings taps, scrolling, and typing in Chrome with HeliBoard, all with taps sent by command. Not tested: pinch to zoom or pop-up menus.
- **7 Pro** (build LOKMAT_APPLLP_7_PRO_C30_EN_V1.2_20261201, Dec 27, 2026): Chrome, Settings and recents in both modes, and the real tile through square, rectangle and off. v1.5 was loaded by restarting the launcher; the system part has been through a reboot only as v1.4, which has the same code there. Not tested on the V1.0 firmware.
- **5 Pro** (build LOKMAT_APPLLP_5_PRO_EN_20261017): earlier versions of the same module were tested in more apps. See the [5 Pro repo](https://github.com/Thrashmetaldinosaur/Lokmat-APPLLP-5-Pro-Root-Tweaks-and-Fixes/tree/main/Square-and-Rectangle-Modes).

## How it works

- In `system_server` it hooks the settings provider and replaces the tile's fixed 0.72 and 0.86 as they are saved to `watch_small_screen_scale_h` and `_v`. `adb shell settings put` goes through the same path, so writing 0.72 or 0.86 by hand is replaced too.
- Also in `system_server`, it replaces the answer of `Configuration.isSpecialApp()`, the firmware's list, with a short list of things that should stay full size.
- In the launcher it shrinks the recents cards by the same scale. Recents is drawn in the home screen's own window, which has to stay full size.
- In each app in the scope it corrects touches. The watch shrinks the app's window, and Android converts a touch's position inside the window (`getX()`) but leaves its raw position (`getRawX()`) in real screen pixels, while the app's own layout is still full size. YouTube's bottom bar appears to use the raw position. Each touch is rebuilt as it enters the window so both agree. When the modes are off they already agree and the touch is left alone.
- In the launcher it also makes a touch's raw position agree with its corrected one. Tilt turns `getX()` but not `getRawX()`, and the app drawer compares the two, so in tilt every long press looked like a swipe. A finger that has moved less than 12 pixels is reported at the spot where it landed.
- Also in `system_server`, it checks each touch that starts while tilt is on and the keyboard is open. Android keeps a window's touch area as an upright box, so the tilted keyboard gets the box around its turned shape, which also covers part of the app. A touch outside the real keyboard is handed to the app with Android's own `transferTouchGesture`. The code is in `TiltKeyboard.java`.

There is no background script and no polling.

## Remove

Disable `com.appllp5.screenmodes` in Vector and reboot, or run `adb uninstall com.appllp5.screenmodes` and reboot.

**Warning:** this hooks `system_server`. A broken hook there can stop the watch from booting until the module is disabled (Vector safe mode). Only use it on the firmware listed under Testing.

## Source

Full source is in [src](src), with [build.py](build.py) to build it (Android SDK 35 and a JDK; signs with your own debug key).
