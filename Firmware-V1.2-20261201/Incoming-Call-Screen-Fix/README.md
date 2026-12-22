# Incoming call screen fix

**Problem:** the watch rings and vibrates, but no call screen appears.

**Cause:** the firmware ships with pop-up notifications turned off (`heads_up_notifications_enabled` is `0`). When the watch is unlocked with the screen on, Android then blocks the full-screen call notification. SystemUI logs `FSI suppressed: no HUN or keyguard`.

## Fix

No root or module needed:

```powershell
adb shell settings put global heads_up_notifications_enabled 1
```

It takes effect right away. Other apps' pop-up notifications will also start to appear.

## Check

```powershell
adb shell settings get global heads_up_notifications_enabled
```

It should print `1`. If the call screen goes missing again, check this first, because a settings reset may turn it back to `0`.

Tested on V1.2 (22 December 2026) with Google Phone. WhatsApp calls use the same kind of notification but were not tested.

## Undo

```powershell
adb shell settings put global heads_up_notifications_enabled 0
```
