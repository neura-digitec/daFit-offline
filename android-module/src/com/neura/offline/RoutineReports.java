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
    private static String weekday(String d)throws Exception{return new SimpleDateFormat("EEEE",Locale.US).format(new SimpleDateFormat("yyyy-MM-dd",Locale.US).parse(d));}
    private static List<Sheet> gather(SharedPreferences prefs,String month)throws Exception{
        Sheet summary=new Sheet("Summary",new String[]{"Item","Value"});
        Sheet daily=new Sheet("Daily Overview",new String[]{"Date","Day","Recorded occurrences","Done","Not Done","Pending"});
        Sheet tasks=new Sheet("Daily Tasks",HEAD), tablets=new Sheet("Tablets",HEAD), water=new Sheet("Water",HEAD);
        Calendar cal=Calendar.getInstance();cal.setTime(new SimpleDateFormat("yyyy-MM-dd",Locale.US).parse(month+"-01"));int days=cal.getActualMaximum(Calendar.DAY_OF_MONTH);
        String[] ch=new String[4+days];ch[0]="Scheduled";ch[1]="Category";ch[2]="Task";ch[3]="Details";
        for(int i=1;i<=days;i++){cal.set(Calendar.DAY_OF_MONTH,i);ch[i+3]=date(cal.getTime())+" "+new SimpleDateFormat("EEE",Locale.US).format(cal.getTime());}
        Sheet calendar=new Sheet("Task Calendar",ch);
        LinkedHashMap<String,String[]> grid=new LinkedHashMap<>();int total=0,done=0,not=0,pending=0;
        for(int d=1;d<=days;d++){
            cal.set(Calendar.DAY_OF_MONTH,d);String day=date(cal.getTime());JSONArray ar=new JSONArray(prefs.getString("day:"+day,"[]"));ArrayList<JSONObject> rows=new ArrayList<>();
            for(int i=0;i<ar.length();i++)rows.add(ar.getJSONObject(i));
            Collections.sort(rows,(a,b)->a.optString("time").compareTo(b.optString("time")));
            int dd=0,nn=0,pp=0;
            for(JSONObject o:rows){
                String category=o.optString("category"),status=o.optString("status","PENDING");
                String[] row={day,weekday(day),o.optString("time"),category,o.optString("title"),o.optString("detail"),status,o.optString("completed_at"),o.optString("recorded_at")};
                if("Tablet".equals(category))tablets.rows.add(row);else if("Water".equals(category))water.rows.add(row);else tasks.rows.add(row);
                if("DONE".equals(status))dd++;else if("NOT_DONE".equals(status))nn++;else pp++;
                String key=o.optString("template")+"|"+row[2]+"|"+row[3]+"|"+row[4]+"|"+row[5];
                String[] gr=grid.get(key);if(gr==null){gr=new String[4+days];Arrays.fill(gr,"");gr[0]=row[2];gr[1]=row[3];gr[2]=row[4];gr[3]=row[5];grid.put(key,gr);}gr[d+3]=status+("DONE".equals(status)&&!row[7].isEmpty()?" "+row[7]:"");
            }
            total+=rows.size();done+=dd;not+=nn;pending+=pp;
            daily.rows.add(new String[]{day,weekday(day),rows.isEmpty()?"No records":""+rows.size(),rows.isEmpty()?"":""+dd,rows.isEmpty()?"":""+nn,rows.isEmpty()?"":""+pp});
        }
        calendar.rows.addAll(grid.values());
        summary.rows.add(new String[]{"Month",month});summary.rows.add(new String[]{"Recorded occurrences",""+total});summary.rows.add(new String[]{"Done",""+done});summary.rows.add(new String[]{"Not Done",""+not});summary.rows.add(new String[]{"Pending",""+pending});summary.rows.add(new String[]{"Coverage","Only routine occurrences materialized by the app; blank dates do not imply missed tasks."});summary.rows.add(new String[]{"Health measurements","Not exported by this experimental build."});
        return Arrays.asList(summary,daily,tasks,tablets,water,calendar);
    }
    private static void pdf(OutputStream out,List<Sheet> sheets,String month)throws IOException{
        PdfDocument doc=new PdfDocument();Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);int pageNo=1,y=0;PdfDocument.Page page=null;
        try{
            for(Sheet s:sheets){
                if(s.name.equals("Task Calendar"))continue;
                if(page!=null){doc.finishPage(page);page=null;}
                page=doc.startPage(new PdfDocument.PageInfo.Builder(595,842,pageNo++).create());Canvas c=page.getCanvas();p.setColor(Color.rgb(0,125,117));p.setTextSize(19);c.drawText("Da Fit Offline | "+month,35,44,p);p.setTextSize(15);c.drawText(s.name,35,71,p);y=95;p.setColor(Color.BLACK);p.setTextSize(10);
                for(int r=1;r<s.rows.size();r++){
                    String line=android.text.TextUtils.join("  |  ",s.rows.get(r));String[] paragraphs=line.split("\\r?\\n",-1);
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
        List<Sheet> sheets=gather(prefs,month);
        String a=save(context,"DaFit_Routine_"+month+".xlsx","application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",out->xlsx(out,sheets));
        String b=save(context,"DaFit_Routine_"+month+".pdf","application/pdf",out->pdf(out,sheets,month));
        return a+"\n"+b;
    }
}
