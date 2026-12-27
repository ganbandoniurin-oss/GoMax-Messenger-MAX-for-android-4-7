package ru.lumia;
import android.os.*;
import android.text.*;
import android.view.*;
import android.view.animation.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.Date;

/** Экран блокировки: проведите вверх, затем PIN. Это оформление, а не защита телефона. */
public class LockActivity extends Base {
    private float startY;
    public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED | WindowManager.LayoutParams.FLAG_FULLSCREEN);
    }
    protected void onResume() {
        super.onResume(); colors();
        final LinearLayout c = column(); c.setBackgroundColor(accent); c.setGravity(Gravity.BOTTOM);
        c.addView(text(new SimpleDateFormat("HH:mm").format(new Date()), 80, 0xffffffff));
        c.addView(text(new SimpleDateFormat("EEEE\nd MMMM").format(new Date()), 26, 0xffffffff));
        c.setPadding(px(24), px(24), px(24), px(64));
        c.setOnTouchListener(new View.OnTouchListener() { public boolean onTouch(View v, MotionEvent e) {
            if (e.getAction() == MotionEvent.ACTION_DOWN) startY = e.getRawY();
            if (e.getAction() == MotionEvent.ACTION_UP && startY - e.getRawY() > px(100)) askPin();
            return true;
        }});
        setContentView(c);
    }
    private void askPin() {
        final String pin = prefs.getString("pin", "");
        if (pin.length() == 0) { unlock(); return; }
        LinearLayout c = column(); c.addView(text("введите PIN", 34, fg));
        EditText e = new EditText(this); e.setInputType(18); c.addView(e, -1, -2);
        e.addTextChangedListener(new TextWatcher() {
            public void afterTextChanged(Editable s) { if (s.toString().equals(pin)) unlock(); }
            public void beforeTextChanged(CharSequence s, int a, int b, int d) {}
            public void onTextChanged(CharSequence s, int a, int b, int d) {}
        });
        setContentView(c); turn(c); e.requestFocus();
    }
    private void unlock() { App.locked = false; finish(); }
    public void onBackPressed() {}
}
