package kr.hiddentech.airbuds;

import android.app.*;
import android.bluetooth.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.media.*;
import android.os.*;
import java.util.*;
import java.util.concurrent.*;


public final class WearService extends Service {
    static final String TAG="AirBuds", PREFS="airbuds", KEY_AUTO="auto_enabled";
    static final String META_ACTION="com.samsung.bluetooth.device.action.META_DATA_CHANGED";
    static final String META_EXTRA="com.samsung.bluetooth.device.extra.META_DATA";
    static final AudioAttributes MUSIC=new AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
    // Ignore short fit adjustments and coalesce separately delivered left/right changes.
    private static final long SETTLE_MS=140;
    private int stableL=-1,stableR=-1,resumeAtCount;
    private final Runnable settled=this::applyWear;
    static volatile boolean running;
    static volatile int l=-1,r=-1;
    static volatile WearLogic.Model model=WearLogic.Model.OTHER;
    static volatile String state="",notice="";
    private final Handler main=new Handler(Looper.getMainLooper());
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private AudioManager audio;
    private SharedPreferences prefs;
    private MultiSound ms;
    private LocalMedia local;
    private MediaOutput output;
    private String address="";
    private boolean registered,stopped,pausing,wantPhone,wantResume;
    private long pausedAt=-1,quietDeadline;
    private volatile int mediaEpoch;
    private volatile int wearEpoch;
    private boolean btGranted(){
        return checkSelfPermission(android.Manifest.permission.BLUETOOTH_CONNECT)==PackageManager.PERMISSION_GRANTED;
    }
    private boolean on(String key){return Features.on(this,key);}
    private boolean global(){return Build.VERSION.SDK_INT>=35&&on(Features.SPEAKER)&&Features.scan(this);}
    private boolean separate(){return Build.VERSION.SDK_INT>=33&&on(Features.SEPARATE)&&!on(Features.SPEAKER);}
    private boolean switching(){return output!=null&&output.active();}
    private boolean normal(){return audio.getMode()==AudioManager.MODE_NORMAL;}
    private static boolean isBud(AudioDeviceInfo d){
        return d.getType()==AudioDeviceInfo.TYPE_BLUETOOTH_A2DP||d.getType()==AudioDeviceInfo.TYPE_BLE_HEADSET;
    }
    private boolean selected(String addr){
        if(Build.VERSION.SDK_INT<33||addr.isEmpty())return false;
        try{
            List<AudioDeviceInfo> outputs=audio.getAudioDevicesForAttributes(MUSIC);
            return outputs.size()==1&&isBud(outputs.get(0))&&addr.equalsIgnoreCase(outputs.get(0).getAddress());
        }catch(RuntimeException e){return false;}
    }
    // Never accept events from an inactive, disconnected, or ambiguous pair.
    static BluetoothDevice connectedBuds(Context context){
        BluetoothManager manager=context.getSystemService(BluetoothManager.class);
        AudioManager audio=context.getSystemService(AudioManager.class);
        BluetoothAdapter adapter=manager==null?null:manager.getAdapter();
        if(adapter==null||audio==null||context.checkSelfPermission(android.Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED)return null;
        Set<String> outputs=new HashSet<>();
        for(AudioDeviceInfo d:audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS))
            if(isBud(d))outputs.add(d.getAddress().toUpperCase(Locale.ROOT));
        BluetoothDevice found=null;
        for(BluetoothDevice d:adapter.getBondedDevices()){
            if(!outputs.contains(d.getAddress().toUpperCase(Locale.ROOT)))continue;
            if(WearLogic.model(d.getName())==WearLogic.Model.OTHER)continue;
            if(found!=null)return null;
            found=d;
        }
        return found;
    }
    private void refresh(){
        if(stopped)return;
        String next="";
        WearLogic.Model m=WearLogic.Model.OTHER;
        String label="블루투스에서 버즈를 연결해 주세요";
        try{
            BluetoothDevice pair=connectedBuds(this);
            if(pair!=null){
                m=WearLogic.model(pair.getName());
                if(m.allowed(Features.on(this,Features.BUDS3))){
                    next=pair.getAddress();
                    label="버즈를 한 번 뺐다가 다시 착용해 주세요";
                }else label="설정에서 버즈3 실험 기능을 켜 주세요";
            }
        }catch(RuntimeException e){label="주변 기기 권한과 블루투스를 확인해 주세요";}
        if(!next.equals(address)||m!=model){
            // The Bluetooth port can disappear from AudioManager while the phone is selected.
            // Its route ID and the ACL disconnect broadcast still identify the original pair.
            if(next.isEmpty()&&switching()&&btGranted()&&model.allowed(on(Features.BUDS3)))return;
            reset(false);address=next;model=m;notice="";
        }
        state=WearLogic.valid(l,r)?"착용 상태 감지 중":label;
    }
    private final Runnable refreshTask=this::refresh;
    private void scheduleRefresh(){
        main.removeCallbacks(refreshTask);
        if(!stopped)main.postDelayed(refreshTask,200);
    }
    private final AudioDeviceCallback callback=new AudioDeviceCallback(){
        @Override public void onAudioDevicesAdded(AudioDeviceInfo[] d){scheduleRefresh();}
        @Override public void onAudioDevicesRemoved(AudioDeviceInfo[] d){scheduleRefresh();}
    };
    private final BroadcastReceiver receiver=new BroadcastReceiver(){
        @Override public void onReceive(Context c,Intent i){
            if(stopped||!btGranted())return;
            try{
                BluetoothDevice d=i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                if(d==null)return;
                if(BluetoothDevice.ACTION_ACL_DISCONNECTED.equals(i.getAction())){
                    if(d.getAddress().equalsIgnoreCase(address)){
                        reset(false);address="";model=WearLogic.Model.OTHER;state="버즈 연결이 끊어졌어요";
                        scheduleRefresh();
                    }
                    return;
                }
                if(!META_ACTION.equals(i.getAction()))return;
                if(address.isEmpty())refresh();
                if(address.isEmpty()||!d.getAddress().equalsIgnoreCase(address))return;
                int[] p=WearLogic.read(i.getByteArrayExtra(META_EXTRA));
                int left=p[0]==-1?l:p[0],right=p[1]==-1?r:p[1];
                if(left==l&&right==r)return;
                if(WearLogic.pause(l,r,left,right))wearEpoch++;
                l=left;r=right;
                main.removeCallbacks(settled);
                if(!normal()||l< -1||r< -1){reset(true);return;}
                if(!WearLogic.valid(l,r)){state="양쪽 착용 신호를 확인하고 있어요";return;}
                if(!WearLogic.valid(stableL,stableR)){
                    stableL=l;stableR=r;state="착용 상태 감지 중";return;
                }
                main.postDelayed(settled,SETTLE_MS);
            }catch(RuntimeException e){reset(true);notice="버즈 착용 신호를 다시 확인해 주세요.";}
        }
    };
    private final SharedPreferences.OnSharedPreferenceChangeListener changes=(p,k)->{
        if(stopped||k==null)return;
        if(Features.BUDS3.equals(k)){refresh();return;}
        if(Features.SPEAKER.equals(k)||Features.SEPARATE.equals(k)){
            wantPhone=false;main.removeCallbacks(this.tryPhone);configureOutput();
        }
        if(Features.PAUSE.equals(k)||Features.RESUME.equals(k)||Features.AFTER_BOTH.equals(k)
                ||Features.PAUSE_ONE.equals(k)||Features.AM_COLD.equals(k)){
            cancelMedia();preparePhone();
        }
        if((Features.RESUME_LIMIT.equals(k)||Features.WINDOW_MIN.equals(k))&&pausedAt>=0)expireIfNeeded();
    };
    private void configureOutput(){
        if(!separate())releaseSeparate();
        if(global()){
            if(output==null||!output.registered())output=new MediaOutput(this,this::outputChanged);
            if(!output.registered())notice="이 기기에서 시스템 출력을 열 수 없어요.";
        }else if(output!=null){
            if(output.active())output.release();
            else{output.close();output=null;}
        }
    }
    private void outputChanged(RouteCycle.Action a,String message){
        if(stopped)return;
        notice=message;
        if(a==RouteCycle.Action.EXTERNAL||a==RouteCycle.Action.FAILED){
            cancelMedia();scheduleRefresh();
        }
        if(a==RouteCycle.Action.BACK){scheduleRefresh();main.post(this::maybeResume);}
        if(!global()&&output!=null&&!output.active())main.post(()->{if(!stopped)configureOutput();});
    }
    private final Runnable expire=this::expireIfNeeded;
    private boolean timely(){
        return WearLogic.withinWindow(pausedAt,SystemClock.elapsedRealtime(),Features.windowMinutes(this));
    }
    private void expireIfNeeded(){
        main.removeCallbacks(expire);
        if(pausedAt<0||stopped)return;
        if(!timely()){cancelMedia();return;}
        int min=Features.windowMinutes(this);
        if(min>0)main.postDelayed(expire,Math.max(1,pausedAt+min*60000L+1-SystemClock.elapsedRealtime()));
    }
    private void cancelMedia(){
        main.removeCallbacks(expire);
        mediaEpoch++;pausedAt=-1;wantResume=false;pausing=false;resumeAtCount=0;
        if(!worker.isShutdown())worker.execute(local::clear);
    }
    private void reset(boolean restore){
        main.removeCallbacks(settled);stableL=stableR=-1;
        wearEpoch++;l=r=-1;wantPhone=false;
        main.removeCallbacks(this.tryPhone);cancelMedia();
        if(switching()){
            if(restore&&normal())output.release();else output.abandon();
        }
        releaseSeparate();
    }
    private boolean releaseSeparate(){
        if(ms==null||!ms.ownsChange())return true;
        try{
            boolean restored=ms.release()&&!ms.enabled();
            if(restored){notice="";return true;}
        }catch(Exception ignored){}
        notice="분리 앱 사운드를 확인해 주세요.";cancelMedia();return false;
    }
    private void applyWear(){
        if(stopped)return;
        if(!normal()||!btGranted()){reset(false);return;}
        if(!WearLogic.valid(l,r)||!WearLogic.valid(stableL,stableR))return;
        int before=WearLogic.count(stableL,stableR),now=WearLogic.count(l,r);
        int oldL=stableL,oldR=stableR;
        stableL=l;stableR=r;
        state="착용 상태 감지 중";
        if(now==before){
            // A brief blip while waiting for route confirmation must not strand the route.
            if(now==0&&wantPhone&&!pausing)preparePhone();
            if(now>0)maybeResume();
            return;
        }
        if(now>before){
            wantPhone=false;main.removeCallbacks(tryPhone);
            wantResume=resumeAtCount>0&&now>=resumeAtCount&&(pausing||pausedAt>=0);
            // Always return our own speaker route, even when no playback should be started.
            if((switching()||ms.ownsChange())&&audio.isMusicActive())cancelMedia();
            if(switching()){output.release();return;}
            if(!releaseSeparate())return;
            maybeResume();return;
        }
        wantResume=false;
        if(switching()||ms.ownsChange())return;
        if(Build.VERSION.SDK_INT>=33&&!selected(address)){cancelMedia();return;}
        notice="";
        wantPhone=WearLogic.switchOnRemoval(global()||separate(),true,true,oldL,oldR,l,r);
        if(now==0||on(Features.PAUSE_ONE)){
            resumeAtCount=WearLogic.resumeThreshold(now,on(Features.AFTER_BOTH));
            // The second earpiece may come out while the first pause is still being acknowledged.
            // In that case both the stored token and any late acknowledgement must be suppressed.
            if(resumeAtCount==0){
                pausedAt=-1;main.removeCallbacks(expire);worker.execute(local::clear);
            }
            if(on(Features.PAUSE)&&local.granted()&&!pausing)pause();
        }
        if(!pausing)preparePhone();
    }
    // Serialize MediaSession controls on the worker. Never wait for a callback on the UI thread.
    private void pause(){
        final int epoch=mediaEpoch;
        final String pair=address;
        pausing=true;
        worker.execute(()->{
            if(epoch!=mediaEpoch)return;
            String result=(normal()&&btGranted()&&local.granted()&&on(Features.PAUSE)
                    &&(Build.VERSION.SDK_INT<33||selected(pair)))?local.pause():"SKIP route";
            main.post(()->{
                if(stopped||epoch!=mediaEpoch)return;
                pausing=false;
                if(resumeAtCount==0||!on(Features.RESUME)||Build.VERSION.SDK_INT<33){
                    pausedAt=-1;worker.execute(local::clear);
                }else if(result.startsWith("OK paused"))pausedAt=SystemClock.elapsedRealtime();
                else if(!result.startsWith("SKIP nothing playing"))pausedAt=-1;
                expireIfNeeded();
                if(wantPhone)preparePhone();
                else maybeResume();
            });
        });
    }
    private void preparePhone(){
        if(!wantPhone)return;
        quietDeadline=SystemClock.elapsedRealtime()+850;
        main.removeCallbacks(this.tryPhone);main.postDelayed(tryPhone,170);
    }
    private final Runnable tryPhone=this::takePhone;
    private void takePhone(){
        if(!wantPhone||stopped||pausing||main.hasCallbacks(settled)||!btGranted()||!normal()||l!=2||r!=2||address.isEmpty())return;
        // AudioManager can report a short tail of audio after a confirmed pause.
        if(audio.isMusicActive()&&SystemClock.elapsedRealtime()<quietDeadline){
            main.postDelayed(tryPhone,100);return;
        }
        wantPhone=false;
        if(audio.isMusicActive()){notice="재생 중이라 스피커로 전환하지 않았어요.";return;}
        if(!selected(address)||switching()||ms.ownsChange())return;
        if(global()){
            configureOutput();
            if(output!=null&&output.registered()&&!ms.ownsChange())output.take(address);
        }else if(separate()){
            try{
                if(ms.speakerOn().startsWith("OK")){notice="분리 앱 사운드 사용 중";return;}
            }catch(Exception ignored){}
            notice="분리 앱 사운드 설정을 확인해 주세요.";
        }
    }
    private void maybeResume(){
        if(stopped||!wantResume||pausing||switching()||ms.ownsChange()||main.hasCallbacks(settled))return;
        wantResume=false;
        if(!timely()||!on(Features.RESUME)||!local.granted()||!btGranted()||!normal()
                ||!WearLogic.valid(l,r)||resumeAtCount==0||WearLogic.count(l,r)<resumeAtCount||!selected(address)){
            cancelMedia();return;
        }
        final int epoch=mediaEpoch,wear=wearEpoch;
        final String pair=address;
        final long paused=pausedAt;
        pausedAt=-1;resumeAtCount=0;main.removeCallbacks(expire);
        worker.execute(()->{
            if(epoch!=mediaEpoch)return;
            local.coldResume=on(Features.AM_COLD);
            if(WearLogic.withinWindow(paused,SystemClock.elapsedRealtime(),Features.windowMinutes(this))
                    &&!audio.isMusicActive()&&normal()&&on(Features.RESUME)&&selected(pair)
                    &&btGranted()&&local.granted()&&epoch==mediaEpoch&&wear==wearEpoch)local.resume();
            else local.clear();
        });
    }
    @Override public void onCreate(){
        super.onCreate();
        Features.migrate(this);prefs=Features.prefs(this);
        audio=getSystemService(AudioManager.class);
        ms=new MultiSound(this);local=new LocalMedia(this);
        if(!btGranted()||!Features.on(this,Features.SETUP)){stopSelf();return;}
        NotificationManager nm=getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("wear","AirBuds 착용 감지",NotificationManager.IMPORTANCE_LOW));
        PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,WearService.class).setAction("stop"),PendingIntent.FLAG_IMMUTABLE);
        PendingIntent open=PendingIntent.getActivity(this,2,new Intent(this,MainActivity.class),PendingIntent.FLAG_IMMUTABLE);
        try {
            startForeground(1,new Notification.Builder(this,"wear").setColor(0xFF195BDB)
                .setContentTitle("AirBuds · 1.0 베타").setContentText("버즈 착용 상태를 확인하고 있어요")
                .setSmallIcon(R.drawable.ic_signal).setContentIntent(open).setOngoing(true)
                .addAction(new Notification.Action.Builder(null,"자동화 끄기",stop).build()).build());
            IntentFilter f=new IntentFilter(META_ACTION);
            f.addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED);
            String permission="android.permission.BLUETOOTH_PRIVILEGED";
            if(Build.VERSION.SDK_INT>=33)registerReceiver(receiver,f,permission,main,Context.RECEIVER_EXPORTED);
            else registerReceiver(receiver,f,permission,main);
            registered=true;
            audio.registerAudioDeviceCallback(callback,main);
            if(Build.VERSION.SDK_INT>=31)audio.addOnModeChangedListener(getMainExecutor(),modeListener);
        }catch(RuntimeException e){
            notice="서비스를 시작할 수 없어요. 권한을 확인해 주세요.";
            prefs.edit().putBoolean(KEY_AUTO,false).apply(); stopSelf();return;
        }
        running=true;notice="";l=r=-1;model=WearLogic.Model.OTHER;
        prefs.registerOnSharedPreferenceChangeListener(changes);
        configureOutput();refresh();
        ChargeMonitor.attach(this);
    }
    private final AudioManager.OnModeChangedListener modeListener=mode->{
        if(!stopped){
            reset(false);
            if(mode==AudioManager.MODE_NORMAL){notice="";refresh();}
            else notice="통화 중에는 자동화를 잠시 멈춰요.";
        }
    };
    @Override public int onStartCommand(Intent i,int flags,int id){
        if(!running||"stop".equals(i==null?null:i.getAction())||!prefs.getBoolean(KEY_AUTO,false)){
            prefs.edit().putBoolean(KEY_AUTO,false).apply();stopSelf();return START_NOT_STICKY;
        }
        configureOutput();return START_STICKY;
    }
    @Override public void onDestroy(){
        stopped=true;running=false;mediaEpoch++;wearEpoch++;
        ChargeMonitor.detach(this);
        prefs.unregisterOnSharedPreferenceChangeListener(changes);
        main.removeCallbacksAndMessages(null);
        if(registered)try{unregisterReceiver(receiver);}catch(Exception ignored){}
        try{audio.unregisterAudioDeviceCallback(callback);}catch(Exception ignored){}
        try{audio.removeOnModeChangedListener(modeListener);}catch(Exception ignored){}
        if(output!=null)output.close();
        releaseSeparate();
        worker.execute(local::clear);
        worker.shutdown();state="";l=r=-1;model=WearLogic.Model.OTHER;
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent i){return null;}
}
