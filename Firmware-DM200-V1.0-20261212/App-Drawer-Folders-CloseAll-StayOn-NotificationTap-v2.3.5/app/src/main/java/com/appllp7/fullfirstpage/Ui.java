package com.appllp7.fullfirstpage;

import android.content.Context;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

final class Ui {
    private Ui() {}

    /** Text sized as a share of the screen width, so it fits the round display at any density. */
    static TextView text(Context c, String s, float share, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextColor(color);
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, share * c.getResources().getDisplayMetrics().widthPixels);
        return t;
    }

    static boolean crown(View scroll, MotionEvent e) {
        if (scroll == null || e.getAction() != MotionEvent.ACTION_SCROLL) return false;
        float v = e.getAxisValue(MotionEvent.AXIS_VSCROLL);
        if (v == 0) v = e.getAxisValue(MotionEvent.AXIS_SCROLL);
        if (v == 0) return false;
        scroll.scrollBy(0, Math.round(-v * 60));
        return true;
    }

    static void toast(Context c, String s) { Toast.makeText(c, s, Toast.LENGTH_LONG).show(); }
}
