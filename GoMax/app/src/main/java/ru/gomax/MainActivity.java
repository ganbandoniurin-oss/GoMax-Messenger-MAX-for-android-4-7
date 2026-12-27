package ru.gomax;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.text.SpannableString;
import android.text.style.*;
import android.os.*;
import android.view.*;
import android.view.animation.*;
import android.view.animation.Interpolator;
import android.widget.*;
import java.io.*;
import java.security.*;
import java.security.cert.*;
import java.util.*;
import javax.net.ssl.*;
import org.bouncycastle.jsse.provider.BouncyCastleJsseProvider;

public class MainActivity extends Activity {
    interface Job { void run() throws Exception; }
    private Max max; private Handler work; private final Handler ui = new Handler();
    private SharedPreferences prefs; private LinearLayout root; private ArrayAdapter<String> list;
    private long myId, openChat; private boolean inChat;
    private final List<Map> chats = new ArrayList<Map>();
    private final Map<Long,String> names = new HashMap<Long,String>();

    public void onCreate(Bundle b) {
        super.onCreate(b);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        prefs = getSharedPreferences("gomax", MODE_PRIVATE);
        Theme.dark = prefs.getBoolean("dark", false);
        if (!prefs.contains("device")) prefs.edit().putString("device", UUID.randomUUID().toString()).commit();
        HandlerThread t = new HandlerThread("net"); t.start(); work = new Handler(t.getLooper());
        screen("GoMax"); label("Подключение...");
        run(new Job() { public void run() throws Exception {
            max = new Max(factory());
            if (prefs.contains("token")) login(); else ui.post(new Runnable() { public void run() { phoneScreen(); } });
        }});
    }

    /** BouncyCastle даёт TLS 1.2 на Android 2.x-4.x; сертификаты Минцифры взяты из APK MAX. */
    private SSLSocketFactory factory() throws Exception {
        KeyStore ks = KeyStore.getInstance(KeyStore.getDefaultType()); ks.load(null, null);
        TrustManagerFactory sys = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        sys.init((KeyStore) null);
        int n = 0;
        for (X509Certificate c : ((X509TrustManager) sys.getTrustManagers()[0]).getAcceptedIssuers()) ks.setCertificateEntry("s" + n++, c);
        for (int id : new int[]{R.raw.ministry_of_digital_root, R.raw.ministry_of_digital_sub, R.raw.ministry_of_digital_sub_2024, R.raw.rootca_russia_2022}) {
            InputStream in = getResources().openRawResource(id);
            ks.setCertificateEntry("r" + n++, CertificateFactory.getInstance("X.509").generateCertificate(in)); in.close();
        }
        Provider p = new BouncyCastleJsseProvider();
        TrustManagerFactory tm = TrustManagerFactory.getInstance("PKIX", p); tm.init(ks);
        SSLContext ctx = SSLContext.getInstance("TLS", p); ctx.init(null, tm.getTrustManagers(), new SecureRandom());
        return ctx.getSocketFactory();
    }

