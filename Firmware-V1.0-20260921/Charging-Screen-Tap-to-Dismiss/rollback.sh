#!/bin/sh
set -eu
# Usage: ./rollback.sh [ADB_SERIAL] [--uninstall]
serial=""
uninstall="false"
for arg in "$@"; do
    case "$arg" in
        --uninstall) uninstall="true" ;;
        *) serial="$arg" ;;
    esac
done
if [ -n "$serial" ]; then
    adb -s "$serial" shell settings put global appllp7_charging_tap_dismiss_enabled 0
else
    adb shell settings put global appllp7_charging_tap_dismiss_enabled 0
fi
if [ "$uninstall" = "true" ]; then
    if [ -n "$serial" ]; then
        adb -s "$serial" shell su -c '/data/adb/lspd/cli modules disable com.appllp7.chargetap'
        adb -s "$serial" uninstall com.appllp7.chargetap
    else
        adb shell su -c '/data/adb/lspd/cli modules disable com.appllp7.chargetap'
        adb uninstall com.appllp7.chargetap
    fi
    echo "Custom module removed. OEM charger app untouched."
else
    echo "Tap-to-dismiss disabled. Original charger touch behavior restored."
fi
