package com.appllp7.fullfirstpage;

import android.content.ComponentName;
import android.content.Context;
import android.os.Bundle;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.List;

/**
 * "Close all apps" tile in the OEM quick settings panel. It is added only to the list being drawn,
 * never to the saved tile list, so removing the module leaves nothing behind.
 */
final class CloseAllTile {
    private static final String TAG = "APPLLP7CloseAll: ";
    private static final String BASE = "com.android.launcher3.feature.statusbar.";
    private static final String TILE = "appllp7_close_all";
    private static boolean installed;

    private CloseAllTile() {}

    static synchronized void install(Context ctx, ClassLoader cl) throws Exception {
        if (installed) return;
        installed = true;
        Class<?> panel = XposedHelpers.findClass(BASE + "StatusPanelContentView", cl);
        Class<?> adapter = XposedHelpers.findClass(BASE + "StatusPanelAdapter", cl);
        Constructor<?> make = XposedHelpers.findClass("com.android.launcher3.core.model.QsTile", cl)
            .getConstructor(String.class, boolean.class, boolean.class);
        int found = ctx.getResources().getIdentifier("ic_clear_all", "drawable", ctx.getPackageName());
        final int icon = found != 0 ? found : android.R.drawable.ic_menu_close_clear_cancel;

        XposedBridge.hookAllMethods(adapter, "setItems", new XC_MethodHook() {
            @Override protected void beforeHookedMethod(MethodHookParam p) {
                try {
                    // Not shown while tiles are being rearranged: it has no saved position to move.
                    if ((Boolean) XposedHelpers.callMethod(
                            XposedHelpers.getObjectField(p.thisObject, "callback"), "isEditMode")) return;
                    List<Object> out = new ArrayList<>((List<?>) p.args[0]);
                    int at = out.size();
                    for (int i = 0; i < out.size(); i++) {
                        Object n = XposedHelpers.callMethod(out.get(i), "getName");
                        if (TILE.equals(n)) return;
                        if ("do_not_disturb".equals(n)) at = i + 1; // next to Stay on charging
                    }
                    out.add(at, make.newInstance(TILE, false, true));
                    p.args[0] = out;
                } catch (Throwable e) { XposedBridge.log(TAG + "tile not added: " + e); }
            }
        });
        replace(adapter, "getQsTileIcon", icon);
        replace(adapter, "getQsTileNameText", "Close all apps");

        XposedBridge.hookAllMethods(panel, "onQsTileClick", new XC_MethodHook() {
            @Override protected void beforeHookedMethod(MethodHookParam p) {
                if (!isOurs(p.args[0])) return;
                p.setResult(null);
                try {
                    XposedHelpers.callMethod(XposedHelpers.callMethod(p.thisObject, "getGlobalWindowController"),
                        "autoCloseDrawer", 267L, true);
                } catch (Throwable e) { XposedBridge.log(TAG + "panel left open: " + e); }
                CloseAll.run(ctx);
            }
        });
        XposedBridge.hookAllMethods(panel, "onQsTileLongClick", new XC_MethodHook() {
            @Override protected void beforeHookedMethod(MethodHookParam p) {
                if (!isOurs(p.args[0])) return;
                p.setResult(null);
                try {
                    XposedHelpers.callMethod(p.thisObject, "startActivity",
                        new ComponentName(FolderStore.PKG, FolderStore.PKG + ".CloseAllSettingsActivity"), new Bundle());
                } catch (Throwable e) { XposedBridge.log(TAG + "long press: " + e); }
            }
        });
        XposedBridge.log(TAG + "tile ready");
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
}
