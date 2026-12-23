package com.appllp7.fullfirstpage;

import android.app.Notification;
import android.app.PendingIntent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.service.notification.StatusBarNotification;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The OEM notification card sends the content intent it was opened with. Apps such as Emby
 * cancel and recreate that intent on every update (once a second while playing), so the send
 * fails silently and the card just closes. Send the newest posted intent instead, and retry
 * across the short gap between the app cancelling one intent and posting the next.
 */
final class NotificationTap {
    private static final String TAG = "APPLLP7NotifTap: ";
    private static final String BASE = "com.android.launcher3.feature.notification.";
    private static final int TRIES = 15;
    private static final long GAP_MS = 100L;
    private static final Map<String, PendingIntent> LATEST = new ConcurrentHashMap<>();
    private static boolean installed;

    static synchronized void install(ClassLoader cl) {
        if (installed) return;
        installed = true;
        Class<?> service = XposedHelpers.findClass(BASE + "data.local.LocalNotificationService", cl);
        Class<?> manager = XposedHelpers.findClass(BASE + "data.HistoryNotificationManager", cl);
        Class<?> panel = XposedHelpers.findClass(BASE + "NotificationPanelView", cl);
        XposedBridge.hookAllMethods(service, "onNotificationPosted", new XC_MethodHook() {
            @Override protected void beforeHookedMethod(MethodHookParam p) {
                StatusBarNotification s = sbn(p);
                if (s == null) return;
                PendingIntent pi = s.getNotification().contentIntent;
                if (pi != null) LATEST.put(s.getKey(), pi); else LATEST.remove(s.getKey());
            }
        });
        XposedBridge.hookAllMethods(service, "onNotificationRemoved", new XC_MethodHook() {
            @Override protected void beforeHookedMethod(MethodHookParam p) {
                StatusBarNotification s = sbn(p);
                if (s != null) LATEST.remove(s.getKey());
            }
        });
        XposedBridge.hookAllMethods(manager, "doContentIntent", new XC_MethodHook() {
            @Override protected void beforeHookedMethod(MethodHookParam p) {
                try {
                    Object item = p.args[0];
                    Notification n = (Notification) XposedHelpers.callMethod(item, "getNotification");
                    if (n == null || n.contentIntent == null) return;
                    String key = (String) XposedHelpers.callMethod(item, "getKey");
                    send(key, n.contentIntent, options(panel), 1);
                    p.setResult(null);
                } catch (Throwable t) {
                    XposedBridge.log(TAG + "stock tap kept: " + t);
                }
            }
        });
        XposedBridge.log(TAG + "ready");
    }

    private static StatusBarNotification sbn(XC_MethodHook.MethodHookParam p) {
        return p.args.length > 0 && p.args[0] instanceof StatusBarNotification
                ? (StatusBarNotification) p.args[0] : null;
    }

    private static void send(String key, PendingIntent original, Bundle options, int attempt) {
        PendingIntent latest = key == null ? null : LATEST.get(key);
        PendingIntent pi = latest != null ? latest : original;
        try {
            pi.send(options);
            XposedBridge.log(TAG + "opened " + pi.getCreatorPackage() + " attempt=" + attempt
                    + " refreshed=" + !pi.equals(original));
        } catch (PendingIntent.CanceledException e) {
            if (attempt >= TRIES) {
                XposedBridge.log(TAG + "still cancelled after " + attempt + " tries: " + key);
                return;
            }
            new Handler(Looper.getMainLooper()).postDelayed(
                    () -> send(key, original, options, attempt + 1), GAP_MS);
        }
    }

    /** The launcher's own launch animation and display, from NotificationPanelView's companion. */
    private static Bundle options(Class<?> panel) throws Exception {
        for (Field f : panel.getDeclaredFields()) {
            if (!f.getType().getName().startsWith(panel.getName() + "$Companion")) continue;
            f.setAccessible(true);
            return (Bundle) XposedHelpers.callMethod(f.get(null), "getActivityOptions");
        }
        throw new NoSuchFieldException("NotificationPanelView companion");
    }
}
