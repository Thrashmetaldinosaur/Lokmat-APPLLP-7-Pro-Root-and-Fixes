package com.appllp7.fullfirstpage;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Member;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Launcher side of the drawer folders. Folder icons are ordinary activity aliases; this only
 * filters grouped apps out of the list handed to the drawer and paints the folder previews.
 * Every failure falls back to the unmodified list, so apps can never be lost.
 */
final class DrawerFolders {
    static final String ACTION_LAUNCH = "com.appllp7.folders.LAUNCH";
    static final String ACTION_HIDDEN = "com.appllp7.folders.HIDDEN";
    private static final String TAG = "APPLLP7Folders: ";
    private static final String PCU = "com.android.launcher3.core.utils.ProjectConfigUtils";
    // List slots that are on the first page. 0-3 are the dock. The v1.9 grid mapping draws 4-7 on
    // the last page and 8-17 on the first; without it the OEM first page ends at 13.
    private static final int FIRST_SLOT = 8, LAST_SLOT = 13;
    private static boolean installed;
    private static volatile WeakReference<Object> drawer = new WeakReference<>(null);
    private static final Map<Integer, Bitmap> previews = new HashMap<>();

    private DrawerFolders() {}

    static synchronized void install(final Context app, final ClassLoader loader) throws Exception {
        if (installed) return;
        Class<?> view = Class.forName("com.android.launcher3.feature.allapps.AbsAllAppsContentViewUnity", false, loader);
        Set<?> s = XposedBridge.hookAllMethods(view, "notifyDataSetChanged", new XC_MethodHook() {
            @Override protected void beforeHookedMethod(MethodHookParam p) {
                if (p.args.length != 2 || !(p.args[0] instanceof List)) return;
                drawer = new WeakReference<>(p.thisObject);
                try {
                    List<?> in = (List<?>) p.args[0];
                    List<Object> out = apply(app, loader, in);
                    if (out == null) return;
                    p.args[0] = out;
                    // The OEM add/remove paths assume the visible count really changed.
                    // That is not true for an app inside a folder, so ask for a full rebuild.
                    if (!"style_change".equals(p.args[1])) p.args[1] = "package_changed";
                } catch (Throwable t) {
                    XposedBridge.log(TAG + "list left untouched: " + t);
                }
            }
        });
        if (s == null || s.isEmpty()) throw new IllegalStateException("drawer list hook not registered");
        deopt(Class.forName("com.android.launcher3.feature.allapps.AllAppsContainerView", false, loader),
              "onAppListResourceChanged", "changeAppListStyle");
        installed = true;

        final Handler main = new Handler(Looper.getMainLooper());
        app.getContentResolver().registerContentObserver(Settings.Global.getUriFor(FolderStore.KEY), false,
            new ContentObserver(main) {
                @Override public void onChange(boolean self) { refresh(app, loader, main, 3); }
            });

        IntentFilter f = new IntentFilter(ACTION_LAUNCH);
        f.addAction(ACTION_HIDDEN);
        app.registerReceiver(new BroadcastReceiver() {
            @Override public void onReceive(Context c, Intent i) {
                try {
                    if (ACTION_LAUNCH.equals(i.getAction())) {
                        launch(app, loader, i.getStringExtra("path"));
                    } else {
                        Bundle b = new Bundle();
                        b.putStringArrayList("hidden", hidden(app, loader));
                        setResultExtras(b);
                    }
                    setResultCode(1);
                } catch (Throwable t) {
                    XposedBridge.log(TAG + i.getAction() + " failed: " + t);
                }
            }
        }, f, "android.permission.WRITE_SECURE_SETTINGS", main, Context.RECEIVER_EXPORTED);
        FolderWindow.install(path -> launch(app, loader, path));
        XposedBridge.log(TAG + "ready");
    }

