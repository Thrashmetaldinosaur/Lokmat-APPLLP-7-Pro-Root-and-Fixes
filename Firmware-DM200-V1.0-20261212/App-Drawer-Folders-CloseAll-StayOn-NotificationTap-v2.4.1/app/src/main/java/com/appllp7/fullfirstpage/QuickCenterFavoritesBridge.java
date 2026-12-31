package com.appllp7.fullfirstpage;

import android.content.Context;
import android.util.Log;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;

final class QuickCenterFavoritesBridge {
    private static volatile boolean installed;
    private QuickCenterFavoritesBridge() {}
    static synchronized void install(Context context,ClassLoader loader) throws Exception {
        if(installed)return;
        Class<?> adapter=Class.forName(
          "com.android.launcher3.feature.quickcenter.QuickCenterAdapter",false,loader);
        Method setItems=adapter.getDeclaredMethod("setItems",List.class);
        if(setItems.getReturnType()!=void.class)
          throw new NoSuchMethodException("QuickCenterAdapter.setItems must return void");
        ExtraFavorites.install(loader,context,adapter,setItems);
        FifthFavorite.install(loader,context);
        XposedBridge.hookAllMethods(adapter,"setItems",new XC_MethodHook(){
            @Override protected void beforeHookedMethod(MethodHookParam hook){
                if(hook.args.length==0 || !(hook.args[0] instanceof List))return;
                try{
                    List<Object> original=new ArrayList<>((List<?>)hook.args[0]);
                    ExtraFavorites.remember(hook.thisObject,original);
                    hook.args[0]=ExtraFavorites.append(original,context,loader);
                }catch(Throwable error){
                    Log.w("APPLLP7UnifiedFavorites","PASS_THROUGH "+error.getClass().getSimpleName());
                }
            }
        });
        installed=true;
        Log.i("APPLLP7UnifiedFavorites","READY no_companion_app=yes no_widgets=yes");
    }
}
