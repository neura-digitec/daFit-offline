package com.neura.offline;

import android.app.*;
import android.content.*;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import org.json.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.io.*;

public final class RoutinePanel {
    private static final int TEAL = Color.rgb(0,185,170);
    private final Activity host;
    private final SharedPreferences prefs;
    private final LinearLayout card;
    private String day;
    private final boolean medicineOnly;
    private int selected = -1;
    private ArrayList<JSONObject> list = new ArrayList<>();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private String lastRefresh = "";
    private final Runnable refresh = new Runnable() {
        public void run() { if (!card.isAttachedToWindow()) return; String minute=now().substring(0,16); if (!minute.equals(lastRefresh)) { lastRefresh=minute; updateTimeLabel(); } handler.postDelayed(this, 30000); }
    };
    public RoutinePanel(Activity host) { this(host,false); }
    public RoutinePanel(Activity host, boolean medicineOnly) {
        this.medicineOnly=medicineOnly;
        this.host=host; OfflineDiagnostics.install(host); prefs=host.getSharedPreferences("neura_offline_routines_v1",0);
        card=new LinearLayout(host); card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(12),dp(12),dp(12),dp(12));
        card.setBackground(bg(Color.WHITE,14));
        day=date(new Date());
        SeedImport.ensure(host,prefs);
        card.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
            public void onViewAttachedToWindow(View v){handler.removeCallbacks(refresh);handler.post(refresh);}
            public void onViewDetachedFromWindow(View v){handler.removeCallbacks(refresh);}
        });
        render();
    }
    public View view(){return card;}
    private int dp(int n){return Math.round(n*host.getResources().getDisplayMetrics().density);}
    private static String fmt(Date d,String f){return new SimpleDateFormat(f,Locale.US).format(d);}
    private static String date(Date d){return fmt(d,"yyyy-MM-dd");}
    private static String now(){return fmt(new Date(),"yyyy-MM-dd HH:mm:ss");}
    private GradientDrawable bg(int color,int r){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(r));return d;}
    private JSONArray array(String key){try{return new JSONArray(prefs.getString(key,"[]"));}catch(Exception ex){throw new IllegalStateException("Corrupt routine data",ex);}}
    private void store(String key,JSONArray a){if(!prefs.edit().putString(key,a.toString()).commit())throw new IllegalStateException("Unable to save local records");}
    private static void put(JSONObject j,String k,Object v){try{j.put(k,v);}catch(JSONException ex){throw new IllegalArgumentException(ex);}}
    private static String id(){return UUID.randomUUID().toString();}
    private JSONObject cloneObj(JSONObject j){try{return new JSONObject(j.toString());}catch(Exception e){throw new IllegalStateException(e);}}
    private int weekday(String d){try{Calendar c=Calendar.getInstance();c.setTime(new SimpleDateFormat("yyyy-MM-dd",Locale.US).parse(d));return (c.get(Calendar.DAY_OF_WEEK)+5)%7;}catch(Exception e){throw new IllegalArgumentException(e);}}
    private TextView liveTime;
    private int lastAuto = -1;
    private void updateTimeLabel(){ if(!day.equals(date(new Date()))){day=date(new Date());selected=-1;render();return;} if(selected<0&&automatic()!=lastAuto){render();return;} if(liveTime!=null)liveTime.setText("Updated "+fmt(new Date(),"HH:mm")); }
    private void load(){
        String key="day:"+day;
        JSONArray a=array(key), templates=array("templates"); boolean changed=false;
        HashSet<String> existing=new HashSet<>();
        for(int i=0;i<a.length();i++)existing.add(a.optJSONObject(i).optString("template"));
        if(day.equals(date(new Date()))){
            for(int i=0;i<templates.length();i++){
                JSONObject t=templates.optJSONObject(i);
                if(t.has("onlyDate")&&!day.equals(t.optString("onlyDate")))continue;
                if(t.optBoolean("archived") || (t.optInt("days")&(1<<weekday(day)))==0 || existing.contains(t.optString("id")))continue;
                JSONObject o=cloneObj(t);put(o,"template",t.optString("id"));put(o,"id",id());put(o,"day",day);put(o,"status","PENDING");a.put(o);changed=true;
            }
            if(changed)store(key,a);
        }
        list.clear();for(int i=0;i<a.length();i++){JSONObject o=a.optJSONObject(i); if(o!=null&&(!medicineOnly||"Tablet".equals(o.optString("category"))))list.add(o);}
        Collections.sort(list,(a1,b)->{int c=a1.optString("time").compareTo(b.optString("time"));return c==0?a1.optString("id").compareTo(b.optString("id")):c;});
    }
    private String label(JSONObject o){String s=o.optString("status","PENDING");if(!s.equals("PENDING"))return s.replace('_',' ');int cmp=(day+" "+o.optString("time")).compareTo(now().substring(0,16));return cmp<0?"OVERDUE":cmp==0?"CURRENT":"UPCOMING";}
    private int automatic(){if(list.isEmpty())return -1;int pos=-1;String time=fmt(new Date(),"HH:mm");for(int i=0;i<list.size();i++){if(list.get(i).optString("time").compareTo(time)<=0)pos=i;}return Math.max(0,pos);}
    private TextView text(String t,int size, int color){TextView v=new TextView(host);v.setText(t);v.setTextSize(size);v.setTextColor(color);v.setPadding(0,dp(4),0,dp(4));return v;}
    private Button button(String t,Runnable r){Button b=new Button(host);b.setText(t);b.setAllCaps(false);b.setOnClickListener(v->r.run());return b;}
    private void row(String prefix,JSONObject o){card.addView(text(prefix+"  "+o.optString("time")+"  "+o.optString("title")+"  · "+label(o),13,Color.DKGRAY));}
    private void render(){
        if(!day.equals(date(new Date()))){day=date(new Date());selected=-1;}
        load();lastAuto=automatic();card.removeAllViews(); liveTime=null;
        int completed=0;for(JSONObject o:list)if("DONE".equals(o.optString("status")))completed++;
        TextView title=text((medicineOnly?"Medicines":"Daily tasks")+"  ·  "+completed+"/"+list.size()+" done",18,TEAL);title.setTypeface(null,Typeface.BOLD);card.addView(title); liveTime=text("Updated "+fmt(new Date(),"HH:mm"),11,Color.GRAY);card.addView(liveTime);
        if(list.isEmpty()){card.addView(text("No tasks scheduled today",14,Color.DKGRAY));}
        else{
            int p=selected<0?automatic():Math.min(selected,list.size()-1);
            if(p>0)row("Previous",list.get(p-1));
            JSONObject o=list.get(p);TextView current=text("Current / selected  "+o.optString("time")+"\n"+o.optString("title")+"  · "+label(o)+(o.optString("detail").isEmpty()?"":"\n"+o.optString("detail")),16,Color.BLACK);card.addView(current);
            LinearLayout action=new LinearLayout(host);action.addView(button("Done",()->mark(o,"DONE")),new LinearLayout.LayoutParams(0,-2,1));action.addView(button("Not Done",()->mark(o,"NOT_DONE")),new LinearLayout.LayoutParams(0,-2,1));card.addView(action);
            if(p+1<list.size())row("Next",list.get(p+1));
            LinearLayout nav=new LinearLayout(host);Button prev=button("Previous",()->{selected=p-1;render();});prev.setEnabled(p>0);Button next=button("Next",()->{selected=p+1;render();});next.setEnabled(p+1<list.size());nav.addView(prev,new LinearLayout.LayoutParams(0,-2,1));nav.addView(next,new LinearLayout.LayoutParams(0,-2,1));card.addView(nav);
        }
        LinearLayout actions=new LinearLayout(host);actions.addView(button("Task options",()->manage()),new LinearLayout.LayoutParams(0,-2,1));actions.addView(button("Reports",()->reports()),new LinearLayout.LayoutParams(0,-2,1));card.addView(actions); card.addView(button(medicineOnly?"+ Add medicine":"+ Add task",()->edit(null,medicineOnly?"Tablet":"Routine"))); card.addView(button("All scheduled "+(medicineOnly?"medicines":"tasks"),()->showTimeline())); if(medicineOnly)card.addView(button("Original watch pill reminders",()->{try{host.startActivity(new Intent().setClassName(host,"com.crrepa.band.my.device.pillreminder.PillReminderActivity"));}catch(Exception e){Toast.makeText(host,"Watch reminder unavailable",Toast.LENGTH_SHORT).show();}})); card.addView(button("Local diagnostics",()->OfflineDiagnostics.show(host)));
    }
    private void mark(JSONObject item,String status){
        JSONArray a=array("day:"+day);
        for(int i=0;i<a.length();i++){JSONObject o=a.optJSONObject(i);if(!o.optString("id").equals(item.optString("id")))continue;
            put(o,"status",status);put(o,"recorded_at",now());put(o,"completed_at","DONE".equals(status)?now():"");
            JSONArray audit=o.optJSONArray("history");if(audit==null)audit=new JSONArray();JSONObject entry=new JSONObject();put(entry,"status",status);put(entry,"recorded_at",now());audit.put(entry);put(o,"history",audit);
        }
        store("day:"+day,a);render();
    }
    private void manage(){
        JSONArray a=array("templates");ArrayList<JSONObject> active=new ArrayList<>();ArrayList<String> labels=new ArrayList<>();
        labels.add(medicineOnly?"Add medicine":"Add routine / water / tablet");
        for(int i=0;i<a.length();i++){JSONObject t=a.optJSONObject(i);if(!t.optBoolean("archived")&&(!medicineOnly||"Tablet".equals(t.optString("category")))){active.add(t);labels.add(t.optString("time")+"  "+t.optString("title")+" ("+t.optString("category")+")");}}
        new AlertDialog.Builder(host).setTitle("Manage weekly schedule").setItems(labels.toArray(new String[0]),(d,i)->{if(i==0)edit(null,medicineOnly?"Tablet":"Routine");else{JSONObject t=active.get(i-1);new AlertDialog.Builder(host).setTitle(t.optString("title")).setItems(new String[]{"Edit future schedule","Archive future schedule"},(di,k)->{if(k==0)edit(t);else{put(t,"archived",true);saveTemplate(t);render();}}).show();}}).setNegativeButton("Close",null).show();
    }
    private void saveTemplate(JSONObject t){
        JSONArray old=array("templates"),next=new JSONArray();boolean found=false;
        for(int i=0;i<old.length();i++){JSONObject j=old.optJSONObject(i);if(j.optString("id").equals(t.optString("id"))){next.put(t);found=true;}else next.put(j);}if(!found)next.put(t);store("templates",next);
    }
    private void edit(JSONObject initial){edit(initial,"Routine");}
    private void edit(JSONObject initial,String defaultType){
        LinearLayout l=new LinearLayout(host);l.setOrientation(1);l.setPadding(dp(18),dp(10),dp(18),dp(10));
        EditText title=new EditText(host);title.setHint("Task or medicine name");EditText time=new EditText(host);time.setHint("Time (HH:mm, 24 hour)");EditText detail=new EditText(host);detail.setHint("Dose / water ml / notes");
        Spinner type=new Spinner(host);String[] types={"Routine","Water","Tablet","Exercise","Walk","Food","Juice"};type.setAdapter(new ArrayAdapter<String>(host,android.R.layout.simple_spinner_dropdown_item,types));
        type.setSelection(Math.max(0,Arrays.asList(types).indexOf(defaultType))); l.addView(title);l.addView(time);l.addView(type);l.addView(detail); CheckBox once=new CheckBox(host);once.setText("Today only");l.addView(once);
        CheckBox[] days=new CheckBox[7];String[] names={"Monday","Tuesday","Wednesday","Thursday","Friday","Saturday","Sunday"};
        for(int i=0;i<7;i++){days[i]=new CheckBox(host);days[i].setText(names[i]);days[i].setChecked(initial==null||(initial.optInt("days")&(1<<i))!=0);l.addView(days[i]);}
        if(initial!=null){once.setChecked(initial.has("onlyDate"));title.setText(initial.optString("title"));time.setText(initial.optString("time"));detail.setText(initial.optString("detail"));type.setSelection(Math.max(0,Arrays.asList(types).indexOf(initial.optString("category"))));}
        ScrollView sc=new ScrollView(host);sc.addView(l);AlertDialog dialog=new AlertDialog.Builder(host).setTitle("Schedule").setView(sc).setNegativeButton("Cancel",null).setPositiveButton("Save",null).create();
        dialog.setOnShowListener(v->dialog.getButton(-1).setOnClickListener(w->{String name=title.getText().toString().trim(),tm=time.getText().toString().trim();int mask=0;for(int i=0;i<7;i++)if(days[i].isChecked())mask|=1<<i;
            if(name.isEmpty()||!tm.matches("([01][0-9]|2[0-3]):[0-5][0-9]")||(!once.isChecked()&&mask==0)){Toast.makeText(host,"Enter a name, valid time and at least one day",Toast.LENGTH_LONG).show();return;}
            JSONObject t=initial==null?new JSONObject():cloneObj(initial);if(initial==null)put(t,"id",id());put(t,"title",name);put(t,"time",tm);put(t,"category",types[type.getSelectedItemPosition()]);put(t,"detail",detail.getText().toString());put(t,"days",once.isChecked()?127:mask);if(once.isChecked())put(t,"onlyDate",day);else t.remove("onlyDate");saveTemplate(t);selected=-1;dialog.dismiss();render();
        }));dialog.show();
    }
    private void showTimeline(){
        String[] labels=new String[list.size()];for(int i=0;i<list.size();i++){JSONObject o=list.get(i);labels[i]=o.optString("time")+"  "+o.optString("title")+"  · "+label(o);}
        new AlertDialog.Builder(host).setTitle("Today's schedule").setItems(labels,(d,i)->{selected=i;render();}).setNegativeButton("Close",null).show();
    }
    private void reports(){
        EditText month=new EditText(host);month.setText(fmt(new Date(),"yyyy-MM"));
        new AlertDialog.Builder(host).setTitle("Monthly routine reports (YYYY-MM)").setView(month).setNegativeButton("Cancel",null).setPositiveButton("Excel + PDF",(d,i)->{
            String m=month.getText().toString().trim();
            if(!m.matches("[0-9]{4}-(0[1-9]|1[0-2])")){Toast.makeText(host,"Invalid month",Toast.LENGTH_LONG).show();return;}
            try{
                String files=RoutineReports.export(host,prefs,m);
                new AlertDialog.Builder(host).setTitle("Saved locally").setMessage(files+"\nRoutine, tablet and water records only. Watch health export is not connected in this test build.").setPositiveButton("OK",null).show();
            }catch(Exception e){new AlertDialog.Builder(host).setTitle("Export failed").setMessage(e.toString()).setPositiveButton("OK",null).show();}
        }).show();
    }
}
