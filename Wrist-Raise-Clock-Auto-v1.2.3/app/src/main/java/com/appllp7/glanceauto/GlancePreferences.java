package com.appllp7.glanceauto;

import android.content.Context;

/** Local brightness preference only. Media is intentionally not consulted. */
final class GlancePreferences {
    private static final String FILE="glance_optional_features";
    static boolean brightnessCap(Context c){return c.getSharedPreferences(FILE,0).getBoolean("brightness_cap",true);}
    static void setBrightnessCap(Context c,boolean on){c.getSharedPreferences(FILE,0).edit().putBoolean("brightness_cap",on).apply();}
}
