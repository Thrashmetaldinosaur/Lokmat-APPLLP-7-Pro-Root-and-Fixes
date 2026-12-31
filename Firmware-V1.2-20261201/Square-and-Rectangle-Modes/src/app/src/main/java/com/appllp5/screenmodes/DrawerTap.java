package com.appllp5.screenmodes;

import android.view.MotionEvent;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;

/**
 * Makes app drawer taps forgiving. The drawer only opens an app if the finger lifts at exactly the pixel it
 * landed on within 350 ms, so a finger that slides 2 px, or stays down slightly longer, does nothing. Until the finger has
 * really moved, its events are passed on at the spot where it landed, and a lift before the 500 ms long
 * press counts as a tap.
 */
final class DrawerTap {
    private static final float SLOP = 12f;
    private static final int TAP_MS = 350, LONG_PRESS_MS = 500;
    private static float downX, downY;
    private static boolean still;

    private DrawerTap() {
    }

    static void hook(ClassLoader loader) {
        Class<?> view = XposedHelpers.findClass("com.android.launcher3.feature.allapps.AbsAllAppsContentViewUnity", loader);
        XposedBridge.hookAllMethods(view, "onTouchProcess", new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                MotionEvent held = hold((MotionEvent) param.args[0]);
                if (held != null) param.args[0] = held;
            }
        });
    }

    private static MotionEvent hold(MotionEvent e) {
        int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            downX = e.getRawX();
            downY = e.getRawY();
            still = true;
            return MotionEvent.obtain(e); // kept by the drawer for its long press, after the original is recycled
        }
        if (e.getPointerCount() > 1 || Math.hypot(e.getRawX() - downX, e.getRawY() - downY) > SLOP) still = false;
        if (!still || action != MotionEvent.ACTION_MOVE && action != MotionEvent.ACTION_UP) return null;

        long time = e.getEventTime(), held = time - e.getDownTime();
        if (action == MotionEvent.ACTION_UP && held >= TAP_MS && held < LONG_PRESS_MS) time = e.getDownTime() + TAP_MS - 1;
        MotionEvent out = MotionEvent.obtain(e.getDownTime(), time, action, downX, downY, e.getPressure(), e.getSize(),
                e.getMetaState(), e.getXPrecision(), e.getYPrecision(), e.getDeviceId(), e.getEdgeFlags());
        out.setSource(e.getSource());
        return out;
    }
}
