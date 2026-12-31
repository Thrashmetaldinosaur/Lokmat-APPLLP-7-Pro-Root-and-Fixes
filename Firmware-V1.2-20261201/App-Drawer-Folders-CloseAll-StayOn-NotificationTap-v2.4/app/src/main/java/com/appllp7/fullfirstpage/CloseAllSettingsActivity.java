package com.appllp7.fullfirstpage;

import android.app.Activity;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Long press on the tile: tick the apps the button should leave running. */
public final class CloseAllSettingsActivity extends Activity {
    private ScrollView scroll;
    private int w;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        w = getResources().getDisplayMetrics().widthPixels;
        scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xFF000000);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(w / 8, w / 7, w / 8, w / 4);
        scroll.addView(col);
        setContentView(scroll);
        line(col, "Keep running", 0.055f, 0xFFFFFFFF);
        line(col, "Ticked apps are left alone by Close all apps. The watch's own apps and mods are always left alone.",
            0.036f, 0xFF9A9CA3);
        TextView wait = line(col, "Loading apps...", 0.04f, 0xFF9A9CA3);
        worker.execute(() -> {
            Map<String, Boolean> choices = CloseAll.choices(this);
            List<Apps.Item> keep = new ArrayList<>(), close = new ArrayList<>();
            Set<String> seen = new HashSet<>();
            for (Apps.Item a : Apps.all(this)) {
                String p = a.info.packageName;
                if (!seen.add(p)) continue;
                try {
                    ApplicationInfo i = getPackageManager().getApplicationInfo(p, PackageManager.GET_META_DATA);
                    if (CloseAll.locked(this, i)) continue;
                } catch (PackageManager.NameNotFoundException e) { continue; }
                (CloseAll.keeps(choices, p) ? keep : close).add(a);
            }
            runOnUiThread(() -> {
                if (isDestroyed()) return;
                col.removeView(wait);
                for (Apps.Item a : keep) row(col, a, true);
                for (Apps.Item a : close) row(col, a, false);
            });
        });
    }

    private TextView line(LinearLayout col, String s, float size, int color) {
        TextView t = Ui.text(this, s, size, color);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, 0, 0, w / 40);
        col.addView(t);
        return t;
    }

    private void row(LinearLayout col, Apps.Item a, boolean on) {
        int size = Math.round(w * 0.1f);
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, w / 60, 0, w / 60);
        ImageView icon = new ImageView(this);
        worker.execute(() -> {
            android.graphics.Bitmap b = Apps.icon(this, a, size);
            runOnUiThread(() -> icon.setImageBitmap(b));
        });
        row.addView(icon, new LinearLayout.LayoutParams(size, size));
        TextView t = Ui.text(this, a.label, 0.042f, 0xFFFFFFFF);
        t.setPadding(w / 40, 0, 0, 0);
        row.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        CheckBox box = new CheckBox(this);
        box.setClickable(false);
        box.setChecked(on);
        row.addView(box);
        row.setOnClickListener(v -> {
            try {
                CloseAll.choose(this, a.info.packageName, !box.isChecked());
                box.setChecked(!box.isChecked());
            } catch (SecurityException e) {
                Ui.toast(this, "Can't save: the WRITE_SECURE_SETTINGS permission is missing");
            }
        });
        col.addView(row);
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        worker.shutdownNow();
    }

    @Override public boolean dispatchGenericMotionEvent(MotionEvent e) {
        return Ui.crown(scroll, e) || super.dispatchGenericMotionEvent(e);
    }
}
