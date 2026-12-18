#!/bin/sh
# Rollback for No FLAG_SECURE (com.appllp5.noflagsecure)
# Usage: sh rollback.sh [ADB_SERIAL] [--uninstall]
ADB="adb"
UNINSTALL=0
for a in "$@"; do
  case "$a" in
    --uninstall) UNINSTALL=1 ;;
    *) ADB="adb -s $a" ;;
  esac
done
$ADB shell su -c "/data/adb/lspd/cli modules disable com.appllp5.noflagsecure" || exit 1
if [ "$UNINSTALL" = 1 ]; then
  $ADB uninstall com.appllp5.noflagsecure
fi
echo "Module disabled. Rebooting so system_server starts without the hook."
$ADB reboot
