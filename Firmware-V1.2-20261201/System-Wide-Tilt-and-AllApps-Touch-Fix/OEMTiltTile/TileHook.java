package com.appllp7.oemtilttile;
import android.content.Context;
import android.provider.Settings;
import android.util.Log;
import java.util.List;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public final class TileHook implements IXposedHookLoadPackage {
  private static final String TAG="APPLLP_OEM_TILT";
  private static final String NAME="appllp_tilt";
  private static final String KEY="appllp7_tilt_angle";
  private Class<?> tileClass, drawableClass;
  private static String name(Object obj){
    if(obj==null)return "";
    try{return (String)XposedHelpers.callMethod(obj,"getName");}
    catch(Throwable t){return "";}
  }
  private static boolean enabled(Object obj){
    try{return (boolean)XposedHelpers.callMethod(obj,"isEnabled");}
    catch(Throwable t){return false;}
  }
  private static boolean visible(Object obj){
    try{return (boolean)XposedHelpers.callMethod(obj,"isVisible");}
    catch(Throwable t){return false;}
  }
  private Object tile(String tileName,boolean on,boolean shown){
    return XposedHelpers.newInstance(tileClass,tileName,on,shown);
  }
  @SuppressWarnings("unchecked")
  private void ensureTile(Object panel){
    try{
      List<Object> items=(List<Object>)XposedHelpers.getObjectField(panel,"items");
      if(items==null)return;
      for(Object item:items)if(NAME.equals(name(item)))return;
      int index=0;
      for(int i=0;i<items.size();i++){
        if(visible(items.get(i)))index=i+1;
      }
      items.add(index,tile(NAME,false,true));
      Log.i(TAG,"OEM tile inserted index="+index+" count="+items.size());
    }catch(Throwable t){Log.e(TAG,"ensureTile failed",t);}
  }
  @SuppressWarnings("unchecked")
  private void updateSelection(Object panel){
    try{
      Context ctx=(Context)XposedHelpers.callMethod(panel,"getContext");
      int current=Settings.Global.getInt(ctx.getContentResolver(),KEY,0);
      List<Object> items=(List<Object>)XposedHelpers.getObjectField(panel,"items");
      if(items==null)return;
      for(int i=0;i<items.size();i++){
        Object old=items.get(i);
        if(!NAME.equals(name(old)))continue;
        boolean on=current!=0;
        if(enabled(old)!=on){
          items.set(i,tile(NAME,on,visible(old)));
          Log.i(TAG,"Synchronize selected="+on+" actual angle="+current);
        }
        break;
      }
    }catch(Throwable t){Log.e(TAG,"sync failed",t);}
  }
  @Override public void handleLoadPackage(XC_LoadPackage.LoadPackageParam p){
    if(!"com.android.launcher3".equals(p.packageName)||
       !p.packageName.equals(p.processName))return;
    try{
      tileClass=XposedHelpers.findClass("com.android.launcher3.core.model.QsTile",p.classLoader);
      drawableClass=XposedHelpers.findClass("com.android.launcher3.R$drawable",p.classLoader);
      Class<?> panel=XposedHelpers.findClass("com.android.launcher3.feature.statusbar.StatusPanelContentView",p.classLoader);
      Class<?> adapter=XposedHelpers.findClass("com.android.launcher3.feature.statusbar.StatusPanelAdapter",p.classLoader);
      XposedBridge.hookAllMethods(panel,"checkExtraQsTile",new XC_MethodHook(){
        @Override protected void afterHookedMethod(MethodHookParam param){ensureTile(param.thisObject);}
      });
      XposedBridge.hookAllMethods(panel,"refreshQsTileData",new XC_MethodHook(){
        @Override protected void beforeHookedMethod(MethodHookParam param){ensureTile(param.thisObject);updateSelection(param.thisObject);}
      });
      XposedBridge.hookAllMethods(panel,"handleQsTileClick",new XC_MethodHook(){
        @Override protected void beforeHookedMethod(MethodHookParam param){
          if(param.args.length<1||!NAME.equals(name(param.args[0])))return;
          try{
            Context ctx=(Context)XposedHelpers.callMethod(param.thisObject,"getContext");
            int target=Settings.Global.getInt(ctx.getContentResolver(),"appllp7_tilt_target_angle",25);
            if(target<1||target>45)target=25;
            int angle=enabled(param.args[0])?target:0;
            boolean ok=Settings.Global.putInt(ctx.getContentResolver(),KEY,angle);
            Log.i(TAG,"OEM TILE CLICK -> "+angle+" success="+ok);
          }catch(Throwable t){Log.e(TAG,"OEM tile click failed",t);}
          param.setResult(null);
        }
      });
      XposedBridge.hookAllMethods(adapter,"getQsTileNameText",new XC_MethodHook(){
        @Override protected void beforeHookedMethod(MethodHookParam param){
          if(param.args.length>0&&NAME.equals(name(param.args[0])))
            param.setResult("Tilt");
        }
      });
      XposedBridge.hookAllMethods(adapter,"getQsTileIcon",new XC_MethodHook(){
        @Override protected void beforeHookedMethod(MethodHookParam param){
          if(param.args.length>0&&NAME.equals(name(param.args[0]))){
            String field=enabled(param.args[0])?"ic_rotate_v":"ic_rotate_h";
            try{param.setResult(XposedHelpers.getStaticIntField(drawableClass,field));}
            catch(Throwable t){Log.e(TAG,"icon load failed",t);}
          }
        }
      });
      XposedBridge.hookAllMethods(adapter,"getQsTileBackground",new XC_MethodHook(){
        @Override protected void beforeHookedMethod(MethodHookParam param){
          if(param.args.length>0&&NAME.equals(name(param.args[0]))){
            try{
              Object alias=tile("rotate",enabled(param.args[0]),visible(param.args[0]));
              param.setResult(XposedHelpers.callMethod(param.thisObject,"getQsTileBackground",alias));
            }catch(Throwable t){Log.e(TAG,"background load failed",t);}
          }
        }
      });
      Log.i(TAG,"OEM tile catalog, binding and click hooks installed");
    }catch(Throwable t){Log.e(TAG,"OEM hooks install FAILED",t);}
  }
}
