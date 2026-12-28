package ru.plitki;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.provider.Settings;
import android.view.View;
import android.widget.*;
import java.util.HashSet;
public class HomeActivity extends Base {
  LinearLayout grid,row; int n;
  @Override protected void onResume(){
    super.onResume(); build();
    if(App.locked) startActivity(new Intent(this,LockActivity.class));
  }
  @Override public void onBackPressed(){}
  void screen(String s){startActivity(new Intent(this,ScreenActivity.class).putExtra("s",s));}
  TextView add(String label,View.OnClickListener c){
    if(n%2==0){row=new LinearLayout(this); grid.addView(row);}
    TextView t=tile(label,c);
    LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(130),1); p.setMargins(dp(4),dp(4),dp(4),dp(4));
    row.addView(t,p); appear(t,n++); return t;
  }
  void build(){
    LinearLayout r=page(today()); grid=column(); n=0;
    ScrollView s=new ScrollView(this); s.addView(grid); r.addView(s);
    add("✆\uFE0E\nТелефон",v->go(new Intent(Intent.ACTION_DIAL)));
    add("✉\uFE0E\nСообщения",v->go(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN,Intent.CATEGORY_APP_MESSAGING)));
    add("◷\nЧасы",v->screen("clock"));
    add("✎\uFE0E\nЗаметки",v->screen("notes"));
    add("☰\nПрограммы",v->screen("apps"));
    add("⚙\uFE0E\nНастройки",v->settings());
    PackageManager pm=getPackageManager();
    for(String pkg:prefs(this).getStringSet("pins",new HashSet<String>())){
      try{
        TextView t=add(pm.getApplicationLabel(pm.getApplicationInfo(pkg,0)).toString(),v->open(pkg));
        t.setOnLongClickListener(v->{pin(pkg,false); build(); return true;});
      }catch(PackageManager.NameNotFoundException e){}
    }
  }
  void settings(){
    String[] items={"Цвет плиток","Тёмная / светлая тема","PIN-код","Звуки","Сделать главным экраном"};
    new AlertDialog.Builder(this).setTitle("Настройки").setItems(items,(d,i)->{
      if(i==0) new AlertDialog.Builder(this).setItems(NAMES,(x,c)->{prefs(this).edit().putInt("color",c).apply(); recreate();}).show();
      else if(i==1){prefs(this).edit().putBoolean("light",!light).apply(); recreate();}
      else if(i==2){
        EditText e=pinField(); e.setHint("пусто — без PIN");
        new AlertDialog.Builder(this).setTitle("Новый PIN").setView(e)
          .setPositiveButton("Сохранить",(x,w)->prefs(this).edit().putString("pin",e.getText().toString()).apply()).show();
      }
      else go(new Intent(i==3?Settings.ACTION_SOUND_SETTINGS:Settings.ACTION_HOME_SETTINGS));
    }).show();
  }
}
