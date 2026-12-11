package com.neura.offline;
import android.app.Activity;
import android.content.Context;
import android.graphics.*;
import android.os.*;
import android.widget.Toast;
import org.json.JSONObject;
import java.lang.reflect.*;
import java.util.*;

/**
 * Optional firmware-supported bitmap registrations. Never clears or replaces a
 * vendor registration. The live watch is the authority for slots and capacity.
 * Setup is deliberately user initiated; normal reminders retain the old transport.
 */
public final class WatchIcons {
    private static final String NS="com.crrepa.ble.conn.";
    private static final String VENDOR="com.android.mltcode.paycertificationapi.";
    private static final String PROVIDER="com.crrepa.band.my.device.pushmessage.custompush.CustomMessageProvider";
    private static final String[] KINDS={"Water","Tablet","Exercise","Walk","Food","Juice","Sleep","Wake","Other","Preview"};
    private static final Handler MAIN=new Handler(Looper.getMainLooper());
    private static final Map<String,Integer> confirmed=new HashMap<>();
    private static Object confirmedConnection;
    private static int titleLimit=32,contentLimit=100;
    private static Setup running;
    private WatchIcons(){}
    private static Object call(Object o,String method,Class<?>[] types,Object... args)throws Exception{
        Method m=o instanceof Class?((Class<?>)o).getMethod(method,types):o.getClass().getMethod(method,types);
        return m.invoke(o instanceof Class?null:o,args);
    }
    private static Object get(Object o,String method)throws Exception{return call(o,method,new Class<?>[0]);}
    private static int number(Object o,String method)throws Exception{return ((Number)get(o,method)).intValue();}
    private static boolean yes(Object o){return Boolean.TRUE.equals(o);}
    private static Object api()throws Exception{return get(Class.forName(VENDOR+"aD"),"getInstance");}
    private static Object connection(Object api)throws Exception{Field f=api.getClass().getDeclaredField("bleConnection");f.setAccessible(true);return f.get(api);}
    private static String deviceKey()throws Exception{Object ek=get(Class.forName(VENDOR+"EK"),"getInstance");Field f=ek.getClass().getDeclaredField("bleDevice");f.setAccessible(true);Object d=f.get(ek);if(d==null)throw new IllegalStateException("No paired device");String address=(String)get(d,"getMacAddress");if(address==null||!address.matches("(?i)[0-9a-f]{2}(:[0-9a-f]{2}){5}"))throw new IllegalStateException("Cannot identify connected device");return "v09_icon:"+address.toUpperCase(Locale.ROOT)+":";}
    private static boolean connected()throws Exception{return yes(get(get(Class.forName(VENDOR+"EK"),"getInstance"),"isConnected"));}
    private static boolean idle()throws Exception{Class<?> cl=Class.forName(VENDOR+"Wd0");Method get=cl.getDeclaredMethod("getInstance");get.setAccessible(true);Object manager=get.invoke(null);Method m=cl.getDeclaredMethod("isSyncActive");m.setAccessible(true);return !yes(m.invoke(manager));}
    private static boolean support()throws Exception{return yes(get(Class.forName(PROVIDER),"isSupport"));}
    private static String name(String kind){return "NWH "+kind;}
    public static String status(Context c){return RoutineStore.prefs(c).getString("watch_icon_status","Custom watch icons not set up; clean-text reminders remain enabled.");}
    private static void status(Context c,String text){RoutineStore.prefs(c).edit().putString("watch_icon_status",text).apply();}
    public static void setup(Activity a){
        if(running!=null){Toast.makeText(a,"Icon setup already running",Toast.LENGTH_SHORT).show();return;}
        new Setup(a).start();
    }
    // The cache is deliberately connection-scoped and never trusted after a process restart.
    public static boolean trySend(Context c,JSONObject item,boolean early,Object api){
        try{
            if(running!=null||!connected()||!support()||!idle())return false;
            Object live=connection(api);
            if(live==null||live!=confirmedConnection){confirmed.clear();confirmedConnection=null;return false;}
            Integer type=confirmed.get(TaskVisuals.kind(item));if(type==null)return false;
            // Detect collisions with normal vendor app registrations before submitting a message.
            Object list=get(Class.forName(PROVIDER),"getEnabledAppConfigList");
            if(list instanceof List)for(Object app:(List<?>)list)if(number(app,"getMsgType")==type){confirmed.clear();return false;}
            Class<?> bean=Class.forName(NS+"bean.CRPCustomMessageInfo");
            Object m=bean.getConstructor(int.class,String.class,String.class).newInstance(type,TaskVisuals.utf8(TaskVisuals.watchTitle(item),titleLimit),TaskVisuals.utf8(TaskVisuals.watchBody(item,early),contentLimit));
            return yes(call(api,"sendCustomMessage",new Class<?>[]{bean},m));
        }catch(Exception e){return false;}
    }
    private static final class Setup {
        final Activity activity;final Context c;Object service,live,callbackOwner,original,proxy;Field callbackField;Class<?> callbackClass,registerClass,iconClass,listenerClass;
        final Map<Integer,Object> registrations=new HashMap<>();final Set<Integer> vendorTypes=new HashSet<>();
        int capacity,width,height,expectedIndex,kindIndex,stage,activeType,iconSize;String activeKind,deviceKey;Object icon;boolean finished;
        final Runnable timeout=()->finish("Watch did not confirm the icon operation. Standard reminders remain available.");
        Setup(Activity a){activity=a;c=a.getApplicationContext();}
        void start(){
            try{
                if(!connected())throw new IllegalStateException("Connect your watch first.");
                if(!support())throw new IllegalStateException("This watch does not report support for custom notification icons.");
                if(!idle())throw new IllegalStateException("Da Fit notification sync is busy. Try again later.");
                service=api();live=connection(service);deviceKey=deviceKey();if(live==null)throw new IllegalStateException("No active BLE session.");
                Object cfg=get(Class.forName(PROVIDER),"getCustomMessageConfig");
                if(cfg==null)throw new IllegalStateException("The watch has not provided its custom icon configuration.");
                capacity=number(cfg,"getTotalCount");width=number(cfg,"getIconWidth");height=number(cfg,"getIconHeight");
                if(capacity<1||capacity>126||width<8||height<8||width>256||height>256)throw new IllegalStateException("Unsupported custom icon configuration.");
                titleLimit=number(cfg,"getTitleMaxLen");contentLimit=number(cfg,"getContentMaxLen");
                if(titleLimit<12||contentLimit<8)throw new IllegalStateException("Watch text limits do not support these categories.");
                titleLimit=Math.min(82,titleLimit);contentLimit=Math.min(110,contentLimit);
                callbackClass=Class.forName(NS+"callback.CRPCustomMessageCallback");
                registerClass=Class.forName(NS+"bean.CRPCustomMessageRegisterInfo");iconClass=Class.forName(NS+"bean.CRPCustomMessageIconInfo");listenerClass=Class.forName(NS+"listener.CRPFileTransListener");
                Field holder=live.getClass().getField("f");callbackOwner=holder.get(live);callbackField=callbackOwner.getClass().getField("y1");
                original=callbackField.get(callbackOwner);if(original==null||!callbackClass.isInstance(original))throw new IllegalStateException("Cannot preserve Da Fit's original callback.");
                proxy=Proxy.newProxyInstance(callbackClass.getClassLoader(),new Class<?>[]{callbackClass},(p,m,args)->{
                    String n=m.getName();if(n.equals("toString"))return "NeuraWatchIconSetup";if(n.equals("hashCode"))return System.identityHashCode(p);if(n.equals("equals"))return p==args[0];
                    if(n.equals("onRegisterEntry")||n.equals("onRegisterError")||n.equals("onRegisterSuccess")){
                        Object[] values=args==null?new Object[0]:args.clone();MAIN.post(()->event(n,values));return null;
                    }
                    return m.invoke(original,args);
                });
                Object list=get(Class.forName(PROVIDER),"getEnabledAppConfigList");
                if(list instanceof List)for(Object item:(List<?>)list)vendorTypes.add(number(item,"getMsgType"));
                if(confirmedConnection!=live)confirmed.clear();confirmedConnection=live;running=this;
                if(!yes(call(service,"setCustomMessageCallback",new Class<?>[]{callbackClass},proxy)))throw new IllegalStateException("Watch command queue rejected callback.");
                status(c,"Reading watch registration table; no existing icons will be overwritten.");
                Toast.makeText(activity,"Reading watch icon support…",Toast.LENGTH_SHORT).show();
                MAIN.postDelayed(()->{try{if(!finished)scan(1);}catch(Exception e){finish("Setup stopped: "+e.getMessage());}},400);
            }catch(Exception e){finish(e.getMessage()==null?"Custom icon setup unavailable":e.getMessage());}
        }
        void valid()throws Exception{
            if(!connected()||connection(service)!=live||!deviceKey.equals(deviceKey())||!idle()||callbackField.get(callbackOwner)!=proxy)throw new IllegalStateException("Watch connection or vendor notification setup changed.");
        }
        void armTimeout(){MAIN.removeCallbacks(timeout);MAIN.postDelayed(timeout,45000);}
        void scan(int phase)throws Exception{valid();registrations.clear();expectedIndex=0;stage=phase;query(0);}
        void query(int index)throws Exception{expectedIndex=index;armTimeout();if(!yes(call(service,"queryCustomMessageRegister",new Class<?>[]{int.class},index)))throw new IllegalStateException("Watch registration query was rejected.");}
        void event(String event,Object[] args){
            if(finished)return;
            try{
                valid();
                if(event.equals("onRegisterError"))throw new IllegalStateException("Watch rejected custom icon command.");
                if(event.equals("onRegisterSuccess")){
                    if(stage==2&&((Number)args[0]).intValue()==0x20){scan(3);}return;
                }
                if(!event.equals("onRegisterEntry")||(stage!=1&&stage!=3))return;
                int total=((Number)args[0]).intValue(),index=((Number)args[1]).intValue();Object item=args[2];
                if(index!=expectedIndex||total<0||total>capacity)throw new IllegalStateException("Unexpected watch registration table.");
                if(total==0){if(item!=null)throw new IllegalStateException("Ambiguous empty table.");}
                else{
                    if(item==null||index>=total)throw new IllegalStateException("Incomplete watch registration table.");
                    int type=number(item,"getMsgType");if(registrations.put(type,item)!=null)throw new IllegalStateException("Duplicate watch registration ID.");
                    if(index+1<total){query(index+1);return;}
                    if(registrations.size()!=total)throw new IllegalStateException("Incomplete watch registration table.");
                }
                MAIN.removeCallbacks(timeout);
                if(stage==3){Object r=registrations.get(activeType);if(r==null||!name(activeKind).equals(get(r,"getName"))||number(r,"getIconSize")!=iconSize)throw new IllegalStateException("Watch did not confirm the newly registered icon.");transfer(r);}
                else next();
            }catch(Exception e){finish("Setup stopped: "+(e.getMessage()==null?e.getClass().getSimpleName():e.getMessage()));}
        }
        void next()throws Exception{
            valid();
            if(kindIndex>=KINDS.length){finish("Registered "+confirmed.size()+" category icons on this connected watch. Test them in the reminder settings.");return;}
            activeKind=KINDS[kindIndex++];
            for(Map.Entry<Integer,Object> entry:registrations.entrySet()){
                if(name(activeKind).equals(get(entry.getValue(),"getName"))){
                    // A prior registration may have been made by a previous process.
                    // Never claim an unverified icon or create a duplicate entry.
                    String saved=RoutineStore.prefs(c).getString(deviceKey+activeKind,"");
                    String actual=entry.getKey()+":"+number(entry.getValue(),"getIconSlot")+":"+number(entry.getValue(),"getIconSize");
                    if(saved.equals(actual)&&!vendorTypes.contains(entry.getKey())&&yes(get(entry.getValue(),"isEnabled")))confirmed.put(activeKind,entry.getKey());
                    else confirmed.remove(activeKind);
                    next();return;
                }
            }
            confirmed.remove(activeKind);
            // No changes to existing registrations, even when a label resembles ours.
            if(registrations.size()>=capacity){finish("Watch icon capacity reached; "+confirmed.size()+" new icons confirmed. Other categories use clean text.");return;}
            activeType=-1;for(int id=0xfe;id>=0x81;id--)if(!registrations.containsKey(id)&&!vendorTypes.contains(id)){activeType=id;break;}
            if(activeType<0)throw new IllegalStateException("No unused notification ID.");
            JSONObject sample=new JSONObject();RoutineStore.put(sample,"category",activeKind);
            Bitmap mask=TaskVisuals.bitmap(sample),art=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
            Canvas canvas=new Canvas(art);canvas.drawColor(0xff087e85);Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);float pad=Math.min(width,height)*0.12f;canvas.drawBitmap(mask,null,new RectF(pad,pad,width-pad,height-pad),paint);
            icon=iconClass.getConstructor().newInstance();call(icon,"setBitmap",new Class<?>[]{Bitmap.class},art);
            Class<?> compression=Class.forName(NS+"bean.CRPWatchFaceLayoutInfo$CompressionType");
            call(icon,"setCompressionType",new Class<?>[]{compression},compression.getField("JIELI_707").get(null));
            iconSize=((Number)call(service,"getCustomMessageIconSize",new Class<?>[]{iconClass},icon)).intValue();
            if(iconSize<1||iconSize>65535)throw new IllegalStateException("SDK rejected the icon encoding.");
            Object reg=registerClass.getConstructor().newInstance();
            call(reg,"setMsgType",new Class<?>[]{int.class},activeType);call(reg,"setName",new Class<?>[]{String.class},name(activeKind));call(reg,"setEnabled",new Class<?>[]{boolean.class},true);call(reg,"setIconSize",new Class<?>[]{int.class},iconSize);
            stage=2;armTimeout();
            if(!yes(call(service,"addCustomMessageRegiste",new Class<?>[]{registerClass},reg)))throw new IllegalStateException("Custom icon registration was rejected.");
        }
        void transfer(Object r)throws Exception{
            valid();int slot=number(r,"getIconSlot");if(slot<0)throw new IllegalStateException("Watch returned invalid icon slot.");
            for(Object other:registrations.values())if(number(other,"getMsgType")!=activeType&&number(other,"getIconSlot")==slot)throw new IllegalStateException("Watch returned an occupied icon slot.");
            call(icon,"setIconSlot",new Class<?>[]{int.class},slot);stage=4;armTimeout();
            Object listener=Proxy.newProxyInstance(listenerClass.getClassLoader(),new Class<?>[]{listenerClass},(p,m,args)->{
                if(m.getName().equals("toString"))return "NeuraWatchIconTransfer";
                if(m.getName().equals("hashCode"))return System.identityHashCode(p);
                if(m.getName().equals("equals"))return p==args[0];
                if(m.getName().equals("onTransCompleted"))MAIN.post(()->{if(finished||stage!=4)return;try{valid();confirmed.put(activeKind,activeType);RoutineStore.prefs(c).edit().putString(deviceKey+activeKind,activeType+":"+slot+":"+iconSize).apply();status(c,"Transferred "+confirmed.size()+" category icons.");stage=5;MAIN.postDelayed(()->{try{if(!finished)scan(1);}catch(Exception e){finish("Setup stopped: "+e.getMessage());}},800);}catch(Exception e){finish("Setup interrupted.");}});
                if(m.getName().equals("onError"))MAIN.post(()->finish("Watch rejected the icon transfer; clean-text fallback retained."));
                return null;
            });
            if(!yes(call(service,"sendCustomMessageIcon",new Class<?>[]{iconClass,listenerClass},icon,listener)))throw new IllegalStateException("Watch icon transfer queue rejected the icon.");
        }
        void finish(String message){
            if(finished)return;finished=true;MAIN.removeCallbacks(timeout);
            // Restore only our own temporary callback and only on the original connection.
            try{if(service!=null&&live!=null&&connection(service)==live&&callbackField!=null&&callbackField.get(callbackOwner)==proxy&&proxy!=null)call(service,"setCustomMessageCallback",new Class<?>[]{callbackClass},original);}catch(Exception ignored){}
            if(running==this)running=null;
            status(c,message);Toast.makeText(c,message,Toast.LENGTH_LONG).show();
        }
    }
}
