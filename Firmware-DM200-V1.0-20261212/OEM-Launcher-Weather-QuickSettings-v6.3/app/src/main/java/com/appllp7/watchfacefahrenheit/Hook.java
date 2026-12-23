package com.appllp7.watchfacefahrenheit;

import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.view.View;
import java.util.ArrayList;
import java.util.List;
import android.graphics.Bitmap;
import android.os.Build;
import android.provider.Settings;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * Launcher-only experimental Fahrenheit compatibility for OEM watchfaces.
 * Respects native step_user_metric=0 for the separate Weather app process.
 * In the launcher process only, exposes the known-working metric code path
 * and converts the OEM FLOAT weather temperature in memory.
 * Does not modify any SettingsProvider database, firmware, or weather service.
 */
public final class Hook implements IXposedHookLoadPackage {
    private static final String PKG = "com.android.launcher3";
    private static final String BUILD = "LOKMAT_APPLLP_7_PRO_C30_EN_V1.0_20260921";
    private static final String BUILD_V12 = "LOKMAT_APPLLP_7_PRO_C30_EN_V1.2_20261201";
    private static final String PROVIDER = "com.wiite.support.watchface.runtime.SettingsProvider";
    private static final String KEY = "step_user_metric";
    private static volatile boolean registered;
    private static volatile Context app;
    private static final ThreadLocal<Boolean> rawRead = new ThreadLocal<Boolean>();
    private static final AtomicInteger getHits = new AtomicInteger();
    private static final AtomicInteger metricHits = new AtomicInteger();
    private static final AtomicInteger tempHits = new AtomicInteger();
    private static final AtomicInteger warnings = new AtomicInteger();
    private static final AtomicInteger guardedNullViews = new AtomicInteger();
    private static final AtomicInteger scaledArtworks = new AtomicInteger();
    private static final AtomicInteger qsTileAdded = new AtomicInteger();
    private static final String QS_TAG="appllp7_wireless_debugging";
    private static final Map<Bitmap, Bitmap> artCache = Collections.synchronizedMap(new WeakHashMap<Bitmap, Bitmap>());

    private static void log(String t) { XposedBridge.log("APPLLP7FaceMediaQsGuardv6.2: " + t); }
    private static boolean isActualF() {
        final Context c = app;
        if (c == null) return false;
        try {
            rawRead.set(Boolean.TRUE);
            return "0".equals(Settings.System.getString(c.getContentResolver(), KEY));
        } catch (Throwable t) { return false; }
        finally { rawRead.remove(); }
    }

