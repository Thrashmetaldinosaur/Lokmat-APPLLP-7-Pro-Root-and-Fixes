# App DPI v1.6 for V1.2: a lower DPI for the apps you pick (`com.appllp7.appdpi`)

Vector module. Download: [APPLLP7-App-DPI-v1.6.apk](APPLLP7-App-DPI-v1.6.apk) ([SHA-256](SHA256SUMS.txt)).

The watch runs at 182 DPI, which makes phone apps look oversized on the 466x466 screen. App DPI runs only the apps you pick at a lower DPI, so everything in them is smaller and more fits. The watch face, launcher and every other app stay at 182.

## Install

1. Install the APK:

```powershell
adb install -r --no-incremental APPLLP7-App-DPI-v1.6.apk
```

2. In Vector, turn on **App DPI**. No restart is needed.
3. Open **App DPI** on the watch, tap an app and pick 170, 160, 150, 140 or 130. Lower is smaller. **Normal** puts it back.
4. Open the app again.

App DPI asks for root so it can add the app to its own scope in Vector and close it for you.

**If it says "No root":** on the test watch, Magisk refused the request without showing a prompt. Either way below works.

- **Without root:** in Vector, open App DPI, tick the app, then close the app and open it again. A ticked app with no DPI picked runs at 150.
- **Allow root from a PC:** get App DPI's uid with `adb shell pm list packages -U com.appllp7.appdpi`. Then run `adb shell`, then `su`, then this line with your number in place of `UID`:

```sh
magisk --sqlite "insert or replace into policies (uid,policy,until,logging,notification) values (UID,2,0,1,1)"
```

To set an app from a PC (`--ei dpi 0` is normal):

```powershell
adb shell am start -n com.appllp7.appdpi/.MainActivity --es pkg com.spotify.music --ei dpi 150
```

## Mureka

Mureka sizes its layout from the screen width and ignores DPI, so its player controls end up below the bottom of the screen. While Mureka has a DPI below 182 in App DPI, the module draws it narrower instead, with a black bar on each side:

- It opens at 56% of the screen width, the biggest size tested that still shows every player control.
- Tap a black bar for a bigger view without the controls. Tap again to go back. It opens at the size you used last.

To change the 56% (the second line adds a gap at the top and bottom, as a percent of the screen):

```powershell
adb shell settings put global appllp7_dpi_small_width 54
adb shell settings put global appllp7_dpi_small_edge 0
```

Tap a black bar twice to see the change. For another app that ignores DPI, add its package name to `NARROW` in `Hook.java` and rebuild.

## Checked on the watch (V1.2, 23 December 2026)

- Suno, Spotify and YouTube ReVanced: the opening screens are smaller at 150. Playback screens and full screen video weren't checked.
- Mureka: the player controls show and respond, and it opens at the small size after a full close.

## Remove

Turn App DPI off in Vector or run `adb uninstall com.appllp7.appdpi`, then close the apps and open them again.
