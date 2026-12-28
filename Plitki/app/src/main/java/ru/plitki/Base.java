package ru.plitki;
import android.app.*;
import android.content.*;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import java.util.*;
public class Base extends Activity {
  static final String[] NAMES={"океан","мята","слива","коралл","янтарь","графит"};
  static final int[] COLORS={0xFF1B6E8C,0xFF2E8B6F,0xFF6D4C8D,0xFFC2544B,0xFFB7791F,0xFF52606D};
  int accent,fg,bg; boolean light;
  static SharedPreferences prefs(Context c){return c.getSharedPreferences("p",0);}
  @Override protected void onCreate(Bundle b){
    light=prefs(this).getBoolean("light",false);
    setTheme(light?android.R.style.Theme_Material_Light_NoActionBar_Fullscreen:android.R.style.Theme_Material_NoActionBar_Fullscreen);
    super.onCreate(b);
    accent=COLORS[prefs(this).getInt("color",0)];
    bg=light?0xFFF4F6F8:0xFF101418; fg=light?0xFF101418:0xFFF4F6F8;
  }
  int dp(int v){return (int)(v*getResources().getDisplayMetrics().density);}
  String today(){return android.text.format.DateFormat.format("d MMMM",new Date()).toString();}
  TextView text(String s,int sp,int color){
    TextView t=new TextView(this); t.setText(s); t.setTextSize(sp); t.setTextColor(color);
    t.setTypeface(Typeface.create("sans-serif-light",Typeface.NORMAL)); return t;
  }
  TextClock clock(int sp){
    TextClock c=new TextClock(this); c.setFormat24Hour("HH:mm"); c.setFormat12Hour("h:mm");
    c.setTextSize(sp); c.setTextColor(fg); return c;
  }
  LinearLayout column(){LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l;}
  LinearLayout page(String title){
    LinearLayout r=column(); r.setPadding(dp(16),dp(8),dp(16),0);
    getWindow().getDecorView().setBackgroundColor(bg);
    LinearLayout bar=new LinearLayout(this);
    bar.addView(clock(14),new LinearLayout.LayoutParams(0,-2,1));
    Intent i=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
    if(i!=null) bar.addView(text(i.getIntExtra("level",0)*100/i.getIntExtra("scale",100)+"%",14,fg));
    r.addView(bar);
    TextView h=text(title,40,fg); h.setPadding(0,dp(16),0,dp(12)); r.addView(h);
    setContentView(r); return r;
  }
  void appear(View v,int n){
    v.setAlpha(0); v.setTranslationX(dp(48));
    v.animate().alpha(1).translationX(0).setStartDelay(n*40).setDuration(220);
  }
  static void press(View v){
    v.setOnTouchListener((x,e)->{
      int a=e.getActionMasked();
      if(a==MotionEvent.ACTION_DOWN||a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_CANCEL){
        float s=a==MotionEvent.ACTION_DOWN?.95f:1f;
        x.animate().scaleX(s).scaleY(s).setStartDelay(0).setDuration(90);
      }
      return false;
    });
  }
  TextView tile(String label,View.OnClickListener c){
    TextView t=text(label,20,0xFFFFFFFF); t.setGravity(Gravity.BOTTOM); t.setPadding(dp(14),dp(14),dp(14),dp(14));
    GradientDrawable d=new GradientDrawable(); d.setColor(accent); d.setCornerRadius(dp(18)); t.setBackground(d);
    t.setOnClickListener(c); press(t); return t;
  }
  EditText pinField(){
    EditText e=new EditText(this); e.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_VARIATION_PASSWORD); return e;
  }
  void go(Intent i){
    try{startActivity(i);}catch(Exception e){Toast.makeText(this,"Нет подходящего приложения",Toast.LENGTH_SHORT).show();}
  }
  void open(String pkg){
    Intent i=getPackageManager().getLaunchIntentForPackage(pkg); if(i!=null) go(i);
  }
  void pin(String pkg,boolean add){
    Set<String> s=new HashSet<>(prefs(this).getStringSet("pins",new HashSet<String>()));
    if(add) s.add(pkg); else s.remove(pkg);
    prefs(this).edit().putStringSet("pins",s).apply();
  }
}
