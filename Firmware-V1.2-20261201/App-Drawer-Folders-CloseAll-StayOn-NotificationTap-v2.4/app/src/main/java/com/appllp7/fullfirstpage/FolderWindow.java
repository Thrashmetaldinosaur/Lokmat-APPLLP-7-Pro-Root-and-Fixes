package com.appllp7.fullfirstpage;

import android.app.Activity;
import android.app.Application;
import android.app.Dialog;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.LauncherApps;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ScrollView;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Opens folders inside the launcher. FolderActivity runs in this module's own process, which Android
 * usually isn't running, so the first tap had to start it (about a second). The launcher is always
 * running and already holds every icon. If anything fails here, the tap still opens FolderActivity.
 */
final class FolderWindow {
    interface Launcher { void launch(String path) throws Exception; }

    private static final String TAG = "APPLLP7Folders: ";
    /** Name and icon of every app in a folder, as the drawer shows them. */
    private static final Map<String, FolderPopup.Entry> known = new ConcurrentHashMap<>();
    private static Dialog open;

    private FolderWindow() {}

    static void remember(String path, String label, Bitmap icon) {
        if (label != null && icon != null) known.put(path, new FolderPopup.Entry(path, label.trim(), icon));
    }

    static void install(Launcher launcher) {
        // A drawer tap goes through the OEM's app lock check and then LauncherApps.startMainActivity().
        Set<?> s = XposedBridge.hookAllMethods(LauncherApps.class, "startMainActivity", new XC_MethodHook() {
            @Override protected void beforeHookedMethod(MethodHookParam p) {
                try {
                    int id = p.args[0] instanceof ComponentName ? folderId((ComponentName) p.args[0]) : 0;
                    if (id == 0) return;
                    Activity host = resumed();
                    if (host == null || host.isFinishing()) {
                        XposedBridge.log(TAG + "opening as an app instead: no launcher screen");
                        return;
                    }
                    if (show(host, id, launcher)) p.setResult(null);
                } catch (Throwable t) {
                    XposedBridge.log(TAG + "opening as an app instead: " + t);
                }
            }
        });
        XposedBridge.log(TAG + (s == null || s.isEmpty() ? "launcher window unavailable" : "launcher window ready"));
    }

    /**
     * The drawer ignores taps from the moment it starts an app until the launcher comes back from it.
     * A folder never leaves the launcher, so do that step here or the next tap would be lost.
     */
    private static void backInDrawer(Activity host) {
        try {
            Class<?> k = Class.forName("com.android.launcher3.feature.allapps.AbsAllAppsBoardUnity", false, host.getClassLoader());
            Field f = k.getDeclaredField("sAbsAllAppsBoardUnity");
            f.setAccessible(true);
            Object board = f.get(null);
            if (board != null) XposedHelpers.callMethod(board, "backFromApp");
            else XposedBridge.log(TAG + "drawer board not found");
        } catch (Throwable t) {
            XposedBridge.log(TAG + "drawer not reset: " + t);
        }
    }

    private static int folderId(ComponentName cn) {
        if (!FolderStore.PKG.equals(cn.getPackageName()) || !cn.getClassName().startsWith(FolderStore.ALIAS)) return 0;
        try {
            return Integer.parseInt(cn.getClassName().substring(FolderStore.ALIAS.length()));
        } catch (NumberFormatException other) {
            return 0;
        }
    }

    /** The call carries no activity, so ask the process which one is showing. */
    private static Activity resumed() throws Exception {
        Object thread = Class.forName("android.app.ActivityThread").getMethod("currentActivityThread").invoke(null);
        for (Object record : ((Map<?, ?>) XposedHelpers.getObjectField(thread, "mActivities")).values()) {
            if (Boolean.FALSE.equals(XposedHelpers.getObjectField(record, "paused")))
                return (Activity) XposedHelpers.getObjectField(record, "activity");
        }
        return null;
    }

    private static boolean show(Activity host, int id, Launcher launcher) {
        FolderStore.Folder f = FolderStore.byId(FolderStore.read(host), id);
        if (f == null) return false;
        List<FolderPopup.Entry> apps = new ArrayList<>();
        for (String p : f.apps) {
            FolderPopup.Entry e = known.get(p);
            if (e == null) {
                Apps.Item i = Apps.one(host, p);
                if (i != null) apps.add(new FolderPopup.Entry(p, i.label, Apps.icon(host, i, FolderPopup.iconSize(host, f.apps.size()))));
            } else if (Apps.exists(host, p)) {
                apps.add(e);
            }
        }

        if (open != null) open.dismiss();
        ScrollView[] scroll = new ScrollView[1];
        Dialog d = new Dialog(host, android.R.style.Theme_Translucent_NoTitleBar) {
            @Override public boolean dispatchGenericMotionEvent(MotionEvent e) {
                return Ui.crown(scroll[0], e) || super.dispatchGenericMotionEvent(e);
            }
        };
        scroll[0] = FolderPopup.build(d.getContext(), f.name, apps, new FolderPopup.Actions() {
            private boolean launching;
            @Override public void launch(String path) {
                if (launching) return;
                launching = true;
                try {
                    launcher.launch(path);
                } catch (Throwable t) {
                    XposedBridge.log(TAG + "launch failed: " + t);
                    Ui.toast(host, "Can't open this app");
                }
                d.dismiss();
            }
            @Override public void edit() {
                host.startActivity(new Intent().setComponent(new ComponentName(FolderStore.PKG, FolderStore.PKG + ".FolderSettingsActivity"))
                    .putExtra("id", id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
                d.dismiss();
            }
            @Override public void close() { d.dismiss(); }
        });
        d.setContentView(scroll[0]);
        Window w = d.getWindow();
        w.setLayout(-1, -1);
        w.setWindowAnimations(0);
        WindowManager.LayoutParams lp = w.getAttributes();
        lp.layoutInDisplayCutoutMode = host.getWindow().getAttributes().layoutInDisplayCutoutMode;
        w.setAttributes(lp);
        w.getDecorView().setSystemUiVisibility(host.getWindow().getDecorView().getSystemUiVisibility());

        // Home, an app opening or the screen turning off all pause the launcher; close with it.
        Application.ActivityLifecycleCallbacks watch = new Application.ActivityLifecycleCallbacks() {
            @Override public void onActivityPaused(Activity a) { d.dismiss(); }
            @Override public void onActivityDestroyed(Activity a) { d.dismiss(); }
            @Override public void onActivityCreated(Activity a, Bundle b) { }
            @Override public void onActivityStarted(Activity a) { }
            @Override public void onActivityResumed(Activity a) { }
            @Override public void onActivityStopped(Activity a) { }
            @Override public void onActivitySaveInstanceState(Activity a, Bundle b) { }
        };
        host.registerActivityLifecycleCallbacks(watch);
        d.setOnDismissListener(x -> {
            host.unregisterActivityLifecycleCallbacks(watch);
            if (open == d) open = null;
            backInDrawer(host);
        });
        d.show();
        open = d;
        return true;
    }
}
