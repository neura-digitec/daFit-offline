package com.neura.offline;
import android.app.*;
import android.content.*;
import android.os.Build;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
public final class OfflineDiagnostics {
    private static boolean installed;
    public static synchronized void install(Context context){
        if(installed)return; installed=true;
        final Context app=context.getApplicationContext();
        final Thread.UncaughtExceptionHandler previous=Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread,error)->{
            try(PrintWriter w=new PrintWriter(new OutputStreamWriter(new FileOutputStream(new File(app.getFilesDir(),"offline_last_crash.txt")),StandardCharsets.UTF_8))){
                w.println(new Date());w.println("Thread: "+thread.getName());error.printStackTrace(w);
            }catch(Throwable ignored){}
            if(previous!=null)previous.uncaughtException(thread,error);
            else {android.os.Process.killProcess(android.os.Process.myPid());System.exit(10);}
        });
    }
    public static void show(Activity a){
        StringBuilder report=new StringBuilder("Da Fit Offline 0.2 experimental\nAndroid API "+Build.VERSION.SDK_INT+"\n");
        try(BufferedReader reader=new BufferedReader(new InputStreamReader(new FileInputStream(new File(a.getFilesDir(),"offline_last_crash.txt")),StandardCharsets.UTF_8))){
            report.append("\nLast Java crash:\n");String line;while((line=reader.readLine())!=null&&report.length()<28000)report.append(line).append('\n');
        }catch(IOException e){report.append("\nNo Java crash captured since this build installed.\n");}
        if(Build.VERSION.SDK_INT>=30){
            try{
                ActivityManager am=(ActivityManager)a.getSystemService(Context.ACTIVITY_SERVICE);
                for(ApplicationExitInfo info:am.getHistoricalProcessExitReasons(a.getPackageName(),0,6)){
                    report.append("\nProcess exit: ").append(new Date(info.getTimestamp())).append(" reason=").append(info.getReason()).append(" status=").append(info.getStatus()).append(" ").append(info.getDescription()).append('\n');
                    if(info.getReason()==ApplicationExitInfo.REASON_CRASH||info.getReason()==ApplicationExitInfo.REASON_CRASH_NATIVE||info.getReason()==ApplicationExitInfo.REASON_ANR){
                        try(InputStream in=info.getTraceInputStream()){
                            if(in!=null){byte[] data=new byte[4096];int n=in.read(data);if(n>0)report.append(new String(data,0,n,StandardCharsets.UTF_8)).append('\n');}
                        }catch(Exception ignored){}
                    }
                }
            }catch(Exception e){report.append("\nExit details unavailable: ").append(e.getClass().getSimpleName());}
        }
        final String output=report.toString();
        TextView text=new TextView(a);text.setText(output);text.setTextIsSelectable(true);text.setPadding(16,16,16,16);ScrollView scroll=new ScrollView(a);scroll.addView(text);
        new AlertDialog.Builder(a).setTitle("Local diagnostics").setView(scroll).setNegativeButton("Close",null).setPositiveButton("Copy report",(d,w)->{
            ClipboardManager cm=(ClipboardManager)a.getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("Da Fit local diagnostics",output));Toast.makeText(a,"Copied locally. Review before sharing.",Toast.LENGTH_LONG).show();
        }).show();
    }
}