    private void run(final Job j) {
        work.post(new Runnable() { public void run() {
            try { j.run(); } catch (final Exception e) {
                ui.post(new Runnable() { public void run() { if (inChat || isFinishing()) Toast.makeText(MainActivity.this, "Ошибка: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    else new AlertDialog.Builder(MainActivity.this).setTitle("Ошибка").setMessage(String.valueOf(e.getMessage())).setPositiveButton("OK", null).show(); } });
            }
        }});
    }
    private void connect() throws IOException { max.connect(prefs.getString("device", "")); }

    private void login() throws IOException {
        connect();
        Map r = max.request(19, Max.map("interactive", true, "token", prefs.getString("token", ""),
            "chatsSync", 0, "contactsSync", 0, "presenceSync", 0, "draftsSync", 0, "chatsCount", 40));
        Map profile = (Map) r.get("profile");
        myId = num(((Map) profile.get("contact")).get("id"));
        chats.clear(); if (r.get("chats") != null) chats.addAll((List<Map>) r.get("chats"));
        List<Long> ids = new ArrayList<Long>();
        for (Map c : chats) if (c.get("participants") instanceof Map)
            for (Object k : ((Map) c.get("participants")).keySet()) ids.add(Long.parseLong((String) k));
        if (!ids.isEmpty()) for (Map u : (List<Map>) max.request(32, Max.map("contactIds", ids)).get("contacts")) {
            List<Map> nm = (List<Map>) u.get("names");
            if (nm != null && !nm.isEmpty()) names.put(num(u.get("id")), String.valueOf(nm.get(0).get("name")));
        }
        ui.post(new Runnable() { public void run() { chatsScreen(); } });
    }
    static long num(Object o) { return o instanceof Number ? ((Number) o).longValue() : 0; }

    private String title(Map c) {
        if (c.get("title") != null) return (String) c.get("title");
        if (c.get("participants") instanceof Map) for (Object k : ((Map) c.get("participants")).keySet()) {
            long id = Long.parseLong((String) k);
            if (id != myId && names.containsKey(id)) return names.get(id);
        }
        return num(c.get("id")) == 0 ? "Избранное" : "Чат " + c.get("id");
    }

    // ---------- интерфейс в стиле iOS 6 ----------
    private int th() { int i = prefs.getInt("theme2", 0); return i >= 0 && i < Theme.COUNT ? i : 0; }
    private static final int BAR=0, BTN=1, BG=2, LIST=3, CHAT=4, TEXT=5, SUB=6, MINE=7, MINETEXT=8, THEIRS=9, RADIUS=10, GLOSS=11;
    private int col(int k) { return Theme.get(th())[k]; }
    static int shade(int c, float f) {
        int to = f > 0 ? 255 : 0; f = Math.abs(f);
        int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
        return Color.rgb((int) (r + (to - r) * f), (int) (g + (to - g) * f), (int) (b + (to - b) * f));
    }
    private Gloss skin(int c, int radius) {
        return col(GLOSS) == 1 ? new Gloss(px(radius), shade(c, .35f), shade(c, .12f), c, shade(c, -.1f)) : new Gloss(px(radius), c, c, c, c);
    }
    private void pickTheme(final Runnable redraw) {
        GridView g = new GridView(this); g.setNumColumns(3);
        g.setAdapter(new BaseAdapter() {
            public int getCount() { return Theme.COUNT; }
            public Object getItem(int i) { return Theme.name(i); }
            public long getItemId(int i) { return i; }
            public View getView(int i, View v, ViewGroup p) {
                int[] c = Theme.get(i);
                TextView t = new TextView(MainActivity.this); t.setText(Theme.name(i)); t.setGravity(Gravity.CENTER);
                t.setTextColor(i < 3 ? 0xffffffff : c[5]); t.setBackgroundColor(i < 3 ? c[1] : c[2]);
                if (i >= 3) t.setShadowLayer(px(2), 0, px(2), c[0]);
                t.setMinHeight(px(56)); return t;
            }
        });
        final AlertDialog d = new AlertDialog.Builder(this).setTitle("Оформление").setView(g)
            .setNeutralButton(Theme.dark ? "Светлая тема" : "Тёмная тема", new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface x, int w) {
                    Theme.dark = !Theme.dark; prefs.edit().putBoolean("dark", Theme.dark).commit(); lastKey = null; redraw.run();
                }
            }).create();
        g.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            public void onItemClick(AdapterView<?> a, View v, int i, long id) { prefs.edit().putInt("theme2", i).commit(); d.dismiss(); redraw.run(); }
        });
        d.show();
    }

