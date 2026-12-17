package kr.hiddentech.airbuds;

import android.Manifest;
import android.bluetooth.BluetoothDevice;
import android.content.*;
import android.content.pm.PackageManager;
import android.media.*;
import android.os.*;
import java.lang.reflect.Method;
import java.util.*;
import java.util.concurrent.*;

/**
 * One passive listener shared by the visible app and the user-enabled wear service.
 * It cannot start playback, move the audio output, or initiate a Bluetooth connection.
 */
final class ChargeMonitor extends BroadcastReceiver {
    private static ChargeMonitor current;
    private final Context app;
    private final Set<Context> owners=Collections.newSetFromMap(new IdentityHashMap<>());
    private final AudioManager audio;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final ExecutorService io=Executors.newSingleThreadExecutor();
    private String address="",key="";
    private WearLogic.Model model=WearLogic.Model.OTHER;
    private int generation;
    // A case can report its charge just before Android registers the audio port.
    // Keep only that one pending sample in memory while waiting for identity confirmation.
    private String pendingKey="";
    private int pendingCase;
    private long pendingTime;
    private final Runnable expire=()->pendingKey="";
    private boolean registered,observing;
    private final Runnable resync=()->select(false);
    private final AudioDeviceCallback ports=new AudioDeviceCallback(){
        @Override public void onAudioDevicesAdded(AudioDeviceInfo[] added){queue();}
        @Override public void onAudioDevicesRemoved(AudioDeviceInfo[] removed){queue();}
    };
    private final SharedPreferences.OnSharedPreferenceChangeListener changed=(prefs,k)->{
        if(Features.BUDS3.equals(k))select(true);
    };
    static void attach(Context owner){
        if(!Features.on(owner,Features.SETUP)||!granted(owner)){detach(owner);return;}
        if(current==null)current=new ChargeMonitor(owner.getApplicationContext());
        if(current.owners.add(owner))current.select(true);
    }
    static void detach(Context owner){
        if(current==null||!current.owners.remove(owner)||!current.owners.isEmpty())return;
        ChargeMonitor monitor=current;current=null;
        monitor.close();
    }
    static WearLogic.Model connected(){
        return current!=null&&granted(current.app)?current.model:WearLogic.Model.OTHER;
    }
    static void checkNow(){if(current!=null)current.select(true);}
    private ChargeMonitor(Context c){
        app=c;audio=c.getSystemService(AudioManager.class);
        try{
            IntentFilter filter=new IntentFilter(WearService.META_ACTION);
            filter.addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED);
            filter.addAction(BluetoothDevice.ACTION_ACL_CONNECTED);
            String privileged="android.permission.BLUETOOTH_PRIVILEGED";
            if(Build.VERSION.SDK_INT>=33)app.registerReceiver(this,filter,privileged,main,Context.RECEIVER_EXPORTED);
            else app.registerReceiver(this,filter,privileged,main);
            registered=true;
        }catch(RuntimeException ignored){}
        try{audio.registerAudioDeviceCallback(ports,main);observing=true;}catch(RuntimeException ignored){}
        Features.prefs(app).registerOnSharedPreferenceChangeListener(changed);
    }
    private static boolean granted(Context c){
        return c.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)==PackageManager.PERMISSION_GRANTED;
    }
    private void queue(){
        main.removeCallbacks(resync);
        if(current==this)main.postDelayed(resync,250);
    }
    private void reset(){
        address="";key="";model=WearLogic.Model.OTHER;generation++;
    }
    private void select(boolean refresh){
        if(current!=this)return;
        try{
            BluetoothDevice device=WearService.connectedBuds(app);
            if(device==null){reset();return;}
            WearLogic.Model next=WearLogic.model(device.getName());
            String addr=device.getAddress();
            if(!next.allowed(Features.on(app,Features.BUDS3))||addr==null||addr.isEmpty()){reset();return;}
            if(!addr.equalsIgnoreCase(address)||model!=next){
                reset();address=addr;model=next;
                key=Charge.key(model,address);
                Charge.focus(app,key);
                refresh=true;
            }
            if(!pendingKey.isEmpty()){
                if(key.equals(pendingKey))Charge.save(app,key,new int[]{-1,-1,pendingCase},pendingTime,false);
                pendingKey="";main.removeCallbacks(expire);
            }
            if(refresh)snapshot(device);
        }catch(RuntimeException ignored){reset();}
    }
    @Override public void onReceive(Context c,Intent i){
        if(current!=this||!granted(app))return;
        try{
            BluetoothDevice device=i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
            if(device==null)return;
            if(BluetoothDevice.ACTION_ACL_DISCONNECTED.equals(i.getAction())){
                if(address.equalsIgnoreCase(device.getAddress()))reset();
                pendingKey="";
                queue();return;
            }
            if(BluetoothDevice.ACTION_ACL_CONNECTED.equals(i.getAction())){queue();return;}
            if(!WearService.META_ACTION.equals(i.getAction()))return;
            int[] values=Charge.parse(i.getByteArrayExtra(WearService.META_EXTRA));
            if(values==null)return;
            // Confirm the unique bonded audio endpoint at the instant of the event.
            select(false);
            if(address.isEmpty()){
                WearLogic.Model m=WearLogic.model(device.getName());
                if(values[Charge.CASE]>=0&&m.allowed(Features.on(app,Features.BUDS3))){
                    pendingKey=Charge.key(m,device.getAddress());
                    pendingTime=System.currentTimeMillis();pendingCase=values[Charge.CASE];
                    main.removeCallbacks(expire);main.postDelayed(expire,6000);
                    queue();
                }
                return;
            }
            if(!address.equalsIgnoreCase(device.getAddress()))return;
            Charge.save(app,key,values,System.currentTimeMillis(),false);
        }catch(RuntimeException ignored){}
    }
    // Some Samsung versions expose this read-only extension. Otherwise wait for a real event.
    // No accessibility override, reflection exemptions, private service or repeated polling.
    private void snapshot(BluetoothDevice d){
        final int owner=++generation;
        final long started=System.currentTimeMillis();
        io.execute(()->{
            try{
                Method read=BluetoothDevice.class.getMethod("semGetMetadata",byte[].class);
                int[] result={-1,-1,-1};
                for(int n=0;n<3;n++){
                    int tag=Charge.BASE+n;
                    byte[] query={(byte)tag,(byte)(tag>>8)};
                    byte[] reply=(byte[])read.invoke(d,(Object)query);
                    int[] one=Charge.parse(reply);
                    if(one!=null)result[n]=one[n];
                }
                main.post(()->{
                    if(current==this&&generation==owner&&granted(app)){
                        select(false);
                        if(generation==owner)Charge.save(app,key,result,started,true);
                    }
                });
            }catch(ReflectiveOperationException|RuntimeException|LinkageError unavailable){}
        });
    }
    private void close(){
        reset();io.shutdownNow();
        main.removeCallbacksAndMessages(null);
        Features.prefs(app).unregisterOnSharedPreferenceChangeListener(changed);
        if(registered)try{app.unregisterReceiver(this);}catch(RuntimeException ignored){}
        if(observing)try{audio.unregisterAudioDeviceCallback(ports);}catch(RuntimeException ignored){}
    }
}
