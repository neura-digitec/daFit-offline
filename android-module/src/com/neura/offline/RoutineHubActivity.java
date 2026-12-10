package com.neura.offline;
import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.*;
public final class RoutineHubActivity extends Activity {
    private LinearLayout body; private String filter="All"; private String selectedDay=RoutineStore.date(); private String period="Day";
    private int dp(int i){return Math.round(i*getResources().getDisplayMetrics().density);}
    private TextView label(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(Color.DKGRAY);t.setPadding(dp(8),dp(6),dp(8),dp(6));return t;}
    private Button button(String s,Runnable r){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextSize(13);b.setTextColor(0xff007e73);android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();bg.setColor(0xffedf8f7);bg.setCornerRadius(dp(10));b.setBackground(bg);b.setMinHeight(dp(36));b.setMinimumHeight(dp(36));b.setPadding(dp(6),0,dp(6),0);b.setOnClickListener(v->r.run());return b;}
    private void shift(int direction){try{Calendar cal=Calendar.getInstance();cal.setTime(new java.text.SimpleDateFormat("yyyy-MM-dd",Locale.US).parse(selectedDay));cal.add(period.equals("Month")?Calendar.MONTH:Calendar.DAY_OF_YEAR,direction*(period.equals("Week")?7:1));String next=RoutineStore.fmt(cal.getTime(),"yyyy-MM-dd");if(next.compareTo(RoutineStore.date())<=0)selectedDay=next;render();}catch(Exception ignored){}}
    private ArrayList<String> periodDates(){ArrayList<String> dates=new ArrayList<>();try{Calendar c=Calendar.getInstance();c.setTime(new java.text.SimpleDateFormat("yyyy-MM-dd",Locale.US).parse(selectedDay));if(period.equals("Week"))c.add(Calendar.DAY_OF_YEAR,-((c.get(Calendar.DAY_OF_WEEK)+5)%7));if(period.equals("Month"))c.set(Calendar.DAY_OF_MONTH,1);int n=period.equals("Week")?7:period.equals("Month")?c.getActualMaximum(Calendar.DAY_OF_MONTH):1;for(int i=0;i<n;i++){String d=RoutineStore.fmt(c.getTime(),"yyyy-MM-dd");if(d.compareTo(RoutineStore.date())<=0)dates.add(d);c.add(Calendar.DAY_OF_YEAR,1);}}catch(Exception ignored){}return dates;}
    private void periodSummary(){for(String d:periodDates()){ArrayList<JSONObject> items=RoutineStore.forDate(this,d);int n=0,done=0,miss=0;for(JSONObject o:items)if(matches(o)){n++;if("DONE".equals(o.optString("status")))done++;if("NOT_DONE".equals(o.optString("status")))miss++;}TextView line=label(d+"   "+(n==0?"No records":done+"/"+n+" done · "+miss+" not done"),15);line.setOnClickListener(v->{selectedDay=d;period="Day";render();});body.addView(line);if(n>0){ProgressBar p=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);p.setMax(n);p.setProgress(done);p.setProgressTintList(android.content.res.ColorStateList.valueOf(0xff0bb7aa));body.addView(p,new LinearLayout.LayoutParams(-1,dp(7)));}}}
    @Override public void onCreate(Bundle b){setTheme(android.R.style.Theme_Material_Light_NoActionBar);super.onCreate(b);String initial=getIntent().getStringExtra("filter");if(Arrays.asList("All","Tasks","Medicines","Water").contains(initial))filter=initial;OfflineDiagnostics.install(this);RoutineStore.seed(this);render();}
    @Override public void onResume(){super.onResume();render();ReminderAlarm.schedule(this);}
    private void render(){
        LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(0xfff7f9f9);root.setPadding(dp(10),dp(12),dp(10),dp(6));root.setOnApplyWindowInsetsListener((v,insets)->{v.setPadding(dp(10),dp(12)+insets.getSystemWindowInsetTop(),dp(10),dp(6)+insets.getSystemWindowInsetBottom());return insets;});
        LinearLayout top=new LinearLayout(this);top.addView(button("Back",()->finish()));TextView title=label("Daily routine · "+selectedDay,17);top.addView(title,new LinearLayout.LayoutParams(0,-2,1));top.addView(button("Date",()->pickDate()));root.addView(top);
        LinearLayout tabs=new LinearLayout(this);for(String s:new String[]{"All","Tasks","Medicines","Water"}){Button b=button(s,()->{filter=s;render();});b.setTextSize(12);b.setEnabled(!s.equals(filter));tabs.addView(b,new LinearLayout.LayoutParams(0,-2,1));}root.addView(tabs);LinearLayout periods=new LinearLayout(this);for(String s:new String[]{"Day","Week","Month"}){Button b=button(s,()->{period=s;render();});b.setEnabled(!s.equals(period));periods.addView(b,new LinearLayout.LayoutParams(0,dp(40),1));}root.addView(periods);LinearLayout dates=new LinearLayout(this);dates.addView(button("‹",()->shift(-1)),new LinearLayout.LayoutParams(0,dp(38),1));dates.addView(button(selectedDay,()->pickDate()),new LinearLayout.LayoutParams(0,dp(38),4));dates.addView(button("›",()->shift(1)),new LinearLayout.LayoutParams(0,dp(38),1));root.addView(dates);
        LinearLayout actions=new LinearLayout(this);actions.addView(button("+ Add",()->edit(null)),new LinearLayout.LayoutParams(0,-2,1));actions.addView(button("Schedules",()->schedules()),new LinearLayout.LayoutParams(0,-2,1));actions.addView(button("Reminders",()->reminders()),new LinearLayout.LayoutParams(0,-2,1));root.addView(actions);
        LinearLayout extras=new LinearLayout(this);extras.addView(button("Reports",()->reports()),new LinearLayout.LayoutParams(0,-2,1));extras.addView(button("Exercise",()->exercise()),new LinearLayout.LayoutParams(0,-2,1));extras.addView(button("Diagnostics",()->OfflineDiagnostics.show(this)),new LinearLayout.LayoutParams(0,-2,1));root.addView(extras);
        ScrollView sc=new ScrollView(this);body=new LinearLayout(this);body.setOrientation(1);sc.addView(body);root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
        if(!period.equals("Day")){periodSummary();setContentView(root);root.requestApplyInsets();return;}ArrayList<JSONObject> rows=RoutineStore.forDate(this,selectedDay);int done=0,shown=0;for(JSONObject o:rows)if(matches(o)){shown++;if("DONE".equals(o.optString("status")))done++;}
        body.addView(label(done+" / "+shown+" completed",18));
        for(JSONObject o:rows)if(matches(o)){
            String s=o.optString("time")+"  "+o.optString("title")+" · "+RoutineStore.status(o);
            TextView t=label(s,16);if("DONE".equals(o.optString("status")))t.setTextColor(0xff00856f);body.addView(t);
            if(!o.optString("detail").isEmpty())body.addView(label(o.optString("detail"),13));if(!o.optString("completed_at").isEmpty())body.addView(label("Completed: "+o.optString("completed_at"),12));if(!o.optString("recorded_at").isEmpty())body.addView(label("Recorded: "+o.optString("recorded_at"),12));
            LinearLayout line=new LinearLayout(this);for(String st:new String[]{"Done","Not Done","Undo"}){Button b=button(st,()->{RoutineStore.mark(this,o.optString("id"),st.equals("Done")?"DONE":st.equals("Not Done")?"NOT_DONE":"PENDING");render();});line.addView(b,new LinearLayout.LayoutParams(0,-2,1));}body.addView(line);
            View divider=new View(this);divider.setBackgroundColor(0xffeeeeee);body.addView(divider,new LinearLayout.LayoutParams(-1,dp(1)));
        }
        if(shown==0)body.addView(label(selectedDay.equals(RoutineStore.date())?"No entries. Tap + Add to create your own schedule.":"No stored occurrences for this date.",15));setContentView(root);root.requestApplyInsets();
    }
    private void pickDate(){
        Calendar cal=Calendar.getInstance();try{cal.setTime(new java.text.SimpleDateFormat("yyyy-MM-dd",Locale.US).parse(selectedDay));}catch(Exception ignored){}
        DatePickerDialog d=new DatePickerDialog(this,(v,y,m,day)->{selectedDay=String.format(Locale.US,"%04d-%02d-%02d",y,m+1,day);render();},cal.get(Calendar.YEAR),cal.get(Calendar.MONTH),cal.get(Calendar.DAY_OF_MONTH));
        d.getDatePicker().setMaxDate(System.currentTimeMillis());d.show();
    }
    private void exercise(){
        String[] names={"Start local exercise","Exercise history","Watch medicine reminders","Da Fit water tracking"};
        String[] classes={"com.crrepa.band.my.training.GpsTrainingActivity","com.crrepa.band.my.training.TrainingHistoryActivity","com.crrepa.band.my.device.pillreminder.PillReminderActivity","com.crrepa.band.my.health.water.WaterReminderActivity"};
        new AlertDialog.Builder(this).setTitle("Original Da Fit screens").setItems(names,(d,i)->{try{startActivity(new Intent().setClassName(getPackageName(),classes[i]));}catch(Exception e){Toast.makeText(this,"Screen unavailable: "+e.getClass().getSimpleName(),Toast.LENGTH_LONG).show();}}).show();
    }
    private boolean matches(JSONObject o){String c=o.optString("category");return filter.equals("All")||filter.equals("Medicines")&&c.equals("Tablet")||filter.equals("Water")&&c.equals("Water")||filter.equals("Tasks")&&!c.equals("Tablet")&&!c.equals("Water");}
    private void schedules(){
        JSONArray a=RoutineStore.read(this,"templates");ArrayList<JSONObject> active=new ArrayList<>();ArrayList<String> labels=new ArrayList<>();
        for(int i=0;i<a.length();i++){JSONObject o=a.optJSONObject(i);if(o!=null&&!o.optBoolean("archived")&&matches(o)){active.add(o);labels.add(o.optString("time")+" · "+o.optString("title"));}}
        new AlertDialog.Builder(this).setTitle("Weekly schedules").setItems(labels.toArray(new String[0]),(d,k)->{JSONObject o=active.get(k);new AlertDialog.Builder(this).setTitle(o.optString("title")).setItems(new String[]{"Edit schedule","Archive schedule"},(e,i)->{if(i==0)edit(o);else{RoutineStore.put(o,"archived",true);RoutineStore.save(this,o);render();}}).show();}).setPositiveButton("Add", (d,i)->edit(null)).setNegativeButton("Close",null).show();
    }
    private EditText field(LinearLayout l,String hint,String value){EditText e=new EditText(this);e.setHint(hint);e.setText(value);l.addView(e);return e;}
    private void edit(JSONObject initial){
        LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(dp(12),0,dp(12),0);
        EditText title=field(l,"Task / medicine name",initial==null?"":initial.optString("title"));
        EditText time=field(l,"24-hour time (HH:mm)",initial==null?RoutineStore.fmt(new Date(),"HH:mm"):initial.optString("time"));
        time.setFocusable(false);time.setOnClickListener(v->{String[] parts=time.getText().toString().split(":");new TimePickerDialog(this,(picker,h,m)->time.setText(String.format(Locale.US,"%02d:%02d",h,m)),Integer.parseInt(parts[0]),Integer.parseInt(parts[1]),true).show();});
        Spinner cat=new Spinner(this);String[] types=RoutineStore.CATEGORIES;cat.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,types));String category=initial==null?(filter.equals("Medicines")?"Tablet":filter.equals("Water")?"Water":"Other"):initial.optString("category");cat.setSelection(Math.max(0,Arrays.asList(types).indexOf(category)));l.addView(label("Category",14));l.addView(cat);
        EditText detail=field(l,"Notes",initial==null?"":initial.optString("detail"));
        EditText dose=field(l,"Medicine dose (e.g. 1 tablet)",initial==null?"":initial.optString("dose"));
        EditText quantity=field(l,"Water quantity in ml (optional)",initial==null?"":initial.optString("quantity"));quantity.setInputType(2);
        Spinner timing=new Spinner(this);String[] timings={"Anytime","Before food","With food","After food"};timing.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,timings));timing.setSelection(initial==null?0:Math.max(0,Arrays.asList(timings).indexOf(initial.optString("timing"))));l.addView(label("Medicine timing (if applicable)",14));l.addView(timing);
        EditText repeat=field(l,"Repeat reminder (minutes)",initial==null?("Water".equals(category)?"2":"4"):""+initial.optInt("repeat","Water".equals(category)?2:4));repeat.setInputType(2);
        CheckBox remind=new CheckBox(this);remind.setText("Enable reminder for this entry");remind.setChecked(initial==null||initial.optBoolean("remind",true));l.addView(remind);
        CheckBox[] days=new CheckBox[7];String[] names={"Monday","Tuesday","Wednesday","Thursday","Friday","Saturday","Sunday"};l.addView(label("Repeat on selected days",14));
        for(int i=0;i<7;i++){days[i]=new CheckBox(this);days[i].setText(names[i]);days[i].setChecked(initial==null||(initial.optInt("days")&(1<<i))!=0);l.addView(days[i]);}
        ScrollView sc=new ScrollView(this);sc.addView(l);AlertDialog d=new AlertDialog.Builder(this).setTitle(initial==null?"Add schedule":"Edit schedule").setView(sc).setNegativeButton("Cancel",null).setPositiveButton("Save",null).create();d.setOnShowListener(v->d.getButton(-1).setOnClickListener(w->{
            String name=title.getText().toString().trim(),tm=time.getText().toString(),ct=types[cat.getSelectedItemPosition()];int mask=0,n=0;for(int i=0;i<7;i++)if(days[i].isChecked())mask|=1<<i;try{n=Integer.parseInt(repeat.getText().toString());}catch(Exception ignored){}
            if(name.isEmpty()||!tm.matches("([01][0-9]|2[0-3]):[0-5][0-9]")||mask==0||n<1||n>1440){Toast.makeText(this,"Name, valid time, days and repeat 1–1440 required",Toast.LENGTH_LONG).show();return;}
            JSONObject o=initial==null?new JSONObject():RoutineStore.copy(initial);if(initial==null)RoutineStore.put(o,"id",UUID.randomUUID().toString());
            RoutineStore.put(o,"title",name);RoutineStore.put(o,"time",tm);RoutineStore.put(o,"category",ct);RoutineStore.put(o,"detail",detail.getText().toString());RoutineStore.put(o,"timing",timings[timing.getSelectedItemPosition()]);RoutineStore.put(o,"dose",dose.getText().toString().trim());RoutineStore.put(o,"quantity",quantity.getText().toString().trim());RoutineStore.put(o,"days",mask);RoutineStore.put(o,"repeat",n);RoutineStore.put(o,"remind",remind.isChecked());RoutineStore.save(this,o);d.dismiss();render();
        }));d.show();
    }
    private void reminders(){
        boolean enabled=RoutineStore.prefs(this).getBoolean("reminders_enabled",false);AlarmManager am=(AlarmManager)getSystemService(ALARM_SERVICE);
        boolean exact=Build.VERSION.SDK_INT<31||am.canScheduleExactAlarms();boolean notif=Build.VERSION.SDK_INT<33||checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED;
        new AlertDialog.Builder(this).setTitle("Offline reminders").setMessage("Reminders: "+(enabled?"enabled":"disabled")+"\nNotifications: "+(notif?"allowed":"permission needed")+"\nExact alarms: "+(exact?"allowed":"permission needed for precise reminders")+"\nWater repeats every 2 minutes by default; other entries every 4. Android battery restrictions can delay delivery.").setItems(new String[]{enabled?"Disable reminders":"Enable reminders","Grant notification permission","Allow exact alarms","Send test notification","Toggle watch reminders","Last watch send status"},(d,i)->{
            if(i==0){ReminderAlarm.enable(this,!enabled);if(!enabled&&!notif&&Build.VERSION.SDK_INT>=33)requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},81);}
            if(i==1&&Build.VERSION.SDK_INT>=33)requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},81);
            if(i==2&&Build.VERSION.SDK_INT>=31){try{startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+getPackageName())));}catch(Exception e){Toast.makeText(this,"Use Android alarm access settings",Toast.LENGTH_LONG).show();}}
            if(i==3)ReminderAlarm.preview(this);if(i==4){boolean old=RoutineStore.prefs(this).getBoolean("watch_reminders_enabled",true);RoutineStore.prefs(this).edit().putBoolean("watch_reminders_enabled",!old).apply();Toast.makeText(this,"Watch reminders "+(!old?"enabled":"disabled"),Toast.LENGTH_SHORT).show();}if(i==5)new AlertDialog.Builder(this).setTitle("Watch reminder status").setMessage(RoutineStore.prefs(this).getString("watch_reminder_result","No send attempt yet")).setPositiveButton("OK",null).show();
        }).setNegativeButton("Close",null).show();
    }
    private void reports(){
        EditText month=new EditText(this);month.setText(RoutineStore.fmt(new Date(),"yyyy-MM"));
        new AlertDialog.Builder(this).setTitle("Monthly reports").setView(month).setNegativeButton("Cancel",null).setPositiveButton("Excel + PDF",(d,i)->{
            String m=month.getText().toString().trim();if(!m.matches("[0-9]{4}-(0[1-9]|1[0-2])"))return;
            try{String files=RoutineReports.export(this,RoutineStore.prefs(this),m);new AlertDialog.Builder(this).setTitle("Saved locally").setMessage(files+"\nIncludes routine and available local health records.").setPositiveButton("OK",null).show();}catch(Exception e){Toast.makeText(this,"Export failed: "+e,Toast.LENGTH_LONG).show();}
        }).show();
    }
}