    // ---------- звонки и рингтон ----------
    private void call(String name, boolean video, boolean incoming, int delay) {
        if (video && Build.VERSION.SDK_INT >= 23 && checkSelfPermission("android.permission.CAMERA") != 0) {
            requestPermissions(new String[]{"android.permission.CAMERA"}, 1);
            Toast.makeText(this, "Разрешите камеру и нажмите ещё раз", Toast.LENGTH_LONG).show(); return;
        }
        startActivity(new Intent(this, CallActivity.class).putExtra("name", name).putExtra("video", video)
            .putExtra("incoming", incoming).putExtra("delay", delay));
    }
    private void callMenu(final String name) {
        String[] items = {"Аудиозвонок (демо)", "Видеозвонок (демо)", "Проверить входящий через 10 с",
            "Проверить входящий видео через 10 с", "Выбрать свой рингтон", "Рингтон по умолчанию"};
        new AlertDialog.Builder(this).setTitle(name).setItems(items, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int i) {
                if (i < 2) call(name, i == 1, false, 0);
                else if (i < 4) call(name, i == 3, true, 10);
                else if (i == 4) startActivityForResult(Intent.createChooser(new Intent(Intent.ACTION_GET_CONTENT).setType("audio/*"), "Рингтон"), 2);
                else { new File(getFilesDir(), "ringtone").delete(); Toast.makeText(MainActivity.this, "Стандартный рингтон", Toast.LENGTH_SHORT).show(); }
            }
        }).show();
    }
    protected void onActivityResult(int code, int result, Intent data) {
        if (code != 2 || result != RESULT_OK || data == null || data.getData() == null) return;
        try {
            InputStream in = getContentResolver().openInputStream(data.getData());
            OutputStream out = openFileOutput("ringtone", MODE_PRIVATE);
            byte[] b = new byte[8192]; int n; while ((n = in.read(b)) > 0) out.write(b, 0, n);
            in.close(); out.close(); Toast.makeText(this, "Рингтон сохранён", Toast.LENGTH_SHORT).show();
        } catch (Exception e) { Toast.makeText(this, "Не удалось открыть файл", Toast.LENGTH_LONG).show(); }
    }
    private int px(int d) { return (int) (d * getResources().getDisplayMetrics().density + 0.5f); }
    /** Глянец: светлая верхняя половина и резкий переход посередине. */
    static class Gloss extends Drawable {
        private final int[] c; private final float r; private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Gloss(float radius, int... colors) { r = radius; c = colors; }
        public void draw(Canvas cv) {
            RectF b = new RectF(getBounds());
            p.setShader(new LinearGradient(0, b.top, 0, b.bottom, c, new float[]{0, .5f, .5f, 1}, Shader.TileMode.CLAMP));
            cv.drawRoundRect(b, r, r, p);
        }
        public void setAlpha(int a) {} public void setColorFilter(ColorFilter f) {}
        public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
    private Gloss blue() { return skin(col(BTN), Math.min(col(RADIUS), 8)); }
    private GradientDrawable round(int color, int radius) {
        GradientDrawable g = new GradientDrawable(); g.setColor(color); g.setCornerRadius(px(Math.min(col(RADIUS), radius))); g.setStroke(1, 0xffa0a4ab); return g;
    }
    private RelativeLayout bar;
    private FrameLayout host; private boolean back; private String lastKey;

    // ---------- анимации: у каждой темы свой переход ----------
    private static Animation slide(float x1, float x2, float y1, float y2) {
        int r = Animation.RELATIVE_TO_PARENT;
        return new TranslateAnimation(r, x1, r, x2, r, y1, r, y2);
    }
    private static Animation zoom(float x, float y, float px, float py) {
        AnimationSet a = new AnimationSet(false); int r = Animation.RELATIVE_TO_SELF;
        a.addAnimation(new ScaleAnimation(x, 1, y, 1, r, px, r, py));
        a.addAnimation(new AlphaAnimation(0, 1)); return a;
    }
    private void show(final View next, String name) {
        if (host == null) { host = new FrameLayout(this); host.setBackgroundColor(0xff000000); setContentView(host); }
        final View old = host.getChildCount() > 0 ? host.getChildAt(host.getChildCount() - 1) : null;
        String key = th() + name; boolean same = key.equals(lastKey); lastKey = key;
        float d = back ? -1 : 1; back = false;
        host.addView(next, -1, -1);
        if (same) { if (old != null) host.removeView(old); return; }
        Animation in, out = null; Interpolator curve = new DecelerateInterpolator();
        int time = 320;
        if (th() == 1 || th() == 2) in = zoom(.1f, 1, 0, .5f); // Lumia: «поворот» плиток
        else if (old == null) { in = zoom(.2f, .2f, .5f, .5f); time = 400; }
        else { in = slide(d, 0, 0, 0); out = slide(0, -d, 0, 0); curve = new AccelerateDecelerateInterpolator(); }
        in.setDuration(time); in.setInterpolator(curve); next.startAnimation(in);
        if (old == null) return;
        if (out != null) { out.setDuration(time); out.setInterpolator(curve); out.setFillAfter(true); old.startAnimation(out); }
        ui.postDelayed(new Runnable() { public void run() { old.clearAnimation(); host.removeView(old); } }, time);
    }
    private void screen(String name) {
        inChat = false;
        root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        if (th() == 0 && !Theme.dark) {
            Bitmap bm = Bitmap.createBitmap(px(6), 1, Bitmap.Config.ARGB_8888);
            for (int x = 0; x < bm.getWidth(); x++) bm.setPixel(x, 0, x < px(4) ? 0xffc5ccd4 : 0xffcbd2d8);
            BitmapDrawable stripes = new BitmapDrawable(getResources(), bm);
            stripes.setTileModeXY(Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
            root.setBackgroundDrawable(stripes);
        } else root.setBackgroundColor(col(BG));
        bar = new RelativeLayout(this);
        bar.setBackgroundDrawable(skin(col(BAR), 0));
        TextView t = new TextView(this); t.setText(name); t.setTextColor(0xffffffff); t.setTextSize(19);
        t.setTypeface(Typeface.DEFAULT_BOLD); t.setShadowLayer(1, 0, -1, 0x99000000);
        t.setSingleLine(); t.setGravity(Gravity.CENTER); t.setPadding(px(80), 0, px(80), 0);
        bar.addView(t, -1, px(44));
        root.addView(bar, -1, px(44));
        show(root, name);
    }
    private Button small(String s, Drawable bg, View.OnClickListener l) {
        Button b = new Button(this); b.setText(s); b.setTextColor(0xffffffff); b.setTextSize(13);
        b.setTypeface(Typeface.DEFAULT_BOLD); b.setShadowLayer(1, 0, -1, 0x99000000);
        b.setBackgroundDrawable(bg); b.setPadding(px(10), 0, px(10), 0); b.setOnClickListener(l); return b;
    }
    private void barButton(String s, boolean right, View.OnClickListener l) {
        RelativeLayout.LayoutParams p = new RelativeLayout.LayoutParams(-2, px(30));
        p.addRule(right ? RelativeLayout.ALIGN_PARENT_RIGHT : RelativeLayout.ALIGN_PARENT_LEFT);
        p.setMargins(px(6), px(7), px(6), 0); bar.addView(small(s, blue(), l), p);
    }
    private void margins(View v) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, px(44));
        p.setMargins(px(10), px(10), px(10), 0); root.addView(v, p);
    }
    private void label(String s) {
        TextView v = new TextView(this); v.setText(s); v.setTextColor(col(TEXT));
        v.setGravity(Gravity.CENTER); v.setPadding(px(10), px(14), px(10), 0); root.addView(v);
    }
    private EditText input(String hint, int type) {
        EditText e = new EditText(this); e.setHint(hint); e.setInputType(type); e.setTextColor(col(TEXT)); e.setHintTextColor(col(SUB));
        e.setBackgroundDrawable(round(col(LIST), 10)); e.setPadding(px(10), px(6), px(10), px(6)); return e;
    }
    private EditText field(String hint, int type) { EditText e = input(hint, type); margins(e); return e; }
    private void button(String s, View.OnClickListener l) { margins(small(s, blue(), l)); }
    private ListView listView() {
        final boolean chat = inChat;
        list = new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1) {
            public View getView(int i, View v, ViewGroup parent) {
                String s = getItem(i);
                TextView t = new TextView(MainActivity.this); t.setTextColor(col(TEXT)); t.setTextSize(16);
                if (!chat) {
                    int n = s.indexOf('\n'); if (n < 0) n = s.length();
                    SpannableString x = new SpannableString(s);
                    x.setSpan(new StyleSpan(Typeface.BOLD), 0, n, 0);
                    x.setSpan(new ForegroundColorSpan(col(SUB)), n, s.length(), 0);
                    x.setSpan(new RelativeSizeSpan(0.85f), n, s.length(), 0);
                    t.setText(x); t.setMaxLines(3); t.setMinHeight(px(56)); t.setPadding(px(12), px(8), px(12), px(8));
                    return t;
                }
                boolean mine = s.startsWith("Я: ");
                t.setText(mine ? s.substring(3) : s);
                t.setBackgroundDrawable(skin(col(mine ? MINE : THEIRS), col(RADIUS)));
                if (mine) t.setTextColor(col(MINETEXT));
                t.setPadding(px(13), px(7), px(13), px(7));
                t.setMaxWidth(getResources().getDisplayMetrics().widthPixels * 4 / 5);
                LinearLayout row = new LinearLayout(MainActivity.this);
                row.setGravity(mine ? Gravity.RIGHT : Gravity.LEFT); row.setPadding(px(8), px(4), px(8), px(4));
                row.addView(t, -2, -2); return row;
            }
        };
        ListView l = new ListView(this); l.setAdapter(list); l.setCacheColorHint(0);
        l.setBackgroundColor(col(chat ? CHAT : LIST));
        l.setDivider(new ColorDrawable(chat ? 0 : col(SUB) & 0x55ffffff)); l.setDividerHeight(chat ? 0 : 1);
        root.addView(l, new LinearLayout.LayoutParams(-1, 0, 1)); return l;
    }

    private void phoneScreen() {
        screen("GoMax - вход"); label("Неофициальный клиент. Номер телефона:");
        final EditText phone = field("+79001234567", 3);
        button("Звонки и рингтон", new View.OnClickListener() { public void onClick(View v) { callMenu("Тестовый абонент"); } });
        button("Оформление", new View.OnClickListener() { public void onClick(View v) {
            pickTheme(new Runnable() { public void run() { phoneScreen(); } });
        }});
        button("Получить код", new View.OnClickListener() { public void onClick(View v) {
            final String p = phone.getText().toString().trim();
            run(new Job() { public void run() throws Exception {
                if (!max.connected()) connect();
                final String t = (String) max.request(17, Max.map("phone", p, "type", "START_AUTH", "language", "ru")).get("token");
                ui.post(new Runnable() { public void run() { codeScreen(p, t); } });
            }});
        }});
    }
    private void codeScreen(final String number, final String temp) {
        screen("Код входа");
        label("6 цифр из SMS. Если вместо SMS звонят - последние 6 цифр номера звонящего.");
        final EditText code = field("Код", 2);
        button("Войти", new View.OnClickListener() { public void onClick(View v) {
            final String c = code.getText().toString().trim();
            if (c.length() != 6) { Toast.makeText(MainActivity.this, "Нужно ровно 6 цифр", Toast.LENGTH_LONG).show(); return; }
            run(new Job() { public void run() throws Exception {
                Map r = max.request(18, Max.map("token", temp, "verifyCode", c, "authTokenType", "CHECK_CODE"));
                Map a = (Map) r.get("tokenAttrs");
                if (a != null && a.get("REGISTER") != null) {
                    final String reg = (String) ((Map) a.get("REGISTER")).get("token");
                    ui.post(new Runnable() { public void run() { registerScreen(reg); } }); return;
                }
                if (a == null || a.get("LOGIN") == null) throw new IOException("Нужен облачный пароль - пока не поддерживается");
                prefs.edit().putString("token", (String) ((Map) a.get("LOGIN")).get("token")).commit();
                login();
            }});
        }});
        button("Получить новый код", new View.OnClickListener() { public void onClick(View v) {
            run(new Job() { public void run() throws Exception {
                if (!max.connected()) connect();
                final String t = (String) max.request(17, Max.map("phone", number, "type", "RESEND", "language", "ru")).get("token");
                ui.post(new Runnable() { public void run() {
                    codeScreen(number, t); Toast.makeText(MainActivity.this, "Новый код запрошен", Toast.LENGTH_LONG).show();
                } });
            }});
        }});
        button("Изменить номер", new View.OnClickListener() { public void onClick(View v) { back = true; phoneScreen(); } });
    }
    private void registerScreen(final String reg) {
        screen("Регистрация");
        final EditText first = field("Имя", 1), last = field("Фамилия (необязательно)", 1);
        button("Создать аккаунт", new View.OnClickListener() { public void onClick(View v) {
            final String f = first.getText().toString().trim(), l = last.getText().toString().trim();
            if (f.length() == 0) return;
            run(new Job() { public void run() throws Exception {
                Map r = max.request(23, Max.map("firstName", f, "lastName", l, "token", reg, "tokenType", "REGISTER"));
                if (r.get("token") == null) throw new IOException("Сервер не выдал токен");
                prefs.edit().putString("token", (String) r.get("token")).commit();
                login();
            }});
        }});
    }
    private void chatsScreen() {
        screen("Сообщения");
        listView().setOnItemClickListener(new AdapterView.OnItemClickListener() {
            public void onItemClick(AdapterView<?> a, View v, int i, long id) { chatScreen(chats.get(i)); }
        });
        for (Map c : chats) {
            Map m = (Map) c.get("lastMessage");
            list.add(title(c) + (m == null || m.get("text") == null ? "" : "\n  " + m.get("text")));
        }
        button("Оформление", new View.OnClickListener() { public void onClick(View v) {
            pickTheme(new Runnable() { public void run() { chatsScreen(); } });
        }});
        barButton("Обновить", true, new View.OnClickListener() { public void onClick(View v) {
            run(new Job() { public void run() throws Exception { login(); } });
        }});
        barButton("Выйти", false, new View.OnClickListener() { public void onClick(View v) {
            prefs.edit().remove("token").commit(); max.close(); back = true; phoneScreen();
        }});
    }
    private void chatScreen(final Map chat) {
        openChat = num(chat.get("id"));
        screen(title(chat)); inChat = true;
        barButton("Звонок", true, new View.OnClickListener() { public void onClick(View v) { callMenu(title(chat)); } });
        barButton("Назад", false, new View.OnClickListener() { public void onClick(View v) { onBackPressed(); } });
        listView().setTranscriptMode(ListView.TRANSCRIPT_MODE_NORMAL);
        final EditText text = input("Сообщение", 1);
        LinearLayout row = new LinearLayout(this); row.setPadding(px(6), px(6), px(6), px(6));
        row.setBackgroundDrawable(skin(col(BG), 0));
        row.addView(text, new LinearLayout.LayoutParams(0, px(40), 1));
        Button send = small("Отправить", blue(), new View.OnClickListener() { public void onClick(View v) {
            final String s = text.getText().toString().trim();
            if (s.length() == 0) return;
            text.setText("");
            final long chatId = openChat;
            run(new Job() { public void run() throws Exception {
                if (!max.connected()) login0();
                max.request(64, Max.map("chatId", chatId, "notify", true, "message", Max.map("text", s,
                    "cid", System.currentTimeMillis(), "elements", new ArrayList(), "attaches", new ArrayList())));
            }});
        }});
        row.addView(send, -2, px(40)); root.addView(row, -1, -2);
        ui.removeCallbacks(poll); ui.post(poll);
    }
    /** Переподключение без смены экрана. */
    private void login0() throws IOException {
        connect();
        max.request(19, Max.map("interactive", true, "token", prefs.getString("token", ""),
            "chatsSync", 0, "contactsSync", 0, "presenceSync", 0, "draftsSync", 0, "chatsCount", 1));
    }
    private final Runnable poll = new Runnable() { public void run() {
        if (!inChat) return;
        final long chatId = openChat;
        MainActivity.this.run(new Job() { public void run() throws Exception {
            if (!max.connected()) login0();
            Map r = max.request(49, Max.map("chatId", chatId, "from", System.currentTimeMillis(),
                "forward", 0, "backward", 30, "getMessages", true));
            final List<String> lines = new ArrayList<String>();
            for (Map m : (List<Map>) r.get("messages")) {
                long from = num(m.get("sender"));
                String who = from == myId ? "Я" : names.containsKey(from) ? names.get(from) : "Собеседник";
                String s = String.valueOf(m.get("text"));
                lines.add(who + ": " + (s.length() == 0 ? "[вложение]" : s));
            }
            ui.post(new Runnable() { public void run() {
                if (!inChat || chatId != openChat) return;
                boolean same = list.getCount() == lines.size();
                for (int i = 0; same && i < lines.size(); i++) same = lines.get(i).equals(list.getItem(i));
                if (same) return;
                list.clear(); for (String s : lines) list.add(s);
            }});
        }});
        ui.postDelayed(this, 5000);
    }};
    public void onBackPressed() { if (inChat) { ui.removeCallbacks(poll); back = true; chatsScreen(); } else super.onBackPressed(); }
    protected void onPause() { super.onPause(); ui.removeCallbacks(poll); }
    protected void onResume() { super.onResume(); if (inChat) ui.post(poll); }
}