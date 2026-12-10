package com.neura.offline;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.*;
import android.widget.*;
public final class RoutineNavView extends LinearLayout {
 public RoutineNavView(Context c){this(c,null);}
 public RoutineNavView(Context c,AttributeSet a){this(c,a,0);}
 public RoutineNavView(Context c,AttributeSet a,int s){super(c,a,s);setOrientation(VERTICAL);setGravity(Gravity.CENTER);setBackgroundColor(Color.WHITE);
   String description=a==null?null:a.getAttributeValue("http://schemas.android.com/apk/res/android","contentDescription");
   final boolean meds="Meds".equals(description);final String name=meds?"Meds":"Plan";setContentDescription(name);
   org.json.JSONObject item=new org.json.JSONObject();RoutineStore.put(item,"category",meds?"Tablet":"Preview");ImageView icon=new ImageView(c);icon.setImageIcon(TaskVisuals.icon(item));icon.setColorFilter(0xff0bb7aa);addView(icon,new LayoutParams(dp(23),dp(23)));
   TextView title=new TextView(c);title.setText(name);title.setTextColor(0xff68777c);title.setTextSize(10);title.setGravity(Gravity.CENTER);addView(title,new LayoutParams(-1,-2));setOnClickListener(v->{Intent i=new Intent(c,RoutineHubActivity.class).putExtra("filter",meds?"Medicines":"Plan").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);c.startActivity(i);});
 }
 private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
}
