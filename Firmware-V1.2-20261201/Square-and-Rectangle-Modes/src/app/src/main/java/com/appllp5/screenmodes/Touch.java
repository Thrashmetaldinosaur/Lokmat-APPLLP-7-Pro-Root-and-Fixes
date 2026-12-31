package com.appllp5.screenmodes;

import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.View;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;

/**
 * Runs inside apps. The screen modes shrink an app's window on the glass, but the app still lays itself out
 * full size and isn't told. A touch's getX()/getY() are converted for it, but getRawX()/getRawY() stay in
 * real screen pixels, while View.getLocationOnScreen() answers in full-size pixels. Code that compares the
 * two misses: YouTube's bottom bar ignores every tap because its buttons seem to be below the finger.
 *
 * Each touch is rebuilt as it enters a window so its raw position is the window's position plus the position
 * inside the window, which is what both are on an unshrunk screen. Touches that already match are left alone,
 * so nothing changes while the modes are off.
 *
 * The tilt module turns the picture the same way: getX() is turned back for the app and getRawX() isn't. The app
 * drawer compares the two, so in tilt it took every hold for a drag. The same correction covers it.
 */
final class Touch {
    private static boolean logged;

    private Touch() {
    }

    /** The two window roots that take touches. View.dispatchPointerEvent() covers both but is inlined on this firmware. */
    static void hook() throws ClassNotFoundException {
        for (String root : new String[]{"com.android.internal.policy.DecorView", "android.widget.PopupWindow$PopupDecorView"}) {
            XposedBridge.hookAllMethods(Class.forName(root, false, View.class.getClassLoader()), "dispatchTouchEvent", CORRECT);
        }
    }

    private static final XC_MethodHook CORRECT = new XC_MethodHook() {
        @Override
        protected void beforeHookedMethod(MethodHookParam param) {
            try {
                MotionEvent fixed = fix((View) param.thisObject, (MotionEvent) param.args[0]);
                if (fixed == null) return;
                XposedHelpers.setAdditionalInstanceField(param.thisObject, "sm_event", fixed);
                param.args[0] = fixed;
            } catch (Throwable t) {
                if (!logged) XposedBridge.log(Hook.TAG + ": touch " + t);
                logged = true;
            }
        }

        @Override
        protected void afterHookedMethod(MethodHookParam param) {
            Object fixed = XposedHelpers.getAdditionalInstanceField(param.thisObject, "sm_event");
            if (fixed == null || fixed != param.args[0]) return;
            XposedHelpers.setAdditionalInstanceField(param.thisObject, "sm_event", null);
            ((MotionEvent) fixed).recycle();
        }
    };

    private static MotionEvent fix(View root, MotionEvent e) {
        if (!e.isFromSource(InputDevice.SOURCE_TOUCHSCREEN)) return null;
        int[] at = new int[2];
        root.getLocationOnScreen(at);
        float dx = at[0], dy = at[1] - panned(root);
        if (Math.abs(e.getRawX() - e.getX() - dx) < 0.5f && Math.abs(e.getRawY() - e.getY() - dy) < 0.5f) return null;

        int n = e.getPointerCount(), h = e.getHistorySize();
        MotionEvent.PointerProperties[] props = new MotionEvent.PointerProperties[n];
        for (int i = 0; i < n; i++) {
            props[i] = new MotionEvent.PointerProperties();
            e.getPointerProperties(i, props[i]);
        }
        MotionEvent out = MotionEvent.obtain(e.getDownTime(), h > 0 ? e.getHistoricalEventTime(0) : e.getEventTime(),
                e.getAction(), n, props, coords(e, n, h > 0 ? 0 : -1, dx, dy), e.getMetaState(), e.getButtonState(),
                e.getXPrecision(), e.getYPrecision(), e.getDeviceId(), e.getEdgeFlags(), e.getSource(), e.getFlags());
        for (int k = 1; k <= h; k++) {
            boolean last = k == h;
            out.addBatch(last ? e.getEventTime() : e.getHistoricalEventTime(k), coords(e, n, last ? -1 : k, dx, dy),
                    e.getMetaState());
        }
        out.offsetLocation(-dx, -dy);
        if (!logged) {
            logged = true;
            XposedBridge.log(Hook.TAG + ": correcting touches, raw " + e.getRawX() + "," + e.getRawY()
                    + " -> " + out.getRawX() + "," + out.getRawY());
        }
        return out;
    }

    /** Positions inside the window, moved to where the window says it is. pos is a history index, or -1 for now. */
    private static MotionEvent.PointerCoords[] coords(MotionEvent e, int n, int pos, float dx, float dy) {
        MotionEvent.PointerCoords[] c = new MotionEvent.PointerCoords[n];
        for (int i = 0; i < n; i++) {
            c[i] = new MotionEvent.PointerCoords();
            if (pos < 0) e.getPointerCoords(i, c[i]);
            else e.getHistoricalPointerCoords(i, pos, c[i]);
            c[i].x += dx;
            c[i].y += dy;
        }
        return c;
    }

    /** How far the window is panned up for the keyboard; getY() includes it and the raw position doesn't. */
    private static int panned(View root) {
        try {
            return XposedHelpers.getIntField(root.getParent(), "mCurScrollY");
        } catch (Throwable t) {
            return 0;
        }
    }
}
