package com.appllp7.roundheadsup;

import android.app.Service;
import android.content.res.Resources;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.LinearLayout;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/** Changes only Heads-up notifications' popup geometry on the round 466x466 watch. */
public final class RoundHeadsUp implements IXposedHookLoadPackage {
    private static final String PKG = "codes.simen.l50notifications";
    private static final String TAG = "APPLLP7RoundHeadsUp";
    private static final String TOGGLE = "appllp7_round_headsup_enabled";
    @Override
    public void handleLoadPackage(final XC_LoadPackage.LoadPackageParam p) {
        if (!PKG.equals(p.packageName)) return;
        try {
            Class<?> cls = XposedHelpers.findClass(PKG + ".OverlayServiceCommon", p.classLoader);
            XposedHelpers.findAndHookMethod(cls, "onCreate", new XC_MethodHook() {
                @Override protected void afterHookedMethod(MethodHookParam param) {
                    try {
                        Service service = (Service) param.thisObject;
                        if (Settings.Global.getInt(service.getContentResolver(), TOGGLE, 1) != 1) return;
                        DisplayMetrics display = service.getResources().getDisplayMetrics();
                        int size = Math.min(display.widthPixels, display.heightPixels);
                        if (size < 360 || size > 650) return;
                        int targetWidth = Math.round(size * 0.74f);
                        int topInset = Math.round(size * 0.19f);
                        WindowManager.LayoutParams win = (WindowManager.LayoutParams)
                            XposedHelpers.getObjectField(service, "layoutParams");
                        if (win == null) return;
                        win.width = targetWidth;
                        win.height = WindowManager.LayoutParams.WRAP_CONTENT;
                        win.x = 0;
                        win.y = topInset;
                        win.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;

                        LinearLayout outer = (LinearLayout) XposedHelpers.getObjectField(service, "layout");
                        if (outer != null) {
                            int id = service.getResources().getIdentifier("linearLayout", "id", PKG);
                            if (id != 0) {
                                View card = outer.findViewById(id);
                                if (card != null) {
                                    ViewGroup.LayoutParams cp = card.getLayoutParams();
                                    if (cp != null) {
                                        cp.width = ViewGroup.LayoutParams.MATCH_PARENT;
                                        card.setLayoutParams(cp);
                                    }
                                }
                            }
                        }
                        Log.i(TAG, "Round safe geometry width=" + targetWidth
                            + " topInset=" + topInset + " display=" + size);
                    } catch (Throwable t) {
                        Log.e(TAG, "Nonfatal layout hook error; unmodified app remains available", t);
                    }
                }
            });
            Log.i(TAG, "Installed hook for " + PKG + ".OverlayServiceCommon.onCreate");
        } catch (Throwable t) {
            Log.e(TAG, "Unable to install target-only hook", t);
        }
    }
}
