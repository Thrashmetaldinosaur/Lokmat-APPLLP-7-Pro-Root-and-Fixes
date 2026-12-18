# Update a rooted APPLLP 7 Pro from V1.0 to V1.2 and keep root

This is how the reference watch went from `LOKMAT_APPLLP_7_PRO_C30_EN_V1.0_20260921` (rooted, slot A) to `LOKMAT_APPLLP_7_PRO_C30_EN_V1.2_20261201` (rooted, slot B) on 18 December 2026, using LOKMAT's own System Update app. No fastboot flashing and no data wipe.

**How it works:** the watch is A/B. System Update writes V1.2 to the **inactive** slot while you keep running on the old one. Before you reboot, you overwrite the new slot's stock `init_boot` with a Magisk-patched copy of that same V1.2 `init_boot`. The watch then boots V1.2 already rooted.

**Risk:** this writes a boot partition. If the patched image is wrong, the watch won't boot V1.2 and should fall back to the old slot, but keep the backups from step 1 and the stock root guide's recovery steps at hand. Only use files from your own watch and your own update package.

## You need

- A watch already rooted on V1.0 with Magisk 31.1 ([root guide](../../README.md#rooting-guide-for-the-tested-firmware)), with USB debugging authorized
- `adb` on Windows, and [payload-dumper-go](https://github.com/ssut/payload-dumper-go)
- The two files in this folder: [`patch_init_boot.sh`](patch_init_boot.sh) and [`Watch-And-Patch-Inactive-Slot.ps1`](Watch-And-Patch-Inactive-Slot.ps1)
- Battery above 30%

## 1. Back up first

With root, pull your current boot images and Magisk data to the PC:

```powershell
foreach ($p in 'init_boot_a','init_boot_b','boot_a','vendor_boot_a','dtbo_a','vbmeta_a','lk_a') {
  adb shell su -c "dd if=/dev/block/by-name/$p of=/sdcard/Download/$p.img"
  adb pull /sdcard/Download/$p.img
}
adb shell su -c "tar czf /sdcard/Download/magisk-data.tgz /data/adb"
adb pull /sdcard/Download/magisk-data.tgz
```

## 2. Download the update, but don't install it yet

On the watch, open **System Update** (`com.wiite.update`). It should offer V1.2 (49.07 MB, release date 2026-12-11). Tap **Download** and wait. **Don't tap Install yet.**

Copy the downloaded package to the PC. System Update keeps it in `/data/ota_package/`:

```powershell
adb shell su -c "ls -l /data/ota_package/"
adb shell su -c "cp /data/ota_package/<file> /sdcard/Download/LOKMAT-V1.2-OTA.zip"
adb pull /sdcard/Download/LOKMAT-V1.2-OTA.zip
```

## 3. Get the stock V1.2 `init_boot` and patch it on the watch

```powershell
tar -xf LOKMAT-V1.2-OTA.zip payload.bin
payload-dumper-go -p init_boot -o new payload.bin
certutil -hashfile new\init_boot.img SHA256      # this is your StockSha256
adb push new\init_boot.img /sdcard/Download/init_boot_stock.img
adb push patch_init_boot.sh /sdcard/Download/patch_init_boot.sh
adb shell su -c "sh /sdcard/Download/patch_init_boot.sh"
```

The script prints `PATCH_PREPARED` and two hashes. The second one (for `new-boot.img`) is your `PatchedSha256`. The patched image is left at `/sdcard/Download/init_boot_magisk.img`.

On the reference watch the hashes were:

| Image | SHA-256 |
| --- | --- |
| Stock V1.2 `init_boot` | `f73cf7bf893ae0b8156d2f6e4f01deb9309e4f0d53b6c56a34c45220cbd8fed6` |
| Magisk 31.1 patched | `1dbffc32728d00971d9d0fa5e614dd5de5e3cb89e88e528227bee96d5c650371` |

Your stock hash should match if you have the same update. A different patched hash is normal if your Magisk build differs.

## 4. Start the watcher, then install

Keep the watch on USB. In PowerShell:

```powershell
.\Watch-And-Patch-Inactive-Slot.ps1 -Serial <your serial> -StockSha256 <stock hash> -PatchedSha256 <patched hash>
```

When it prints `Watching System Update...`, tap **Install** on the watch. When System Update finishes writing, the script:

1. checks the install succeeded (`errorCode=0`) and you're still on the old slot,
2. checks the new slot's `init_boot` is exactly the stock V1.2 image,
3. writes the patched image there and verifies its hash.

**Wait for `INACTIVE_SLOT_PATCH_SUCCESS`.** Then tap **Restart immediately** in System Update.

If it prints anything else, nothing is broken yet, because you're still running the old slot. Don't reboot. Read the message: a hash mismatch means a different update package or image.

## 5. After the reboot

```powershell
adb shell getprop ro.build.display.id   # LOKMAT_APPLLP_7_PRO_C30_EN_V1.2_20261201
adb shell getprop ro.boot.slot_suffix   # the other slot, e.g. _b
adb shell su -c id                      # uid=0(root)
```

Magisk modules and Vector carry over. Several V1.0 fixes have a firmware or slot guard and silently stop working on V1.2. Install the updated ones from [this folder](../README.md), then reboot once more. Wireless ADB is off after the update; turn it back on with `adb tcpip 5555`.

**Don't switch back to the old slot by hand.** It still holds V1.0, which doesn't match the data V1.2 has already migrated.
