package com.appllp7.fullfirstpage;

import android.content.ComponentName;
import android.database.ContentObserver;
import android.os.Handler;
import android.os.Looper;
import java.lang.ref.WeakReference;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.provider.Settings;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import java.lang.reflect.Method;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;

/**
 * Small opt-in modification to the OEM quick-app grid.
 * The drawer button is hard-coded as tag 3 in slot 5 of the 2x3 grid.
 * This hook only changes that ImageView after OEM binding. The four native
 * favorite slots, sixth-slot recents, database and app drawer are untouched.
 */
public final class FifthFavorite {
    public static final String KEY = "appllp7_qc_fifth_app_v1";
    private static final String TAG = "APPLLP7FifthFavorite";
    private static volatile WeakReference<Object> rowHolder=new WeakReference<>(null);
    private static volatile WeakReference<Object> rowItem=new WeakReference<>(null);
    private static volatile ContentObserver favoriteObserver;
    private FifthFavorite() {}

    public static void install(ClassLoader loader, Context context) throws Exception {
        Class<?> klass = Class.forName("com.android.launcher3.feature.quickcenter.widget.IconViewHolder", false, loader);
        Method bind = null;
        for (Method method : klass.getDeclaredMethods()) {
            if ("bind".equals(method.getName()) && method.getParameterTypes().length == 1) {
                if (bind != null) throw new IllegalStateException("Ambiguous IconViewHolder.bind");
                bind = method;
            }
        }
        if (bind == null) throw new NoSuchMethodException("IconViewHolder.bind");
        XposedBridge.hookAllMethods(klass, "bind", new XC_MethodHook() {
            @Override protected void afterHookedMethod(MethodHookParam hook) {
                try { update(hook.thisObject, hook.args[0]); }
                catch (Throwable e) { Log.w(TAG, "PASS_THROUGH " + e.getClass().getSimpleName()); }
            }
        });
        if (favoriteObserver == null) {
            favoriteObserver = new ContentObserver(new Handler(Looper.getMainLooper())) {
                @Override public void onChange(boolean selfChange) {
                    final Object holder=rowHolder.get();
                    final Object item=rowItem.get();
                    if (holder==null || item==null) return;
                    try { update(holder,item); }
                    catch (Throwable e) { Log.w(TAG,"FAVORITE_REFRESH_FAILED "+e.getClass().getSimpleName()); }
                }
            };
            context.getContentResolver().registerContentObserver(
                Settings.Global.getUriFor(KEY),false,favoriteObserver);
        }
        Log.i(TAG, "READY launcher_only=yes observe_favorite=yes");
    }

    private static ImageView findDrawerCell(View view) {
        if (view instanceof ImageView && Integer.valueOf(3).equals(view.getTag()))
            return (ImageView) view;
        if (!(view instanceof ViewGroup)) return null;
        ViewGroup group=(ViewGroup)view;
        for(int i=0;i<group.getChildCount();i++){
            ImageView match=findDrawerCell(group.getChildAt(i));
            if(match!=null)return match;
        }
        return null;
    }

    private static void update(Object holder, Object item) throws Exception {
        if (item == null || !item.getClass().getName().endsWith("$QuickCenterItem$Icon")) return;
        Object target = XposedHelpers.callMethod(holder, "getQuickCenterItemView");
        if (!(target instanceof ViewGroup)) return;
        ViewGroup group = (ViewGroup) target;
        ImageView icon = findDrawerCell(group);
        if (icon == null) {
            Log.i(TAG, "BIND_NO_DRAWER row="+XposedHelpers.callMethod(item,"getRowIndex")
                  +" children="+group.getChildCount());
            return;
        }
        rowHolder=new WeakReference<>(holder);
        rowItem=new WeakReference<>(item);
        final Context context = icon.getContext();
        String value = Settings.Global.getString(context.getContentResolver(), KEY);
        ComponentName component = value == null ? null : ComponentName.unflattenFromString(value);
        if (component != null && value.equals(component.flattenToString())) {
            try {
                PackageManager pm = context.getPackageManager();
                ActivityInfo info = pm.getActivityInfo(component, 0);
                if (!info.enabled || !pm.getApplicationInfo(component.getPackageName(), 0).enabled)
                    throw new IllegalStateException("Favorite disabled");
                Drawable drawable = pm.getActivityIcon(component);
                icon.setImageDrawable(drawable);
                icon.setContentDescription(info.loadLabel(pm));
                icon.setVisibility(View.VISIBLE);
                final ComponentName selected = component;
                icon.setOnClickListener(v -> {
                    try {
                        Intent launch = new Intent(Intent.ACTION_MAIN);
                        launch.addCategory(Intent.CATEGORY_LAUNCHER);
                        launch.setComponent(selected);
                        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        v.getContext().startActivity(launch);
                    } catch (Throwable e) {
                        Log.w(TAG, "LAUNCH_FAILED " + e.getClass().getSimpleName());
                    }
                });
                return;
            } catch (Throwable error) {
                Log.w(TAG, "APP_UNAVAILABLE " + error.getClass().getSimpleName());
            }
        }
        // No separate companion app. If the selected activity disappears,
        // retain the OEM drawer action rather than opening a nonexistent picker.
        Log.w(TAG,"FAVORITE_UNAVAILABLE_KEEP_OEM_DRAWER");
    }
}
