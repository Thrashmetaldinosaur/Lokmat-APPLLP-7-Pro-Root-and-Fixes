package com.appllp7.fullfirstpage;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.database.ContentObserver;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import java.lang.ref.WeakReference;
import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.List;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;

/** RC8: additional icon rows only; never modifies the two OEM icon rows or Recents. */
public final class ExtraFavorites {
    public static final String KEY="appllp7_qc_extra_favorites_v1";
    private static final String TAG="APPLLP7ExtraFavorites";
    private static final int MAX=6;
    private static volatile WeakReference<Object> adapter=new WeakReference<>(null);
    private static volatile List<Object> baseItems;
    private static volatile java.lang.reflect.Method setItems;
    private static volatile ContentObserver observer;
    private static volatile boolean refreshing;
    private ExtraFavorites(){}

    public static void install(ClassLoader loader, Context context,
                               Class<?> adapterClass, java.lang.reflect.Method setItemsMethod) throws Exception {
        setItems=setItemsMethod;
        Class<?> iconHolder=Class.forName(
            "com.android.launcher3.feature.quickcenter.widget.IconViewHolder",false,loader);
        XposedBridge.hookAllMethods(iconHolder,"bind",new XC_MethodHook(){
            @Override protected void afterHookedMethod(MethodHookParam p){
                try { bind(p.thisObject,p.args[0]); }
                catch(Throwable e){Log.w(TAG,"BIND_PASS_THROUGH "+e.getClass().getSimpleName());}
            }
        });
        if(observer==null){
            observer=new ContentObserver(new Handler(Looper.getMainLooper())){
                @Override public void onChange(boolean selfChange){ refresh(); }
            };
            context.getContentResolver().registerContentObserver(
                Settings.Global.getUriFor(KEY),false,observer);
        }
        Log.i(TAG,"READY additional_rows_only=yes OEM_recents_untouched=yes");
    }

    public static void remember(Object currentAdapter,List<Object> original){
        if(refreshing)return;
        adapter=new WeakReference<>(currentAdapter);
        baseItems=new ArrayList<>(original);
    }

    public static List<Object> append(List<Object> original,Context context,ClassLoader loader){
        List<ComponentName> chosen=read(context);
        if(chosen.isEmpty())return original;
        try{
            Object template=null;
            for(Object item:original){
                if(item.getClass().getName().endsWith("$QuickCenterItem$Icon")){
                    for(java.lang.reflect.Field f:item.getClass().getDeclaredFields()){
                        if(f.getType().getName().endsWith("QuickCenterAppWidgetProviderInfo")){
                            f.setAccessible(true);template=f.get(item);break;
                        }
                    }
                    if(template!=null)break;
                }
            }
            if(template==null){
                Log.w(TAG,"NO_OEM_ICON_TEMPLATE");
                return original;
            }
            Class<?> iconClass=Class.forName(
                "com.android.launcher3.feature.quickcenter.QuickCenterAdapter$QuickCenterItem$Icon",false,loader);
            Constructor<?> ctor=null;
            for(Constructor<?> c:iconClass.getDeclaredConstructors()){
                Class<?>[] types=c.getParameterTypes();
                if(types.length==3 && List.class.isAssignableFrom(types[1]) &&
                   types[2]==int.class){ctor=c;break;}
            }
            if(ctor==null)throw new NoSuchMethodException("Icon constructor");
            ctor.setAccessible(true);
            // Append directly after last OEM icon row, before native non-icon cards.
            int position=0;
            for(int i=0;i<original.size();i++){
                if(original.get(i).getClass().getName().endsWith("$QuickCenterItem$Icon"))
                    position=i+1;
            }
            List<Object> result=new ArrayList<>(original);
            List<Object> empty=java.util.Collections.emptyList();
            for(int row=0;row<(chosen.size()+2)/3;row++){
                result.add(position++,ctor.newInstance(template,empty,100+row));
            }
            Log.i(TAG,"ROWS_INSERTED="+((chosen.size()+2)/3)+" FAVORITES="+chosen.size());
            return result;
        }catch(Throwable error){
            Log.w(TAG,"ROWS_FAIL_OPEN "+error.getClass().getSimpleName());
            return original;
        }
    }

