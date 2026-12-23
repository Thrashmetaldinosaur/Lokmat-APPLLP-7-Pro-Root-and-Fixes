package com.appllp7.fullfirstpage;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

/** The popup shown when a folder icon is tapped. */
public final class FolderActivity extends Activity {
    private ScrollView scroll;
    private int id;
    private boolean launching;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        show(getIntent());
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        show(i);
    }

    private void show(Intent i) {
        launching = false;
        ComponentName cn = i.getComponent();
        String cls = cn == null ? "" : cn.getClassName();
        id = 0;
        if (cls.startsWith(FolderStore.ALIAS)) try {
            id = Integer.parseInt(cls.substring(FolderStore.ALIAS.length()));
        } catch (NumberFormatException ignored) { }
        FolderStore.Folder f = FolderStore.byId(FolderStore.read(this), id);
        if (f == null) { finish(); return; }

        List<Apps.Item> apps = new ArrayList<>();
        for (String p : f.apps) {
            Apps.Item a = Apps.one(this, p);
            if (a != null) apps.add(a);
        }

        int w = getResources().getDisplayMetrics().widthPixels;
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER);
        col.setPadding(w / 11, w / 11, w / 11, w / 7);
        col.setOnClickListener(v -> finish());

        TextView title = Ui.text(this, f.name, 0.05f, 0xFFFFFFFF);
        title.setGravity(Gravity.CENTER);
        title.setSingleLine();
        title.setEllipsize(TextUtils.TruncateAt.END);
        title.setPadding(w / 6, w / 40, w / 6, w / 40);
        title.setOnClickListener(v -> edit());
        col.addView(title);

        int per = apps.size() <= 4 ? 2 : 3;
        int icon = Math.round(w * (per == 2 ? 0.19f : 0.165f)), cell = Math.round(w * 0.265f);
        LinearLayout row = null;
        for (int n = 0; n < apps.size(); n++) {
            if (n % per == 0) {
                row = new LinearLayout(this);
                row.setGravity(Gravity.CENTER);
                col.addView(row);
            }
            row.addView(cell(apps.get(n), icon), new LinearLayout.LayoutParams(cell, -2));
        }
        if (apps.isEmpty()) {
            TextView none = Ui.text(this, "No apps here. Tap the name to edit.", 0.04f, 0xFFBBBBBB);
            none.setGravity(Gravity.CENTER);
            col.addView(none);
        }
        scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xF0101114);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(col, new ScrollView.LayoutParams(-1, -2));
        setContentView(scroll);
    }

    private View cell(Apps.Item a, int icon) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.setPadding(4, icon / 12, 4, icon / 12);
        ImageView v = new ImageView(this);
        v.setImageBitmap(Apps.icon(this, a, icon));
        c.addView(v, new LinearLayout.LayoutParams(icon, icon));
        TextView t = Ui.text(this, a.label, 0.034f, 0xFFEEEEEE);
        t.setSingleLine();
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setGravity(Gravity.CENTER);
        c.addView(t);
        c.setContentDescription(a.label);
        c.setOnClickListener(x -> launch(a.path));
        c.setOnLongClickListener(x -> { edit(); return true; });
        return c;
    }

    private void launch(String path) {
        if (launching) return;
        launching = true;
        Apps.ask(this, new Intent(DrawerFolders.ACTION_LAUNCH).putExtra("path", path), r -> {
            if (r == null) try { // launcher hook not running: open the app directly
                startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                    .setComponent(ComponentName.unflattenFromString(path)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (Exception e) {
                Ui.toast(this, "Can't open this app");
            }
            finish();
        });
    }

    private void edit() {
        startActivity(new Intent(this, FolderSettingsActivity.class).putExtra("id", id)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        finish();
    }

    @Override public boolean dispatchGenericMotionEvent(MotionEvent e) {
        return Ui.crown(scroll, e) || super.dispatchGenericMotionEvent(e);
    }

    @Override protected void onStop() {
        super.onStop();
        finish();
    }
}
