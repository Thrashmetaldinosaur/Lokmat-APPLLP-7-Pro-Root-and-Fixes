package com.appllp7.appdpi;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Tap an app, pick a DPI. The app's scope in Vector is set with root; without root, tick it in Vector by hand. */
public class MainActivity extends Activity {
    private static final int NORMAL = 0;
    private static final int[] CHOICES = {NORMAL, 170, 160, 150, 140, 130};
    private SharedPreferences prefs;
    private ScrollView scroll;
    private int w;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        w = getResources().getDisplayMetrics().widthPixels;
        try {
            prefs = getSharedPreferences("dpi", Context.MODE_WORLD_READABLE);
        } catch (SecurityException e) {
            toast("Turn on App DPI in Vector first");
            finish();
            return;
        }
        // adb shell am start -n com.appllp7.appdpi/.MainActivity --es pkg <package> --ei dpi 150   (dpi 0 = normal)
        String pkg = getIntent().getStringExtra("pkg");
        if (pkg != null && pkg.matches("[A-Za-z0-9_.]+")) set(pkg, getIntent().getIntExtra("dpi", Hook.DEFAULT_DPI));
        else draw();
    }

    private void draw() {
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(w / 9, w / 9, w / 9, w / 4);
        TextView title = text("App DPI", .07f, 0xFFFFFFFF);
        title.setGravity(Gravity.CENTER);
        list.addView(title);

        PackageManager pm = getPackageManager();
        List<ResolveInfo> apps = pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
        Set<String> seen = new HashSet<>();
        List<String[]> rows = new ArrayList<>();
        for (ResolveInfo r : apps) {
            String p = r.activityInfo.packageName;
            if (p.equals(getPackageName()) || p.equals("com.android.launcher3") || p.equals("com.android.settings") || !seen.add(p)) continue;
            rows.add(new String[]{p, r.activityInfo.applicationInfo.loadLabel(pm).toString()});
        }
        // Changed apps first, then by name.
        rows.sort((x, y) -> {
            boolean a = prefs.contains(x[0]), c = prefs.contains(y[0]);
            return a != c ? (a ? -1 : 1) : x[1].compareToIgnoreCase(y[1]);
        });
        for (String[] r : rows) {
            int d = prefs.getInt(r[0], NORMAL);
            TextView t = text(r[1] + "\n" + (d == NORMAL ? "Normal" : d + " DPI"), .05f, d == NORMAL ? 0xFFBBBBBB : 0xFF82B1FF);
            t.setPadding(w / 40, w / 40, w / 40, w / 40);
            t.setOnClickListener(v -> pick(r[0], r[1]));
            list.addView(t, new ViewGroup.LayoutParams(-1, -2));
        }
        int y = scroll == null ? 0 : scroll.getScrollY();
        scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xFF000000);
        scroll.addView(list);
        setContentView(scroll);
        scroll.post(() -> scroll.scrollTo(0, y));
    }

    private void pick(String pkg, String name) {
        String[] names = new String[CHOICES.length];
        for (int i = 0; i < names.length; i++) names[i] = CHOICES[i] == NORMAL ? "Normal" : String.valueOf(CHOICES[i]);
        new AlertDialog.Builder(this).setTitle(name)
                .setItems(names, (d, i) -> set(pkg, CHOICES[i])).show();
    }

    private void set(String pkg, int dpi) {
        SharedPreferences.Editor e = prefs.edit();
        if (dpi == NORMAL) e.remove(pkg); else e.putInt(pkg, dpi);
        e.commit();
        draw();
        // Closing the app makes it start again with the new DPI.
        String cmd = "/data/adb/lspd/cli scope " + (dpi == NORMAL ? "rm" : "add") + " com.appllp7.appdpi " + pkg + "/0"
                + "; am force-stop " + pkg;
        new Thread(() -> {
            int rc;
            try { rc = new ProcessBuilder("su", "-c", cmd).redirectErrorStream(true)
                    .redirectOutput(new java.io.File("/dev/null")).start().waitFor(); }
            catch (Exception x) { rc = -1; }
            final int r = rc;
            runOnUiThread(() -> toast(r == 0 ? "Saved. Open the app again."
                    : "No root. Tick the app under App DPI in Vector, then close and reopen it."));
        }).start();
    }

    @Override public boolean dispatchGenericMotionEvent(MotionEvent e) {
        if (scroll != null && e.getAction() == MotionEvent.ACTION_SCROLL) {
            float v = e.getAxisValue(MotionEvent.AXIS_VSCROLL);
            if (v == 0) v = e.getAxisValue(MotionEvent.AXIS_SCROLL);
            if (v != 0) { scroll.scrollBy(0, Math.round(-v * 60)); return true; }
        }
        return super.dispatchGenericMotionEvent(e);
    }

    private TextView text(String s, float share, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(color);
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, share * w);
        return t;
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
}
