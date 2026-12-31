package com.appllp5.screenmodes;

import android.content.ContentProvider;
import android.content.res.Configuration;
import android.os.Bundle;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * Fixes the APPLLP 5 Pro's and 7 Pro's square and rectangle screen modes. Runs in system_server, in the launcher for recents
 * (see Recents) and drawer taps (see DrawerTap), and in the launcher and apps to correct touches (see Touch).
 *
 * 1. Sizes. The screen-type tile writes fixed scales: 0.72 for square and 0.86 for rectangle. Both are
 *    replaced as they are saved, so the size can be tuned with a system property.
 * 2. Every app. WindowState only shrinks apps that Configuration.isSpecialApp() doesn't list, and that list
 *    matches any package containing "com.android" or "com.wiite.", so Chrome and all the watch's own apps
 *    ignored the modes. In system_server the list is only used by the screen modes, so it is replaced here
 *    with KEEP_FULL: the home screen and app drawer (both the launcher), system panels and overlays, and
 *    the charging, ambient clock and wrist-raise clock (Glance Auto) screens.
 */
public class Hook implements IXposedHookLoadPackage {
    static final String TAG = "APPLLP5-ScreenModes";
    private static final Set<String> KEEP_FULL = new HashSet<>(Arrays.asList(
            "android",
            "com.android.launcher3",
            "com.android.systemui",
            "com.wiite.servicecenter",
            "com.wiite.power",
            "com.wiite.ambientclock.nosleep",
            "com.appllp7.glanceauto"));
    private static final float STOCK_SQUARE = 0.72f, STOCK_RECT = 0.86f;
    private static boolean done;

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (done) return;
        if ("com.android.launcher3".equals(lpparam.packageName)) {
            done = true;
            try {
                Recents.hook(lpparam.classLoader);
                XposedBridge.log(TAG + ": v1.9 hooked recents");
            } catch (Throwable t) {
                XposedBridge.log(TAG + ": recents hook failed " + t);
            }
            try {
                Touch.hook();
                DrawerTap.hook(lpparam.classLoader);
                XposedBridge.log(TAG + ": hooked launcher touches");
            } catch (Throwable t) {
                XposedBridge.log(TAG + ": launcher touch hook failed " + t);
            }
            return;
        }
        if (!"android".equals(lpparam.packageName)) {
            if (KEEP_FULL.contains(lpparam.packageName) || "system".equals(lpparam.packageName)) return;
            done = true;
            try {
                Touch.hook();
            } catch (Throwable t) {
                XposedBridge.log(TAG + ": touch hook failed " + t);
            }
            return;
        }
        done = true;
        try {
            XposedBridge.hookAllMethods(ContentProvider.class, "call", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    try {
                        rescale(param);
                    } catch (Throwable t) {
                        XposedBridge.log(TAG + ": " + t);
                    }
                }
            });
            XposedBridge.hookAllMethods(Configuration.class, "isSpecialApp", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    Object pkg = param.args[0];
                    param.setResult(pkg == null || KEEP_FULL.contains(pkg));
                }
            });
            XposedBridge.log(TAG + ": v1.9 hooked scale settings and app list");
        } catch (Throwable t) {
            XposedBridge.log(TAG + ": hook failed " + t);
        }
        try {
            TiltKeyboard.hook(lpparam.classLoader);
            XposedBridge.log(TAG + ": hooked touches beside the tilted keyboard");
        } catch (Throwable t) {
            XposedBridge.log(TAG + ": tilted keyboard hook failed " + t);
        }
    }

    /** Settings.System.putFloat() arrives as call(authority, "PUT_system", name, {value}). */
    private static void rescale(XC_MethodHook.MethodHookParam param) {
        if (param.thisObject == null || !param.thisObject.getClass().getName().contains("SettingsProvider")) return;
        Object[] a = param.args;
        if (a.length < 3 || !(a[a.length - 1] instanceof Bundle)) return;
        String method = (String) a[a.length - 3];
        String name = (String) a[a.length - 2];
        if (method == null || !method.startsWith("PUT_system")) return;
        if (!"watch_small_screen_scale_h".equals(name) && !"watch_small_screen_scale_v".equals(name)) return;
        Bundle b = (Bundle) a[a.length - 1];
        String value = b.getString("value");
        if (value == null) return;
        float f;
        try {
            f = Float.parseFloat(value.trim());
        } catch (NumberFormatException e) {
            return;
        }
        String want;
        if (Math.abs(f - STOCK_SQUARE) < 0.001f) want = scale("persist.sys.square_scale", "0.74");
        else if (Math.abs(f - STOCK_RECT) < 0.001f) want = scale("persist.sys.rect_scale", "0.83");
        else return;
        b.putString("value", want);
        XposedBridge.log(TAG + ": " + name + " " + value + " -> " + want);
    }

    private static String scale(String prop, String def) {
        try {
            String s = (String) Class.forName("android.os.SystemProperties")
                    .getMethod("get", String.class, String.class).invoke(null, prop, def);
            float f = Float.parseFloat(s.trim());
            if (f >= 0.5f && f <= 1.0f) return s.trim();
        } catch (Throwable ignored) {
        }
        return def;
    }
}
