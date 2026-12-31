package com.appllp7.fullfirstpage;

import android.app.ActivityManager;
import android.app.usage.StorageStats;
import android.app.usage.StorageStatsManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.os.UserHandle;
import android.provider.Settings;
import android.widget.Toast;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.zip.ZipFile;

/**
 * Force stops open non-essential apps and clears app caches. Runs inside the launcher, which is
 * the system user on this firmware, so it needs no root prompt. App data is never touched.
 */
final class CloseAll {
    static final String ACTION = "com.appllp7.closeall.RUN";
    /** "package:1" = keep running, "package:0" = close. Only choices that differ from the default. */
    static final String KEY = "appllp7_closeall_v1";
    private static final String TAG = "APPLLP7CloseAll: ";
    private static final AtomicBoolean busy = new AtomicBoolean();

    /** Preinstalled apps that behave like ordinary apps. Every other system app is left alone. */
    private static final Set<String> SYSTEM_OK = new HashSet<>(Arrays.asList(
        "com.android.chrome", "com.google.android.apps.maps"));

    /** The watch or its mods depend on these; they are never offered as closable. */
    private static final Set<String> LOCKED = new HashSet<>(Arrays.asList(
        "com.topjohnwu.magisk", "org.matrix.vector.manager", "app.revanced.android.gms",
        "com.google.android.contactkeys", "com.google.android.safetycore",
        "com.google.android.verifier", "com.google.ar.core", "com.s13.youtubefullscreenfix"));

    /** Kept running unless unticked in the settings: calls, messages, pop-ups and ad blocking. */
    private static final Set<String> KEEP = new HashSet<>(Arrays.asList(
        "com.whatsapp", "com.google.android.dialer", "com.google.android.apps.messaging",
        "com.tmobile.vvm.application", "codes.simen.l50notifications", "org.adaway"));

    private CloseAll() {}

    static void install(Context app) {
        app.registerReceiver(new BroadcastReceiver() {
            @Override public void onReceive(Context c, Intent i) {
                if (i.getBooleanExtra("dry", false)) {
                    PendingResult r = goAsync();
                    new Thread(() -> {
                        try { r.setResult(1, plan(app).toString(), null); }
                        catch (Throwable t) { r.setResult(0, String.valueOf(t), null); }
                        r.finish();
                    }).start();
                } else run(app);
            }
        }, new IntentFilter(ACTION), "android.permission.WRITE_SECURE_SETTINGS",
            new Handler(Looper.getMainLooper()), Context.RECEIVER_EXPORTED);
        XposedBridge.log(TAG + "ready");
    }

    // ---- which apps ----

    static Map<String, Boolean> choices(Context c) {
        Map<String, Boolean> m = new HashMap<>();
        String raw = Settings.Global.getString(c.getContentResolver(), KEY);
        if (raw != null) for (String s : raw.split(",")) {
            int k = s.indexOf(':');
            if (k > 0) m.put(s.substring(0, k), s.endsWith(":1"));
        }
        return m;
    }

    static void choose(Context c, String pkg, boolean keep) {
        Map<String, Boolean> m = choices(c);
        if (keep == KEEP.contains(pkg)) m.remove(pkg); else m.put(pkg, keep);
        StringBuilder b = new StringBuilder();
        for (Map.Entry<String, Boolean> e : m.entrySet()) {
            if (b.length() > 0) b.append(',');
            b.append(e.getKey()).append(e.getValue() ? ":1" : ":0");
        }
        Settings.Global.putString(c.getContentResolver(), KEY, b.toString());
    }

    static boolean keeps(Map<String, Boolean> choices, String pkg) {
        Boolean b = choices.get(pkg);
        return b != null ? b : KEEP.contains(pkg);
    }

    /** True for anything the button must never touch, whatever the settings say. */
    static boolean locked(Context c, ApplicationInfo a) {
        String p = a.packageName;
        if ((a.flags & ApplicationInfo.FLAG_SYSTEM) != 0) return !SYSTEM_OK.contains(p);
        if (a.uid < Process.FIRST_APPLICATION_UID || LOCKED.contains(p)) return true;
        if (p.startsWith("com.appllp7.") || p.startsWith("com.zvi.")) return true;
        // Google counts as an enabled keyboard only through its voice typing; it is safe to close.
        if (p.equals("com.google.android.googlequicksearchbox")) return false;
        for (String key : new String[]{Settings.Secure.ENABLED_INPUT_METHODS, Settings.Secure.DEFAULT_INPUT_METHOD,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, "enabled_notification_listeners"}) {
            String v;
            // Some of these are hidden from ordinary apps; the launcher side can read them all.
            try { v = Settings.Secure.getString(c.getContentResolver(), key); }
            catch (SecurityException e) { continue; }
            if (v != null) for (String s : v.split("[:;]")) if (s.startsWith(p + "/")) return true;
        }
        return isModule(a);
    }

    private static boolean isModule(ApplicationInfo a) {
        if (a.metaData != null && (a.metaData.containsKey("xposedmodule")
                || a.metaData.containsKey("xposedminversion"))) return true;
        try (ZipFile z = new ZipFile(a.sourceDir)) {
            return z.getEntry("assets/xposed_init") != null
                || z.getEntry("META-INF/xposed/java_init.list") != null
                || z.getEntry("META-INF/xposed/module.prop") != null;
        } catch (Exception unreadable) {
            return true; // cannot tell, so leave it alone
        }
    }

