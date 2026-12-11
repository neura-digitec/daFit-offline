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
    // Firmware receives plain text; category artwork is handled separately.
    public static String plain(String s){
        StringBuilder out=new StringBuilder();
        for(int i=0;i<s.length();){int cp=s.codePointAt(i);i+=Character.charCount(cp);
            if(cp>=0x1f000&&cp<=0x1faff||cp>=0x2600&&cp<=0x27bf||cp==0xfe0f||cp==0xfe0e||cp==0x200d||cp==0x20e3)continue;
            if(cp=='\n'||cp=='\r'||cp=='\t')out.append(' ');else if(!Character.isISOControl(cp))out.appendCodePoint(cp);
        }return out.toString().trim().replaceAll(" +"," ");
    }
    public static String watchTitle(JSONObject o){return watchTitle(o,"plain");}
    public static String watchTitle(JSONObject o,String style){
        String category=plain(category(o)).replace(':','-').toUpperCase(Locale.ROOT);
        String prefix="";
        if("emoji".equals(style))prefix=symbol(o);
        else if("symbol".equals(style)){
            switch(kind(o)){
                case "Water":prefix="●";break;
                case "Tablet":prefix="+";break;
                case "Exercise":prefix="*";break;
                case "Walk":prefix=">";break;
                case "Food":prefix="=";break;
                case "Juice":prefix="~";break;
                case "Wake":prefix="^";break;
                case "Sleep":prefix="-";break;
                default:prefix="#";
            }
        }
        return prefix.isEmpty()?category:prefix+" "+category;
    }
    // Keep exactly one colon on the legacy transport: the title/body separator.
    // A dot in the time keeps both hours and minutes visible on simple firmware.
    public static String watchBody(JSONObject o,boolean early){
        String title=plain(o.optString("title")).replace(':','-');
        String detail=plain(o.optString("detail")).replace(':','-');
        String when=plain(time(o)).replace(':','.');
        return (early?"Upcoming - ":"")+when+" | "+title+(detail.isEmpty()?"":" | "+detail);
    }
    public static String watchText(JSONObject o,boolean early){return watchText(o,early,"plain");}
    public static String watchText(JSONObject o,boolean early,String style){
        return utf8(watchTitle(o,style),82)+":"+utf8(watchBody(o,early),110);
    }
    static String utf8(String s,int max){StringBuilder b=new StringBuilder();int bytes=0;for(int i=0;i<s.length();){int cp=s.codePointAt(i);String v=new String(Character.toChars(cp));int n=v.getBytes(StandardCharsets.UTF_8).length;if(bytes+n>max)break;b.append(v);bytes+=n;i+=Character.charCount(cp);}return b.toString();}
    public static Icon icon(JSONObject o){return Icon.createWithBitmap(bitmap(o));}
    public static Bitmap bitmap(JSONObject o){Bitmap b=Bitmap.createBitmap(64,64,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(Color.WHITE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);p.setStrokeWidth(5);p.setStyle(Paint.Style.STROKE);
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
        }return b;}
}
