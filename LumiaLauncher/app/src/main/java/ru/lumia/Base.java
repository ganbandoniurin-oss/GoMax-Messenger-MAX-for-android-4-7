package ru.lumia;
import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.*;
import android.view.*;
import android.view.animation.*;
import android.widget.*;

class Base extends Activity {
    SharedPreferences prefs; int accent, bg, fg;
    public void onCreate(Bundle b) {
        super.onCreate(b); requestWindowFeature(Window.FEATURE_NO_TITLE);
        prefs = getSharedPreferences("lumia", MODE_PRIVATE);
    }
    void colors() {
        accent = prefs.getInt("accent", 0xff1ba1e2);
        boolean light = prefs.getBoolean("light", false);
        bg = light ? 0xffffffff : 0xff000000; fg = light ? 0xff000000 : 0xffffffff;
    }
    int px(int d) { return (int) (d * getResources().getDisplayMetrics().density + .5f); }
    LinearLayout column() {
        LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); l.setBackgroundColor(bg);
        l.setPadding(px(12), px(12), px(12), px(12)); return l;
    }
    TextView text(String s, int size, int color) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if (size > 30) t.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        return t;
    }
    TextView tile(String s, View.OnClickListener l) {
        TextView t = text(s, 15, 0xffffffff); t.setBackgroundColor(accent); t.setGravity(Gravity.BOTTOM);
        t.setPadding(px(8), px(8), px(8), px(8)); t.setOnClickListener(l); return t;
    }
    void turn(View v) {
        ScaleAnimation a = new ScaleAnimation(0, 1, 1, 1, Animation.RELATIVE_TO_SELF, 0, Animation.RELATIVE_TO_SELF, .5f);
        a.setDuration(300); a.setInterpolator(new DecelerateInterpolator()); v.startAnimation(a);
    }
}
