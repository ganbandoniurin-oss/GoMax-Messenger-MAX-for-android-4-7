package ru.gomax;
import android.app.Activity;
import android.content.Context;
import android.hardware.Camera;
import android.media.*;
import android.content.res.AssetFileDescriptor;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;

/** Экран вызова. Связи с собеседником нет: только интерфейс, рингтон и своя камера. */
public class CallActivity extends Activity implements SurfaceHolder.Callback {
    private final Handler ui = new Handler();
    private MediaPlayer player; private ToneGenerator tone; private Camera camera;
    private PowerManager.WakeLock cpu, screen;
    private int[] c; private boolean lumia, video, incoming; private String name; private TextView status; private int seconds;

    public void onCreate(Bundle b) {
        super.onCreate(b);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            | WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD);
        if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true); }
        int t = getSharedPreferences("gomax", MODE_PRIVATE).getInt("theme2", 0);
        Theme.dark = getSharedPreferences("gomax", MODE_PRIVATE).getBoolean("dark", false);
        c = Theme.get(t); lumia = t == 1 || t == 2;
        name = getIntent().getStringExtra("name");
        video = getIntent().getBooleanExtra("video", false);
        incoming = getIntent().getBooleanExtra("incoming", false);
        int delay = getIntent().getIntExtra("delay", 0);
        cpu = ((PowerManager) getSystemService(Context.POWER_SERVICE)).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "gomax:cpu");
        cpu.acquire(120000);
        if (delay == 0) { start(); return; }
        TextView w = text("Заблокируйте телефон.\nПроверочный звонок через " + delay + " с", 20);
        w.setBackgroundColor(0xff000000); w.setGravity(Gravity.CENTER); setContentView(w);
        ui.postDelayed(new Runnable() { public void run() { start(); } }, delay * 1000);
    }

    private void start() {
        screen = ((PowerManager) getSystemService(Context.POWER_SERVICE)).newWakeLock(
            PowerManager.SCREEN_BRIGHT_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP, "gomax:screen");
        screen.acquire(60000);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (incoming) ring(); else { tone = new ToneGenerator(AudioManager.STREAM_VOICE_CALL, 70); tone.startTone(ToneGenerator.TONE_SUP_RINGTONE); }
        draw(incoming, incoming ? (video ? "Входящий видеозвонок" : "Входящий вызов") : (video ? "Видеовызов..." : "Вызов..."));
    }

    private TextView text(String s, int size) {
        TextView v = new TextView(this); v.setText(s); v.setTextSize(size); v.setTextColor(0xffffffff);
        v.setPadding(24, 8, 24, 8); v.setGravity(lumia ? Gravity.LEFT : Gravity.CENTER); return v;
    }

    private void draw(boolean ringing, String state) {
        FrameLayout f = new FrameLayout(this);
        f.setBackgroundDrawable(new MainActivity.Gloss(0, lumia ? 0xff000000 : 0xff4a5568, lumia ? 0xff000000 : 0xff2d3442,
            lumia ? 0xff000000 : 0xff252b37, lumia ? 0xff000000 : c[0]));
        if (video) { SurfaceView s = new SurfaceView(this); s.getHolder().addCallback(this);
            s.getHolder().setType(SurfaceHolder.SURFACE_TYPE_PUSH_BUFFERS); f.addView(s, -1, -1); }
        LinearLayout top = new LinearLayout(this); top.setOrientation(LinearLayout.VERTICAL);
        top.setBackgroundColor(lumia ? 0 : 0xaa000000); top.setPadding(0, 48, 0, 24);
        top.addView(text(name, lumia ? 44 : 32));
        status = text(state, 18); if (lumia) status.setTextColor(c[1]); top.addView(status);
        f.addView(top, new FrameLayout.LayoutParams(-1, -2, Gravity.TOP));
        LinearLayout bottom = new LinearLayout(this); bottom.setBackgroundColor(lumia ? 0 : 0xaa000000); bottom.setPadding(16, 24, 16, 32);
        button(bottom, ringing ? "Отклонить" : "Завершить", lumia ? 0xff333333 : 0xffd92b1f, new View.OnClickListener() {
            public void onClick(View v) { finish(); } });
        if (ringing) button(bottom, "Ответить", lumia ? c[1] : 0xff2fae2f, new View.OnClickListener() {
            public void onClick(View v) { stopSound(); draw(false, "Демо: связи нет"); ui.post(timer); } });
        f.addView(bottom, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        setContentView(f);
    }
    private final Runnable timer = new Runnable() { public void run() {
        status.setText(String.format("Демо без связи  %02d:%02d", seconds / 60, seconds % 60)); seconds++; ui.postDelayed(this, 1000);
    }};
    private void button(LinearLayout row, String s, int color, View.OnClickListener l) {
        Button b = new Button(this); b.setText(s); b.setTextColor(0xffffffff); b.setTextSize(20); b.setOnClickListener(l);
        b.setBackgroundDrawable(lumia ? new MainActivity.Gloss(0, color, color, color, color)
            : new MainActivity.Gloss(20, MainActivity.shade(color, .4f), MainActivity.shade(color, .15f), color, MainActivity.shade(color, -.15f)));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, (int) (getResources().getDisplayMetrics().density * (lumia ? 96 : 56)), 1);
        p.setMargins(8, 0, 8, 0); row.addView(b, p);
    }

    private void ring() {
        try {
            player = new MediaPlayer(); player.setAudioStreamType(AudioManager.STREAM_RING);
            File own = new File(getFilesDir(), "ringtone");
            if (own.exists()) { FileInputStream in = new FileInputStream(own); player.setDataSource(in.getFD()); in.close(); }
            else { AssetFileDescriptor a = getResources().openRawResourceFd(R.raw.ringtone);
                player.setDataSource(a.getFileDescriptor(), a.getStartOffset(), a.getLength()); a.close(); }
            player.setLooping(true); player.prepare(); player.start();
        } catch (Exception e) { Toast.makeText(this, "Не удалось включить рингтон", Toast.LENGTH_LONG).show(); }
    }
    private void stopSound() {
        if (player != null) { player.release(); player = null; }
        if (tone != null) { tone.release(); tone = null; }
    }
    public void surfaceCreated(SurfaceHolder h) {
        try {
            int id = 0;
            if (Build.VERSION.SDK_INT >= 9) {
                Camera.CameraInfo i = new Camera.CameraInfo();
                for (int k = 0; k < Camera.getNumberOfCameras(); k++) { Camera.getCameraInfo(k, i); if (i.facing == 1) id = k; }
                camera = Camera.open(id);
            } else camera = Camera.open();
            if (Build.VERSION.SDK_INT >= 8) camera.setDisplayOrientation(90);
            camera.setPreviewDisplay(h); camera.startPreview();
        } catch (Exception e) { Toast.makeText(this, "Камера недоступна", Toast.LENGTH_SHORT).show(); }
    }
    public void surfaceChanged(SurfaceHolder h, int f, int w, int he) {}
    public void surfaceDestroyed(SurfaceHolder h) { if (camera != null) { camera.stopPreview(); camera.release(); camera = null; } }
    protected void onDestroy() {
        ui.removeCallbacksAndMessages(null); stopSound();
        if (screen != null && screen.isHeld()) screen.release();
        if (cpu.isHeld()) cpu.release();
        super.onDestroy();
    }
}