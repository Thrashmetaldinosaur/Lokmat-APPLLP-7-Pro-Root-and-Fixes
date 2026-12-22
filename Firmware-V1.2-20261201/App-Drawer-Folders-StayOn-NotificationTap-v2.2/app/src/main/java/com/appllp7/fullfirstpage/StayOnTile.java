package com.appllp7.fullfirstpage;

import android.content.Context;
import android.database.ContentObserver;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import java.lang.ref.WeakReference;
import java.util.List;

/**
 * Turns the OEM quick settings "do_not_disturb" tile into the developer option "Stay awake"
 * (screen stays on while charging). The tile keeps its OEM name, so the saved order, edit mode
 * and rollback are untouched; only its icon, label, state and tap actions change.
 */
final class StayOnTile {
    private static final String TAG = "APPLLP7StayOn: ";
    private static final String BASE = "com.android.launcher3.feature.statusbar.";
    private static final String TILE = "do_not_disturb";
    private static final String KEY = Settings.Global.STAY_ON_WHILE_PLUGGED_IN;
    /** AC, USB, wireless and dock: the value the developer option itself writes. */
    private static final int ON = 15;
    private static boolean installed;
    private static volatile WeakReference<Object> panelRef = new WeakReference<>(null);

    static synchronized void install(Context ctx, ClassLoader cl) {
        if (installed) return;
        installed = true;
        Class<?> panel = XposedHelpers.findClass(BASE + "StatusPanelContentView", cl);
        Class<?> adapter = XposedHelpers.findClass(BASE + "StatusPanelAdapter", cl);
        int found = ctx.getResources().getIdentifier("ic_charge", "drawable", ctx.getPackageName());
        final int icon = found != 0 ? found : android.R.drawable.ic_lock_idle_charging;

        // The OEM feeds zen mode into this tile; replace that with the real setting before drawing.
        XposedBridge.hookAllMethods(panel, "notifyQsTileListUpdate", new XC_MethodHook() {
            @Override @SuppressWarnings("unchecked")
            protected void beforeHookedMethod(MethodHookParam p) {
                try {
                    panelRef = new WeakReference<>(p.thisObject);
                    List<Object> items = (List<Object>) XposedHelpers.getObjectField(p.thisObject, "items");
                    boolean on = isOn(ctx);
                    for (int i = 0; i < items.size(); i++) {
                        Object t = items.get(i);
                        if (!isOurs(t)) continue;
                        if ((Boolean) XposedHelpers.callMethod(t, "isEnabled") != on) {
                            items.set(i, XposedHelpers.callMethod(t, "copy", TILE, on,
                                    XposedHelpers.callMethod(t, "isVisible")));
                        }
                    }
                } catch (Throwable e) { XposedBridge.log(TAG + "state: " + e); }
            }
        });
        replace(adapter, "getQsTileIcon", icon);
        replace(adapter, "getQsTileNameText", "Stay on charging");

        XposedBridge.hookAllMethods(panel, "onQsTileClick", new XC_MethodHook() {
            @Override protected void beforeHookedMethod(MethodHookParam p) {
                if (!isOurs(p.args[0])) return;
                try {
                    if ((Boolean) XposedHelpers.callMethod(p.thisObject, "isEditMode")) return;
                } catch (Throwable e) { XposedBridge.log(TAG + "edit check: " + e); }
                p.setResult(null);
                try {
                    boolean on = !isOn(ctx);
                    Settings.Global.putInt(ctx.getContentResolver(), KEY, on ? ON : 0);
                    XposedHelpers.callMethod(p.thisObject, "notifyQsTileListUpdate");
                    XposedBridge.log(TAG + "tapped, now " + (on ? "on" : "off"));
                } catch (Throwable e) { XposedBridge.log(TAG + "tap: " + e); }
            }
        });
        XposedBridge.hookAllMethods(panel, "onQsTileLongClick", new XC_MethodHook() {
            @Override protected void beforeHookedMethod(MethodHookParam p) {
                if (!isOurs(p.args[0])) return;
                p.setResult(null);
                try {
                    XposedHelpers.callMethod(p.thisObject, "startActivity",
                            Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS, new android.os.Bundle());
                } catch (Throwable e) { XposedBridge.log(TAG + "long press: " + e); }
            }
        });
        // Follow changes made in Developer options while the panel exists.
        ctx.getContentResolver().registerContentObserver(Settings.Global.getUriFor(KEY), false,
                new ContentObserver(new Handler(Looper.getMainLooper())) {
            @Override public void onChange(boolean self) {
                Object v = panelRef.get();
                if (v == null) return;
                try { XposedHelpers.callMethod(v, "notifyQsTileListUpdate"); }
                catch (Throwable e) { XposedBridge.log(TAG + "refresh: " + e); }
            }
        });
        XposedBridge.log(TAG + "ready");
    }

    private static void replace(Class<?> c, String method, Object value) {
        XposedBridge.hookAllMethods(c, method, new XC_MethodHook() {
            @Override protected void beforeHookedMethod(MethodHookParam p) {
                if (p.args.length == 1 && isOurs(p.args[0])) p.setResult(value);
            }
        });
    }

    private static boolean isOurs(Object tile) {
        try { return tile != null && TILE.equals(XposedHelpers.callMethod(tile, "getName")); }
        catch (Throwable e) { return false; }
    }

    private static boolean isOn(Context c) {
        return Settings.Global.getInt(c.getContentResolver(), KEY, 0) != 0;
    }
}
