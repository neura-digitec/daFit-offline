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
    private String selectedId=null; private int position=-1; private String lastDay="", displayedId=null; private boolean displayedPending=false;
    private boolean queued=false;
    private TextView externalSummary; private boolean healthLoading=false; private long healthRefreshAt=0;
    private final Runnable tick=new Runnable(){public void run(){if(!isAttachedToWindow())return;update();refreshExternal(false);handler.postDelayed(this,30000);}};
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
        back=chip("‹",0xffedf4f4,DARK,()->{browse(position<0?rows.size()-1:position-1);});
        done=chip("Done",TEAL,Color.WHITE,()->mark("DONE"));notDone=chip("Not Done",0xffffeded,0xffb43b46,()->mark("NOT_DONE"));
        forward=chip("›",0xffedf4f4,DARK,()->{browse(position+1);});
        for(TextView t:new TextView[]{back,done,notDone,forward}){LayoutParams lp=new LayoutParams(0,dp(38),t==back||t==forward?1:2);lp.setMargins(dp(2),dp(4),dp(2),dp(4));actions.addView(t,lp);}card.addView(actions);
        next=label("",12,MUTED,false);next.setOnClickListener(v->open("Tasks"));card.addView(next);
        LinearLayout links=new LinearLayout(c);for(String s:new String[]{"Medicines","Water","Tomorrow"}){TextView b=chip(s,0xfff3f8f8,TEAL,()->open(s));LayoutParams lp=new LayoutParams(0,dp(32),1);lp.setMargins(dp(2),dp(5),dp(2),0);links.addView(b,lp);}card.addView(links);
        externalSummary=label("External health · tap to refresh",13,DARK,false);externalSummary.setOnClickListener(v->refreshExternal(true));externalSummary.setVisibility(GONE);card.addView(externalSummary);
    }
    private void refreshExternal(boolean force){
        boolean enabled=RoutineStore.prefs(getContext()).getBoolean("external_watch_mode",false);
        externalSummary.setVisibility(enabled?VISIBLE:GONE);
        if(!enabled||healthLoading||(!force&&android.os.SystemClock.elapsedRealtime()-healthRefreshAt<900000&&healthRefreshAt!=0))return;
        healthLoading=true;healthRefreshAt=android.os.SystemClock.elapsedRealtime();externalSummary.setText("Health Connect · refreshing…");
        Context app=getContext().getApplicationContext();String day=RoutineStore.date();
        new Thread(()->{String value;try{value=ExternalHealthSummary.describe(ExternalHealth.read(app,day,day));}catch(Exception e){value="Health Connect unavailable";}final String result=value;handler.post(()->{healthLoading=false;if(isAttachedToWindow())externalSummary.setText("External health · tap to refresh\n"+result);});}).start();
    }
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private GradientDrawable bg(int c,int r){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(r));return d;}
    private TextView label(String s,int size,int color,boolean bold){TextView t=new TextView(getContext());t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(null,Typeface.BOLD);t.setPadding(0,dp(2),0,dp(2));return t;}
    private TextView chip(String s,int bg,int fg,Runnable r){TextView v=label(s,13,fg,true);v.setGravity(Gravity.CENTER);v.setBackground(bg(bg,9));v.setOnClickListener(w->r.run());return v;}
    private void open(String filter){Intent i=new Intent(getContext(),RoutineHubActivity.class);i.putExtra("filter",filter);i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);getContext().startActivity(i);}
    private void browse(int i){if(i>=0&&i<rows.size()){selectedId=rows.get(i).optString("id");displayedPending=false;update();}}
    private void mark(String status){if(position>=0&&position<rows.size()&&pending(rows.get(position))){RoutineStore.mark(getContext(),rows.get(position).optString("id"),status);update();}}
    private boolean pending(JSONObject o){return "PENDING".equals(o.optString("status","PENDING"));}
    private int indexOf(String id){if(id!=null)for(int i=0;i<rows.size();i++)if(id.equals(rows.get(i).optString("id")))return i;return -1;}
    private String line(String name,JSONObject o){return name+" · "+TaskVisuals.time(o)+"  "+TaskVisuals.title(o)+"  · "+RoutineStore.status(o);}
    private void update(){
        if(!lastDay.equals(RoutineStore.date())){lastDay=RoutineStore.date();selectedId=null;displayedId=null;displayedPending=false;}
        rows=RoutineStore.today(getContext());String time=RoutineStore.fmt(new Date(),"HH:mm");int n=0,ack=0;
        boolean[] waiting=new boolean[rows.size()];String[] times=new String[rows.size()];
        for(int i=0;i<rows.size();i++){JSONObject o=rows.get(i);waiting[i]=pending(o);times[i]=o.optString("time");if(!waiting[i])ack++;if("DONE".equals(o.optString("status")))n++;}
        count.setText(n+"/"+rows.size());progress.setProgress(rows.isEmpty()?0:100*n/rows.size());
        int old=indexOf(displayedId);
        // The same path handles Done from the card, timeline, or notification.
        if(displayedPending&&old>=0&&!waiting[old]){
            int advance=TaskFocus.after(waiting,old);
            selectedId=advance>=0?rows.get(advance).optString("id"):null;
        }
        position=indexOf(selectedId);
        if(position<0){selectedId=null;position=TaskFocus.automatic(times,waiting,time);}
        int nextPending=TaskFocus.next(waiting,position);
        if(position<0){
            previous.setText(rows.isEmpty()?"":line("Previous",rows.get(rows.size()-1)));
            current.setText(rows.isEmpty()?"No tasks scheduled":n==rows.size()?"All tasks completed today":"All tasks reviewed today");
            detail.setText(rows.isEmpty()?"":n+" done · "+(ack-n)+" not done");next.setText("Next · none today");
            displayedId=null;displayedPending=false;
        }else{
            JSONObject o=rows.get(position);previous.setText(position>0?line("Previous",rows.get(position-1)):"Previous · none");
            current.setText(line(waiting[position]&&times[position].compareTo(time)>0?"Upcoming":selectedId==null?"Current":"Selected",o));
            detail.setText(o.optString("detail"));
            next.setText(nextPending>=0?line("Next",rows.get(nextPending)):"Next · none");
            displayedId=o.optString("id");displayedPending=waiting[position];
        }
        done.setEnabled(position>=0&&waiting[position]);notDone.setEnabled(position>=0&&waiting[position]);back.setEnabled(position>0||(position<0&&!rows.isEmpty()));forward.setEnabled(position>=0&&position+1<rows.size());
        for(TextView v:new TextView[]{done,notDone,back,forward})v.setAlpha(v.isEnabled()?1f:.35f);
    }
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();RoutineStore.seed(getContext());RoutineStore.prefs(getContext()).registerOnSharedPreferenceChangeListener(this);handler.post(tick);ReminderAlarm.schedule(getContext());}
    @Override protected void onDetachedFromWindow(){handler.removeCallbacksAndMessages(null);RoutineStore.prefs(getContext()).unregisterOnSharedPreferenceChangeListener(this);queued=false;super.onDetachedFromWindow();}
    @Override public void onSharedPreferenceChanged(SharedPreferences p,String k){if(k!=null&&(k.equals("templates")||k.startsWith("day:"))&&!queued){queued=true;handler.post(()->{queued=false;if(isAttachedToWindow())update();});}}
}
