package com.appllp7.homerecents;

import android.content.Context;
import android.content.Intent;
import android.provider.Settings;
import android.util.Log;
import android.view.View;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public final class HomeLongPressRecents implements IXposedHookLoadPackage {
    private static final String TAG = "APPLLP7HomeRecents";
    private static final String ENABLE_KEY = "appllp7_home_longpress_recents_enabled";
    private static final String WATCHFACE_LONG_PRESS_REASON = "watch face";

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam p) {
        if (!"com.android.launcher3".equals(p.packageName)
                || !p.packageName.equals(p.processName)) return;
        try {
            Class<?> faceView = XposedHelpers.findClass(
                "com.android.launcher3.feature.watchface.WatchFaceView", p.classLoader);
            XposedBridge.hookAllMethods(faceView, "jumpToSelectView", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    if (param.args.length != 1
                            || !(param.args[0] instanceof String)
                            || !WATCHFACE_LONG_PRESS_REASON.equals(param.args[0])) return;

                    Context context = (Context) XposedHelpers.callMethod(param.thisObject, "getContext");
                    int enabled = Settings.Global.getInt(context.getContentResolver(), ENABLE_KEY, 0);
                    if (enabled != 1) return;

                    try {
                        Intent intent = new Intent();
                        intent.setClassName("com.android.launcher3",
                                            "com.android.quickstep.RecentsActivity");
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                        context.startActivity(intent);
                        param.setResult(null);
                        Log.i(TAG, "Watch-face long press routed to native RecentsActivity");
                    } catch (Throwable err) {
                        Log.e(TAG, "Recents launch failed; preserving original face picker", err);
                    }
                }
            });
            Log.i(TAG, "Launcher hook ready; disabled until global toggle enabled");
        } catch (Throwable err) {
            Log.e(TAG, "Launcher hook registration failed", err);
        }
    }
}
