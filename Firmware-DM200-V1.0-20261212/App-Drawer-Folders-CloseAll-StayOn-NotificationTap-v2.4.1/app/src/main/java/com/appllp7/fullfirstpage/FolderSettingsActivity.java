package com.appllp7.fullfirstpage;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.inputmethod.EditorInfo;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Create, rename, fill and delete folders. */
public final class FolderSettingsActivity extends Activity {
    private ScrollView scroll;
    private LinearLayout col;
    private int w;
    private List<FolderStore.Folder> folders;
    private FolderStore.Folder editing;
    private EditText name;
    private boolean confirmDelete;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Set<String> hidden = new HashSet<>();

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        w = getResources().getDisplayMetrics().widthPixels;
        folders = FolderStore.read(this);
        int id = b != null ? b.getInt("id") : getIntent().getIntExtra("id", 0);
        editing = FolderStore.byId(folders, id);
        // Learn what Privacy Space hides before listing any apps.
        Apps.ask(this, new Intent(DrawerFolders.ACTION_HIDDEN), r -> {
            List<String> h = r == null ? null : r.getStringArrayList("hidden");
            if (h != null) hidden.addAll(h);
            if (!isDestroyed()) render();
        });
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        worker.shutdownNow();
    }

    @Override protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);
        b.putInt("id", editing == null ? 0 : editing.id);
    }

    private void render() {
        scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xFF000000);
        scroll.setVerticalScrollBarEnabled(false);
        col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(w / 8, w / 7, w / 8, w / 4);
        scroll.addView(col);
        setContentView(scroll);
        name = null;
        confirmDelete = false;
        if (editing == null) renderList(); else renderFolder();
    }

    private void renderList() {
        header("Folders");
        for (FolderStore.Folder f : folders) {
            button(f.name + "  (" + f.apps.size() + ")", 0xFF26282E, () -> { editing = f; render(); });
        }
        if (folders.size() < FolderStore.MAX) button("+ New folder", 0xFF1F5FD0, () -> {
            FolderStore.Folder f = new FolderStore.Folder();
            f.id = 1;
            while (FolderStore.byId(folders, f.id) != null) f.id++;
            f.name = "Folder " + f.id;
            folders.add(f);
            LinkedHashSet<Integer> placed = FolderStore.placed(this);
            if (placed.remove(f.id)) try { FolderStore.savePlaced(this, placed); } catch (SecurityException ignored) { }
            editing = f;
            render();
        });
        TextView t = Ui.text(this, "A folder appears in the app drawer once it has an app in it.", 0.036f, 0xFF9A9CA3);
        t.setGravity(Gravity.CENTER);
        col.addView(t);
    }

    private void renderFolder() {
        header("Edit folder");
        name = new EditText(this);
        name.setText(editing.name);
        name.setTextColor(0xFFFFFFFF);
        name.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, w * 0.05f);
        name.setSingleLine();
        name.setSelectAllOnFocus(true);
        name.setGravity(Gravity.CENTER);
        name.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        name.setImeOptions(EditorInfo.IME_ACTION_DONE);
        col.addView(name);
        button("Done", 0xFF1F5FD0, this::back);

        LinearLayout rows = new LinearLayout(this);
        rows.setOrientation(LinearLayout.VERTICAL);
        TextView wait = Ui.text(this, "Loading apps...", 0.04f, 0xFF9A9CA3);
        wait.setGravity(Gravity.CENTER);
        rows.addView(wait);
        col.addView(rows);
        FolderStore.Folder current = editing;
        worker.execute(() -> {
            List<Apps.Item> all = new ArrayList<>(Apps.all(this));
            runOnUiThread(() -> { if (editing == current && rows.isAttachedToWindow()) fill(rows, all); });
        });
        deleteButton();
    }

    private void fill(LinearLayout rows, List<Apps.Item> all) {
        rows.removeAllViews();
        all.removeIf(a -> hidden.contains(a.path));
        // Apps already in the folder first, so they are easy to find and remove.
        List<Apps.Item> order = new ArrayList<>();
        for (Apps.Item a : all) if (editing.apps.contains(a.path)) order.add(a);
        for (Apps.Item a : all) if (!editing.apps.contains(a.path)) order.add(a);
        int size = Math.round(w * 0.1f);
        for (Apps.Item a : order) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, w / 60, 0, w / 60);
            ImageView icon = new ImageView(this);
            worker.execute(() -> {
                android.graphics.Bitmap b = Apps.icon(this, a, size);
                runOnUiThread(() -> icon.setImageBitmap(b));
            });
            row.addView(icon, new LinearLayout.LayoutParams(size, size));
            LinearLayout words = new LinearLayout(this);
            words.setOrientation(LinearLayout.VERTICAL);
            words.setPadding(w / 40, 0, 0, 0);
            words.addView(Ui.text(this, a.label, 0.042f, 0xFFFFFFFF));
            String other = null;
            for (FolderStore.Folder f : folders) if (f != editing && f.apps.contains(a.path)) other = f.name;
            if (other != null) words.addView(Ui.text(this, "In " + other, 0.032f, 0xFF9A9CA3));
            row.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
            CheckBox box = new CheckBox(this);
            box.setClickable(false);
            box.setChecked(editing.apps.contains(a.path));
            row.addView(box);
            row.setOnClickListener(v -> {
                boolean on = !box.isChecked();
                box.setChecked(on);
                for (FolderStore.Folder f : folders) f.apps.remove(a.path); // one folder per app
                if (on) editing.apps.add(a.path);
            });
            rows.addView(row);
        }
    }

    private void deleteButton() {
        TextView[] del = new TextView[1];
        del[0] = button("Delete folder", 0xFF5A2226, () -> {
            if (!confirmDelete) { confirmDelete = true; del[0].setText("Tap again to delete"); return; }
            folders.remove(editing);
            name = null;
            editing = null;
            save();
            render();
        });
        TextView t = Ui.text(this, "Deleting a folder puts its apps back in the drawer.", 0.034f, 0xFF9A9CA3);
        t.setGravity(Gravity.CENTER);
        col.addView(t);
    }

    private void header(String s) {
        TextView t = Ui.text(this, s, 0.055f, 0xFFFFFFFF);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, 0, 0, w / 40);
        col.addView(t);
    }

    private TextView button(String s, int color, Runnable r) {
        TextView t = Ui.text(this, s, 0.045f, 0xFFFFFFFF);
        t.setGravity(Gravity.CENTER);
        t.setPadding(w / 30, w / 30, w / 30, w / 30);
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(w / 14f);
        t.setBackground(g);
        t.setOnClickListener(v -> r.run());
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, w / 60, 0, w / 60);
        col.addView(t, p);
        return t;
    }

    private void back() {
        if (editing == null) { finish(); return; }
        save();
        editing = null;
        render();
    }

    @Override public void onBackPressed() { back(); }

    @Override protected void onPause() {
        super.onPause();
        save();
    }

    private void save() {
        if (editing != null && name != null) {
            String n = name.getText().toString().trim();
            if (!n.isEmpty()) editing.name = n;
        }
        try {
            // Icons first: the launcher only hides apps whose folder icon exists.
            for (int id = 1; id <= FolderStore.MAX; id++) {
                FolderStore.Folder f = FolderStore.byId(folders, id);
                ComponentName cn = new ComponentName(this, FolderStore.ALIAS + id);
                int want = f != null && !f.apps.isEmpty() ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                                                         : PackageManager.COMPONENT_ENABLED_STATE_DISABLED;
                int now = getPackageManager().getComponentEnabledSetting(cn);
                if (now == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT) now = PackageManager.COMPONENT_ENABLED_STATE_DISABLED;
                if (now != want) getPackageManager().setComponentEnabledSetting(cn, want, PackageManager.DONT_KILL_APP);
            }
            FolderStore.write(this, folders);
        } catch (SecurityException e) {
            Ui.toast(this, "Can't save: the WRITE_SECURE_SETTINGS permission is missing");
        } catch (Exception e) {
            Ui.toast(this, "Couldn't save folders");
        }
    }

    @Override public boolean dispatchGenericMotionEvent(MotionEvent e) {
        return Ui.crown(scroll, e) || super.dispatchGenericMotionEvent(e);
    }
}
