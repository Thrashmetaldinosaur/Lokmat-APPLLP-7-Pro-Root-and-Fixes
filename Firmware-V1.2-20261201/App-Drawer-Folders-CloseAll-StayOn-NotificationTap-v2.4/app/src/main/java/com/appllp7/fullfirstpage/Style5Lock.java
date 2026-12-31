package com.appllp7.fullfirstpage;

import android.content.Context;
import android.database.ContentObserver;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import de.robv.android.xposed.XposedBridge;

/** Launcher-only event-driven style lock, no polling/background service. */
final class Style5Lock {
    private static final String KEY = "app_list_style";
    private static boolean installed;
    private static ContentObserver observer;
    private Style5Lock() {}

    static synchronized void install(Context context) {
        if (installed) return;
        Context application = context.getApplicationContext();
        final Context ctx = (application != null) ? application : context;
        correct(ctx, "startup");
        try {
            observer = new ContentObserver(new Handler(Looper.getMainLooper())) {
                @Override public void onChange(boolean selfChange) {
                    correct(ctx, "setting-changed");
                }
            };
            ctx.getContentResolver().registerContentObserver(
                Settings.System.getUriFor(KEY), false, observer);
            installed = true;
            XposedBridge.log("APPLLP7Style5LockV18: observer installed");
        } catch (Throwable error) {
            XposedBridge.log("APPLLP7Style5LockV18: observer failed " + error);
        }
    }

    private static void correct(Context ctx, String reason) {
        try {
            int before = Settings.System.getInt(ctx.getContentResolver(), KEY, -1);
            if (before == 5) return;
            boolean wrote = Settings.System.putInt(ctx.getContentResolver(), KEY, 5);
            int after = Settings.System.getInt(ctx.getContentResolver(), KEY, -1);
            XposedBridge.log("APPLLP7Style5LockV18: correction " + before
                + " -> " + after + " success=" + (wrote && after == 5)
                + " reason=" + reason);
        } catch (Throwable error) {
            XposedBridge.log("APPLLP7Style5LockV18: correction failed " + error);
        }
    }
}
