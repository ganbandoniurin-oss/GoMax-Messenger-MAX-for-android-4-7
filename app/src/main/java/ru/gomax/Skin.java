package ru.gomax;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
final class Skin {
 static final int BG=0xffeef3f8, INK=0xff263238, RED=0xffd2491c;
 static final int[] GLASS={0xffe9f4fe,0xffc3def7,0xff93c3ee,0xffb6d8f6};
 static int dp(Context c,int v){return (int)(v*c.getResources().getDisplayMetrics().density+0.5f);}
 static void pad(View v,int h,int w){v.setPadding(dp(v.getContext(),w),dp(v.getContext(),h),dp(v.getContext(),w),dp(v.getContext(),h));}
 static TextView text(Context c,String s,int sp,int color){TextView t=new TextView(c);t.setText(s);t.setTextSize(sp);t.setTextColor(color);return t;}
 static Button button(Context c,String s,int[] colors,int stroke,int sp){Button b=new Button(c);b.setText(s);b.setTextSize(sp);b.setTextColor(INK);GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,colors);d.setCornerRadius(dp(c,8));d.setStroke(1,stroke);b.setBackgroundDrawable(d);pad(b,6,8);return b;}
 static AlertDialog.Builder dialog(Context c){return new AlertDialog.Builder(c);}
}