    private static List<Object> apply(Context c, ClassLoader loader, List<?> in) throws Exception {
        List<FolderStore.Folder> folders = FolderStore.read(c);
        Map<String, Object> byPath = new HashMap<>();
        for (Object o : in) {
            byPath.put(path(o), o);
            // The drawer's edit mode would otherwise put an uninstall badge on every folder, and
            // tapping it would remove this whole module.
            if (path(o).startsWith(FolderStore.PKG + "/")) set(o, "isSystemApp", true);
        }

        Set<String> hide = new HashSet<>();
        List<FolderStore.Folder> shown = new ArrayList<>();
        for (int id = 1; id <= FolderStore.MAX; id++) {
            FolderStore.Folder f = FolderStore.byId(folders, id);
            String fp = FolderStore.PKG + "/" + FolderStore.ALIAS + id;
            Object icon = byPath.get(fp);
            if (f == null || f.apps.isEmpty()) { hide.add(fp); continue; }
            if (icon == null) continue; // no folder icon in the drawer: keep its apps visible
            hide.addAll(f.apps);
            shown.add(f);
            decorate(icon, f, byPath);
            for (String p : f.apps) {
                Object a = byPath.get(p);
                if (a != null) FolderWindow.remember(p, String.valueOf(XposedHelpers.getObjectField(a, "label")),
                    (Bitmap) XposedHelpers.callMethod(a, "getBitmap"));
            }
        }
        List<Object> out = new ArrayList<>(in.size());
        for (Object o : in) if (!hide.contains(path(o))) out.add(o);
        if (out.size() == in.size() && shown.isEmpty()) return null;

        LinkedHashSet<Integer> placed = FolderStore.placed(c);
        boolean moved = false;
        for (FolderStore.Folder f : shown) {
            if (placed.contains(f.id)) continue;
            Object icon = byPath.get(f.path());
            // Take the slot of its first app if that is on page one, else the last slot of page one.
            int slot = 0, target = LAST_SLOT;
            for (Object o : in) {
                String p = path(o);
                if (f.apps.contains(p)) { target = Math.max(FIRST_SLOT, Math.min(slot, LAST_SLOT)); break; }
                if (!hide.contains(p) && o != icon) slot++;
            }
            out.remove(icon);
            out.add(Math.min(target, out.size()), icon);
            placed.add(f.id);
            moved = true;
        }
        if (moved) {
            // OEM save keeps apps missing from this list, so grouped apps stay on record.
            XposedHelpers.callMethod(config(c, loader), "saveSortInfo", new ArrayList<>(out));
            FolderStore.savePlaced(c, placed);
        }
        XposedBridge.log(TAG + "folders=" + shown.size() + " apps=" + in.size() + " shown=" + out.size());
        return out;
    }

    private static String path(Object appInfo) {
        return (String) XposedHelpers.callMethod(appInfo, "getPath");
    }

    private static void decorate(Object icon, FolderStore.Folder f, Map<String, Object> byPath) throws Exception {
        Bitmap old = (Bitmap) XposedHelpers.callMethod(icon, "getBitmap");
        List<Bitmap> minis = new ArrayList<>();
        for (String p : f.apps) {
            Object a = byPath.get(p);
            if (a != null) minis.add((Bitmap) XposedHelpers.callMethod(a, "getBitmap"));
            if (minis.size() == 4) break;
        }
        // A style change passes an already filtered list; reuse the last preview then.
        if (!minis.isEmpty() || !previews.containsKey(f.id)) previews.put(f.id, draw(old.getWidth(), minis));
        set(icon, "bitmap", previews.get(f.id));
        set(icon, "label", f.name);
    }

    private static void set(Object o, String name, Object v) throws Exception {
        Field f = o.getClass().getDeclaredField(name);
        f.setAccessible(true);
        f.set(o, v);
    }

