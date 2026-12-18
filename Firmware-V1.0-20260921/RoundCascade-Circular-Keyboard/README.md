# RoundCascade circular keyboard for APPLLP 7 Pro

**Verified December 17, 2026 on the APPLLP 7 Pro**, Android 15, 466 × 466 native resolution, HeliBoard 4.2 (`helium314.keyboard`). The regular QWERTY layout is kept familiar while the lower rows, Shift/Delete controls, and spacebar/action row taper inward to avoid the circular screen's cropped corners. This is a **HeliBoard custom-layout configuration**, not a Magisk or Vector module.

![RoundCascade on the watch](verified-keyboard.png)

## Files

- [`RoundCascade-QWERTY.json`](RoundCascade-QWERTY.json): staggered main alphabetic layout with progressively narrower rows.
- [`RoundCascade-Functional.json`](RoundCascade-Functional.json): narrowed Shift/Delete keys and centered bottom function row.

## Install / adapt

1. Install HeliBoard 4.2 and retain your existing input method as a fallback. Copy both JSON files to your watch, e.g. `adb push RoundCascade-QWERTY.json /sdcard/Download/` and likewise for `RoundCascade-Functional.json`.
2. Back up your HeliBoard settings before changing custom layouts. In **HeliBoard Settings > Languages & Layouts > English (US) > Layout**, use **Add custom layout** to create a custom layout. HeliBoard offers a file picker or editable layout text; load the main JSON as applicable, save it, and enable the resulting English custom subtype.
3. The functional bottom-row layout was installed by replacing the **existing** user-custom functional layout file in HeliBoard's app-private `files/layouts/functional/` directory via `su`, then restarting HeliBoard. **Do not paste the original watch's randomly generated file names onto another watch.** Resolve your own path using the `layout_FUNCTIONAL` key in `/data/user_de/0/helium314.keyboard/shared_prefs/helium314.keyboard_preferences.xml`, and back up that file before replacing it. Restore that backup to roll back, or switch back to the original keyboard/layout in HeliBoard.
4. Restart HeliBoard or switch input methods away and back, then test QWERTY, Shift, Delete, space and the lower corners on the physical circular display.

## Validation and limitations

- Screen capture and touchscreen test on the APPLLP 7 Pro confirmed lower-row interaction (`zf b` typed from the new layout). Original HeliBoard remained installed; no system partition modifications.
- Tested on the **letter keyboard**, not the numeric/symbol/emoji layouts. It does not apply a true circular clipping mask to other app interfaces.
- On-screen screenshots are square; evaluate edge clipping on the *physical round screen*.
- Do not install on the APPLLP 5 Pro without separate screen-fit validation.
