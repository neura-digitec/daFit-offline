package com.neura.offline;
import android.app.Activity;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.*;
import android.health.connect.*;
import android.health.connect.datatypes.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;

public final class ExternalHealth {
    public static final String FASTRACK="com.titan.fastrack.reflex";
    public static final String[] TYPES={"STEPS","DISTANCE","EXERCISE","ACTIVE_CALORIES_BURNED","TOTAL_CALORIES_BURNED","SLEEP","BLOOD_PRESSURE","BODY_TEMPERATURE","HEART_RATE","HEART_RATE_VARIABILITY","OXYGEN_SATURATION","RESPIRATORY_RATE"};
    public static String permission(String type){return "android.permission.health.READ_"+type;}
    public static boolean available(Context c){return Build.VERSION.SDK_INT>=34 && Api.available(c);}
    public static void request(Activity a){if(!available(a))return;ArrayList<String> p=new ArrayList<>();for(String t:TYPES)if(a.checkSelfPermission(permission(t))!=PackageManager.PERMISSION_GRANTED)p.add(permission(t));if(!p.isEmpty())a.requestPermissions(p.toArray(new String[0]),191);}
    public static final class Result {
        public final List<String[]> rows=new ArrayList<>();
        public final List<String[]> status=new ArrayList<>();
    }
    public static Result read(Context c,String from,String to){
        if(!available(c)){Result r=new Result();r.status.add(new String[]{"Health Connect","Unavailable (Android 14+ required)"});return r;}
        return Api.read(c,from,to);
    }
    @android.annotation.TargetApi(34)
    private static final class Api {
        static boolean available(Context c){return c.getSystemService(HealthConnectManager.class)!=null;}
        static Result read(Context c,String from,String to){
            Result result=new Result();
            ZoneId zone=ZoneId.systemDefault();
            Instant start=LocalDate.parse(from).atStartOfDay(zone).toInstant(),end=LocalDate.parse(to).plusDays(1).atStartOfDay(zone).toInstant();
            String source=RoutineStore.prefs(c).getString("external_health_source",FASTRACK);
            HealthConnectManager manager=c.getSystemService(HealthConnectManager.class);
            Class<?>[] classes={StepsRecord.class,DistanceRecord.class,ExerciseSessionRecord.class,ActiveCaloriesBurnedRecord.class,TotalCaloriesBurnedRecord.class,SleepSessionRecord.class,BloodPressureRecord.class,BodyTemperatureRecord.class,HeartRateRecord.class,HeartRateVariabilityRmssdRecord.class,OxygenSaturationRecord.class,RespiratoryRateRecord.class};
            for(int i=0;i<TYPES.length;i++){
                String t=TYPES[i];
                if(c.checkSelfPermission(permission(t))!=PackageManager.PERMISSION_GRANTED){result.status.add(new String[]{t,"Permission not granted"});continue;}
                try{int n=readType(manager,classes[i].asSubclass(android.health.connect.datatypes.Record.class),t,start,end,zone,source,result);result.status.add(new String[]{t,n+" records; raw source values, not combined totals"});}
                catch(Exception e){result.status.add(new String[]{t,"Unavailable or incomplete: "+e.getClass().getSimpleName()});}
            }
            return result;
        }
        static <T extends android.health.connect.datatypes.Record> int readType(HealthConnectManager manager,Class<T> type,String name,Instant start,Instant end,ZoneId zone,String source,Result out)throws Exception{
            long token=-1; Set<Long> tokens=new HashSet<>();Set<String> ids=new HashSet<>();int count=0;
            ArrayList<String[]> pending=new ArrayList<>();
            do{
                ReadRecordsRequestUsingFilters.Builder<T> b=new ReadRecordsRequestUsingFilters.Builder<>(type).setTimeRangeFilter(new TimeInstantRangeFilter.Builder().setStartTime(start).setEndTime(end).build()).setPageSize(500);
                if(!"all".equals(source)&&!"phone".equals(source))b.addDataOrigins(new DataOrigin.Builder().setPackageName(source).build());
                if(token!=-1)b.setPageToken(token);
                CompletableFuture<ReadRecordsResponse<T>> future=new CompletableFuture<>();
                manager.readRecords(b.build(),Runnable::run,new OutcomeReceiver<ReadRecordsResponse<T>,HealthConnectException>(){
                    public void onResult(ReadRecordsResponse<T> response){future.complete(response);}
                    public void onError(HealthConnectException error){future.completeExceptionally(error);}
                });
                ReadRecordsResponse<T> response=future.get(25,TimeUnit.SECONDS);
                for(T r:response.getRecords()){
                    String origin=r.getMetadata().getDataOrigin().getPackageName(),id=r.getMetadata().getId();
                    if("phone".equals(source)){if(r.getMetadata().getDevice()==null||r.getMetadata().getDevice().getType()!=Device.DEVICE_TYPE_PHONE)continue;}else if(!"all".equals(source)&&!source.equals(origin))continue;
                    if(!ids.add(origin+"|"+id))continue;
                    Instant a=r instanceof IntervalRecord?((IntervalRecord)r).getStartTime():((InstantRecord)r).getTime();
                    Instant z=r instanceof IntervalRecord?((IntervalRecord)r).getEndTime():a;
                    if(r instanceof IntervalRecord){if(!z.isAfter(start)||!a.isBefore(end))continue;}else if(a.isBefore(start)||!a.isBefore(end))continue; // keep overlapping sessions with original boundaries
                    if(r instanceof HeartRateRecord){
                        for(HeartRateRecord.HeartRateSample sample:((HeartRateRecord)r).getSamples())if(!sample.getTime().isBefore(start)&&sample.getTime().isBefore(end))pending.add(row(name,sample.getTime(),sample.getTime(),zone,origin,id,Long.toString(sample.getBeatsPerMinute()),"bpm"));
                    }else if(r instanceof SleepSessionRecord){
                        pending.add(row(name,a,z,zone,origin,id,Long.toString(Duration.between(a,z).toMinutes()),"session minutes"));
                        for(SleepSessionRecord.Stage stage:((SleepSessionRecord)r).getStages())pending.add(row("SLEEP_STAGE",stage.getStartTime(),stage.getEndTime(),zone,origin,id,Integer.toString(stage.getType()),"Android stage code"));
                    }else{String[] value=value(r,a,z);pending.add(row(name,a,z,zone,origin,id,value[0],value[1]));}
                    count++;
                    if(pending.size()>100000)throw new IllegalStateException("Range too large");
                }
                token=response.getNextPageToken();if(token!=-1&&!tokens.add(token))throw new IllegalStateException("Repeated page token");
            }while(token!=-1);
            out.rows.addAll(pending);return count;
        }
        static String[] row(String type,Instant a,Instant z,ZoneId zone,String source,String id,String value,String unit){return new String[]{type,a.atZone(zone).toString(),z.atZone(zone).toString(),source,id,value,unit};}
        static String[] value(android.health.connect.datatypes.Record r,Instant a,Instant z){
            if(r instanceof StepsRecord)return v(((StepsRecord)r).getCount(),"steps");
            if(r instanceof DistanceRecord)return v(((DistanceRecord)r).getDistance().getInMeters(),"m");
            if(r instanceof ActiveCaloriesBurnedRecord)return v(((ActiveCaloriesBurnedRecord)r).getEnergy().getInCalories()/1000,"kcal");
            if(r instanceof TotalCaloriesBurnedRecord)return v(((TotalCaloriesBurnedRecord)r).getEnergy().getInCalories()/1000,"kcal");
            if(r instanceof ExerciseSessionRecord)return v(((ExerciseSessionRecord)r).getExerciseType(),"Android exercise type code");
            if(r instanceof BloodPressureRecord){BloodPressureRecord b=(BloodPressureRecord)r;return new String[]{b.getSystolic().getInMillimetersOfMercury()+"/"+b.getDiastolic().getInMillimetersOfMercury(),"mmHg"};}
            if(r instanceof BodyTemperatureRecord)return v(((BodyTemperatureRecord)r).getTemperature().getInCelsius(),"C");
            if(r instanceof HeartRateVariabilityRmssdRecord)return v(((HeartRateVariabilityRmssdRecord)r).getHeartRateVariabilityMillis(),"ms RMSSD");
            if(r instanceof OxygenSaturationRecord)return v(((OxygenSaturationRecord)r).getPercentage().getValue(),"%");
            if(r instanceof RespiratoryRateRecord)return v(((RespiratoryRateRecord)r).getRate(),"breaths/min");
            throw new IllegalArgumentException("Unknown record type");
        }
        static String[] v(double n,String unit){return new String[]{Double.toString(n),unit};}
    }
}
