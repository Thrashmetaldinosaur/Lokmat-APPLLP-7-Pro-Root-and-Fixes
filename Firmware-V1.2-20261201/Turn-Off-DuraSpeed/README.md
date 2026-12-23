# Turn off DuraSpeed

**Problem:** background apps get force stopped. On the reference watch WhatsApp was force stopped seven times in four days, and once stayed off for more than two hours. A force stopped app gets no push notifications until something opens it again.

**Likely cause:** DuraSpeed, MediaTek's background app cleaner. It is on by default and can force stop background apps 5 minutes after the screen turns off, and its list of protected apps is empty. Its log on the reference watch showed it stopping two other apps exactly this way. It was not caught stopping WhatsApp itself, so for WhatsApp this is very likely but not proven.

**Removing the DuraSpeed app is not enough.** The app (`com.mediatek.duraspeed`) is only the settings screen. The part that closes apps is built into Android (`/system_ext/framework/duraspeed.jar`) and keeps running without it.

## Fix

No root, module or file changes needed:

```powershell
adb shell settings put global setting.duraspeed.enabled 0
adb shell settings put system setting.duraspeed.enabled 0
```

Set both. The `global` value turns DuraSpeed off right away. The `system` value is the one it reads at startup.

If the screen went off shortly before you ran the commands, one last cleanup may still happen, because a countdown that has already started is not cancelled.

Apps that were already force stopped stay stopped until you open them once.

## Check

```powershell
adb shell dumpsys duraspeed status
```

It should print `false`.

To see which process last stopped an app, and when:

```powershell
adb shell dumpsys activity exit-info com.whatsapp
```

## Trade-off

Apps stay open in the background longer, which may use a little more battery and memory. Android still closes apps itself when memory runs low.

## Tested

On V1.2, 23 December 2026:

- The status changed from `true` to `false` right away, without a restart.
- It was still `false` after a restart.
- With it off, the screen stayed off for 5 and a half minutes and the log shows no apps force stopped. WhatsApp kept running. This was one full screen-off, not a long-term test.

## Undo

Neither value was set on the reference watch before this, and DuraSpeed treats that as on. Delete both, then restart the watch (the undo has not been tested):

```powershell
adb shell settings delete global setting.duraspeed.enabled
adb shell settings delete system setting.duraspeed.enabled
```
