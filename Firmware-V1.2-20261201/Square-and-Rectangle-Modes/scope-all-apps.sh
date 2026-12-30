#!/system/bin/sh
# Sets the module's scope in Vector to the system parts it needs plus every app with an icon.
# Run as root on the watch. Run it again after installing new apps.
CLI=/data/adb/lspd/cli
MODULE=com.appllp5.screenmodes
SKIP='com.android.launcher3|com.android.systemui|com.wiite.servicecenter|com.wiite.power|com.wiite.ambientclock.nosleep|com.appllp7.glanceauto|com.topjohnwu.magisk'
APPS=$(cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.LAUNCHER \
  | grep / | sed 's/ *//;s,/.*,,' | sort -u | grep -vxE "$SKIP" | sed 's,$,/0,' | tr '\n' ' ')
[ -n "$APPS" ] || { echo "No apps found, scope not changed"; exit 1; }
$CLI scope set $MODULE android/0 system/0 com.android.launcher3/0 $APPS
