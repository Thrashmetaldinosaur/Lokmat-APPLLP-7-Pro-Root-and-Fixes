package com.appllp5.screenmodes;

import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;

/**
 * Makes recents follow the screen modes. Recents is drawn inside the launcher's own window, which has to stay
 * full size for the watch face and app drawer, so the cards and the buttons under them are shrunk here instead.
 */
final class Recents {
    private static final String STAT = "watch_small_screen_stat", SCALE = "watch_small_screen_scale_v";

    private Recents() {
    }

    static void hook(ClassLoader cl) {
        // Every user of the card size (the list, the swipe-up animation) goes through calculateTaskSize().
        XposedBridge.hookAllMethods(XposedHelpers.findClass("com.android.quickstep.BaseContainerInterface", cl),
                "calculateTaskSize", new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                try {
                    float s = scale((Context) param.args[0]);
                    if (s >= 1f) return;
                    int cx = XposedHelpers.getIntField(param.args[1], "widthPx") / 2;
                    int cy = XposedHelpers.getIntField(param.args[1], "heightPx") / 2;
                    Rect r = (Rect) param.args[2];
                    r.set(shrink(r.left, cx, s), shrink(r.top, cy, s), shrink(r.right, cx, s), shrink(r.bottom, cy, s));
                } catch (Throwable t) {
                    XposedBridge.log(Hook.TAG + ": recents " + t);
                }
            }
        });
        // The list keeps its measurements, so measure again when the mode changes.
        XposedBridge.hookAllMethods(XposedHelpers.findClass("com.android.quickstep.views.RecentsView", cl),
                "onAttachedToWindow", new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                try {
                    watch((View) param.thisObject);
                } catch (Throwable t) {
                    XposedBridge.log(Hook.TAG + ": recents " + t);
                }
            }
        });
    }

    private static void watch(final View list) {
        if (XposedHelpers.getAdditionalInstanceField(list, "modes") != null) return;
        final Runnable update = new Runnable() {
            @Override
            public void run() {
                try {
                    Rect insets = new Rect((Rect) XposedHelpers.getObjectField(list, "mInsets"));
                    XposedHelpers.callMethod(list, "setInsets", insets);
                    list.requestLayout();
                    // setInsets() already moves the buttons up to the smaller card, so shrink them towards
                    // their bottom edge, which keeps the gap to the card.
                    Object bar = XposedHelpers.getObjectField(list, "mActionsView");
                    if (bar == null) return;
                    View buttons = (View) XposedHelpers.getObjectField(bar, "mActionButtons");
                    float s = scale(list.getContext());
                    buttons.setPivotX(buttons.getWidth() / 2f);
                    buttons.setPivotY(buttons.getHeight());
                    buttons.setScaleX(s);
                    buttons.setScaleY(s);
                } catch (Throwable t) {
                    XposedBridge.log(Hook.TAG + ": recents " + t);
                }
            }
        };
        ContentObserver observer = new ContentObserver(new Handler(Looper.getMainLooper())) {
            @Override
            public void onChange(boolean self) {
                list.removeCallbacks(update);
                list.postDelayed(update, 200);
            }
        };
        ContentResolver cr = list.getContext().getContentResolver();
        cr.registerContentObserver(Settings.System.getUriFor(STAT), false, observer);
        cr.registerContentObserver(Settings.System.getUriFor(SCALE), false, observer);
        XposedHelpers.setAdditionalInstanceField(list, "modes", observer);
        list.postDelayed(update, 1000);
    }

    private static int shrink(int v, int centre, float s) {
        return Math.round(centre + (v - centre) * s);
    }

    private static float scale(Context c) {
        ContentResolver cr = c.getContentResolver();
        if (Settings.System.getInt(cr, STAT, 0) != 1) return 1f;
        float s = Settings.System.getFloat(cr, SCALE, 1f);
        return s >= 0.5f && s < 1f ? s : 1f;
    }
}