    private static void refresh(){
        if(refreshing)return;
        Object current=adapter.get();
        List<Object> base=baseItems;
        if(current==null || base==null || setItems==null)return;
        try{
            refreshing=true;
            setItems.setAccessible(true);
            setItems.invoke(current,new ArrayList<>(base));
        }catch(Throwable error){
            Log.w(TAG,"REFRESH_FAILED "+error.getClass().getSimpleName());
        }finally{refreshing=false;}
    }

    public static List<ComponentName> read(Context context){
        ArrayList<ComponentName> result=new ArrayList<>();
        String raw=Settings.Global.getString(context.getContentResolver(),KEY);
        if(raw==null || raw.isEmpty() || raw.length()>1024)return result;
        java.util.HashSet<String> seen=new java.util.HashSet<>();
        for(String part:raw.split(";",-1)){
            if(result.size()>=MAX)break;
            if(part.isEmpty() || !seen.add(part))continue;
            ComponentName name=ComponentName.unflattenFromString(part);
            if(name!=null && part.equals(name.flattenToString()))result.add(name);
        }
        return result;
    }

    private static void collect(View root,List<ImageView> icons){
        if(root instanceof ImageView){icons.add((ImageView)root);return;}
        if(root instanceof ViewGroup){
            ViewGroup group=(ViewGroup)root;
            for(int i=0;i<group.getChildCount();i++)collect(group.getChildAt(i),icons);
        }
    }

    private static void bind(Object holder,Object item)throws Exception{
        if(item==null || !item.getClass().getName().endsWith("$QuickCenterItem$Icon"))return;
        int row=((Number)XposedHelpers.callMethod(item,"getRowIndex")).intValue();
        if(row<100 || row>101)return;
        Object root=XposedHelpers.callMethod(holder,"getQuickCenterItemView");
        if(!(root instanceof View))return;
        List<ImageView> icons=new ArrayList<>();
        collect((View)root,icons);
        if(icons.size()!=3){
            Log.w(TAG,"UNEXPECTED_ICON_COUNT="+icons.size());
            return;
        }
        Context context=((View)root).getContext();
        List<ComponentName> chosen=read(context);
        PackageManager pm=context.getPackageManager();
        for(int slot=0;slot<3;slot++){
            ImageView icon=icons.get(slot);
            int index=(row-100)*3+slot;
            ComponentName component=index<chosen.size()?chosen.get(index):null;
            icon.setTag(null);
            icon.setOnClickListener(null);
            if(component==null){
                icon.setVisibility(View.INVISIBLE);
                continue;
            }
            try{
                ActivityInfo info=pm.getActivityInfo(component,0);
                if(!info.enabled || !pm.getApplicationInfo(component.getPackageName(),0).enabled)
                    throw new IllegalStateException("Disabled");
                Drawable drawable=pm.getActivityIcon(component);
                icon.setImageDrawable(drawable);
                icon.setContentDescription(info.loadLabel(pm));
                icon.setVisibility(View.VISIBLE);
                final ComponentName selected=component;
                icon.setOnClickListener(v->{
                    try{
                        Intent launch=new Intent(Intent.ACTION_MAIN);
                        launch.addCategory(Intent.CATEGORY_LAUNCHER);
                        launch.setComponent(selected);
                        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        v.getContext().startActivity(launch);
                    }catch(Throwable error){
                        Log.w(TAG,"LAUNCH_FAILED "+error.getClass().getSimpleName());
                    }
                });
            }catch(Throwable error){
                icon.setVisibility(View.INVISIBLE);
                Log.w(TAG,"APP_UNAVAILABLE "+error.getClass().getSimpleName());
            }
        }
        Log.i(TAG,"EXTRA_ROW_BOUND row="+row+" count="+chosen.size());
    }
}
