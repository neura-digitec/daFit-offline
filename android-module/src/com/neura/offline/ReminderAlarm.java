package com.neura.offline;
import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.Build;
import org.json.*;
import java.text.SimpleDateFormat;
import java.util.*;
public final class ReminderAlarm extends BroadcastReceiver {
    private static final String FIRE="com.neura.offline.FIRE", DONE="com.neura.offline.DONE", NOT_DONE="com.neura.offline.NOT_DONE", DAILY="com.neura.offline.DAILY", CHANNEL="neura_local_routine_v1";
    private static AlarmManager alarms(Context c){return (AlarmManager)c.getSystemService(Context.ALARM_SERVICE);}
    private static NotificationManager notifications(Context c){return (NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);}
    private static PendingIntent intent(Context c,String action,String id,int flags){
        Intent i=new Intent(c,ReminderAlarm.class).setAction(action).setData(Uri.parse("neuraoffline://reminder/"+action+"/"+id)).putExtra("id",id);
        return PendingIntent.getBroadcast(c,0,i,flags|PendingIntent.FLAG_IMMUTABLE);
    }
    private static long target(JSONObject o){try{return new SimpleDateFormat("yyyy-MM-dd HH:mm",Locale.US).parse(o.optString("day")+" "+o.optString("time")).getTime();}catch(Exception e){return Long.MAX_VALUE;}}
    private static int repeat(JSONObject o){return Math.max(1,Math.min(1440,o.optInt("repeat","Water".equals(o.optString("category"))?2:4)));}
    private static void arm(Context c,long when,PendingIntent pi){
        AlarmManager am=alarms(c);if(am==null)return;
        try{if(Build.VERSION.SDK_INT>=31&&!am.canScheduleExactAlarms())am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,pi);else am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,pi);}
        catch(SecurityException e){am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,pi);}
    }
    public static void cancel(Context c,String id){
        PendingIntent p=intent(c,FIRE,id,PendingIntent.FLAG_NO_CREATE);if(p!=null){alarms(c).cancel(p);p.cancel();}
        notifications(c).cancel(id,1);
        RoutineStore.prefs(c).edit().remove("alarm:"+id).apply();
    }
    public static void enable(Context c,boolean enable){
        RoutineStore.prefs(c).edit().putBoolean("reminders_enabled",enable).putLong("reminders_since",System.currentTimeMillis()).commit();
        if(!enable)for(JSONObject o:RoutineStore.today(c))cancel(c,o.optString("id"));else schedule(c);
    }
    public static void schedule(Context c){
        if(!RoutineStore.prefs(c).getBoolean("reminders_enabled",false))return;
        if(Build.VERSION.SDK_INT>=33&&c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)return;
        long now=System.currentTimeMillis(),since=RoutineStore.prefs(c).getLong("reminders_since",now);
        Calendar tomorrow=Calendar.getInstance();tomorrow.add(Calendar.DAY_OF_YEAR,1);tomorrow.set(Calendar.HOUR_OF_DAY,0);tomorrow.set(Calendar.MINUTE,1);tomorrow.set(Calendar.SECOND,0);tomorrow.set(Calendar.MILLISECOND,0);
        arm(c,tomorrow.getTimeInMillis(),intent(c,DAILY,"day",PendingIntent.FLAG_UPDATE_CURRENT));
        for(JSONObject o:RoutineStore.today(c)){
            String id=o.optString("id");long due=target(o);if(!o.optBoolean("remind",true)||!o.optString("status","PENDING").equals("PENDING")||due==Long.MAX_VALUE){cancel(c,id);continue;}
            long previous=RoutineStore.prefs(c).getLong("alarm:"+id,0);
            if(due<since && previous==0)continue;
            if(previous>now)continue;
            long next=Math.max(now+1000,due);
            if(previous>0&&due<=now)next=now+repeat(o)*60000L;
            RoutineStore.prefs(c).edit().putLong("alarm:"+id,next).commit();
            arm(c,next,intent(c,FIRE,id,PendingIntent.FLAG_UPDATE_CURRENT));
        }
    }
    private static void show(Context c,JSONObject o){
        NotificationManager nm=notifications(c);if(nm==null)return;
        if(Build.VERSION.SDK_INT>=26){NotificationChannel channel=new NotificationChannel(CHANNEL,"Tasks, medicines and water",NotificationManager.IMPORTANCE_HIGH);channel.enableVibration(true);nm.createNotificationChannel(channel);}
        String id=o.optString("id");Intent open=new Intent(c,RoutineHubActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent content=PendingIntent.getActivity(c,0,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(c,CHANNEL):new Notification.Builder(c).setPriority(Notification.PRIORITY_HIGH).setDefaults(Notification.DEFAULT_ALL);
        b.setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle(o.optString("time")+" · "+o.optString("title")).setContentText(o.optString("detail")).setStyle(new Notification.BigTextStyle().bigText(o.optString("detail"))).setContentIntent(content).setAutoCancel(false).setVisibility(Notification.VISIBILITY_PRIVATE)
         .addAction(android.R.drawable.checkbox_on_background,"Done",intent(c,DONE,id,PendingIntent.FLAG_UPDATE_CURRENT))
         .addAction(android.R.drawable.ic_delete,"Not Done",intent(c,NOT_DONE,id,PendingIntent.FLAG_UPDATE_CURRENT));
        try{nm.notify(id,1,b.build());}catch(SecurityException ignored){}
    }
    @Override public void onReceive(Context c,Intent i){
        String action=i.getAction(),id=i.getStringExtra("id");
        if(Intent.ACTION_BOOT_COMPLETED.equals(action)||Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)||Intent.ACTION_TIME_CHANGED.equals(action)||Intent.ACTION_TIMEZONE_CHANGED.equals(action)||"android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED".equals(action)){
            SharedPreferences p=RoutineStore.prefs(c);SharedPreferences.Editor e=p.edit();for(String k:p.getAll().keySet())if(k.startsWith("alarm:"))e.remove(k);e.commit();schedule(c);return;
        }
        if(DAILY.equals(action)){schedule(c);return;}
        if(id==null)return;
        if(DONE.equals(action)||NOT_DONE.equals(action)){RoutineStore.mark(c,id,DONE.equals(action)?"DONE":"NOT_DONE");return;}
        if(!FIRE.equals(action)||!RoutineStore.prefs(c).getBoolean("reminders_enabled",false))return;
        if(Build.VERSION.SDK_INT>=33&&c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED){cancel(c,id);return;}
        for(JSONObject o:RoutineStore.today(c))if(id.equals(o.optString("id"))&&o.optBoolean("remind",true)&&"PENDING".equals(o.optString("status","PENDING"))){
            show(c,o);if(RoutineStore.prefs(c).getBoolean("watch_reminders_enabled",true))WatchReminder.send(c,o);long next=System.currentTimeMillis()+repeat(o)*60000L;
            RoutineStore.prefs(c).edit().putLong("alarm:"+id,next).commit();
            arm(c,next,intent(c,FIRE,id,PendingIntent.FLAG_UPDATE_CURRENT));return;
        }
        cancel(c,id);
    }
    public static void preview(Context c){JSONObject o=new JSONObject();RoutineStore.put(o,"id","preview");RoutineStore.put(o,"time","Test");RoutineStore.put(o,"title","Local reminder");RoutineStore.put(o,"detail","This notification was generated without internet.");show(c,o);if(RoutineStore.prefs(c).getBoolean("watch_reminders_enabled",true))WatchReminder.send(c,o);}
}
