package com.neura.offline;
import android.content.*;
import org.json.JSONObject;
import java.lang.reflect.*;
public final class WatchReminder {
    public static boolean send(Context c, JSONObject o){return send(c,o,false);}
    public static boolean send(Context c, JSONObject o, boolean early){
        if (RoutineStore.prefs(c).getBoolean("external_watch_mode",false)) {
            save(c,"External watch mode: phone notification forwarding only; delivery not confirmed"); return false;
        }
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
            if(WatchIcons.trySend(c,o,early,service)){save(c,"Custom category notification queued (watch display not confirmed)");return true;}
            String style=RoutineStore.prefs(c).getString("watch_text_style","plain");
            String text=TaskVisuals.watchText(o,early,style);
            boolean queued=Boolean.TRUE.equals(api.getMethod("sendMessage",String.class,int.class).invoke(service,text,type));
            result=queued?"Queued watch reminder ["+style+"] (delivery not confirmed)":"BLE queue rejected message";
            save(c,result);return queued;
        }catch(Exception e){save(c,"Watch reminder failed: "+e.getClass().getSimpleName());return false;}
    }
    private static void save(Context c,String text){RoutineStore.prefs(c).edit().putString("watch_reminder_result",RoutineStore.now()+" "+text).apply();}
}
