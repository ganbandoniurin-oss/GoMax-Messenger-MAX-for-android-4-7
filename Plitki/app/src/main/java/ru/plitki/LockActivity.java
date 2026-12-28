package ru.plitki;
import android.os.Bundle;
import android.text.*;
import android.widget.*;
public class LockActivity extends Base {
  @Override protected void onCreate(Bundle b){
    super.onCreate(b);
    LinearLayout r=page("");
    r.addView(clock(88)); r.addView(text(today(),24,accent));
    String pin=prefs(this).getString("pin","");
    if(pin.isEmpty()){
      r.addView(text("Нажмите, чтобы открыть",18,fg)); r.setOnClickListener(v->unlock()); return;
    }
    EditText e=pinField(); e.setHint("PIN"); r.addView(e);
    e.addTextChangedListener(new TextWatcher(){
      public void beforeTextChanged(CharSequence s,int a,int c,int d){}
      public void onTextChanged(CharSequence s,int a,int c,int d){ if(pin.equals(s.toString())) unlock(); }
      public void afterTextChanged(Editable s){}
    });
  }
  void unlock(){App.locked=false; finish();}
  @Override public void onBackPressed(){}
}
