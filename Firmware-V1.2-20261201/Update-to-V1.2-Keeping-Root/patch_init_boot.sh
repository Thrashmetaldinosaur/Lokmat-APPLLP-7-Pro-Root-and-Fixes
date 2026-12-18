#!/system/bin/sh
# Run on the watch as root:  adb shell su -c "sh /sdcard/Download/patch_init_boot.sh"
# Patches /sdcard/Download/init_boot_stock.img with the Magisk already installed on the watch.
# Output: /sdcard/Download/init_boot_magisk.img
set -eu
work=/data/local/tmp/appllp7_patch
src=/data/adb/magisk
rm -rf "$work"; mkdir -p "$work"
for f in boot_patch.sh util_functions.sh magiskinit magisk magiskboot init-ld; do
  cp "$src/$f" "$work/$f"
done
cp /sdcard/Download/init_boot_stock.img "$work/stock_init_boot.img"
cd "$work"
chmod 755 boot_patch.sh util_functions.sh magiskinit magisk magiskboot init-ld
export BOOTMODE=true KEEPVERITY=false KEEPFORCEENCRYPT=false PATCHVBMETAFLAG=false RECOVERYMODE=false LEGACYSAR=false
sh ./boot_patch.sh "$work/stock_init_boot.img"
test -s new-boot.img
cp new-boot.img /sdcard/Download/init_boot_magisk.img
echo "PATCH_PREPARED"
sha256sum stock_init_boot.img new-boot.img
