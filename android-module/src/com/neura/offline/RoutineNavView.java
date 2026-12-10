package com.neura.offline;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.view.*;
import android.widget.*;
public final class RoutineNavView extends LinearLayout {
 public RoutineNavView(Context c){this(c,null);}
 public RoutineNavView(Context c,AttributeSet a){this(c,a,0);}
 public RoutineNavView(Context c,AttributeSet a,int s){super(c,a,s);setOrientation(VERTICAL);setGravity(Gravity.CENTER);setBackgroundColor(Color.WHITE);setContentDescription("Routine");
  TextView icon=new TextView(c);icon.setText("☷");icon.setTextColor(0xff0bb7aa);icon.setTextSize(26);icon.setGravity(Gravity.CENTER);addView(icon,new LayoutParams(-1,-2));
  TextView title=new TextView(c);title.setText("Routine");title.setTextColor(0xff68777c);title.setTextSize(10);title.setGravity(Gravity.CENTER);addView(title,new LayoutParams(-1,-2));
  setOnClickListener(v->{Intent i=new Intent(c,RoutineHubActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);c.startActivity(i);});
 }
}
