package com.appllp5.screenmodes;

import android.content.Context;
import android.graphics.Region;
import android.os.IBinder;
import android.provider.Settings;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.WindowManager;

import java.lang.reflect.Method;
import java.util.function.Consumer;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;

/**
 * Runs in system_server. Android keeps the area where a window takes touches as an upright box, so while the tilt
 * module turns the picture, the keyboard's area becomes the box around the turned keyboard. That box also covers part
 * of the app above it: in WhatsApp the send button is inside it, and the keyboard swallows the tap.
 *
 * Every touch that starts while the picture is tilted is turned back and compared with the keyboard's real area. If it
 * is outside, the touch is handed to the window behind the keyboard. Nothing runs while tilt is off.
 */
final class TiltKeyboard {
    private static final String ANGLE = "appllp7_tilt_angle", ZOOM = "appllp7_tilt_scale_percent";
    private static Object wms;
    private static Method forAllWindows;
    private static boolean logged, failed;

    private TiltKeyboard() {
    }

    static void hook(ClassLoader loader) {
        Class<?> dispatcher = XposedHelpers.findClass("com.android.server.wm.PointerEventDispatcher", loader);
        XposedBridge.hookAllMethods(dispatcher, "onInputEvent", new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (!(param.args[0] instanceof MotionEvent)) return;
                MotionEvent e = (MotionEvent) param.args[0];
                if (e.getActionMasked() != MotionEvent.ACTION_DOWN || !e.isFromSource(InputDevice.SOURCE_TOUCHSCREEN)) return;
                try {
                    down(e.getRawX(), e.getRawY());
                } catch (Throwable t) {
                    if (!failed) XposedBridge.log(Hook.TAG + ": tilted keyboard " + t);
                    failed = true;
                }
            }
        });
    }

    private static void down(float rawX, float rawY) throws Exception {
        if (wms == null) {
            wms = Class.forName("android.os.ServiceManager").getMethod("getService", String.class).invoke(null, "window");
            forAllWindows = XposedHelpers.findClass("com.android.server.wm.WindowContainer", wms.getClass().getClassLoader())
                    .getDeclaredMethod("forAllWindows", Consumer.class, boolean.class);
            forAllWindows.setAccessible(true);
        }
        Context context = (Context) XposedHelpers.getObjectField(wms, "mContext");
        int angle = Settings.Global.getInt(context.getContentResolver(), ANGLE, 0);
        if (angle <= 0 || angle > 45) return;
        int zoom = Settings.Global.getInt(context.getContentResolver(), ZOOM, 100);
        if (zoom < 88 || zoom > 100) zoom = 100;

        IBinder from, to;
        synchronized (XposedHelpers.getObjectField(wms, "mGlobalLock")) {
            Object display = XposedHelpers.callMethod(wms, "getDefaultDisplayContentLocked");
            final Object keyboard = XposedHelpers.getObjectField(display, "mInputMethodWindow");
            if (keyboard == null || !(Boolean) XposedHelpers.callMethod(keyboard, "isVisible")) return;

            // the tilt module turns the picture clockwise around the middle of the display
            Object info = XposedHelpers.callMethod(display, "getDisplayInfo");
            float cx = XposedHelpers.getIntField(info, "logicalWidth") / 2f, cy = XposedHelpers.getIntField(info, "logicalHeight") / 2f;
            double r = Math.toRadians(angle), cos = Math.cos(r) * 100 / zoom, sin = Math.sin(r) * 100 / zoom;
            final int x = (int) Math.floor(cx + (rawX - cx) * cos + (rawY - cy) * sin);
            final int y = (int) Math.floor(cy - (rawX - cx) * sin + (rawY - cy) * cos);
            final Region area = new Region();
            XposedHelpers.callMethod(keyboard, "getTouchableRegion", area);
            if (area.isEmpty() || area.contains(x, y)) return;

            final Object[] behind = new Object[1];
            final boolean[] below = new boolean[1];
            Consumer<Object> find = new Consumer<Object>() {
                @Override
                public void accept(Object w) {
                    if (w == keyboard) below[0] = true;
                    else if (below[0] && behind[0] == null && takes(w, x, y, area)) behind[0] = w;
                }
            };
            forAllWindows.invoke(display, find, true);
            if (behind[0] == null) return;
            from = (IBinder) XposedHelpers.getObjectField(keyboard, "mInputChannelToken");
            to = (IBinder) XposedHelpers.getObjectField(behind[0], "mInputChannelToken");
        }
        // does nothing if the keyboard didn't get this touch
        Object moved = XposedHelpers.callMethod(XposedHelpers.getObjectField(wms, "mInputManager"), "transferTouchGesture", from, to);
        if (!logged && Boolean.TRUE.equals(moved)) {
            logged = true;
            XposedBridge.log(Hook.TAG + ": tilted touch beside the keyboard passed to the app");
        }
    }

    private static boolean takes(Object w, int x, int y, Region area) {
        WindowManager.LayoutParams a = (WindowManager.LayoutParams) XposedHelpers.getObjectField(w, "mAttrs");
        if ((a.flags & WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE) != 0
                || XposedHelpers.getObjectField(w, "mInputChannelToken") == null
                || !(Boolean) XposedHelpers.callMethod(w, "isVisible")
                || !(Boolean) XposedHelpers.callMethod(w, "canReceiveTouchInput")) return false;
        if ((a.flags & (WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)) == 0) return true;
        XposedHelpers.callMethod(w, "getTouchableRegion", area);
        return area.contains(x, y);
    }
}
