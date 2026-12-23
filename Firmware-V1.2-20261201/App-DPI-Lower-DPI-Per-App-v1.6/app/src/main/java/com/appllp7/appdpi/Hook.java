package com.appllp7.appdpi;

import android.app.Activity;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.util.DisplayMetrics;
import android.provider.Settings;
import android.view.View;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XSharedPreferences;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/** Runs inside each chosen app only. The system and every other app keep the normal density. */
public class Hook implements IXposedHookLoadPackage {
    static final int DEFAULT_DPI = 150;
    private static final int NORMAL_DPI = 182;
    /** Apps that size everything from the screen width and ignore DPI. These are drawn narrower instead. */
    private static final java.util.Set<String> NARROW = java.util.Set.of("ai.mureka.android");
    private static int dpi;
    private static boolean small;

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lp) {
        if (dpi != 0 || lp.packageName == null || lp.processName == null) return;
        if (lp.packageName.equals("android") || !lp.processName.startsWith(lp.packageName)) return;
        int want = new XSharedPreferences("com.appllp7.appdpi", "dpi").getInt(lp.packageName, DEFAULT_DPI);
        if (want < 100 || want > 320) return;
        dpi = want;

        // The app's resources: layouts, text, Compose, React Native and Flutter all start here.
        XposedBridge.hookAllMethods(XposedHelpers.findClass("android.content.res.ResourcesImpl", null),
                "updateConfiguration", new XC_MethodHook() {
            @Override protected void beforeHookedMethod(MethodHookParam p) {
                if (p.args.length > 0 && p.args[0] instanceof Configuration) {
                    Configuration c = new Configuration((Configuration) p.args[0]);
                    adjust(c);
                    p.args[0] = c;
                }
            }
        });
        // Configurations the system sends later (launch, rotation, resize).
        XposedBridge.hookAllMethods(Configuration.class, "readFromParcel", new XC_MethodHook() {
            @Override protected void afterHookedMethod(MethodHookParam p) { adjust((Configuration) p.thisObject); }
        });
        // Don't report the changed configuration back to the system.
        XposedBridge.hookAllMethods(XposedHelpers.findClass("android.app.ActivityClient", null),
                "activityIdle", new XC_MethodHook() {
            @Override protected void beforeHookedMethod(MethodHookParam p) {
                for (int i = 0; i < p.args.length; i++) if (p.args[i] instanceof Configuration) p.args[i] = null;
            }
        });
        // Display.getMetrics() and getRealMetrics(), used by WebView and some toolkits.
        XposedBridge.hookAllMethods(XposedHelpers.findClass("android.view.DisplayInfo", null),
                "getMetricsWithSize", new XC_MethodHook() {
            @Override protected void afterHookedMethod(MethodHookParam p) {
                if (p.args[0] instanceof DisplayMetrics) {
                    DisplayMetrics m = (DisplayMetrics) p.args[0];
                    m.densityDpi = dpi;
                    m.density = m.scaledDensity = dpi / 160f;
                }
            }
        });
        XposedBridge.hookAllMethods(Bitmap.class, "setDefaultDensity", new XC_MethodHook() {
            @Override protected void beforeHookedMethod(MethodHookParam p) { p.args[0] = dpi; }
        });
        if (NARROW.contains(lp.packageName) && dpi < NORMAL_DPI) {
            // Even bars left and right, so the app lays itself out for a narrower screen.
            XposedBridge.hookAllMethods(Activity.class, "onPostCreate", new XC_MethodHook() {
                @Override protected void afterHookedMethod(MethodHookParam p) {
                    Activity a = (Activity) p.thisObject;
                    View content = a.findViewById(android.R.id.content);
                    if (content == null) return;
                    content.setBackgroundColor(0xFF000000);
                    // Small by default, then whatever was used last.
                    android.content.SharedPreferences prefs = a.getSharedPreferences("appllp7_appdpi", 0);
                    small = prefs.getBoolean("small", true);
                    layout(content);
                    // Only the bars get here; the app's own view handles touches inside it.
                    content.setOnClickListener(v -> {
                        small = !small;
                        prefs.edit().putBoolean("small", small).apply();
                        layout(v);
                    });
                }
            });
        }
        XposedBridge.log("AppDpi: " + lp.processName + " -> " + dpi);
    }

    /** Normal: as wide as the DPI asks for. Small: narrow enough for a whole player page. */
    private static void layout(View content) {
        int w = content.getResources().getDisplayMetrics().widthPixels, side, v = 0;
        if (small) {
            android.content.ContentResolver r = content.getContext().getContentResolver();
            side = w * (100 - Settings.Global.getInt(r, "appllp7_dpi_small_width", 56)) / 200;
            v = w * Settings.Global.getInt(r, "appllp7_dpi_small_edge", 0) / 100;
        } else {
            side = w * (NORMAL_DPI - dpi) / NORMAL_DPI / 2;
        }
        content.setPadding(side, v, side, v);
    }

    /** Safe to apply twice: the second time the density already matches. */
    private static void adjust(Configuration c) {
        int from = c.densityDpi;
        if (from <= 0 || from == dpi) return;
        float f = from / (float) dpi;
        c.densityDpi = dpi;
        if (c.screenWidthDp > 0) c.screenWidthDp = (int) (c.screenWidthDp * f + 0.5f);
        if (c.screenHeightDp > 0) c.screenHeightDp = (int) (c.screenHeightDp * f + 0.5f);
        if (c.smallestScreenWidthDp > 0) c.smallestScreenWidthDp = (int) (c.smallestScreenWidthDp * f + 0.5f);
        int s = Math.min(c.screenWidthDp, c.screenHeightDp), l = Math.max(c.screenWidthDp, c.screenHeightDp);
        if (s > 0 && (c.screenLayout & Configuration.SCREENLAYOUT_SIZE_MASK) != 0) {
            int size = l >= 960 && s >= 720 ? Configuration.SCREENLAYOUT_SIZE_XLARGE
                    : l >= 640 && s >= 480 ? Configuration.SCREENLAYOUT_SIZE_LARGE
                    : l >= 470 && s >= 320 ? Configuration.SCREENLAYOUT_SIZE_NORMAL
                    : Configuration.SCREENLAYOUT_SIZE_SMALL;
            c.screenLayout = (c.screenLayout & ~Configuration.SCREENLAYOUT_SIZE_MASK) | size;
        }
    }
}
