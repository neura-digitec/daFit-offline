package com.neura.offline;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.util.AttributeSet;
import android.view.*;
import android.widget.*;
import org.json.JSONObject;
import java.util.*;
public final class RoutineHomeView extends LinearLayout implements SharedPreferences.OnSharedPreferenceChangeListener {
    private static final int TEAL=0xff0bb7aa, DARK=0xff17262a, MUTED=0xff68777c;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final TextView count,previous,current,detail,next,done,notDone,back,forward;
    private final ProgressBar progress;
    private ArrayList<JSONObject> rows=new ArrayList<>();
    private int selected=-1,position=-1; private String lastDay="";
    private boolean queued=false;
    private final Runnable tick=new Runnable(){public void run(){if(!isAttachedToWindow())return;update();handler.postDelayed(this,30000);}};
    public RoutineHomeView(Context c){this(c,null);}
    public RoutineHomeView(Context c,AttributeSet a){this(c,a,0);}
    public RoutineHomeView(Context c,AttributeSet a,int style){
        super(c,a,style);setOrientation(VERTICAL);setPadding(dp(20),dp(7),dp(20),dp(10));setClipToPadding(false);
        LinearLayout card=new LinearLayout(c);card.setOrientation(VERTICAL);card.setPadding(dp(14),dp(11),dp(14),dp(10));card.setBackground(bg(Color.WHITE,16));card.setElevation(dp(3));addView(card,new LayoutParams(-1,-2));
        LinearLayout top=new LinearLayout(c);top.setGravity(Gravity.CENTER_VERTICAL);
        TextView icon=label("✓",21,Color.WHITE,true);icon.setGravity(Gravity.CENTER);icon.setBackground(bg(TEAL,9));top.addView(icon,new LayoutParams(dp(34),dp(34)));
        TextView title=label("  Daily Tasks",18,DARK,true);top.addView(title,new LayoutParams(0,-2,1));count=label("",17,TEAL,true);top.addView(count);TextView chevron=label("  ›",24,MUTED,false);top.addView(chevron);top.setOnClickListener(v->open("Tasks"));card.addView(top);
        progress=new ProgressBar(c,null,android.R.attr.progressBarStyleHorizontal);progress.setProgressTintList(android.content.res.ColorStateList.valueOf(TEAL));progress.setMax(100);LayoutParams bar=new LayoutParams(-1,dp(5));bar.topMargin=dp(7);bar.bottomMargin=dp(5);card.addView(progress,bar);
        previous=label("",12,MUTED,false);previous.setOnClickListener(v->open("Tasks"));card.addView(previous);
        current=label("",15,DARK,true);current.setOnClickListener(v->open("Tasks"));card.addView(current);
        detail=label("",12,MUTED,false);detail.setMaxLines(2);detail.setOnClickListener(v->open("Tasks"));card.addView(detail);
        LinearLayout actions=new LinearLayout(c);actions.setGravity(Gravity.CENTER_VERTICAL);
        back=chip("‹",0xffedf4f4,DARK,()->{selected=Math.max(0,position-1);update();});
        done=chip("Done",TEAL,Color.WHITE,()->mark("DONE"));notDone=chip("Not Done",0xffffeded,0xffb43b46,()->mark("NOT_DONE"));
        forward=chip("›",0xffedf4f4,DARK,()->{selected=Math.min(rows.size()-1,position+1);update();});
        for(TextView t:new TextView[]{back,done,notDone,forward}){LayoutParams lp=new LayoutParams(0,dp(38),t==back||t==forward?1:2);lp.setMargins(dp(2),dp(4),dp(2),dp(4));actions.addView(t,lp);}card.addView(actions);
        next=label("",12,MUTED,false);next.setOnClickListener(v->open("Tasks"));card.addView(next);
        LinearLayout links=new LinearLayout(c);for(String s:new String[]{"Medicines","Water","History"}){TextView b=chip(s,0xfff3f8f8,TEAL,()->open(s.equals("History")?"Tasks":s));LayoutParams lp=new LayoutParams(0,dp(32),1);lp.setMargins(dp(2),dp(5),dp(2),0);links.addView(b,lp);}card.addView(links);
    }
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private GradientDrawable bg(int c,int r){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(r));return d;}
    private TextView label(String s,int size,int color,boolean bold){TextView t=new TextView(getContext());t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(null,Typeface.BOLD);t.setPadding(0,dp(2),0,dp(2));return t;}
    private TextView chip(String s,int bg,int fg,Runnable r){TextView v=label(s,13,fg,true);v.setGravity(Gravity.CENTER);v.setBackground(bg(bg,9));v.setOnClickListener(w->r.run());return v;}
    private void open(String filter){Intent i=new Intent(getContext(),RoutineHubActivity.class);i.putExtra("filter",filter);i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);getContext().startActivity(i);}
    private void mark(String status){if(position>=0&&position<rows.size()){RoutineStore.mark(getContext(),rows.get(position).optString("id"),status);update();}}
    private String line(String name,JSONObject o){return name+" · "+o.optString("time")+"  "+o.optString("title")+"  · "+RoutineStore.status(o);}
    private void update(){
        if(!lastDay.equals(RoutineStore.date())){lastDay=RoutineStore.date();selected=-1;}
        rows=RoutineStore.today(getContext());String time=RoutineStore.fmt(new Date(),"HH:mm");position=-1;int n=0;
        for(JSONObject o:rows)if("DONE".equals(o.optString("status")))n++;
        count.setText(n+"/"+rows.size());progress.setProgress(rows.isEmpty()?0:100*n/rows.size());
        if(!rows.isEmpty()){
            if(selected>=0)position=Math.min(selected,rows.size()-1);
            else{for(int i=0;i<rows.size();i++)if(rows.get(i).optString("time").compareTo(time)<=0)position=i;if(position<0)position=0;}
        }
        if(position<0){previous.setText("");current.setText("No tasks scheduled");detail.setText("");next.setText("");}
        else{JSONObject o=rows.get(position);previous.setText(position>0?line("Previous",rows.get(position-1)):"Previous · none");
            current.setText(line(selected<0?"Current":"Selected",o));detail.setText(o.optString("detail"));
            next.setText(position+1<rows.size()?line("Next",rows.get(position+1)):"Next · none");}
        done.setEnabled(position>=0);notDone.setEnabled(position>=0);back.setEnabled(position>0);forward.setEnabled(position>=0&&position+1<rows.size());
        for(TextView v:new TextView[]{done,notDone,back,forward})v.setAlpha(v.isEnabled()?1f:.35f);
    }
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();RoutineStore.seed(getContext());RoutineStore.prefs(getContext()).registerOnSharedPreferenceChangeListener(this);handler.post(tick);ReminderAlarm.schedule(getContext());}
    @Override protected void onDetachedFromWindow(){handler.removeCallbacksAndMessages(null);RoutineStore.prefs(getContext()).unregisterOnSharedPreferenceChangeListener(this);queued=false;super.onDetachedFromWindow();}
    @Override public void onSharedPreferenceChanged(SharedPreferences p,String k){if(k!=null&&(k.equals("templates")||k.startsWith("day:"))&&!queued){queued=true;handler.post(()->{queued=false;if(isAttachedToWindow())update();});}}
}
