#!/bin/sh
# Requires ADB connected to the correct watch; pass serial as first argument if multiple devices.
set -eu
if [ "$#" -gt 0 ]; then
  ADB_SERIAL="$1"
  adb -s "$ADB_SERIAL" shell settings put global appllp7_home_longpress_recents_enabled 0
  adb -s "$ADB_SERIAL" shell su -c '/data/adb/lspd/cli modules disable com.appllp7.homerecents'
  adb -s "$ADB_SERIAL" uninstall com.appllp7.homerecents
  adb -s "$ADB_SERIAL" shell am force-stop com.android.launcher3
  adb -s "$ADB_SERIAL" shell am start -n com.android.launcher3/.uioverrides.QuickstepLauncher
else
  adb shell settings put global appllp7_home_longpress_recents_enabled 0
  adb shell su -c '/data/adb/lspd/cli modules disable com.appllp7.homerecents'
  adb uninstall com.appllp7.homerecents
  adb shell am force-stop com.android.launcher3
  adb shell am start -n com.android.launcher3/.uioverrides.QuickstepLauncher
fi
echo "Original watch-face picker restored."
