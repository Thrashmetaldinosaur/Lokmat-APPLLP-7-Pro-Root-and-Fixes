package com.appllp7.fullfirstpage;

import android.content.Context;
import android.provider.Settings;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/** Folder definitions, shared by the app UI and the launcher hook through Settings.Global. */
final class FolderStore {
    static final String KEY = "appllp7_folders_v1";
    /** Written by the launcher hook: folder ids that already have a place in the drawer order. */
    static final String PLACED = "appllp7_folders_placed_v1";
    static final String PKG = "com.appllp7.fullfirstpage";
    static final String ALIAS = PKG + ".Folder";
    static final int MAX = 8;

    static final class Folder {
        int id;
        String name;
        /** "package/full.class.Name", the same form the launcher uses. */
        final LinkedHashSet<String> apps = new LinkedHashSet<>();
        String path() { return PKG + "/" + ALIAS + id; }
    }

    private FolderStore() {}

    static List<Folder> read(Context c) {
        List<Folder> out = new ArrayList<>();
        try {
            String raw = Settings.Global.getString(c.getContentResolver(), KEY);
            if (raw == null || raw.isEmpty()) return out;
            JSONArray a = new JSONArray(raw);
            for (int i = 0; i < a.length() && out.size() < MAX; i++) {
                JSONObject o = a.getJSONObject(i);
                Folder f = new Folder();
                f.id = o.getInt("id");
                if (f.id < 1 || f.id > MAX || byId(out, f.id) != null) continue;
                f.name = o.optString("name", "Folder");
                JSONArray p = o.getJSONArray("apps");
                for (int k = 0; k < p.length(); k++) f.apps.add(p.getString(k));
                out.add(f);
            }
        } catch (Exception broken) {
            out.clear(); // unreadable settings: show every app normally
        }
        return out;
    }

    static void write(Context c, List<Folder> folders) throws Exception {
        JSONArray a = new JSONArray();
        for (Folder f : folders) {
            JSONArray p = new JSONArray();
            for (String s : f.apps) p.put(s);
            a.put(new JSONObject().put("id", f.id).put("name", f.name).put("apps", p));
        }
        Settings.Global.putString(c.getContentResolver(), KEY, a.toString());
    }

    static Folder byId(List<Folder> l, int id) {
        for (Folder f : l) if (f.id == id) return f;
        return null;
    }

    static LinkedHashSet<Integer> placed(Context c) {
        LinkedHashSet<Integer> s = new LinkedHashSet<>();
        String raw = Settings.Global.getString(c.getContentResolver(), PLACED);
        if (raw != null) for (String p : raw.split(",")) {
            try { s.add(Integer.parseInt(p)); } catch (NumberFormatException ignored) { }
        }
        return s;
    }

    static void savePlaced(Context c, LinkedHashSet<Integer> s) {
        StringBuilder b = new StringBuilder();
        for (Integer i : s) { if (b.length() > 0) b.append(','); b.append(i); }
        Settings.Global.putString(c.getContentResolver(), PLACED, b.toString());
    }
}
