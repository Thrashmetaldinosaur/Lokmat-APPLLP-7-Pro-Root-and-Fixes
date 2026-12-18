package com.appllp7.privilegedrootprobe;

import android.content.Context;
import android.database.ContentObserver;
import android.os.Handler;
import android.provider.Settings;
import android.util.Log;
import java.util.concurrent.atomic.AtomicBoolean;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public final class RootProbe implements IXposedHookLoadPackage {
  private static final String TAG="GlobalDisplayTilt";
  private static final String KEY="appllp7_tilt_angle";
  private static final String SCALE_KEY="appllp7_tilt_scale_percent";
  private static final AtomicBoolean registered=new AtomicBoolean(false);
  private static volatile int lastAngle=Integer.MIN_VALUE;
  private static volatile int lastScale=Integer.MIN_VALUE;
  private static volatile Object lastSurface=null;
  private static volatile Object wmsInstance=null;
  private static volatile Context context=null;
  private static volatile Handler handler=null;
  private static void setMatrix(Object surface, int angle, float width, float height, int scalePct) throws Throwable {
    float r=(float)Math.toRadians(angle);
    float sin=(float)Math.sin(r), cos=(float)Math.cos(r);
    float scale=angle==0?1f:(scalePct/100f);
    float cx=width*.5f, cy=height*.5f;
    float px=cx*(1f-scale*cos)+cy*scale*sin;
    float py=cy*(1f-scale*cos)-cx*scale*sin;
    Object tx=XposedHelpers.newInstance(XposedHelpers.findClass("android.view.SurfaceControl$Transaction",null));
    try {
      // SurfaceControl uses (dsdx, dtdx, dtdy, dsdy) ordering. This is clockwise on screen.
      XposedHelpers.callMethod(tx,"setMatrix",surface,scale*cos,scale*sin,-scale*sin,scale*cos);
      XposedHelpers.callMethod(tx,"setPosition",surface,px,py);
      XposedHelpers.callMethod(tx,"apply");
    } finally {
      try{XposedHelpers.callMethod(tx,"close");}catch(Throwable ignored){}
    }
    Log.i(TAG,"root matrix "+angle+" deg zoom="+scalePct+"% on "+width+"x"+height+" pos="+px+","+py);
  }
  private static void applySetting(){
    Object service=wmsInstance;
    Context ctx=context;
    if(service==null||ctx==null)return;
    try {
      int angle=Settings.Global.getInt(ctx.getContentResolver(),KEY,0);
      if(angle<0||angle>45)angle=0;
      int scalePct=Settings.Global.getInt(ctx.getContentResolver(),SCALE_KEY,100);
      if(scalePct<88 || scalePct>100)scalePct=100;
      Object root=XposedHelpers.getObjectField(service,"mRoot");
      Object display=XposedHelpers.callMethod(root,"getDisplayContent",0);
      if(display==null)return;
      Object surface=XposedHelpers.callMethod(display,"getSurfaceControl");
      if(surface==null||!(Boolean)XposedHelpers.callMethod(surface,"isValid"))return;
      if(lastAngle==angle && lastScale==scalePct && surface==lastSurface)return;
      float width=466f,height=466f;
      try {
        Object info=XposedHelpers.callMethod(display,"getDisplayInfo");
        if(info!=null){
           float w=(float)XposedHelpers.getIntField(info,"logicalWidth");
           float h=(float)XposedHelpers.getIntField(info,"logicalHeight");
           if(w>0&&h>0){width=w;height=h;}
        }
      }catch(Throwable ignored){}
      setMatrix(surface,angle,width,height,scalePct);
      lastAngle=angle;
      lastScale=scalePct;
      lastSurface=surface;
      XposedBridge.log(TAG+": APPLIED angle="+angle+" zoom="+scalePct+"% width="+width+" height="+height);
    } catch(Throwable t) {
      Log.e(TAG,"Matrix update failed",t);
      XposedBridge.log(TAG+": ERROR "+t.getClass().getName()+" "+t.getMessage());
    }
  }
  private static void init(Object service){
    if(!registered.compareAndSet(false,true))return;
    try{
      wmsInstance=service;
      context=(Context)XposedHelpers.getObjectField(service,"mContext");
      handler=(Handler)XposedHelpers.getObjectField(service,"mH");
      ContentObserver settingsObserver=new ContentObserver(handler){
            @Override public void onChange(boolean selfChange){applySetting();}
         };
      context.getContentResolver().registerContentObserver(Settings.Global.getUriFor(KEY),false,settingsObserver);
      context.getContentResolver().registerContentObserver(Settings.Global.getUriFor(SCALE_KEY),false,settingsObserver);
      handler.post(()->applySetting());
      XposedBridge.log(TAG+": READY systemwide display root observer; default remains 0");
    }catch(Throwable t){
      registered.set(false);
      XposedBridge.log(TAG+": observer FAILED "+t.getClass().getName()+" "+t.getMessage());
    }
  }
  @Override public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lp){
    if(!"android".equals(lp.packageName))return;
    try{
      Class<?> wm=XposedHelpers.findClass("com.android.server.wm.WindowManagerService",lp.classLoader);
      XposedBridge.hookAllMethods(wm,"relayoutWindow",new XC_MethodHook(){
        @Override protected void afterHookedMethod(MethodHookParam param){
          try{
            init(param.thisObject);
            // Refresh after WMS surface reparenting or screen configuration changes.
            if(registered.get()){
              Object root=XposedHelpers.getObjectField(param.thisObject,"mRoot");
              Object display=XposedHelpers.callMethod(root,"getDisplayContent",0);
              if(display!=null){
                Object sc=XposedHelpers.callMethod(display,"getSurfaceControl");
                if(sc!=lastSurface){
                  Handler h=handler;
                  if(h!=null)h.post(()->applySetting());
                }
              }
            }
          }catch(Throwable t){Log.e(TAG,"relayout hook failed",t);}
        }
      });
      XposedBridge.log(TAG+": WMS hook registered (inactive until user tilt selected)");
    }catch(Throwable t){
      XposedBridge.log(TAG+": could not hook WMS "+t.getClass().getName()+" "+t.getMessage());
    }
  }
}

[executed on device: ZDesktop (4e0642cb-4b3b-4092-80be-655e33c6c91a)]