    // ---- the work ----

    private static final class Plan {
        final Set<String> stop = new LinkedHashSet<>(), cache = new LinkedHashSet<>();
        final Set<String> wasStopped = new HashSet<>();
        final List<Integer> tasks = new ArrayList<>();
        @Override public String toString() { return "stop=" + stop + "\ncache=" + cache + "\ntasks=" + tasks.size(); }
    }

    private static Plan plan(Context c) {
        Plan r = new Plan();
        Map<String, Boolean> choices = choices(c);
        Set<String> may = new HashSet<>();
        for (ApplicationInfo a : c.getPackageManager().getInstalledApplications(PackageManager.GET_META_DATA)) {
            if (!a.enabled || locked(c, a) || keeps(choices, a.packageName)) continue;
            may.add(a.packageName);
            if ((a.flags & ApplicationInfo.FLAG_STOPPED) != 0) r.wasStopped.add(a.packageName);
            r.cache.add(a.packageName);
        }
        ActivityManager am = c.getSystemService(ActivityManager.class);
        List<ActivityManager.RunningAppProcessInfo> procs = am.getRunningAppProcesses();
        if (procs != null) for (ActivityManager.RunningAppProcessInfo p : procs) {
            // A process can list other packages it merely loaded; the owner shares its uid.
            for (String s : p.pkgList) if (may.contains(s) && uid(c, s) == p.uid) r.stop.add(s);
        }
        for (ActivityManager.RecentTaskInfo t : am.getRecentTasks(200, 0)) {
            String p = t.baseIntent.getComponent() != null ? t.baseIntent.getComponent().getPackageName()
                                                           : t.baseIntent.getPackage();
            if (p == null || !may.contains(p)) continue;
            r.stop.add(p);
            r.tasks.add(t.taskId);
        }
        return r;
    }

    private static int uid(Context c, String pkg) {
        try { return c.getPackageManager().getPackageUid(pkg, 0); }
        catch (PackageManager.NameNotFoundException e) { return -1; }
    }

    static void run(Context c) {
        if (!busy.compareAndSet(false, true)) return;
        toast(c, "Closing apps...");
        new Thread(() -> {
            try { work(c); }
            catch (Throwable t) {
                XposedBridge.log(TAG + "failed: " + t);
                toast(c, "Couldn't close the apps");
            } finally { busy.set(false); }
        }, "appllp7-closeall").start();
    }

    private static void work(Context c) throws Exception {
        Plan p = plan(c);
        long before = cacheBytes(c, p.cache);
        ActivityManager am = c.getSystemService(ActivityManager.class);
        Object atm = Class.forName("android.app.ActivityTaskManager").getMethod("getService").invoke(null);
        for (int id : p.tasks) {
            try { XposedHelpers.callMethod(atm, "removeTask", id); }
            catch (Throwable t) { XposedBridge.log(TAG + "task " + id + ": " + t); }
        }
        int closed = 0;
        for (String s : p.stop) {
            try { XposedHelpers.callMethod(am, "forceStopPackage", s); closed++; }
            catch (Throwable t) { XposedBridge.log(TAG + "stop " + s + ": " + t); }
        }
        PackageManager pm = c.getPackageManager();
        for (String s : p.cache) {
            try {
                pm.getClass().getMethod("deleteApplicationCacheFiles", String.class,
                    Class.forName("android.content.pm.IPackageDataObserver")).invoke(pm, s, null);
            } catch (Throwable t) { XposedBridge.log(TAG + "cache " + s + ": " + t); }
        }
        // Clearing runs in the background; wait until the total stops falling.
        long after = before, last = -1;
        for (int i = 0; i < 20 && after != last; i++) {
            Thread.sleep(700);
            last = after;
            after = cacheBytes(c, p.cache);
        }
        // A force stopped app gets no push notifications until it is opened by hand. Lift only that
        // flag, and only for apps that did not have it before; this does not start them.
        Object ipm = Class.forName("android.app.AppGlobals").getMethod("getPackageManager").invoke(null);
        int user = Process.myUid() / 100000;
        for (String s : p.stop) {
            if (p.wasStopped.contains(s)) continue;
            try { XposedHelpers.callMethod(ipm, "setPackageStoppedState", s, false, user); }
            catch (Throwable t) { XposedBridge.log(TAG + "unstop " + s + ": " + t); }
        }
        long mb = Math.max(0, before - after) / 1000000;
        XposedBridge.log(TAG + "closed " + p.stop + ", cache " + before + " -> " + after);
        toast(c, "Closed " + closed + (closed == 1 ? " app" : " apps") + ", cleared " + mb + " MB");
    }

    private static long cacheBytes(Context c, Set<String> pkgs) {
        StorageStatsManager m = c.getSystemService(StorageStatsManager.class);
        UserHandle me = Process.myUserHandle();
        long n = 0;
        for (String s : pkgs) try {
            StorageStats st = m.queryStatsForPackage(android.os.storage.StorageManager.UUID_DEFAULT, s, me);
            n += st.getCacheBytes();
        } catch (Exception ignored) { }
        return n;
    }

    private static void toast(Context c, String s) {
        new Handler(Looper.getMainLooper()).post(() -> Toast.makeText(c, s, Toast.LENGTH_SHORT).show());
    }
}
