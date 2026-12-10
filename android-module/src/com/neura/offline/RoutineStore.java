package com.neura.offline;
import android.content.*;
import org.json.*;
import java.text.SimpleDateFormat;
import java.util.*;
public final class RoutineStore {
    public static final String PREF="neura_offline_routines_v1";
    public static final String[] CATEGORIES={"Other","Exercise","Walk","Food","Juice","Water","Tablet"};
    public static String date(){return fmt(new Date(),"yyyy-MM-dd");}
    public static String now(){return fmt(new Date(),"yyyy-MM-dd HH:mm:ss");}
    public static String fmt(Date d,String p){return new SimpleDateFormat(p,Locale.US).format(d);}
    public static SharedPreferences prefs(Context c){return c.getSharedPreferences(PREF,0);}
    public static JSONArray read(Context c,String key){try{return new JSONArray(prefs(c).getString(key,"[]"));}catch(Exception e){throw new IllegalStateException("Invalid local routine data",e);}}
    public static void put(JSONObject o,String k,Object v){try{o.put(k,v);}catch(Exception e){throw new IllegalArgumentException(e);}}
    public static void write(Context c,String k,JSONArray a){if(!prefs(c).edit().putString(k,a.toString()).commit())throw new IllegalStateException("Local storage failed");}
    public static JSONObject copy(JSONObject j){try{return new JSONObject(j.toString());}catch(Exception e){throw new IllegalStateException(e);}}
    public static int weekday(String d){try{Calendar c=Calendar.getInstance();c.setTime(new SimpleDateFormat("yyyy-MM-dd",Locale.US).parse(d));return (c.get(Calendar.DAY_OF_WEEK)+5)%7;}catch(Exception e){throw new IllegalArgumentException(e);}}
    public static String status(JSONObject o){String s=o.optString("status","PENDING");if(!s.equals("PENDING"))return s.replace('_',' ');if(o.optString("day").compareTo(date())<0)return "UNRECORDED";return (o.optString("day")+" "+o.optString("time")).compareTo(now().substring(0,16))<0?"OVERDUE":"UPCOMING";}
    public static synchronized void seed(Context c){
        if(prefs(c).getBoolean("arogya_seed_v03",false)){migrateV05(c);migrateV09(c);return;}
        JSONArray old=read(c,"templates");if(old.length()==0){
            String[][] rows={
              {"04:00","Other","Wake + personal reading",""},
              {"04:30","Exercise","Tummy / core exercise","Stomach vacuum 5×10s · Leg raises 2×10 · Dead bug 2×8/side · Bird-dog 2×8/side · Bicycle crunches 2×10 · Plank 2×25s. Breathe freely — no breath-holding."},
              {"04:45","Water","Warm water (glass 1)","250–300 ml, after exercise"},
              {"05:00","Food","Nuts & seeds","Almonds 5–6 (8 g) + chia 1 tsp (5 g) + flax ½ tsp (4 g), soaked"},
              {"06:15","Water","Water (glass 2)","250 ml"},{"07:00","Food","Breakfast","Arogya meal slot — customize weekday meal"},
              {"07:15","Other","Leave for office",""},{"08:15","Walk","Morning walk","15–20 min, brisk easy pace"},
              {"09:00","Water","Water (glass 3)","250 ml"},{"10:30","Water","Water (glass 4)","250 ml"},
              {"11:30","Juice","Cucumber–radish juice","Cucumber ⅔ + white radish ⅓, chat masala, lemon, few mint leaves — 250 ml"},
              {"12:30","Water","Water (glass 5)","250 ml"},{"13:00","Food","Lunch","Arogya meal slot — customize weekday meal"},
              {"14:00","Walk","Afternoon walk","10–15 min after lunch"},{"14:45","Water","Water (glass 6)","250 ml"},
              {"15:45","Water","Water (glass 7)","250 ml"},{"16:45","Water","Water (glass 8)","250 ml"},
              {"17:00","Food","Evening snack","Sprouts (50 g) / roasted chana (30 g)"},{"18:00","Water","Water (glass 9)","250 ml"},
              {"18:30","Food","Fruit","Papaya (150 g) / apple (1) / guava (1) — not with milk"},
              {"19:15","Water","Water (glass 10)","250 ml — last big glass, ease off after 20:30"},
              {"20:15","Food","Dinner","Arogya meal slot — customize weekday meal"},{"20:40","Walk","After-dinner walk","10–15 min, gentle"},
              {"21:00","Other","Wind down & sleep","Lights low; no screens"}
            };
            String[] veg={"bottle gourd (lauki)","ivy gourd (tindora)","beetroot–carrot","ridge gourd (turai)","cabbage","french beans & carrot","bottle gourd (lauki)"};
            String[] dal={"moong","masoor","moong","masoor","moong","masoor","moong"};
            for(int i=0;i<rows.length;i++){
                String[] r=rows[i];boolean rotates=i==3||i==5||i==12||i==17||i==21;
                for(int d=0;d<(rotates?7:1);d++){
                    JSONObject t=new JSONObject();String detail=r[3];
                    if(i==3&&d>=5)detail+=" + walnut 1–2 (6 g)";
                    if(i==5)detail=d==5?"Idli (3, ~150 g) + sambar (moong, 150 ml) + coconut–mint chutney (30 g)":(d==6?"2 jowar roti (60 g) + ":"2 chapati (atta 60 g) + ")+veg[d]+" sabzi (150 g)";
                    if(i==12)detail="Rice (cooked 150 g) + "+(d==6?"Protein (2) if needed, else ":"")+dal[d]+" dal (100 g) + "+veg[d]+" sabzi (100 g) + cucumber salad (100 g)";
                    if(i==17)detail=d>=5?"Sprouts (50 g) / roasted chana (30 g)":"Roasted chana (30 g) OR sprouts (50 g)";
                    if(i==21)detail="2 chapati (atta 60 g) + "+(d==1?"Protein (2) if needed, else ":"")+dal[d]+" dal (50 g) + "+veg[d]+" sabzi (100 g) + milk OR buttermilk (200 ml — his choice)";
                    put(t,"id","arogya-seed-"+i+(rotates?"-"+d:""));put(t,"title",r[2]);put(t,"time",r[0]);put(t,"category",r[1]);put(t,"detail",detail);put(t,"days",rotates?1<<d:i==6?31:i==19?96:127);put(t,"remind",i!=6);put(t,"repeat",2);put(t,"advance","Water".equals(r[1])?0:4);old.put(t);
                }
            }
            write(c,"templates",old);
        }
        SharedPreferences.Editor edit=prefs(c).edit().putBoolean("arogya_seed_v03",true);if(!prefs(c).contains("reminders_enabled"))edit.putBoolean("reminders_enabled",true).putLong("reminders_since",System.currentTimeMillis());edit.commit();migrateV05(c);migrateV09(c);
    }
    // Apply only the approved built-in schedule changes; do not rewrite recorded days.
    private static void migrateV09(Context c){
        SharedPreferences p=prefs(c);if(p.getBoolean("v09_schedule_migration",false))return;
        JSONArray ts=read(c,"templates");
        for(int i=0;i<ts.length();i++){
            JSONObject t=ts.optJSONObject(i);if(t==null)continue;
            String id=t.optString("id"),title=t.optString("title");
            if(id.equals("arogya-seed-1")&&title.equalsIgnoreCase("Tummy / core exercise"))put(t,"title","Core exercise");
            if(!"Water".equals(t.optString("category")))continue;
            switch(id){
                case "arogya-seed-15":put(t,"time","15:15");break;
                case "arogya-seed-16":put(t,"time","16:00");break;
                case "arogya-seed-18":put(t,"time","16:45");break;
                case "arogya-seed-20":put(t,"time","17:30");break;
            }
        }
        // Today's pending rows will be reconciled by forDate; acknowledged rows stay intact.
        if(!p.edit().putString("templates",ts.toString()).putBoolean("v09_schedule_migration",true).commit())throw new IllegalStateException("Schedule migration failed");
    }
    private static void migrateV05(Context c){
        SharedPreferences p=prefs(c);if(p.getBoolean("v05_repeat_migration",false))return;
        JSONArray templates=read(c,"templates");SharedPreferences.Editor e=p.edit();
        for(int i=0;i<templates.length();i++){JSONObject t=templates.optJSONObject(i);if(t==null)continue;put(t,"repeat",2);put(t,"advance","Water".equals(t.optString("category"))?0:4);}
        e.putString("templates",templates.toString());
        String key="day:"+date();JSONArray rows=read(c,key);
        for(int i=0;i<rows.length();i++){JSONObject o=rows.optJSONObject(i);if(o!=null&&"PENDING".equals(o.optString("status","PENDING"))){put(o,"repeat",2);put(o,"advance","Water".equals(o.optString("category"))?0:4);}}
        if(rows.length()>0)e.putString(key,rows.toString());
        // Preserve existing historical records. Start reliable calendar snapshots at migration, not guessed past dates.
        e.putBoolean("v05_repeat_migration",true).putString("snapshot_through",date()).commit();
    }
    public static synchronized ArrayList<JSONObject> planned(Context c,String day){
        seed(c);ArrayList<JSONObject> rows=new ArrayList<>();JSONArray ts=read(c,"templates");
        for(int i=0;i<ts.length();i++){JSONObject t=ts.optJSONObject(i);if(t==null||t.optBoolean("archived"))continue;String one=t.optString("one_date");if(one.isEmpty()?(t.optInt("days")&(1<<weekday(day)))==0:!one.equals(day))continue;
            JSONObject o=copy(t);put(o,"day",day);put(o,"status","PENDING");rows.add(o);}
        Collections.sort(rows,(a,b)->a.optString("time").compareTo(b.optString("time")));return rows;
    }
    public static synchronized ArrayList<JSONObject> today(Context c){
        seed(c);String last=prefs(c).getString("snapshot_through",date()),today=date();
        try{SimpleDateFormat f=new SimpleDateFormat("yyyy-MM-dd",Locale.US);Calendar cal=Calendar.getInstance();cal.setTime(f.parse(last));cal.add(Calendar.DAY_OF_YEAR,1);int n=0;
            while(fmt(cal.getTime(),"yyyy-MM-dd").compareTo(today)<0&&n<3660){String d=fmt(cal.getTime(),"yyyy-MM-dd");snapshot(c,d);cal.add(Calendar.DAY_OF_YEAR,1);n++;}
            if(fmt(cal.getTime(),"yyyy-MM-dd").compareTo(today)>=0)prefs(c).edit().putString("snapshot_through",today).commit();
        }catch(Exception ignored){}
        return forDate(c,today);
    }
    private static void snapshot(Context c,String day){
        if(prefs(c).contains("day:"+day))return;
        JSONArray rows=new JSONArray();for(JSONObject t:planned(c,day)){JSONObject o=occurrence(t,day);put(o,"status","PENDING");put(o,"coverage","Reconstructed from saved plan; no completion recorded");rows.put(o);}write(c,"day:"+day,rows);
    }
    private static JSONObject occurrence(JSONObject t,String day){
        JSONObject o=copy(t);String detail=t.optString("detail");if("Tablet".equals(t.optString("category"))){String dose=t.optString("dose"),timing=t.optString("timing");detail=(dose.isEmpty()?"":dose+" · ")+(timing.isEmpty()?"":timing+" · ")+detail;}else if("Water".equals(t.optString("category"))&&!t.optString("quantity").isEmpty()){detail=t.optString("quantity")+" ml"+(detail.isEmpty()?"":" · "+detail);}
        put(o,"detail",detail);put(o,"template",t.optString("id"));put(o,"id",UUID.randomUUID().toString());put(o,"day",day);put(o,"status","PENDING");return o;
    }
    // A plan edit changes today's unfinished occurrence, even after the original due time.
    // Historical days and explicitly acknowledged occurrences are immutable under plan edits.
    private static boolean sameSchedule(JSONObject a,JSONObject b){
        for(String k:new String[]{"title","time","category","detail","dose","timing","quantity","one_date"})
            if(!a.optString(k).equals(b.optString(k)))return false;
        return a.optBoolean("remind",true)==b.optBoolean("remind",true)
            &&ReminderAlarm.repeat(a)==ReminderAlarm.repeat(b)
            &&ReminderAlarm.advance(a)==ReminderAlarm.advance(b);
    }
    public static synchronized ArrayList<JSONObject> forDate(Context c,String day){
        seed(c);String key="day:"+day;JSONArray old=read(c,key);
        if(day.equals(date())){
            LinkedHashMap<String,JSONObject> desired=new LinkedHashMap<>();
            for(JSONObject t:planned(c,day))desired.put(t.optString("id"),t);
            HashSet<String> seen=new HashSet<>();
            JSONArray reconciled=new JSONArray();ArrayList<String> cancel=new ArrayList<>();boolean changed=false;
            // Explicit completion takes precedence over any duplicate pending occurrence.
            for(int i=0;i<old.length();i++){JSONObject o=old.optJSONObject(i);if(o!=null&&!o.optBoolean("cancelled")&&!"PENDING".equals(o.optString("status","PENDING")))seen.add(o.optString("template"));}
            for(int i=0;i<old.length();i++){
                JSONObject o=old.optJSONObject(i);if(o==null){changed=true;continue;}
                if(!"PENDING".equals(o.optString("status","PENDING"))||o.optBoolean("cancelled")){reconciled.put(o);continue;}
                String template=o.optString("template");JSONObject t=desired.get(template);
                if(t==null||seen.contains(template)){cancel.add(o.optString("id"));changed=true;continue;}
                seen.add(template);JSONObject fresh=occurrence(t,day);
                if(sameSchedule(o,fresh)){reconciled.put(o);continue;}
                // A new occurrence ID invalidates already queued broadcasts and notification actions.
                cancel.add(o.optString("id"));
                JSONArray history=o.optJSONArray("history");if(history==null)history=new JSONArray();
                JSONObject audit=new JSONObject();put(audit,"status","RESCHEDULED");put(audit,"recorded_at",now());put(audit,"old_time",o.optString("time"));put(audit,"new_time",fresh.optString("time"));history.put(audit);
                put(fresh,"history",history);put(fresh,"rescheduled_at",now());reconciled.put(fresh);changed=true;
            }
            for(Map.Entry<String,JSONObject> entry:desired.entrySet())if(!seen.contains(entry.getKey())){reconciled.put(occurrence(entry.getValue(),day));changed=true;}
            if(changed){write(c,key,reconciled);for(String id:cancel)ReminderAlarm.cancel(c,id);}
            old=reconciled;
        }
        ArrayList<JSONObject> result=new ArrayList<>();for(int i=0;i<old.length();i++){JSONObject o=old.optJSONObject(i);if(o!=null&&!o.optBoolean("cancelled"))result.add(o);}
        Collections.sort(result,(a,b)->{int v=a.optString("time").compareTo(b.optString("time"));return v==0?a.optString("id").compareTo(b.optString("id")):v;});return result;
    }
    public static synchronized void save(Context c,JSONObject t){
        today(c);
        JSONArray old=read(c,"templates"),next=new JSONArray();boolean found=false;
        for(int i=0;i<old.length();i++){JSONObject o=old.optJSONObject(i);if(o.optString("id").equals(t.optString("id"))){next.put(t);found=true;}else next.put(o);}
        if(!found)next.put(t);write(c,"templates",next);
        // Reconcile immediately with the saved plan. The same reconciliation also repairs stale v0.5/v0.6 records on upgrade.
        today(c);ReminderAlarm.schedule(c);
    }
    public static synchronized void mark(Context c,String id,String status){mark(c,id,status,null);}
    public static synchronized void mark(Context c,String id,String status,String completed){
        if(!Arrays.asList("PENDING","DONE","NOT_DONE").contains(status))return;
        String k=null;JSONArray a=null;int found=-1;TreeSet<String> keys=new TreeSet<>(prefs(c).getAll().keySet());for(String key:keys.descendingSet()){if(!key.startsWith("day:"))continue;JSONArray ar=read(c,key);for(int j=0;j<ar.length();j++){JSONObject o=ar.optJSONObject(j);if(o!=null&&o.optString("id").equals(id)){k=key;a=ar;found=j;break;}}if(found>=0)break;}if(found<0){ReminderAlarm.cancel(c,id);return;}
        {JSONObject o=a.optJSONObject(found);
            put(o,"status",status);put(o,"recorded_at",now());put(o,"completed_at","DONE".equals(status)?(completed==null?now():completed):"");
            JSONArray h=o.optJSONArray("history");if(h==null)h=new JSONArray();JSONObject e=new JSONObject();put(e,"status",status);put(e,"recorded_at",now());put(e,"completed_at",o.optString("completed_at"));h.put(e);put(o,"history",h);
        }write(c,k,a);ReminderAlarm.cancel(c,id);ReminderAlarm.schedule(c);
    }
}
