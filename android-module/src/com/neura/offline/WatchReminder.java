package com.neura.offline;
import android.content.*;
import org.json.JSONObject;
import java.lang.reflect.*;
public final class WatchReminder {
    public static boolean send(Context c, JSONObject o){
        String result;
        try {
            Class<?> ek=Class.forName("com.android.mltcode.paycertificationapi.EK");
            Object connection=ek.getMethod("getInstance").invoke(null);
            if(!Boolean.TRUE.equals(ek.getMethod("isConnected").invoke(connection))) {
                result="Watch disconnected"; save(c,result); return false;
            }
            Class<?> types=Class.forName("com.crrepa.ble.conn.type.CRPBleMessageType");
            int type=types.getField("MESSAGE_OTHER").getInt(null);
            Class<?> api=Class.forName("com.android.mltcode.paycertificationapi.aD");
            Object service=api.getMethod("getInstance").invoke(null);
            String text=o.optString("time")+" "+o.optString("title");
            String detail=o.optString("detail");if(!detail.isEmpty())text+="\n"+detail;
            boolean queued=Boolean.TRUE.equals(api.getMethod("sendMessage",String.class,int.class).invoke(service,text,type));
            result=queued?"Queued to existing BLE connection (delivery not confirmed)":"BLE queue rejected message";
            save(c,result);return queued;
        }catch(Exception e){save(c,"Watch reminder failed: "+e.getClass().getSimpleName());return false;}
    }
    private static void save(Context c,String text){RoutineStore.prefs(c).edit().putString("watch_reminder_result",RoutineStore.now()+" "+text).apply();}
}
