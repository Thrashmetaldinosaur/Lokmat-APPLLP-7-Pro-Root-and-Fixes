package com.appllp7.fullfirstpage;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;
import android.view.MotionEvent;
import android.widget.ScrollView;
import java.util.ArrayList;
import java.util.List;

/** An open folder as its own app: the fallback when the launcher can't show it (see FolderWindow). */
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

        List<FolderPopup.Entry> apps = new ArrayList<>();
        int icon = FolderPopup.iconSize(this, f.apps.size());
        for (String p : f.apps) {
            Apps.Item a = Apps.one(this, p);
            if (a != null) apps.add(new FolderPopup.Entry(p, a.label, Apps.icon(this, a, icon)));
        }
        scroll = FolderPopup.build(this, f.name, apps, new FolderPopup.Actions() {
            @Override public void launch(String path) { FolderActivity.this.launch(path); }
            @Override public void edit() { FolderActivity.this.edit(); }
            @Override public void close() { finish(); }
        });
        setContentView(scroll);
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
