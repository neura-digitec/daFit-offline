package com.neura.offline;
import android.content.*;
import android.graphics.Color;
import android.os.*;
import android.util.AttributeSet;
import android.view.*;
import android.widget.*;
import org.json.JSONObject;
import java.util.*;
public final class RoutineHomeView extends LinearLayout implements SharedPreferences.OnSharedPreferenceChangeListener {
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final TextView previous,current,next;
    private final Button done,notDone,back,forward;
    private ArrayList<JSONObject> rows=new ArrayList<>();
    private int selected=-1,position=-1;
    private boolean queued=false;
    private final Runnable tick=new Runnable(){public void run(){if(!isAttachedToWindow())return;update();handler.postDelayed(this,30000);}};
    public RoutineHomeView(Context c){this(c,null);}
    public RoutineHomeView(Context c,AttributeSet a){this(c,a,0);}
    public RoutineHomeView(Context c,AttributeSet a,int style){
        super(c,a,style);setOrientation(VERTICAL);setPadding(dp(10),dp(4),dp(10),dp(2));setBackgroundColor(0xffeffbf9);
        LinearLayout top=new LinearLayout(c);TextView title=label("Daily routine",16);title.setTextColor(0xff007e73);top.addView(title,new LayoutParams(0,-2,1));top.addView(button("Tasks · Medicine · Water",()->open()),new LayoutParams(-2,dp(42)));addView(top);
        previous=label("",12);current=label("",14);next=label("",12);addView(previous);addView(current);
        LinearLayout actions=new LinearLayout(c);back=button("‹",()->{selected=Math.max(0,position-1);update();});done=button("Done",()->mark("DONE"));notDone=button("Not Done",()->mark("NOT_DONE"));forward=button("›",()->{selected=Math.min(rows.size()-1,position+1);update();});
        actions.addView(back,new LayoutParams(0,dp(40),1));actions.addView(done,new LayoutParams(0,dp(40),2));actions.addView(notDone,new LayoutParams(0,dp(40),2));actions.addView(forward,new LayoutParams(0,dp(40),1));addView(actions);addView(next);
    }
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private TextView label(String s,int size){TextView t=new TextView(getContext());t.setText(s);t.setTextSize(size);t.setTextColor(Color.DKGRAY);t.setMaxLines(1);t.setEllipsize(android.text.TextUtils.TruncateAt.END);return t;}
    private Button button(String s,Runnable r){Button b=new Button(getContext());b.setText(s);b.setAllCaps(false);b.setTextSize(12);b.setPadding(0,0,0,0);b.setOnClickListener(v->r.run());return b;}
    private void open(){Intent i=new Intent(getContext(),RoutineHubActivity.class);i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);getContext().startActivity(i);}
    private void mark(String status){if(position>=0&&position<rows.size()){RoutineStore.mark(getContext(),rows.get(position).optString("id"),status);update();}}
    private String line(String name,JSONObject o){return name+" · "+o.optString("time")+" "+o.optString("title")+" · "+RoutineStore.status(o);}
    private String lastDay="";
    private void update(){
        if(!lastDay.equals(RoutineStore.date())){lastDay=RoutineStore.date();selected=-1;}
        rows=RoutineStore.today(getContext());String time=RoutineStore.fmt(new Date(),"HH:mm");position=-1;
        if(!rows.isEmpty()){
            if(selected>=0)position=Math.min(selected,rows.size()-1);
            else {for(int i=0;i<rows.size();i++)if(rows.get(i).optString("time").compareTo(time)<=0)position=i;if(position<0)position=0;}
        }
        if(position<0){previous.setText("");current.setText("No tasks · tap Tasks to add");next.setText("");}
        else{previous.setText(position>0?line("Previous",rows.get(position-1)):"Previous · none");current.setText(line("Current / selected",rows.get(position)));next.setText(position+1<rows.size()?line("Next",rows.get(position+1)):"Next · none");}
        done.setEnabled(position>=0);notDone.setEnabled(position>=0);back.setEnabled(position>0);forward.setEnabled(position>=0&&position+1<rows.size());
    }
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();RoutineStore.seed(getContext());RoutineStore.prefs(getContext()).registerOnSharedPreferenceChangeListener(this);handler.post(tick);ReminderAlarm.schedule(getContext());}
    @Override protected void onDetachedFromWindow(){handler.removeCallbacksAndMessages(null);RoutineStore.prefs(getContext()).unregisterOnSharedPreferenceChangeListener(this);queued=false;super.onDetachedFromWindow();}
    @Override public void onSharedPreferenceChanged(SharedPreferences p,String k){if(k!=null&&(k.equals("templates")||k.startsWith("day:"))&&!queued){queued=true;handler.post(()->{queued=false;if(isAttachedToWindow())update();});}}
}
