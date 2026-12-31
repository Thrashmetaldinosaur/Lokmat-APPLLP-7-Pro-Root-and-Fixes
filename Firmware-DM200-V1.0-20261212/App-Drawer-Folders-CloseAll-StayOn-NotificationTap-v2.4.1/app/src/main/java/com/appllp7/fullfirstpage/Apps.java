package com.appllp7.fullfirstpage;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.ComponentName;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import java.text.Collator;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/** Installed launchable apps, for the folder popup and the picker. */
final class Apps {
    static final class Item { String path; String label; ActivityInfo info; }

    private Apps() {}

    static List<Item> all(Context c) {
        PackageManager pm = c.getPackageManager();
        List<Item> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (ResolveInfo r : pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)) {
            if (FolderStore.PKG.equals(r.activityInfo.packageName)) continue;
            if (seen.add(r.activityInfo.packageName + "/" + r.activityInfo.name)) out.add(item(pm, r.activityInfo));
        }
        Collator order = Collator.getInstance();
        out.sort((a, b) -> order.compare(a.label, b.label));
        return out;
    }

    private static Item item(PackageManager pm, ActivityInfo a) {
        Item i = new Item();
        i.path = a.packageName + "/" + a.name;
        i.label = String.valueOf(a.loadLabel(pm)).trim();
        i.info = a;
        return i;
    }

    /** One app by path, or null if it is gone or disabled. Much faster than listing everything. */
    static Item one(Context c, String path) {
        try {
            PackageManager pm = c.getPackageManager();
            ComponentName cn = ComponentName.unflattenFromString(path);
            ActivityInfo a = pm.getActivityInfo(cn, 0);
            return item(pm, a);
        } catch (Exception gone) {
            return null;
        }
    }

    static boolean exists(Context c, String path) {
        try {
            c.getPackageManager().getActivityInfo(ComponentName.unflattenFromString(path), 0);
            return true;
        } catch (Exception gone) {
            return false;
        }
    }

    static Bitmap icon(Context c, Item item, int size) {
        Bitmap b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas v = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float h = size / 2f;
        p.setColor(0xFFE0E0E4);
        v.drawCircle(h, h, h, p);
        Path clip = new Path();
        clip.addCircle(h, h, h * 0.9f, Path.Direction.CW);
        v.clipPath(clip);
        Drawable d = item.info.loadIcon(c.getPackageManager());
        if (d instanceof AdaptiveIconDrawable) {
            // Layers are 108dp with the visible part in the middle 72dp.
            AdaptiveIconDrawable a = (AdaptiveIconDrawable) d;
            int out = Math.round(size * 0.21f);
            for (Drawable layer : new Drawable[]{a.getBackground(), a.getForeground()}) {
                if (layer == null) continue;
                layer.setBounds(-out, -out, size + out, size + out);
                layer.draw(v);
            }
        } else {
            int in = Math.round(size * 0.05f);
            d.setBounds(in, in, size - in, size - in);
            d.draw(v);
        }
        return b;
    }

    /** Ordered broadcast to the launcher hook; result is null when the hook did not answer. */
    static void ask(Context c, Intent i, Consumer<Bundle> done) {
        i.setPackage("com.android.launcher3").addFlags(Intent.FLAG_RECEIVER_FOREGROUND);
        c.sendOrderedBroadcast(i, null, new BroadcastReceiver() {
            @Override public void onReceive(Context x, Intent y) {
                done.accept(getResultCode() == 1 ? getResultExtras(true) : null);
            }
        }, null, 0, null, null);
    }
}
