package com.neura.offline;

import android.content.*;
import android.graphics.*;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.zip.*;

public final class RoutineReports {
    private static final String[] HEAD={"Date","Day","Scheduled","Category","Task / tablet","Details","Status","Completed at","Recorded at"};
    private interface Writer {void write(OutputStream out) throws Exception;}
    private static class Sheet {
        String name; ArrayList<String[]> rows=new ArrayList<>();
        Sheet(String name,String[] head){this.name=name;rows.add(head);}
    }
    private static String clean(String s){
        StringBuilder b=new StringBuilder();
        for(int i=0;i<s.length();i++){
            char c=s.charAt(i);
            if(c<32 && c!=9 && c!=10 && c!=13)continue;
            switch(c){case '&':b.append("&amp;");break;case '<':b.append("&lt;");break;case '>':b.append("&gt;");break;case '"':b.append("&quot;");break;default:b.append(c);}
        }return b.toString();
    }
    private static String col(int i){String s="";for(i++;i>0;i=(i-1)/26)s=(char)('A'+(i-1)%26)+s;return s;}
    private static void entry(ZipOutputStream z,String n,String s)throws IOException{z.putNextEntry(new ZipEntry(n));z.write(s.getBytes(StandardCharsets.UTF_8));z.closeEntry();}
    private static final String XML="<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>";
    private static final String NS="http://schemas.openxmlformats.org/spreadsheetml/2006/main";
    private static void xlsx(OutputStream out,List<Sheet> sheets)throws IOException{
        ZipOutputStream z=new ZipOutputStream(out);
        StringBuilder types=new StringBuilder(XML+"<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\"><Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/><Default Extension=\"xml\" ContentType=\"application/xml\"/><Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/><Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>");
        StringBuilder wb=new StringBuilder(XML+"<workbook xmlns=\""+NS+"\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\"><sheets>");
        StringBuilder rel=new StringBuilder(XML+"<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">");
        for(int i=1;i<=sheets.size();i++){
            types.append("<Override PartName=\"/xl/worksheets/sheet"+i+".xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>");
            wb.append("<sheet name=\""+clean(sheets.get(i-1).name)+"\" sheetId=\""+i+"\" r:id=\"rId"+i+"\"/>");
            rel.append("<Relationship Id=\"rId"+i+"\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet"+i+".xml\"/>");
        }
        rel.append("<Relationship Id=\"rId"+(sheets.size()+1)+"\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/></Relationships>");
        entry(z,"[Content_Types].xml",types.append("</Types>").toString());
        entry(z,"_rels/.rels",XML+"<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/></Relationships>");
        entry(z,"xl/workbook.xml",wb.append("</sheets></workbook>").toString());
        entry(z,"xl/_rels/workbook.xml.rels",rel.toString());
        entry(z,"xl/styles.xml",XML+"<styleSheet xmlns=\""+NS+"\"><fonts count=\"2\"><font><sz val=\"11\"/><name val=\"Calibri\"/></font><font><b/><color rgb=\"FFFFFFFF\"/><sz val=\"11\"/><name val=\"Calibri\"/></font></fonts><fills count=\"3\"><fill><patternFill patternType=\"none\"/></fill><fill><patternFill patternType=\"gray125\"/></fill><fill><patternFill patternType=\"solid\"><fgColor rgb=\"FF007D75\"/><bgColor indexed=\"64\"/></patternFill></fill></fills><borders count=\"1\"><border/></borders><cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs><cellXfs count=\"2\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/><xf numFmtId=\"0\" fontId=\"1\" fillId=\"2\" borderId=\"0\" xfId=\"0\" applyFont=\"1\" applyFill=\"1\"/></cellXfs><cellStyles count=\"1\"><cellStyle name=\"Normal\" xfId=\"0\" builtinId=\"0\"/></cellStyles></styleSheet>");
        for(int i=0;i<sheets.size();i++){
            Sheet s=sheets.get(i);int n=s.rows.get(0).length;
            StringBuilder b=new StringBuilder(XML+"<worksheet xmlns=\""+NS+"\"><sheetViews><sheetView workbookViewId=\"0\"><pane ySplit=\"1\" topLeftCell=\"A2\" activePane=\"bottomLeft\" state=\"frozen\"/></sheetView></sheetViews><cols>");
            for(int c=0;c<n;c++)b.append("<col min=\""+(c+1)+"\" max=\""+(c+1)+"\" width=\""+(s.name.equals("Task Calendar")?(c<4?25:14):(c==4||c==5?32:21))+"\" customWidth=\"1\"/>");
            b.append("</cols><sheetData>");
            for(int r=0;r<s.rows.size();r++){
                b.append("<row r=\""+(r+1)+"\">");String[] row=s.rows.get(r);
                for(int c=0;c<row.length;c++)b.append("<c r=\""+col(c)+(r+1)+"\" t=\"inlineStr\""+(r==0?" s=\"1\"":"")+"><is><t xml:space=\"preserve\">"+clean(row[c])+"</t></is></c>");
                b.append("</row>");
            }
            b.append("</sheetData><autoFilter ref=\"A1:"+col(n-1)+s.rows.size()+"\"/></worksheet>");
            entry(z,"xl/worksheets/sheet"+(i+1)+".xml",b.toString());
        }
        z.finish();z.flush();
    }
    private static String date(Date d){return new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(d);}
    private static Date parseDay(String d)throws Exception{if(!d.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}"))throw new IllegalArgumentException("Use YYYY-MM-DD");SimpleDateFormat f=new SimpleDateFormat("yyyy-MM-dd",Locale.US);f.setLenient(false);return f.parse(d);}
    private static String weekday(String d)throws Exception{return new SimpleDateFormat("EEEE",Locale.US).format(new SimpleDateFormat("yyyy-MM-dd",Locale.US).parse(d));}
    private static List<Sheet> gather(Context context,SharedPreferences prefs,String from,String to)throws Exception{
        Sheet summary=new Sheet("Summary",new String[]{"Item","Value"});
        Sheet daily=new Sheet("Daily Overview",new String[]{"Date","Day","Recorded occurrences","Done","Not Done","Pending"});
        Sheet tasks=new Sheet("Daily Tasks",HEAD), tablets=new Sheet("Tablets",HEAD), water=new Sheet("Water",HEAD);
        Calendar cal=Calendar.getInstance();cal.setTime(parseDay(from));ArrayList<String> dates=new ArrayList<>();while(date(cal.getTime()).compareTo(to)<=0){dates.add(date(cal.getTime()));if(dates.size()>3660)throw new IllegalArgumentException("Choose a range of at most 3660 days");cal.add(Calendar.DAY_OF_YEAR,1);}int days=dates.size();if(days==0)throw new IllegalArgumentException("From date must precede To date");
        String[] ch=new String[4+days];ch[0]="Scheduled";ch[1]="Category";ch[2]="Task";ch[3]="Details";
        for(int i=1;i<=days;i++){ch[i+3]=dates.get(i-1)+" "+new SimpleDateFormat("EEE",Locale.US).format(parseDay(dates.get(i-1)));}
        Sheet calendar=new Sheet("Task Calendar",ch), medCalendar=new Sheet("Medicine Calendar",ch.clone());
        LinkedHashMap<String,String[]> grid=new LinkedHashMap<>();int total=0,done=0,not=0,pending=0;
        for(int d=1;d<=days;d++){
            String day=dates.get(d-1);JSONArray ar=new JSONArray(prefs.getString("day:"+day,"[]"));ArrayList<JSONObject> rows=new ArrayList<>();
            for(int i=0;i<ar.length();i++)rows.add(ar.getJSONObject(i));
            Collections.sort(rows,(a,b)->a.optString("time").compareTo(b.optString("time")));
            int dd=0,nn=0,pp=0;
            for(JSONObject o:rows){
                if(o.optBoolean("cancelled"))continue;String category=o.optString("category"),status=o.optString("status","PENDING");if(status.equals("PENDING")&&day.compareTo(RoutineStore.date())<0)status="UNRECORDED";
                String[] row={day,weekday(day),o.optString("time"),category,o.optString("title"),o.optString("detail"),status,o.optString("completed_at"),o.optString("recorded_at")};
                if("Tablet".equals(category))tablets.rows.add(row);else if("Water".equals(category))water.rows.add(row);else tasks.rows.add(row);
                if("DONE".equals(status))dd++;else if("NOT_DONE".equals(status))nn++;else pp++;
                String key=o.optString("template")+"|"+row[2]+"|"+row[3]+"|"+row[4]+"|"+row[5];
                String[] gr=grid.get(key);if(gr==null){gr=new String[4+days];Arrays.fill(gr,"");gr[0]=row[2];gr[1]=row[3];gr[2]=row[4];gr[3]=row[5];grid.put(key,gr);}gr[d+3]=status+("DONE".equals(status)&&!row[7].isEmpty()?" "+row[7]:"");
            }
            total+=rows.size();done+=dd;not+=nn;pending+=pp;
            daily.rows.add(new String[]{day,weekday(day),rows.isEmpty()?"No records":""+rows.size(),rows.isEmpty()?"":""+dd,rows.isEmpty()?"":""+nn,rows.isEmpty()?"":""+pp});
        }
        for(String[] row:grid.values()){if(row[1].equals("Tablet"))medCalendar.rows.add(row);else calendar.rows.add(row);}
        summary.rows.add(new String[]{"Period",from+" through "+to});summary.rows.add(new String[]{"Recorded occurrences",""+total});summary.rows.add(new String[]{"Done",""+done});summary.rows.add(new String[]{"Not Done",""+not});summary.rows.add(new String[]{"Pending",""+pending});summary.rows.add(new String[]{"Coverage","Past pending occurrences are unrecorded; reconstructed days reflect the saved plan and do not prove a task was done or missed. Blank dates do not imply missed tasks."});ArrayList<Sheet> all=new ArrayList<>(Arrays.asList(summary,daily,tasks,tablets,water,calendar,medCalendar));addHealth(context,from,to,summary,all);combineDaily(daily,all);if(prefs.getBoolean("external_watch_mode",false)){ExternalHealth.Result external=ExternalHealth.read(context,from,to);Sheet imported=new Sheet("Health Connect Records",new String[]{"Type","Start","End","Source package","Record ID","Value","Unit"});imported.rows.addAll(external.rows);all.add(imported);for(String[] s:external.status)summary.rows.add(new String[]{"Health Connect "+s[0],s[1]});}return all;
    }
    private static void addHealth(Context c,String from,String to,Sheet summary,List<Sheet> all)throws Exception{
        String[][] specs={
          {"Steps","SPORT","DATE","STEPS","CALORY","DISTANCE","TIME","STEPS_CATEGORY","TIME_INTERVAL"},
          {"Sleep","SLEEP","DATE","DEEP","SHALLOW","SOBER","REM","DETAIL","COMPLETION"},
          {"Heart Rate Daily","HEART_RATE","DATE","AVERAGE","MIN_HEART_RATE","MAX_HEART_RATE","HEART_RATE"},
          {"Heart Rate Readings","ONCE_HEART_RATE","DATE","HEART_RATE"},
          {"SpO2 Readings","BLOOD_OXYGEN","DATE","BLOOD_OXYGEN"},
          {"SpO2 Daily","TIMING_BLOOD_OXYGEN","DATE","AVERAGE","MIN","MAX","BLOOD_OXYGEN"},
          {"Exercise","GPS_RUN","START_DATE","END_DATE","DISTANCE","CALORIE","STEP","HEART_RATE","TRAINING_SECONDS","TYPE","TRAINING_TYPE","MIN_HR","MAX_HR"},
          {"Blood Pressure","BLOOD_PRESSURE","DATE","HR","SBP","DBP"},
          {"HRV","HRV","DATE","HRV"},{"Stress","STRESS","DATE","STRESS"},{"Weight","WEIGHT","DATE","WEIGHT_KG","WEIGHT_LB"}
        };
        java.io.File f=c.getDatabasePath("crrepa-db");
        android.database.sqlite.SQLiteDatabase db=null;
        try{if(f.isFile())db=android.database.sqlite.SQLiteDatabase.openDatabase(f.getAbsolutePath(),null,android.database.sqlite.SQLiteDatabase.OPEN_READONLY);}
        catch(Exception e){summary.rows.add(new String[]{"Health database","Read-only open failed: "+e.getClass().getSimpleName()});}
        Calendar cal=Calendar.getInstance();cal.setTime(parseDay(from));long start=cal.getTimeInMillis();cal.setTime(parseDay(to));cal.add(Calendar.DAY_OF_YEAR,1);long end=cal.getTimeInMillis();
        try{
            for(String[] spec:specs){
                String[] head=Arrays.copyOfRange(spec,2,spec.length);head[0]="Date / time (local)";
                for(int i=1;i<head.length;i++)if(head[i].equals("END_DATE"))head[i]="End date / time (local)";
                Sheet sheet=new Sheet(spec[0],head);all.add(sheet);
                if(db==null){summary.rows.add(new String[]{spec[0],"No database available"});continue;}
                String[] fields=Arrays.copyOfRange(spec,2,spec.length);
                try(android.database.Cursor cursor=db.query(spec[1],fields,spec[2]+" >= ? AND "+spec[2]+" < ?",new String[]{""+start,""+end},null,null,spec[2]+" ASC")){
                    while(cursor.moveToNext()){
                        String[] row=new String[fields.length];
                        for(int k=0;k<row.length;k++){
                            if(cursor.isNull(k)){row[k]="";continue;}
                            if(k==0||fields[k].equals("END_DATE"))row[k]=new SimpleDateFormat("yyyy-MM-dd HH:mm:ss",Locale.US).format(new Date(cursor.getLong(k)));
                            else {String v=cursor.getString(k);row[k]=v==null?"":v.length()>32000?v.substring(0,31960)+" [truncated; raw series]":v;}
                        }
                        sheet.rows.add(row);
                    }
                    summary.rows.add(new String[]{spec[0],sheet.rows.size()==1?"No stored records":(sheet.rows.size()-1)+" stored records"});
                }catch(Exception e){summary.rows.add(new String[]{spec[0],"Unavailable: "+e.getClass().getSimpleName()});}
            }
        }finally{if(db!=null)db.close();}
        summary.rows.add(new String[]{"Health source","Da Fit local crrepa-db, read-only. Vendor units and stored sample series retained; not inferred or interpolated."});
    }
    private static void combineDaily(Sheet daily,List<Sheet> sheets){
        String[] old=daily.rows.get(0);String[] head=Arrays.copyOf(old,old.length+10);
        String[] names={"Steps (stored)","Sleep deep (vendor units)","Sleep light (vendor units)","Sleep REM (vendor units)","HR avg (BPM)","SpO2 avg (%)","Exercise sessions","Exercise seconds","Water scheduled entries done","Medicines taken / scheduled"};
        System.arraycopy(names,0,head,old.length,names.length);daily.rows.set(0,head);
        Map<String,Sheet> byName=new HashMap<>();for(Sheet sheet:sheets)byName.put(sheet.name,sheet);
        for(int i=1;i<daily.rows.size();i++){
            String[] row=daily.rows.get(i),out=Arrays.copyOf(row,head.length);Arrays.fill(out,row.length,out.length,"");String day=row[0];
            String[] step=one(byName.get("Steps"),day),sleep=one(byName.get("Sleep"),day),hr=one(byName.get("Heart Rate Daily"),day),ox=one(byName.get("SpO2 Daily"),day);
            if(step!=null)out[old.length]=step[1];
            if(sleep!=null){out[old.length+1]=sleep[1];out[old.length+2]=sleep[2];out[old.length+3]=sleep[4];}
            if(hr!=null)out[old.length+4]=hr[1];if(ox!=null)out[old.length+5]=ox[1];
            Sheet exercise=byName.get("Exercise");int count=0;long seconds=0;boolean durationKnown=true;if(exercise!=null)for(int j=1;j<exercise.rows.size();j++){String[] v=exercise.rows.get(j);if(v[0].startsWith(day)){count++;try{seconds+=Long.parseLong(v[6]);}catch(Exception e){durationKnown=false;}}}
            if(count>0){out[old.length+6]=""+count;if(durationKnown)out[old.length+7]=""+seconds;}
            Sheet water=byName.get("Water");int done=0,all=0;if(water!=null)for(int j=1;j<water.rows.size();j++){String[] v=water.rows.get(j);if(v[0].equals(day)){all++;if(v[6].equals("DONE"))done++;}}
            if(all>0)out[old.length+8]=done+"/"+all;
            Sheet meds=byName.get("Tablets");int taken=0,scheduled=0;if(meds!=null)for(int j=1;j<meds.rows.size();j++){String[] v=meds.rows.get(j);if(v[0].equals(day)){scheduled++;if(v[6].equals("DONE"))taken++;}}if(scheduled>0)out[old.length+9]=taken+"/"+scheduled;
            daily.rows.set(i,out);
        }
    }
    private static String[] one(Sheet s,String day){if(s==null)return null;String[] result=null;for(int j=1;j<s.rows.size();j++){String[] r=s.rows.get(j);if(r[0].startsWith(day)){if(result!=null)return null;result=r;}}return result;}
    private static void pdf(OutputStream out,List<Sheet> sheets,String month)throws IOException{
        PdfDocument doc=new PdfDocument();Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);int pageNo=1,y=0;PdfDocument.Page page=null;
        try{
            for(Sheet s:sheets){
                if(s.name.endsWith("Calendar"))continue;
                if(page!=null){doc.finishPage(page);page=null;}
                page=doc.startPage(new PdfDocument.PageInfo.Builder(595,842,pageNo++).create());Canvas c=page.getCanvas();p.setColor(Color.rgb(0,125,117));p.setTextSize(19);c.drawText("Da Fit Offline | "+month,35,44,p);p.setTextSize(15);c.drawText(s.name,35,71,p);y=95;p.setColor(Color.BLACK);p.setTextSize(10);
                for(int r=1;r<s.rows.size();r++){
                    String[] values=s.rows.get(r).clone();for(int j=0;j<values.length;j++)if(values[j].length()>180)values[j]=values[j].substring(0,160)+" … see Excel";String line=android.text.TextUtils.join("  |  ",values);String[] paragraphs=line.split("\\r?\\n",-1);
                    for(String par:paragraphs){
                        int from=0;do{
                            int count=p.breakText(par,from,par.length(),true,525,null);if(count<=0&&from<par.length())count=1;
                            if(y>805){doc.finishPage(page);page=doc.startPage(new PdfDocument.PageInfo.Builder(595,842,pageNo++).create());c=page.getCanvas();y=42;}
                            c.drawText(par.substring(from,from+count),35,y,p);y+=14;from+=count;
                        }while(from<par.length());
                    }y+=5;
                }
            }
            if(page!=null){doc.finishPage(page);page=null;}doc.writeTo(out);
        }finally{doc.close();}
    }
    private static String save(Context c,String filename,String mime,Writer writer)throws Exception{
        if(Build.VERSION.SDK_INT>=29){
            ContentValues values=new ContentValues();values.put(MediaStore.MediaColumns.DISPLAY_NAME,filename);values.put(MediaStore.MediaColumns.MIME_TYPE,mime);values.put(MediaStore.MediaColumns.RELATIVE_PATH,"Download/DaFitOffline");values.put(MediaStore.MediaColumns.IS_PENDING,1);
            ContentResolver cr=c.getContentResolver();Uri uri=cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,values);if(uri==null)throw new IOException("Could not create download");
            try{try(OutputStream out=cr.openOutputStream(uri)){if(out==null)throw new IOException("Could not open download");writer.write(out);}ContentValues ready=new ContentValues();ready.put(MediaStore.MediaColumns.IS_PENDING,0);cr.update(uri,ready,null,null);return "Downloads/DaFitOffline/"+filename;}catch(Exception e){cr.delete(uri,null,null);throw e;}
        }
        File dir=c.getExternalFilesDir("reports");if(dir==null)dir=new File(c.getFilesDir(),"reports");if(!dir.exists()&&!dir.mkdirs())throw new IOException("Cannot create folder");File f=new File(dir,filename);try(OutputStream out=new FileOutputStream(f)){writer.write(out);}return f.getAbsolutePath();
    }
    public static String export(Context context,SharedPreferences prefs,String month)throws Exception{
        Calendar c=Calendar.getInstance();c.setTime(parseDay(month+"-01"));c.set(Calendar.DAY_OF_MONTH,c.getActualMaximum(Calendar.DAY_OF_MONTH));return exportRange(context,prefs,month+"-01",date(c.getTime()),true,true);
    }
    public static String exportRange(Context context,SharedPreferences prefs,String from,String to,boolean excel,boolean pdf)throws Exception{
        parseDay(from);parseDay(to);if(from.compareTo(to)>0)throw new IllegalArgumentException("From date must be on or before To date");
        RoutineStore.today(context);
        List<Sheet> sheets=gather(context,prefs,from,to);String label=from+"_to_"+to;ArrayList<String> files=new ArrayList<>();
        if(excel)files.add(save(context,"DaFit_Health_"+label+".xlsx","application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",out->xlsx(out,sheets)));
        if(pdf)files.add(save(context,"DaFit_Health_"+label+".pdf","application/pdf",out->pdf(out,sheets,label)));
        return android.text.TextUtils.join("\n",files);
    }
}
