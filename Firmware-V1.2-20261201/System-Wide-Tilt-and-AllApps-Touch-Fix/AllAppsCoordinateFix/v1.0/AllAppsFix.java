package com.appllp7.allappscoordfix;

import android.content.Context;
import android.provider.Settings;
import android.view.MotionEvent;
import java.util.concurrent.atomic.AtomicInteger;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public final class AllAppsFix implements IXposedHookLoadPackage {
  private static final String TAG="APPLLP_AllAppsCoords";
  private static final String KEY="appllp7_allapps_touchfix_enabled";
  private static final String ANGLE="appllp7_tilt_angle";
  private static final String DEBUG_KEY="appllp7_allapps_debug_enabled";
  private static volatile Context appContext=null;
  private static final ThreadLocal<Touch> up=new ThreadLocal<>();
  private static final ThreadLocal<Touch> down=new ThreadLocal<>();
  private static final AtomicInteger count=new AtomicInteger();
  private static final class Touch {
    final float rawX,rawY,localX,localY;
    final long time;
    Touch(MotionEvent e){
      rawX=e.getRawX();rawY=e.getRawY();
      localX=e.getX();localY=e.getY();
      time=e.getEventTime();
    }
  }
  private static boolean enabled(){
    Context ctx=appContext;
    if(ctx==null)return false;
    try{return Settings.Global.getInt(ctx.getContentResolver(),KEY,0)==1 &&
                 Settings.Global.getInt(ctx.getContentResolver(),ANGLE,0)!=0;}
    catch(Throwable t){return false;}
  }
  private static void log(String msg){
    boolean diagnostic=false;
    Context c=appContext;
    try{diagnostic=c!=null && Settings.Global.getInt(c.getContentResolver(),DEBUG_KEY,0)==1;}
    catch(Throwable ignored){}
    if(diagnostic || msg.startsWith("HOOKS READY") || msg.startsWith("INSTALL FAILED"))
      XposedBridge.log(TAG+": "+msg);
  }
  @Override public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lp){
    if(!"com.android.launcher3".equals(lp.packageName) ||
       !"com.android.launcher3".equals(lp.processName))return;
    try{
      Class<?> render=XposedHelpers.findClass(
        "com.android.launcher3.feature.allapps.AbsAllAppsContentRenderUnity",lp.classLoader);
      Class<?> board=XposedHelpers.findClass(
        "com.android.launcher3.feature.allapps.AbsAllAppsBoardUnity",lp.classLoader);
      XposedBridge.hookAllMethods(render,"onActionDown",new XC_MethodHook(){
        @Override protected void beforeHookedMethod(MethodHookParam p){
          if(p.args.length<1 || !(p.args[0] instanceof MotionEvent))return;
          try {
            if(appContext==null)
              appContext=(Context)XposedHelpers.getObjectField(p.thisObject,"mContext");
            down.set(new Touch((MotionEvent)p.args[0]));
          }catch(Throwable t){log("down error "+t);}
        }
        @Override protected void afterHookedMethod(MethodHookParam p){down.remove();}
      });
      XposedBridge.hookAllMethods(board,"beginMove",new XC_MethodHook(){
        @Override protected void beforeHookedMethod(MethodHookParam p){
          Touch t=down.get();
          if(t==null||p.args.length<2)return;
          if(count.incrementAndGet()%10==1)
            log("DOWN raw="+Math.round(t.rawX)+","+Math.round(t.rawY)+
              " local="+Math.round(t.localX)+","+Math.round(t.localY)+
              " fix="+enabled());
          if(enabled()){
            p.args[0]=t.localX;p.args[1]=t.localY;
          }
        }
      });
      XposedBridge.hookAllMethods(render,"onActionUp",new XC_MethodHook(){
        @Override protected void beforeHookedMethod(MethodHookParam p){
          if(p.args.length<2||!(p.args[0] instanceof MotionEvent))return;
          try {
            Touch t=new Touch((MotionEvent)p.args[0]);
            up.set(t);
            log("UP raw="+Math.round(t.rawX)+","+Math.round(t.rawY)+
                " local="+Math.round(t.localX)+","+Math.round(t.localY)+
                " click="+p.args[1]+" fix="+enabled());
          }catch(Throwable t){log("up capture error "+t);}
        }
        @Override protected void afterHookedMethod(MethodHookParam p){up.remove();}
      });
      XposedBridge.hookAllMethods(board,"openAppAtPos",new XC_MethodHook(){
        @Override protected void beforeHookedMethod(MethodHookParam p){
          Touch t=up.get();
          if(t==null||p.args.length<2)return;
          float srcX=((Number)p.args[0]).floatValue();
          float srcY=((Number)p.args[1]).floatValue();
          boolean en=enabled();
          log("PICK original="+Math.round(srcX)+","+Math.round(srcY)+
              " local="+Math.round(t.localX)+","+Math.round(t.localY)+
              " delta="+Math.round(Math.hypot(srcX-t.localX,srcY-t.localY))+
              " fix="+en);
          if(en){p.args[0]=t.localX;p.args[1]=t.localY;}
        }
        @Override protected void afterHookedMethod(MethodHookParam p){
          if(up.get()!=null)log("PICK result="+p.getResult());
        }
      });
      log("HOOKS READY: renderer + board; fix off until Settings.Global "+KEY+"=1");
    }catch(Throwable t){log("INSTALL FAILED "+t);}
  }
}

[executed on device: ZDesktop (4e0642cb-4b3b-4092-80be-655e33c6c91a)]