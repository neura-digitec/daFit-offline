package com.neura.offline;
import android.content.*;
import android.net.Uri;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
public final class RoutineBackup {
    private static boolean allowed(String k){return k.equals("templates")||k.equals("contacts")||k.startsWith("day:")||Arrays.asList("arogya_seed_v03","v05_repeat_migration","v09_schedule_migration","snapshot_through","reminder_sound","reminder_sound_uri","preview_enabled","preview_minutes","automatic_monthly","watch_reminders_enabled","reminders_enabled","reminders_since").contains(k);}
    public static void save(Context c,Uri uri)throws Exception{
        JSONObject root=new JSONObject(),data=new JSONObject();root.put("format","DaFitRoutineBackup1");
        for(Map.Entry<String,?> e:RoutineStore.prefs(c).getAll().entrySet())if(allowed(e.getKey()))data.put(e.getKey(),e.getValue());
        root.put("records",data);
        try(OutputStream out=c.getContentResolver().openOutputStream(uri)){if(out==null)throw new IOException("Cannot open backup destination");out.write(root.toString().getBytes(StandardCharsets.UTF_8));}
    }
    public static void restore(Context c,Uri uri)throws Exception{
        ByteArrayOutputStream buffer=new ByteArrayOutputStream();try(InputStream in=c.getContentResolver().openInputStream(uri)){if(in==null)throw new IOException("Cannot open backup");byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(buffer.size()+n>32*1024*1024)throw new IOException("Backup too large");buffer.write(b,0,n);}}
        JSONObject root=new JSONObject(buffer.toString("UTF-8"));if(!"DaFitRoutineBackup1".equals(root.optString("format")))throw new IOException("Not a Da Fit routine backup");JSONObject data=root.getJSONObject("records");
        if(!data.has("templates"))throw new IOException("Backup has no schedules");
        Iterator<String> keys=data.keys();while(keys.hasNext()){String k=keys.next();if(!allowed(k))throw new IOException("Unsupported backup field");Object o=data.get(k);if(k.startsWith("day:")||k.equals("templates")||k.equals("contacts")){if(!(o instanceof String))throw new IOException("Invalid routine record");JSONArray arr=new JSONArray((String)o);for(int i=0;i<arr.length();i++)if(!(arr.get(i) instanceof JSONObject))throw new IOException("Invalid record entry");}else if(!(o instanceof String||o instanceof Boolean||o instanceof Number))throw new IOException("Invalid setting");}
        SharedPreferences p=RoutineStore.prefs(c);for(String k:p.getAll().keySet())if(k.startsWith("alarm:"))ReminderAlarm.cancel(c,k.substring(6));SharedPreferences.Editor editor=p.edit();for(String k:p.getAll().keySet())if(allowed(k)||k.startsWith("alarm:"))editor.remove(k);
        keys=data.keys();while(keys.hasNext()){String k=keys.next();Object v=data.get(k);if(v instanceof String)editor.putString(k,(String)v);else if(v instanceof Boolean)editor.putBoolean(k,(Boolean)v);else if(k.equals("reminders_since"))editor.putLong(k,((Number)v).longValue());else editor.putInt(k,((Number)v).intValue());}
        if(!editor.commit())throw new IOException("Could not save restored records");ReminderAlarm.schedule(c);
    }
}
