# Smaller notification cards v3.4 for V1.2 (`com.appllp7.compact`)

Vector module, scope `com.android.launcher3` only. Download: [APPLLP7-Compact-Notifications-v3.4.apk](APPLLP7-Compact-Notifications-v3.4.apk) ([SHA-256](SHA256SUMS.txt)).

## What it does

It shrinks the OEM notification cards so more fit on the round screen:

- Title 14 sp (one line), body 12 sp (up to two lines), time 10 sp
- App icon 24 dp
- Tighter top and bottom spacing

Card width, side insets, buttons, swipe-to-dismiss and tap actions are left alone.

## What changed from v3 (V1.0)

- The firmware guard accepts V1.2.
- V1.2 renumbered every launcher resource id, and the card's root view no longer has an id. v3.4 looks up `tv_title`, `tv_content`, `tv_time`, `img_avatar` and `fl_content` by name at runtime, and uses the row itself as the root when there is no `slideLayout`.
- On V1.2 the adapter's bind hook doesn't always fire, so v3.4 also hooks the card's view holder when it is created and re-applies the sizes each time a row is attached to the screen.

Tested on V1.2 (18 Dec 2026). The module log shows `ROW_RESIZED`, and the panel shows the small cards.

## Install

```powershell
adb install -r --no-incremental APPLLP7-Compact-Notifications-v3.4.apk
adb reboot
```

## Rollback

Disable the module in Vector and reboot. The cards go back to LOKMAT's size.
