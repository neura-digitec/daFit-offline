package com.neura.offline;
import android.content.*;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
public final class SeedImport {
    public static synchronized void ensure(Context c,SharedPreferences p){
        if(p.getBoolean("arogya_seed_v1",false))return;
        try(InputStream in=c.getAssets().open("neura_arogya_schedule.json")){
            ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[4096];int n;
            while((n=in.read(buf))!=-1)out.write(buf,0,n);
            JSONArray seed=new JSONArray(out.toString("UTF-8"));
            JSONArray existing=new JSONArray(p.getString("templates","[]"));
            HashSet<String> keys=new HashSet<>();
            for(int i=0;i<existing.length();i++){JSONObject x=existing.getJSONObject(i);keys.add(x.optString("id"));keys.add(x.optString("time")+"|"+x.optString("title")+"|"+x.optInt("days"));}
            for(int i=0;i<seed.length();i++){JSONObject x=seed.getJSONObject(i);if(!keys.contains(x.optString("id"))&&!keys.contains(x.optString("time")+"|"+x.optString("title")+"|"+x.optInt("days")))existing.put(x);}
            p.edit().putString("templates",existing.toString()).putBoolean("arogya_seed_v1",true).commit();
        }catch(Exception e){android.util.Log.w("NeuraRoutine","Seed import unavailable",e);}
    }
}
