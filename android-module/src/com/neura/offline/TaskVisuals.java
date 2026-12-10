package com.neura.offline;
import android.graphics.*;
import android.graphics.drawable.Icon;
import org.json.JSONObject;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;
public final class TaskVisuals {
    private TaskVisuals(){}
    public static String kind(JSONObject o){
        String c=o.optString("category","Other"),t=o.optString("title","").toLowerCase(Locale.ROOT);
        if(c.equals("Other")&&(t.contains("sleep")||t.contains("bedtime")||t.contains("wind down")))return "Sleep";
        if(c.equals("Other")&&(t.contains("wake")||t.contains("reading")))return "Wake";
        return c;
    }
    public static String symbol(JSONObject o){switch(kind(o)){case "Water":return "💧";case "Tablet":return "💊";case "Exercise":return "🏋";case "Walk":return "🚶";case "Food":return "🍽";case "Juice":return "🥤";case "Sleep":return "🌙";case "Wake":return "☀";case "Preview":return "📅";default:return "✓";}}
    public static String category(JSONObject o){String k=kind(o);return k.equals("Tablet")?"Medicine":k.equals("Other")?"Task":k;}
    public static String title(JSONObject o){return symbol(o)+" "+o.optString("title");}
    public static String time(JSONObject o){try{return new SimpleDateFormat("h:mm a",Locale.US).format(new SimpleDateFormat("HH:mm",Locale.US).parse(o.optString("time")));}catch(Exception e){return o.optString("time");}}
    public static String watchText(JSONObject o,boolean early){
        String name=category(o)+" "+symbol(o)+" "+o.optString("title").replace(':',' ');
        String details=(early?"Upcoming · ":"")+time(o)+" "+o.optString("detail").replace('\n',' ');
        return utf8(name,82)+":"+utf8(details,110);
    }
    static String utf8(String s,int max){StringBuilder b=new StringBuilder();int bytes=0;for(int i=0;i<s.length();){int cp=s.codePointAt(i);String v=new String(Character.toChars(cp));int n=v.getBytes(StandardCharsets.UTF_8).length;if(bytes+n>max)break;b.append(v);bytes+=n;i+=Character.charCount(cp);}return b.toString();}
    public static Icon icon(JSONObject o){Bitmap b=Bitmap.createBitmap(64,64,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(Color.WHITE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);p.setStrokeWidth(5);p.setStyle(Paint.Style.STROKE);
        switch(kind(o)){
        case "Water":Path drop=new Path();drop.moveTo(32,5);drop.cubicTo(25,17,10,32,12,43);drop.cubicTo(14,63,50,63,52,43);drop.cubicTo(54,32,39,17,32,5);drop.close();p.setStyle(Paint.Style.FILL);c.drawPath(drop,p);break;
        case "Tablet":c.save();c.rotate(-42,32,32);c.drawRoundRect(19,6,45,58,13,13,p);c.drawLine(20,32,44,32,p);c.restore();break;
        case "Exercise":c.drawLine(14,32,50,32,p);for(int x:new int[]{12,21,43,52})c.drawLine(x,19,x,45,p);break;
        case "Walk":p.setStyle(Paint.Style.FILL);c.drawCircle(34,11,6,p);p.setStyle(Paint.Style.STROKE);c.drawLine(32,21,26,39,p);c.drawLine(26,39,12,57,p);c.drawLine(26,39,42,55,p);c.drawLine(32,21,48,33,p);c.drawLine(32,21,16,32,p);break;
        case "Food":c.drawCircle(34,32,18,p);c.drawLine(6,9,6,56,p);c.drawLine(58,9,58,56,p);break;
        case "Juice":Path glass=new Path();glass.moveTo(15,19);glass.lineTo(21,58);glass.lineTo(43,58);glass.lineTo(49,19);glass.close();c.drawPath(glass,p);c.drawLine(33,36,43,6,p);break;
        case "Sleep":p.setStyle(Paint.Style.FILL);Path moon=new Path();moon.moveTo(43,5);moon.cubicTo(5,3,1,50,30,58);moon.cubicTo(43,62,53,54,57,45);moon.cubicTo(28,54,13,20,43,5);moon.close();c.drawPath(moon,p);break;
        case "Wake":c.drawCircle(32,32,13,p);for(int k=0;k<8;k++){double a=k*Math.PI/4;c.drawLine(32+20*(float)Math.cos(a),32+20*(float)Math.sin(a),32+28*(float)Math.cos(a),32+28*(float)Math.sin(a),p);}break;
        case "Preview":c.drawRoundRect(7,12,57,57,5,5,p);c.drawLine(8,25,56,25,p);c.drawLine(20,5,20,19,p);c.drawLine(44,5,44,19,p);break;
        default:c.drawRoundRect(9,7,55,57,5,5,p);c.drawLine(19,32,28,42,p);c.drawLine(28,42,46,22,p);
        }return Icon.createWithBitmap(b);}
}
