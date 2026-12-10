package com.neura.offline;
import android.app.*;
import android.content.*;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import org.json.*;
import java.text.SimpleDateFormat;
import java.util.*;
public final class ReminderAlarm extends BroadcastReceiver {
    private static final String FIRE="com.neura.offline.FIRE", DONE="com.neura.offline.DONE", NOT_DONE="com.neura.offline.NOT_DONE", DAILY="com.neura.offline.DAILY", PREVIEW="com.neura.offline.PREVIEW";
    private static final long MIN=60000L;
    private static AlarmManager alarms(Context c){return (AlarmManager)c.getSystemService(Context.ALARM_SERVICE);}
    private static NotificationManager notifications(Context c){return (NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);}
    private static PendingIntent intent(Context c,String action,String id,int flags){
        Intent i=new Intent(c,ReminderAlarm.class).setAction(action).setData(Uri.parse("neuraoffline://reminder/"+action+"/"+id)).putExtra("id",id);
        return PendingIntent.getBroadcast(c,0,i,flags|PendingIntent.FLAG_IMMUTABLE);
    }
    static long target(JSONObject o){try{SimpleDateFormat f=new SimpleDateFormat("yyyy-MM-dd HH:mm",Locale.US);f.setLenient(false);return f.parse(o.optString("day")+" "+o.optString("time")).getTime();}catch(Exception e){return Long.MAX_VALUE;}}
    static int repeat(JSONObject o){return "Water".equals(o.optString("category"))?2:Math.max(1,Math.min(1440,o.optInt("repeat",2)));}
    static int advance(JSONObject o){if("Water".equals(o.optString("category")))return 0;return Math.max(0,Math.min(60,o.optInt("advance",4)));}
    private static void arm(Context c,long when,PendingIntent pi){
        AlarmManager am=alarms(c);if(am==null||pi==null)return;
        try{if(Build.VERSION.SDK_INT>=31&&!am.canScheduleExactAlarms())am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,pi);else am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,pi);}
        catch(SecurityException e){am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,pi);}
    }
    private static void cancelAction(Context c,String action,String id){PendingIntent p=intent(c,action,id,PendingIntent.FLAG_NO_CREATE);if(p!=null){AlarmManager a=alarms(c);if(a!=null)a.cancel(p);p.cancel();}}
    public static void cancel(Context c,String id){
        cancelAction(c,FIRE,id);cancelAction(c,DONE,id);cancelAction(c,NOT_DONE,id);NotificationManager n=notifications(c);if(n!=null)n.cancel(id,1);
        RoutineStore.prefs(c).edit().remove("alarm:"+id).apply();
    }
    public static void enable(Context c,boolean enable){
        RoutineStore.prefs(c).edit().putBoolean("reminders_enabled",enable).putLong("reminders_since",System.currentTimeMillis()).commit();
        if(!enable){for(String k:RoutineStore.prefs(c).getAll().keySet())if(k.startsWith("alarm:"))cancel(c,k.substring(6));}
        schedule(c);
    }
    private static Calendar tomorrow(){Calendar cal=Calendar.getInstance();cal.add(Calendar.DAY_OF_YEAR,1);return cal;}
    public static void schedulePreview(Context c){
        cancelAction(c,PREVIEW,"preview");
        if(!RoutineStore.prefs(c).getBoolean("preview_enabled",true))return;
        int mins=Math.max(0,Math.min(1439,RoutineStore.prefs(c).getInt("preview_minutes",1230)));
        Calendar next=Calendar.getInstance();next.set(Calendar.HOUR_OF_DAY,mins/60);next.set(Calendar.MINUTE,mins%60);next.set(Calendar.SECOND,0);next.set(Calendar.MILLISECOND,0);
        if(next.getTimeInMillis()<=System.currentTimeMillis())next.add(Calendar.DAY_OF_YEAR,1);
        arm(c,next.getTimeInMillis(),intent(c,PREVIEW,"preview",PendingIntent.FLAG_UPDATE_CURRENT));
    }
    public static void schedule(Context c){
        ArrayList<JSONObject> rows=RoutineStore.today(c);
        Calendar next=tomorrow();next.set(Calendar.HOUR_OF_DAY,0);next.set(Calendar.MINUTE,1);next.set(Calendar.SECOND,0);next.set(Calendar.MILLISECOND,0);
        arm(c,next.getTimeInMillis(),intent(c,DAILY,"day",PendingIntent.FLAG_UPDATE_CURRENT));
        schedulePreview(c);
        Set<String> live=new HashSet<>();for(JSONObject o:rows)live.add(o.optString("id"));
        SharedPreferences p=RoutineStore.prefs(c);
        for(String k:p.getAll().keySet())if(k.startsWith("alarm:")&&!live.contains(k.substring(6)))cancel(c,k.substring(6));
        if(!p.getBoolean("reminders_enabled",true))return;
        long now=System.currentTimeMillis(),since=p.getLong("reminders_since",now);
        for(JSONObject o:rows){
            String id=o.optString("id");long due=target(o);
            if(!o.optBoolean("remind",true)||!"PENDING".equals(o.optString("status","PENDING"))||due==Long.MAX_VALUE){cancel(c,id);continue;}
            long previous=p.getLong("alarm:"+id,0);
            if(due<since&&previous==0&&o.optString("rescheduled_at").isEmpty())continue;
            long first=due-advance(o)*MIN;
            long when=previous>now?previous:Math.max(now+1000,first);
            // Re-arm even a saved future alarm after boot, rather than trusting an obsolete PendingIntent.
            p.edit().putLong("alarm:"+id,when).commit();
            arm(c,when,intent(c,FIRE,id,PendingIntent.FLAG_UPDATE_CURRENT));
        }
    }
    private static String channel(Context c){
        SharedPreferences p=RoutineStore.prefs(c);boolean sound=p.getBoolean("reminder_sound",true);String uri=p.getString("reminder_sound_uri","");
        String id="neura_reminders_v05_"+(sound?"sound_"+Integer.toHexString(uri.hashCode()):"vibrate");
        if(Build.VERSION.SDK_INT>=26){NotificationManager nm=notifications(c);if(nm!=null&&nm.getNotificationChannel(id)==null){NotificationChannel ch=new NotificationChannel(id,sound?"Routine reminders (sound)":"Routine reminders (vibration)",NotificationManager.IMPORTANCE_HIGH);ch.enableVibration(true);ch.setVibrationPattern(new long[]{0,600,200,600,200,800});if(sound){Uri u=uri.isEmpty()?RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION):Uri.parse(uri);ch.setSound(u,new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).build());}else ch.setSound(null,null);nm.createNotificationChannel(ch);}}
        return id;
    }
    private static PendingIntent open(Context c,String filter,String id){
        Intent i=new Intent(c,RoutineHubActivity.class).putExtra("filter",filter).setData(Uri.parse("neuraoffline://open/"+id)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(c,0,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    }
    private static void show(Context c,JSONObject o,boolean early,boolean actionable){
        NotificationManager nm=notifications(c);if(nm==null)return;
        String id=o.optString("id"),kind=TaskVisuals.kind(o),filter=kind.equals("Tablet")?"Medicines":kind.equals("Preview")?"Tomorrow":"All";
        String title=TaskVisuals.title(o),detail=o.optString("detail");
        String body=(early?"Upcoming · ":"")+TaskVisuals.time(o)+(detail.isEmpty()?"":" · "+detail);
        Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(c,channel(c)):new Notification.Builder(c).setPriority(Notification.PRIORITY_HIGH).setVibrate(new long[]{0,600,200,600});
        if(Build.VERSION.SDK_INT<26&&RoutineStore.prefs(c).getBoolean("reminder_sound",true)){String u=RoutineStore.prefs(c).getString("reminder_sound_uri","");b.setSound(u.isEmpty()?RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION):Uri.parse(u));}
        b.setSmallIcon(TaskVisuals.icon(o)).setContentTitle(title).setContentText(body).setStyle(new Notification.BigTextStyle().bigText(body)).setContentIntent(open(c,filter,id)).setAutoCancel(!actionable).setOnlyAlertOnce(false).setVisibility(Notification.VISIBILITY_PRIVATE).setCategory(Notification.CATEGORY_REMINDER);
        if(actionable)b.addAction(android.R.drawable.checkbox_on_background,"Done",intent(c,DONE,id,PendingIntent.FLAG_UPDATE_CURRENT)).addAction(android.R.drawable.ic_delete,"Not Done",intent(c,NOT_DONE,id,PendingIntent.FLAG_UPDATE_CURRENT));
        try{nm.notify(id,1,b.build());}catch(SecurityException ignored){}
    }
    private static void deliver(Context c,JSONObject o,boolean early,boolean actionable){
        show(c,o,early,actionable);
        if(RoutineStore.prefs(c).getBoolean("watch_reminders_enabled",true))WatchReminder.send(c,o,early);
    }
    private static void tomorrowPreview(Context c){
        if(!RoutineStore.prefs(c).getBoolean("preview_enabled",true))return;
        String day=RoutineStore.fmt(tomorrow().getTime(),"yyyy-MM-dd");ArrayList<JSONObject> plan=RoutineStore.planned(c,day);StringBuilder b=new StringBuilder();
        for(JSONObject o:plan)b.append(TaskVisuals.time(o)).append(" · ").append(TaskVisuals.title(o)).append('\n');
        JSONObject o=new JSONObject();RoutineStore.put(o,"id","tomorrow-preview");RoutineStore.put(o,"category","Preview");RoutineStore.put(o,"title","Tomorrow at a glance");RoutineStore.put(o,"time",RoutineStore.fmt(new Date(),"HH:mm"));RoutineStore.put(o,"detail",b.length()==0?"No tasks planned":b.toString());
        show(c,o,false,false);
        RoutineStore.put(o,"detail",plan.size()+" planned entries · open the phone to review");
        if(RoutineStore.prefs(c).getBoolean("watch_reminders_enabled",true))WatchReminder.send(c,o);
    }
    @Override public void onReceive(Context c,Intent i){
        String action=i.getAction(),id=i.getStringExtra("id");
        if(Intent.ACTION_BOOT_COMPLETED.equals(action)||Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)||Intent.ACTION_TIME_CHANGED.equals(action)||Intent.ACTION_TIMEZONE_CHANGED.equals(action)||"android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED".equals(action)){
            schedule(c);return;
        }
        if(DAILY.equals(action)){schedule(c);final PendingResult pending=goAsync();MonthlyArchive.maybe(c,()->pending.finish());return;}
        if(PREVIEW.equals(action)){tomorrowPreview(c);schedulePreview(c);return;}
        if(id==null)return;
        if(DONE.equals(action)||NOT_DONE.equals(action)){RoutineStore.mark(c,id,DONE.equals(action)?"DONE":"NOT_DONE");return;}
        if(!FIRE.equals(action)||!RoutineStore.prefs(c).getBoolean("reminders_enabled",true))return;
        for(JSONObject o:RoutineStore.today(c))if(id.equals(o.optString("id"))&&o.optBoolean("remind",true)&&"PENDING".equals(o.optString("status","PENDING"))){
            long now=System.currentTimeMillis(),due=target(o);if(due==Long.MAX_VALUE){cancel(c,id);return;}
            // An alarm already queued before a plan edit must not fire against a future schedule.
            long armed=RoutineStore.prefs(c).getLong("alarm:"+id,0);
            if(armed==0){schedule(c);return;}
            long earliest=due-advance(o)*MIN;
            if(now+1000<Math.max(armed,earliest)){arm(c,Math.max(armed,earliest),intent(c,FIRE,id,PendingIntent.FLAG_UPDATE_CURRENT));return;}
            boolean early=now<due;
            deliver(c,o,early,true);
            long next=early?due:now+repeat(o)*MIN;
            RoutineStore.prefs(c).edit().putLong("alarm:"+id,next).commit();arm(c,next,intent(c,FIRE,id,PendingIntent.FLAG_UPDATE_CURRENT));return;
        }
        cancel(c,id);
    }
    public static void preview(Context c){preview(c,"Water");}
    public static void preview(Context c,String category){JSONObject o=new JSONObject();RoutineStore.put(o,"id","preview");RoutineStore.put(o,"category",category);RoutineStore.put(o,"time",RoutineStore.fmt(new Date(),"HH:mm"));RoutineStore.put(o,"title",category+" reminder test");RoutineStore.put(o,"detail","Test notification from Da Fit");deliver(c,o,false,false);}
}
