package ru.plitki;
import android.content.Intent;
import android.content.pm.*;
import android.graphics.drawable.Drawable;
import android.os.*;
import android.view.Gravity;
import android.widget.*;
import java.util.*;
public class ScreenActivity extends Base {
  EditText note; long elapsed; boolean running;
  @Override protected void onCreate(Bundle b){
    super.onCreate(b);
    String s=getIntent().getStringExtra("s");
    if("notes".equals(s)) notes(); else if("clock".equals(s)) watch(); else apps();
  }
  @Override protected void onPause(){
    super.onPause();
    if(note!=null) prefs(this).edit().putString("note",note.getText().toString()).apply();
  }
  void notes(){
    LinearLayout r=page("Заметки"); note=new EditText(this);
    note.setText(prefs(this).getString("note","")); note.setHint("Напишите что-нибудь");
    note.setGravity(Gravity.TOP); note.setBackground(null);
    r.addView(note,new LinearLayout.LayoutParams(-1,0,1)); appear(note,1);
  }
  void watch(){
    LinearLayout r=page("Часы"); r.addView(clock(80));
    Chronometer c=new Chronometer(this); c.setTextSize(40); c.setTextColor(accent); r.addView(c);
    TextView t=tile("Старт",null); r.addView(t,new LinearLayout.LayoutParams(-1,dp(90)));
    t.setOnClickListener(v->{
      if(running){elapsed=SystemClock.elapsedRealtime()-c.getBase(); c.stop();}
      else{c.setBase(SystemClock.elapsedRealtime()-elapsed); c.start();}
      running=!running; t.setText(running?"Стоп":"Старт");
    });
    t.setOnLongClickListener(v->{elapsed=0; c.setBase(SystemClock.elapsedRealtime()); return true;});
  }
  void apps(){
    LinearLayout r=page("Программы"),list=column();
    ScrollView sc=new ScrollView(this); sc.addView(list); r.addView(sc);
    PackageManager pm=getPackageManager();
    List<ResolveInfo> all=pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0);
    Collections.sort(all,new ResolveInfo.DisplayNameComparator(pm));
    int n=0;
    for(ResolveInfo a:all){
      String pkg=a.activityInfo.packageName;
      TextView t=text(a.loadLabel(pm).toString(),22,fg);
      Drawable d=a.loadIcon(pm); d.setBounds(0,0,dp(40),dp(40));
      t.setCompoundDrawables(d,null,null,null); t.setCompoundDrawablePadding(dp(16));
      t.setGravity(Gravity.CENTER_VERTICAL); t.setPadding(0,dp(10),0,dp(10));
      t.setOnClickListener(v->open(pkg));
      t.setOnLongClickListener(v->{pin(pkg,true); Toast.makeText(this,"Закреплено",Toast.LENGTH_SHORT).show(); return true;});
      press(t); list.addView(t); if(n<12) appear(t,n++);
    }
  }
}
