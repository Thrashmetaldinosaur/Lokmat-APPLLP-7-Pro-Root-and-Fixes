package com.appllp7.chargetap;

import android.app.Activity;
import android.provider.Settings;
import android.util.Log;
import android.view.MotionEvent;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public final class ChargeTapDismiss implements IXposedHookLoadPackage {
    private static final String TAG = "APPLLP7ChargeTap";
    private static final String KEY = "appllp7_charging_tap_dismiss_enabled";
    private float startX, startY;
    private long startTime;
    private boolean down;

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lp) {
        if (!"com.wiite.power".equals(lp.packageName)
                || !lp.packageName.equals(lp.processName)) return;
        try {
            Class<?> cls = XposedHelpers.findClass("com.wiiter.power.activity.MainActivity", lp.classLoader);
            XposedBridge.hookAllMethods(cls, "dispatchTouchEvent", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    if (param.args.length != 1 || !(param.args[0] instanceof MotionEvent)) return;
                    Activity activity = (Activity) param.thisObject;
                    if (activity.isFinishing() || activity.isDestroyed()) return;
                    if (Settings.Global.getInt(activity.getContentResolver(), KEY, 0) != 1) return;
                    MotionEvent event = (MotionEvent) param.args[0];
                    int action = event.getActionMasked();
                    if (action == MotionEvent.ACTION_DOWN) {
                        startX = event.getX();
                        startY = event.getY();
                        startTime = event.getEventTime();
                        down = true;
                    } else if (action == MotionEvent.ACTION_CANCEL || action == MotionEvent.ACTION_POINTER_DOWN) {
                        down = false;
                    } else if (action == MotionEvent.ACTION_UP) {
                        if (!down) return;
                        down = false;
                        long elapsed = event.getEventTime() - startTime;
                        float dx = event.getX() - startX;
                        float dy = event.getY() - startY;
                        float slop = 36f * activity.getResources().getDisplayMetrics().density;
                        if (elapsed > 800 || elapsed < 0 || dx * dx + dy * dy > slop * slop) return;
                        try {
                            activity.finish();
                            param.setResult(Boolean.TRUE);
                            Log.i(TAG, "Charger screen dismissed by tap (" + elapsed + " ms)");
                        } catch (Throwable e) {
                            Log.e(TAG, "Tap dismissal failed; OEM touch handler retained", e);
                        }
                    }
                }
            });
            Log.i(TAG, "Charging screen tap hook ready");
        } catch (Throwable e) {
            Log.e(TAG, "Could not initialize charging tap hook", e);
        }
    }
}
