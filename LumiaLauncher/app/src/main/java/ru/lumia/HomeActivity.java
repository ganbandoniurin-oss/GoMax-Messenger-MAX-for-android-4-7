package ru.lumia;
import android.app.AlertDialog;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class HomeActivity extends Base {
    private int page;
    protected void onResume() {
        super.onResume(); colors(); start();
        if (App.locked) startActivity(new Intent(this, LockActivity.class));
    }
    public void onBackPressed() { if (page != 0) start(); }
    protected void onNewIntent(Intent i) { page = 0; }

    private void show(View v) { setContentView(v); turn(v); }
    private void open(Intent i) {
        try { startActivity(i); } catch (Exception e) { Toast.makeText(this, "Не найдено", Toast.LENGTH_SHORT).show(); }
    }
    private List<String> pins() {
        List<String> l = new ArrayList<String>();
        for (String s : prefs.getString("pins", "").split(",")) if (s.length() > 0) l.add(s);
        return l;
    }
    private void save(List<String> l) {
        StringBuilder b = new StringBuilder(); for (String s : l) b.append(s).append(',');
        prefs.edit().putString("pins", b.toString()).commit();
    }
    private LinearLayout row(LinearLayout into) {
        LinearLayout r = new LinearLayout(this); into.addView(r, -1, -2); return r;
    }
    private void put(LinearLayout r, View t) {
        int half = (getResources().getDisplayMetrics().widthPixels - px(40)) / 2;
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(r.getChildCount() == 0 && t.getTag() != null ? half * 2 + px(8) : half, half);
        p.setMargins(px(4), px(4), px(4), px(4)); r.addView(t, p);
    }

    private void start() {
        page = 0;
        LinearLayout c = column();
        LinearLayout r = row(c);
        put(r, tile("телефон", new View.OnClickListener() { public void onClick(View v) { dialer(); } }));
        put(r, tile("сообщения", new View.OnClickListener() { public void onClick(View v) {
            open(new Intent(Intent.ACTION_VIEW).setType("vnd.android-dir/mms-sms")); } }));
        r = row(c);
        TextView clock = tile(new SimpleDateFormat("HH:mm\nEEEE, d MMMM").format(new Date()), new View.OnClickListener() {
            public void onClick(View v) { turn(v); } });
        clock.setTextSize(28); clock.setTag("wide"); put(r, clock);
        List<String> pins = pins(); PackageManager pm = getPackageManager(); int n = 0;
        for (final String pkg : pins) {
            final Intent launch = pm.getLaunchIntentForPackage(pkg);
            if (launch == null) continue;
            if (n++ % 2 == 0) r = row(c);
            CharSequence name = pkg;
            try { name = pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)); } catch (Exception e) {}
            TextView t = tile(name.toString(), new View.OnClickListener() { public void onClick(View v) { open(launch); } });
            t.setOnLongClickListener(new View.OnLongClickListener() { public boolean onLongClick(View v) {
                List<String> l = pins(); l.remove(pkg); save(l); start(); return true; }});
            put(r, t);
        }
        r = row(c);
        put(r, tile("программы →", new View.OnClickListener() { public void onClick(View v) { apps(); } }));
        put(r, tile("настройки", new View.OnClickListener() { public void onClick(View v) { settings(); } }));
        ScrollView s = new ScrollView(this); s.setBackgroundColor(bg); s.addView(c); show(s);
    }

    private void apps() {
        page = 1;
        final PackageManager pm = getPackageManager();
        final List<ResolveInfo> all = pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
        Collections.sort(all, new ResolveInfo.DisplayNameComparator(pm));
        ListView list = new ListView(this); list.setBackgroundColor(bg); list.setCacheColorHint(0); list.setDividerHeight(0);
        list.setAdapter(new BaseAdapter() {
            public int getCount() { return all.size(); }
            public Object getItem(int i) { return all.get(i); }
            public long getItemId(int i) { return i; }
            public View getView(int i, View v, ViewGroup g) {
                LinearLayout r = new LinearLayout(HomeActivity.this); r.setPadding(px(16), px(6), px(8), px(6)); r.setGravity(Gravity.CENTER_VERTICAL);
                ImageView icon = new ImageView(HomeActivity.this); icon.setImageDrawable(all.get(i).loadIcon(pm));
                icon.setBackgroundColor(accent); icon.setPadding(px(8), px(8), px(8), px(8)); r.addView(icon, px(56), px(56));
                TextView t = text(all.get(i).loadLabel(pm).toString(), 22, fg); t.setPadding(px(12), 0, 0, 0); r.addView(t);
                return r;
            }
        });
        list.setOnItemClickListener(new AdapterView.OnItemClickListener() { public void onItemClick(AdapterView<?> a, View v, int i, long id) {
            open(pm.getLaunchIntentForPackage(all.get(i).activityInfo.packageName)); } });
        list.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() { public boolean onItemLongClick(AdapterView<?> a, View v, int i, long id) {
            List<String> l = pins(); String p = all.get(i).activityInfo.packageName;
            if (!l.contains(p)) { l.add(p); save(l); }
            Toast.makeText(HomeActivity.this, "Закреплено на рабочем столе", Toast.LENGTH_SHORT).show(); return true; } });
        show(list);
    }

    private void dialer() {
        page = 2;
        LinearLayout c = column();
        final TextView num = text("", 40, fg); num.setSingleLine(); c.addView(num, -1, px(72));
        String[] keys = {"1","2","3","4","5","6","7","8","9","*","0","#","⌫","вызов","+"};
        LinearLayout r = null;
        for (int i = 0; i < keys.length; i++) {
            if (i % 3 == 0) { r = new LinearLayout(this); c.addView(r, -1, 0); ((LinearLayout.LayoutParams) r.getLayoutParams()).weight = 1; }
            final String k = keys[i];
            TextView t = tile(k, new View.OnClickListener() { public void onClick(View v) {
                String s = num.getText().toString();
                if (k.equals("вызов")) open(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(s))));
                else if (k.equals("⌫")) num.setText(s.length() > 0 ? s.substring(0, s.length() - 1) : "");
                else num.setText(s + k);
            }});
            t.setGravity(Gravity.CENTER); t.setTextSize(24); if (!k.equals("вызов")) t.setBackgroundColor(0xff333333);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, 1); p.setMargins(px(3), px(3), px(3), px(3)); r.addView(t, p);
        }
        show(c);
    }

    private void settings() {
        String[] items = {"Цвет плиток", "Тёмная / светлая тема", "PIN-код блокировки", "Рингтон и звуки", "Сделать рабочим столом"};
        new AlertDialog.Builder(this).setTitle("настройки").setItems(items, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int i) {
                if (i == 0) accents();
                else if (i == 1) { prefs.edit().putBoolean("light", !prefs.getBoolean("light", false)).commit(); colors(); start(); }
                else if (i == 2) pin();
                else if (i == 3) open(new Intent(Settings.ACTION_SOUND_SETTINGS));
                else open(Intent.createChooser(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), "Рабочий стол"));
            }
        }).show();
    }
    private void accents() {
        final int[] c = {0xff1ba1e2, 0xffd80073, 0xff339933, 0xffe51400, 0xfff09609, 0xffa200ff, 0xff00aba9, 0xff8cbf26, 0xffa05000, 0xffe671b8};
        String[] n = {"синий", "малиновый", "зелёный", "красный", "манго", "фиолетовый", "бирюзовый", "лайм", "коричневый", "розовый"};
        new AlertDialog.Builder(this).setItems(n, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int i) { prefs.edit().putInt("accent", c[i]).commit(); colors(); start(); }
        }).show();
    }
    private void pin() {
        final EditText e = new EditText(this); e.setInputType(18); e.setHint("пусто - без PIN");
        new AlertDialog.Builder(this).setTitle("Новый PIN").setView(e).setPositiveButton("OK", new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) { prefs.edit().putString("pin", e.getText().toString()).commit(); }
        }).show();
    }
}
