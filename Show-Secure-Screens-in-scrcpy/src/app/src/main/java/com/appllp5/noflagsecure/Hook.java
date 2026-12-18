package com.appllp5.noflagsecure;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * Clears the secure (FLAG_SECURE) property on window surfaces inside system_server,
 * so mirroring tools such as scrcpy can capture all non-DRM screens.
 * Scope: "android" (System Framework) only. Reversible: disable module + reboot.
 */
public class Hook implements IXposedHookLoadPackage {
    private static final String TAG = "APPLLP5-NoFlagSecure: ";
    private static final int SURFACE_SECURE = 0x80; // SurfaceControl.SECURE

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) throws Throwable {
        if (!"android".equals(lpparam.packageName)) return;
        ClassLoader cl = lpparam.classLoader;
        XposedBridge.log(TAG + "loading in " + lpparam.processName);

        hookReturnFalse(cl, "com.android.server.wm.WindowState", "isSecureLocked");

        // Any Transaction.setSecure(sc, true) issued by system_server -> false
        hookArgFalse(cl, "android.view.SurfaceControl$Transaction", "setSecure", 1);
        // SurfaceControl.Builder.setSecure(true) -> false
        hookArgFalse(cl, "android.view.SurfaceControl$Builder", "setSecure", 0);
        // SurfaceControl.Builder.setFlags(int) -> strip SECURE bit
        try {
            Class<?> b = XposedHelpers.findClass("android.view.SurfaceControl$Builder", cl);
            int n = XposedBridge.hookAllMethods(b, "setFlags", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam p) {
                    if (p.args != null && p.args.length >= 1 && p.args[0] instanceof Integer) {
                        p.args[0] = ((Integer) p.args[0]) & ~SURFACE_SECURE;
                    }
                }
            }).size();
            XposedBridge.log(TAG + "Builder.setFlags hooks=" + n);
        } catch (Throwable t) {
            XposedBridge.log(TAG + "Builder.setFlags failed: " + t);
        }
    }

    private static void hookReturnFalse(ClassLoader cl, String cls, String m) {
        try {
            Class<?> c = XposedHelpers.findClass(cls, cl);
            int n = XposedBridge.hookAllMethods(c, m, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam p) {
                    p.setResult(Boolean.FALSE);
                }
            }).size();
            XposedBridge.log(TAG + cls + "." + m + " hooks=" + n);
        } catch (Throwable t) {
            XposedBridge.log(TAG + cls + "." + m + " failed: " + t);
        }
    }

    private static void hookArgFalse(ClassLoader cl, String cls, String m, final int idx) {
        try {
            Class<?> c = XposedHelpers.findClass(cls, cl);
            int n = XposedBridge.hookAllMethods(c, m, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam p) {
                    if (p.args != null && p.args.length > idx && p.args[idx] instanceof Boolean) {
                        p.args[idx] = Boolean.FALSE;
                    }
                }
            }).size();
            XposedBridge.log(TAG + cls + "." + m + " hooks=" + n);
        } catch (Throwable t) {
            XposedBridge.log(TAG + cls + "." + m + " failed: " + t);
        }
    }
}
