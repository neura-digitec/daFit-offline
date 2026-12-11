package com.neura.offline;
import android.content.Context;
import java.util.*;
public final class ExternalHealthSummary {
    private ExternalHealthSummary(){}
    // Only sum nonoverlapping intervals from a single origin. Never merge competing sources.
    public static String describe(ExternalHealth.Result data){
        StringBuilder out=new StringBuilder();
        for(String type:new String[]{"STEPS","DISTANCE","ACTIVE_CALORIES_BURNED","TOTAL_CALORIES_BURNED","SLEEP","HEART_RATE","OXYGEN_SATURATION","BLOOD_PRESSURE","HEART_RATE_VARIABILITY","BODY_TEMPERATURE","RESPIRATORY_RATE","EXERCISE"}){
            List<String[]> rows=new ArrayList<>();for(String[] r:data.rows)if(type.equals(r[0]))rows.add(r);
            if(rows.isEmpty())continue;
            rows.sort((a,b)->java.time.ZonedDateTime.parse(a[1]).toInstant().compareTo(java.time.ZonedDateTime.parse(b[1]).toInstant()));
            String[] last=rows.get(rows.size()-1);
            out.append(type.replace('_',' ')).append(": ");
            if(Arrays.asList("STEPS","DISTANCE","ACTIVE_CALORIES_BURNED","TOTAL_CALORIES_BURNED").contains(type)){
                // Full intervals may cross day boundaries. Display their latest raw value, not a false daily total.
                out.append(last[5]).append(" ").append(last[6]).append(" (latest interval)");
            }else out.append(last[5]).append(" ").append(last[6]).append(" (latest record)");
            out.append(" · ").append(last[3]).append("\n");
        }
        return out.length()==0?"No permitted records available":out.toString();
    }
}
