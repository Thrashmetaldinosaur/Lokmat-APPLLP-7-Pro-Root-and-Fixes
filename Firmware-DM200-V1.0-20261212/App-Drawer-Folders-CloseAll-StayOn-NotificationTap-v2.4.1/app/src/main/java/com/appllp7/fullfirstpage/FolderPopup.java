package com.appllp7.fullfirstpage;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Outline;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.List;

/** The contents of an open folder, used by the launcher window and by FolderActivity. */
final class FolderPopup {
    static final class Entry {
        final String path, label;
        final Bitmap icon;
        Entry(String path, String label, Bitmap icon) { this.path = path; this.label = label; this.icon = icon; }
    }

    interface Actions {
        void launch(String path);
        void edit();
        void close();
    }

    private FolderPopup() {}

    static int iconSize(Context c, int apps) {
        return Math.round(c.getResources().getDisplayMetrics().widthPixels * (apps <= 4 ? 0.19f : 0.165f));
    }

    static ScrollView build(Context c, String name, List<Entry> apps, Actions act) {
        int w = c.getResources().getDisplayMetrics().widthPixels;
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER);
        col.setPadding(w / 11, w / 11, w / 11, w / 7);
        col.setOnClickListener(v -> act.close());

        TextView title = Ui.text(c, name, 0.05f, 0xFFFFFFFF);
        title.setGravity(Gravity.CENTER);
        title.setSingleLine();
        title.setEllipsize(TextUtils.TruncateAt.END);
        title.setPadding(w / 6, w / 40, w / 6, w / 40);
        title.setOnClickListener(v -> act.edit());
        col.addView(title);

        int per = apps.size() <= 4 ? 2 : 3;
        int icon = iconSize(c, apps.size()), cell = Math.round(w * 0.265f);
        LinearLayout row = null;
        for (int n = 0; n < apps.size(); n++) {
            if (n % per == 0) {
                row = new LinearLayout(c);
                row.setGravity(Gravity.CENTER);
                col.addView(row);
            }
            row.addView(cell(c, apps.get(n), icon, act), new LinearLayout.LayoutParams(cell, -2));
        }
        if (apps.isEmpty()) {
            TextView none = Ui.text(c, "No apps here. Tap the name to edit.", 0.04f, 0xFFBBBBBB);
            none.setGravity(Gravity.CENTER);
            col.addView(none);
        }
        ScrollView scroll = new ScrollView(c);
        scroll.setBackgroundColor(0xF0101114);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(col, new ScrollView.LayoutParams(-1, -2));
        return scroll;
    }

    private static View cell(Context x, Entry a, int icon, Actions act) {
        LinearLayout c = new LinearLayout(x);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.setPadding(4, icon / 12, 4, icon / 12);
        ImageView v = new ImageView(x);
        v.setImageBitmap(a.icon);
        // The launcher's icons are square with the round mask applied when drawn.
        v.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View i, Outline o) { o.setOval(0, 0, i.getWidth(), i.getHeight()); }
        });
        v.setClipToOutline(true);
        c.addView(v, new LinearLayout.LayoutParams(icon, icon));
        TextView t = Ui.text(x, a.label, 0.034f, 0xFFEEEEEE);
        t.setSingleLine();
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setGravity(Gravity.CENTER);
        c.addView(t);
        c.setContentDescription(a.label);
        c.setOnClickListener(y -> act.launch(a.path));
        c.setOnLongClickListener(y -> { act.edit(); return true; });
        return c;
    }
}
