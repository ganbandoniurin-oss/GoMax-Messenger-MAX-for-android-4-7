package ru.lumia;
import android.app.Application;
import android.content.*;

public class App extends Application {
    static boolean locked = true;
    public void onCreate() {
        super.onCreate();
        registerReceiver(new BroadcastReceiver() { public void onReceive(Context c, Intent i) {
            locked = true;
            c.startActivity(new Intent(c, LockActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        }}, new IntentFilter(Intent.ACTION_SCREEN_OFF));
    }
}
