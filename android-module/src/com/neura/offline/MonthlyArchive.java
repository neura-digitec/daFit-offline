package com.neura.offline;
import android.content.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
public final class MonthlyArchive {
    private static final AtomicBoolean running=new AtomicBoolean(false);
    public static void maybe(Context c){maybe(c,null);}
    public static void maybe(Context c,Runnable finish){
        Context app=c.getApplicationContext();SharedPreferences p=RoutineStore.prefs(app);
        Calendar cal=Calendar.getInstance();cal.set(Calendar.DAY_OF_MONTH,1);cal.add(Calendar.MONTH,-1);String month=RoutineStore.fmt(cal.getTime(),"yyyy-MM");
        if(!p.getBoolean("automatic_monthly",true)||p.getBoolean("archived:"+month,false)||!running.compareAndSet(false,true)){if(finish!=null)finish.run();return;}
        new Thread(()->{try{
            // Archive only a completed month for which the routine or health source contains records.
            boolean present=false;for(String key:p.getAll().keySet())if(key.startsWith("day:"+month+"-")){present=true;break;}
            if(!present){return;}
            String files=RoutineReports.export(app,p,month);
            p.edit().putBoolean("archived:"+month,true).putString("archive_result",files).apply();
        }catch(Exception e){p.edit().putString("archive_result","Automatic export failed: "+e.getClass().getSimpleName()).apply();}
        finally{running.set(false);if(finish!=null)finish.run();}},"routine-monthly-archive").start();
    }
}