    @Override public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lp) {
        if (!PKG.equals(lp.packageName) || !(BUILD.equals(Build.DISPLAY) || (BUILD_V12.equals(Build.DISPLAY) || "DM200_C30_EN_C_V1.0_20261212".equals(Build.DISPLAY)))) return;
        try {
            Set<?> attached=XposedBridge.hookAllMethods(Application.class, "attach", new XC_MethodHook() {
                @Override protected void afterHookedMethod(MethodHookParam p) {
                    if (registered) return;
                    try {
                        Context c=(Context)p.args[0];
                        if (c==null || !PKG.equals(c.getPackageName())) return;
                        app=c;
                        // OEM WatchFaceView.setVisible() assumes currentHomeView is nonnull.
                        // This is false on some SCREEN_OFF paths: avoid the NPE and
                        // launcher restart storm. Do not change face/layout preferences.
                        Class<?> faceClass=Class.forName(
                            "com.android.launcher3.feature.watchface.WatchFaceView",
                            false, c.getClassLoader());
                        Set<?> faceGuards=XposedBridge.hookAllMethods(faceClass, "setVisible", new XC_MethodHook() {
                            @Override protected void beforeHookedMethod(MethodHookParam h) {
                                if (h.args == null || h.args.length != 2
                                    || !(h.args[0] instanceof String)
                                    || !(h.args[1] instanceof Boolean)) return;
                                try {
                                    if (XposedHelpers.getObjectField(h.thisObject, "currentHomeView") == null) {
                                        h.setResult(null);
                                        int n=guardedNullViews.incrementAndGet();
                                        if (n<=12) log("guarded null currentHomeView; source="+h.args[0]+
                                            " requestedVisible="+h.args[1]+" count="+n);
                                    }
                                } catch (Throwable t) {
                                    if (warnings.incrementAndGet()<=3)
                                        log("visibility guard read failed: "+t.toString());
                                }
                            }
                        });
                        log("WatchFace.setVisible null-guard hook count="+
                            (faceGuards == null ? -1 : faceGuards.size()));
                        // OEM LocalNotificationService sends raw album-art Bitmaps via
                        // UPDATE_MEDIA_INFO. 500KB+ broadcasts cause TransactionTooLargeException
                        // and Android kills Launcher3 on every media notification.
                        // Preserve song/artist and only downsize artwork for this one broadcast.
                        Class<?> mediaClass=Class.forName(
                            "com.android.launcher3.feature.notification.data.local.LocalNotificationService",
                            false, c.getClassLoader());
                        Set<?> artGuards=XposedBridge.hookAllMethods(mediaClass, "broadcastMediaInfoToWatchFace",
                            new XC_MethodHook() {
                                @Override protected void beforeHookedMethod(MethodHookParam h) {
                                    if (h.args == null || h.args.length != 3
                                        || !(h.args[2] instanceof Bitmap)) return;
                                    Bitmap original=(Bitmap)h.args[2];
                                    try {
                                        int w=original.getWidth(), ht=original.getHeight();
                                        if (w<1 || ht<1) { h.args[2]=null; return; }
                                        if (w<=128 && ht<=128 && original.getByteCount()<=65536) return;
                                        Bitmap cached=artCache.get(original);
                                        if (cached!=null && !cached.isRecycled()) {
                                            h.args[2]=cached;
                                            return;
                                        }
                                        double ratio=Math.min(1d,128d/(double)Math.max(w,ht));
                                        int nw=Math.max(1,(int)Math.round(w*ratio));
                                        int nh=Math.max(1,(int)Math.round(ht*ratio));
                                        Bitmap small=Bitmap.createScaledBitmap(original,nw,nh,true);
                                        if (small.getByteCount()>65536) {
                                            Bitmap converted=small.copy(Bitmap.Config.ARGB_8888,false);
                                            if (converted!=null) small=converted;
                                        }
                                        if (small.getByteCount()>65536) {
                                            h.args[2]=null; // safe metadata-only broadcast fallback
                                            log("artwork omitted after size cap; dimensions="+w+"x"+ht);
                                            return;
                                        }
                                        artCache.put(original,small);
                                        h.args[2]=small;
                                        int count=scaledArtworks.incrementAndGet();
                                        if(count<=16) log("artwork safe scaled "+w+"x"+ht+" -> "+nw+"x"+nh+
                                            " bytes="+small.getByteCount()+" event="+count);
                                    } catch(Throwable e) {
                                        h.args[2]=null; // do not risk restarting the launcher
                                        if (warnings.incrementAndGet()<=6)
                                            log("artwork scaling failed, sent text only: "+e.getClass().getSimpleName());
                                    }
                                }
                            });
                        log("media artwork safety hook count="+
                            (artGuards == null ? -1 : artGuards.size()));
                        // This watch's swipe-down QS panel belongs to the OEM launcher
                        // (StatusPanelAdapter), NOT standard Android SystemUI.
                        // Insert an in-memory tile: native user tile preferences untouched.
                        // Native OEM page is 3 columns; the new tile is first.
                        // Never toggle ADB on behalf of the user.
                        try {
                            final Class<?> qsTile=Class.forName(
                                "com.android.launcher3.core.model.QsTile",false,c.getClassLoader());
                            final Class<?> adapter=Class.forName(
                                "com.android.launcher3.feature.statusbar.StatusPanelAdapter",
                                false,c.getClassLoader());
                            final Class<?> panel=Class.forName(
                                "com.android.launcher3.feature.statusbar.StatusPanelContentView",
                                false,c.getClassLoader());
                            Set<?> listHooks=XposedBridge.hookAllMethods(adapter,"setItems",
                                new XC_MethodHook(){
                                    @Override protected void beforeHookedMethod(MethodHookParam h){
                                        if(h.args==null || h.args.length!=1
                                            || !(h.args[0] instanceof List))return;
                                        try {
                                            List<?> before=(List<?>)h.args[0];
                                            for(Object item:before) {
                                                if(QS_TAG.equals(XposedHelpers.callMethod(item,"getName")))
                                                    return;
                                            }
                                            List<Object> after=new ArrayList<Object>(before);
                                            Object custom=qsTile.getConstructor(String.class,boolean.class,
                                                boolean.class).newInstance(QS_TAG,false,true);
                                            StringBuilder names=new StringBuilder();
                                            for(Object item:before){ try{ names.append(String.valueOf(XposedHelpers.callMethod(item,"getName"))).append(','); }catch(Throwable ignored){} }
                                            if(qsTileAdded.get()<3) log("OEM QS tile names: "+names);
                                            boolean v12=(BUILD_V12.equals(Build.DISPLAY) || "DM200_C30_EN_C_V1.0_20261212".equals(Build.DISPLAY));
                                            String pref=null;
                                            try{ pref=Settings.Global.getString(c.getContentResolver(),"appllp7_qs_bottom"); }catch(Throwable ignored){}
                                            if(v12 && pref!=null && pref.trim().length()>0){
                                                List<Object> ordered=new ArrayList<Object>();
                                                for(String want:pref.split(",")){
                                                    want=want.trim(); if(want.length()==0) continue;
                                                    for(Object item:after){
                                                        try{ if(!ordered.contains(item) && want.equals(String.valueOf(XposedHelpers.callMethod(item,"getName")))) ordered.add(item); }catch(Throwable ignored){}
                                                    }
                                                }
                                                for(Object item:after) if(!ordered.contains(item)) ordered.add(item);
                                                after=ordered;
                                            }
                                            String adbPos=null;
                                            try{ adbPos=Settings.Global.getString(c.getContentResolver(),"appllp7_qs_adb_index"); }catch(Throwable ignored){}
                                            int idx=v12?after.size():0;
                                            try{ if(adbPos!=null) idx=Math.max(0,Math.min(after.size(),Integer.parseInt(adbPos.trim()))); }catch(Throwable ignored){}
                                            after.add(idx,custom);
                                            h.args[0]=after;
                                            int n=qsTileAdded.incrementAndGet();
                                            if(n<=6)log("OEM QS wireless tile inserted at "+after.indexOf(custom)+"; "+n+
                                                " existing="+before.size());
                                        } catch(Throwable ex) {
                                            if(warnings.incrementAndGet()<=8)
                                                log("OEM QS insertion skipped: "+ex.toString());
                                        }
                                    }
                                });
                            Set<?> iconHooks=XposedBridge.hookAllMethods(adapter,"getQsTileIcon",
                                new XC_MethodHook(){
                                    @Override protected void beforeHookedMethod(MethodHookParam h){
                                        if(h.args==null||h.args.length!=1)return;
                                        try {
                                            if(!QS_TAG.equals(XposedHelpers.callMethod(h.args[0],"getName")))return;
                                            int icon=c.getResources().getIdentifier("ic_setting",
                                                "drawable","com.android.launcher3");
                                            h.setResult(icon>0?icon:android.R.drawable.ic_menu_manage);
                                        } catch(Throwable ignored){}
                                    }
                                });
                            Set<?> textHooks=XposedBridge.hookAllMethods(adapter,"getQsTileNameText",
                                new XC_MethodHook(){
                                    @Override protected void beforeHookedMethod(MethodHookParam h){
                                        if(h.args==null||h.args.length!=1)return;
                                        try {
                                            if(QS_TAG.equals(XposedHelpers.callMethod(h.args[0],"getName")))
                                                h.setResult("Wireless ADB");
                                        } catch(Throwable ignored){}
                                    }
                                });
                            Set<?> clickHooks=XposedBridge.hookAllMethods(panel,"onQsTileClick",
                                new XC_MethodHook(){
                                    @Override protected void beforeHookedMethod(MethodHookParam h){
                                        if(h.args==null || h.args.length!=1)return;
                                        try{
                                            if(!QS_TAG.equals(XposedHelpers.callMethod(h.args[0],"getName")))
                                                return;
                                            // StatusPanelContentView is a controller,
                                            // not an android.view.View. Use its own launch
                                            // helper which also closes the OEM QS drawer.
                                            android.os.Bundle extras=new android.os.Bundle();
                                            extras.putString(":settings:show_fragment",
                                                "com.android.settings.development.WirelessDebuggingFragment");
                                            try{
                                                XposedHelpers.callMethod(h.thisObject, "startActivity",
                                                    new android.content.ComponentName("com.android.settings",
                                                        "com.android.settings.SubSettings"), extras);
                                                log("OEM QS tapped: requested native Wireless Debugging Settings");
                                            }catch(Throwable directFailure){
                                                Context context=(Context)XposedHelpers.callMethod(
                                                    h.thisObject,"getContext");
                                                try {
                                                    Object drawer=XposedHelpers.callMethod(
                                                        h.thisObject,"getGlobalWindowController");
                                                    XposedHelpers.callMethod(drawer,"autoCloseDrawer",267L,true);
                                                } catch(Throwable ignored){}
                                                Intent fallback=new Intent(
                                                    "android.settings.APPLICATION_DEVELOPMENT_SETTINGS");
                                                fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                                                context.startActivity(fallback);
                                                log("OEM QS tapped: fallback Developer Options, cause="+
                                                    directFailure.getClass().getSimpleName());
                                            }
                                        }catch(Throwable err){
                                            if(warnings.incrementAndGet()<=8)
                                                log("OEM QS click error: "+err.toString());
                                        }
                                        h.setResult(null);
                                    }
                                });
                            log("OEM QS hooks: list="+listHooks.size()+" icon="+iconHooks.size()+
                                " text="+textHooks.size()+" click="+clickHooks.size());
                        }catch(Throwable qsEx){
                            log("OEM QS hooks unavailable; other guards unaffected: "+qsEx);
                        }
                        // Only the OEM launcher's own read of this exact units key
                        // is spoofed. Weather app and global value remain Fahrenheit.
                        Set<?> keyHooks=XposedBridge.hookAllMethods(Settings.System.class, "getString", new XC_MethodHook() {
                            @Override protected void afterHookedMethod(MethodHookParam h) {
                                if (Boolean.TRUE.equals(rawRead.get())) return;
                                if (h.args==null || h.args.length<2 || !KEY.equals(h.args[1])) return;
                                if ("0".equals(h.getResult())) {
                                    h.setResult("1");
                                    int n=getHits.incrementAndGet();
                                    if (n<=8) log("launcher-only unit getString read: native=0 spoofed=1 #"+n);
                                }
                            }
                        });
                        Set<?> keyHooksUser=XposedBridge.hookAllMethods(Settings.System.class, "getStringForUser", new XC_MethodHook() {
                            @Override protected void afterHookedMethod(MethodHookParam h) {
                                if (Boolean.TRUE.equals(rawRead.get())) return;
                                if (h.args==null || h.args.length<2 || !KEY.equals(h.args[1])) return;
                                if ("0".equals(h.getResult())) {
                                    h.setResult("1");
                                    int n=getHits.incrementAndGet();
                                    if (n<=8) log("launcher-only unit getStringForUser read: native=0 spoofed=1 #"+n);
                                }
                            }
                        });
                        Class<?> cls=Class.forName(PROVIDER,false,c.getClassLoader());
                        Set<?> metric=XposedBridge.hookAllMethods(cls,"isMetric",new XC_MethodHook() {
                            @Override protected void afterHookedMethod(MethodHookParam h) {
                                if (!isActualF()) return;
                                if (!(h.getResult() instanceof Boolean)) return;
                                h.setResult(Boolean.TRUE);
                                int n=metricHits.incrementAndGet();
                                if(n<=8) log("isMetric callback: in-memory true #"+n);
                            }
                        });
                        // Verified DEX signature is FLOAT: getWeatherTemperature(ContentResolver):F.
                        // v1 erroneously expected Integer and therefore never converted it.
                        Set<?> temp=XposedBridge.hookAllMethods(cls,"getWeatherTemperature",new XC_MethodHook() {
                            @Override protected void afterHookedMethod(MethodHookParam h) {
                                if (!isActualF()) return;
                                Object result=h.getResult();
                                if (!(result instanceof Float)) {
                                    if (warnings.incrementAndGet()<=3)
                                        log("unexpected temperature return="+(result==null?"null":result.getClass().getName()));
                                    return;
                                }
                                float raw=(Float)result;
                                if (Float.isNaN(raw)||Float.isInfinite(raw)||raw< -70f||raw>60f) {
                                    if(warnings.incrementAndGet()<=3) log("out-of-range temperature="+raw+" unchanged");
                                    return;
                                }
                                float converted=(raw*9.0f/5.0f)+32.0f;
                                h.setResult(Float.valueOf(converted));
                                int n=tempHits.incrementAndGet();
                                if(n<=12) log("temperature Float callback " + n + ": " + raw + "C -> " + converted + "F in-memory");
                            }
                        });
                        log("hook counts: unitString="+(keyHooks==null?-1:keyHooks.size())+" unitStringForUser="+(keyHooksUser==null?-1:keyHooksUser.size())+
                            " isMetric="+(metric==null?-1:metric.size())+
                            " temperatureFloat="+(temp==null?-1:temp.size()));
                        registered = keyHooks!=null&&!keyHooks.isEmpty()&&
                            metric!=null&&!metric.isEmpty()&&temp!=null&&!temp.isEmpty();
                        if(!registered) log("INCOMPLETE registration; test cannot pass");
                    } catch (Throwable t) { log("attach error: "+t.toString()); }
                }
            });
            log("launcher attach hook="+(attached==null?-1:attached.size()));
        } catch(Throwable e) { log("setup error: "+e.toString()); }
    }
}