    private static Bitmap draw(int size, List<Bitmap> minis) {
        Bitmap b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        float h = size / 2f;
        p.setColor(0xFFE0E0E4);
        c.drawCircle(h, h, h, p);
        p.setColor(0xFF2B2D33);
        c.drawCircle(h, h, h * 0.89f, p);
        float r = size * (minis.size() == 1 ? 0.26f : 0.165f), d = minis.size() == 1 ? 0 : size * 0.18f;
        for (int i = 0; i < minis.size(); i++) {
            float x = h + (i % 2 == 0 ? -d : d);
            float y = minis.size() <= 2 ? h : h + (i < 2 ? -d : d);
            if (minis.size() == 3 && i == 2) x = h;
            RectF box = new RectF(x - r, y - r, x + r, y + r);
            c.save();
            Path clip = new Path();
            clip.addOval(box, Path.Direction.CW);
            c.clipPath(clip);
            c.drawBitmap(minis.get(i), null, box, p);
            c.restore();
        }
        return b;
    }

    private static Object config(Context c, ClassLoader loader) throws Exception {
        Class<?> k = Class.forName(PCU, false, loader);
        return XposedHelpers.callMethod(k.getField("Companion").get(null), "getInstance", c);
    }

    private static List<?> visibleApps(Context c, ClassLoader loader) throws Exception {
        Object cfg = config(c, loader);
        Method m = cfg.getClass().getDeclaredMethod("getFilteredAppInfoList");
        m.setAccessible(true);
        return (List<?>) m.invoke(cfg);
    }

    private static void refresh(final Context c, final ClassLoader loader, final Handler main, final int tries) {
        try {
            // The OEM notifier drops updates whose app list is unchanged, so hand the list to the
            // drawer directly. The hook above then applies the new folders.
            Object view = drawer.get();
            if (view == null) return; // drawer not built yet; it will read the new folders itself
            XposedHelpers.callMethod(view, "notifyDataSetChanged", visibleApps(c, loader), "package_changed");
        } catch (Throwable t) {
            XposedBridge.log(TAG + "refresh failed: " + t);
            // The app list can be mid-change on another thread.
            if (tries > 0) main.postDelayed(new Runnable() {
                @Override public void run() { refresh(c, loader, main, tries - 1); }
            }, 500);
        }
    }

    /** Launch through the OEM gate so App Lock still applies inside folders. */
    private static void launch(final Context c, ClassLoader loader, final String path) throws Exception {
        final android.content.ComponentName cn = android.content.ComponentName.unflattenFromString(path);
        if (cn == null) throw new IllegalArgumentException("bad path");
        Class<?> fn = Class.forName("kotlin.jvm.functions.Function0", false, loader);
        final Object unit = Class.forName("kotlin.Unit", false, loader).getField("INSTANCE").get(null);
        Object action = Proxy.newProxyInstance(loader, new Class<?>[]{fn}, (proxy, m, args) -> {
            switch (m.getName()) {
                case "invoke":
                    c.startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                        .setComponent(cn).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
                    return unit;
                case "hashCode": return System.identityHashCode(proxy);
                case "equals": return proxy == args[0];
                default: return "APPLLP7FolderLaunch";
            }
        });
        Class<?> lock = Class.forName("com.android.launcher3.feature.settings.AppLockManager", false, loader);
        XposedHelpers.callMethod(lock.getField("INSTANCE").get(null), "checkAppLockAndLaunch", c, path, action);
    }

    /** Apps the launcher itself hides (Privacy Space), so the folder picker does not reveal them. */
    private static ArrayList<String> hidden(Context c, ClassLoader loader) throws Exception {
        Object cfg = config(c, loader);
        Set<String> visible = new HashSet<>();
        for (Object o : visibleApps(c, loader)) visible.add(path(o));
        ArrayList<String> out = new ArrayList<>();
        for (Object o : (List<?>) XposedHelpers.callMethod(cfg, "getFullAppInfoListForSetting"))
            if (!visible.contains(path(o))) out.add(path(o));
        return out;
    }

    private static void deopt(Class<?> k, String... names) {
        try {
            Method api = XposedBridge.class.getDeclaredMethod("deoptimizeMethod", Member.class);
            api.setAccessible(true);
            for (Method m : k.getDeclaredMethods())
                for (String n : names) if (m.getName().equals(n)) api.invoke(null, m);
        } catch (Throwable t) {
            XposedBridge.log(TAG + "deopt unavailable: " + t);
        }
    }
}
