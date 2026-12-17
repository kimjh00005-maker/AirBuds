package kr.hiddentech.airbuds;
import android.app.*; import android.content.DialogInterface;
import android.view.*;
import android.widget.*;
import android.bluetooth.*;
import android.content.*;
import android.media.*;
import org.robolectric.shadow.api.Shadow;
import org.robolectric.shadows.*;
import org.robolectric.util.ReflectionHelpers;
import java.util.Collections;
import android.graphics.*;
import org.junit.*;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;
import org.robolectric.*;
import org.robolectric.annotation.*;
import org.robolectric.shadows.ShadowAlertDialog;
import org.robolectric.android.controller.ActivityController;
import java.io.*;

@ConscryptMode(ConscryptMode.Mode.OFF)
@RunWith(RobolectricTestRunner.class)
@Config(sdk=35,qualifiers="ko-rKR-w384dp-h830dp-port-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class OnboardingTest {
    static ShadowActivity shadowOf(Activity real){return Shadow.extract(real);}
    static ShadowService shadowOf(Service real){return Shadow.extract(real);}
    static ShadowBluetoothDevice shadowOf(BluetoothDevice real){return Shadow.extract(real);}
    static ShadowBluetoothAdapter shadowOf(BluetoothAdapter real){return Shadow.extract(real);}
    static ShadowAudioManager shadowOf(AudioManager real){return Shadow.extract(real);}
    static ShadowNotificationManager shadowOf(NotificationManager real){return Shadow.extract(real);}
    static ShadowApplication shadowOf(Application real){return Shadow.extract(real);}
    MainActivity a;
    ActivityController<MainActivity> ctl;
    @Before public void init(){
        ReflectionHelpers.setStaticField(MediaRouter2.class,"sInstance",null);
        Features.prefs(RuntimeEnvironment.getApplication()).edit().clear().commit();
        Charge.history(RuntimeEnvironment.getApplication()).edit().clear().commit();
        Application app=RuntimeEnvironment.getApplication();
        shadowOf(app).denyPermissions(android.Manifest.permission.BLUETOOTH_SCAN,android.Manifest.permission.BLUETOOTH_CONNECT,android.Manifest.permission.POST_NOTIFICATIONS);
        shadowOf(app.getSystemService(NotificationManager.class)).setNotificationsEnabled(false);
        ctl=Robolectric.buildActivity(MainActivity.class).setup();
        a=ctl.get();
        shadowOf(a.getSystemService(NotificationManager.class)).setNotificationsEnabled(false);
    }
    @After public void finish(){
        if(service!=null){service.destroy();service=null;advance(500);}
        if(ctl!=null)ctl.pause().stop().destroy();
    }
    View root(){return ((ViewGroup)a.findViewById(android.R.id.content)).getChildAt(0);}
    View find(View v,String title){
        if((v instanceof TextView&&title.contentEquals(((TextView)v).getText()))||title.equals(v.getContentDescription()))return v;
        if(v instanceof ViewGroup){
            ViewGroup g=(ViewGroup)v;
            for(int i=0;i<g.getChildCount();i++){
                View k=find(g.getChildAt(i),title);
                if(k!=null)return k;
            }
        }
        return null;
    }
    void tap(String title){
        View v=find(root(),title);
        assertNotNull(title,v);
        while(!v.isClickable())v=(View)v.getParent();
        assertTrue(v.performClick());
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
    }
    void draw(String name)throws IOException{
        View root=root();int w=a.getResources().getDisplayMetrics().widthPixels;
        int h=a.getResources().getDisplayMetrics().heightPixels;
        root.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));
        root.layout(0,0,w,h);
        Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(b));
        try(OutputStream out=new FileOutputStream("build/runtime/output/"+name+".png")){
            assertTrue(b.compress(Bitmap.CompressFormat.PNG,100,out));
        }
        b.recycle();System.out.println(name+" "+w+"x"+h);
    }
    void confirm(boolean ok){
        AlertDialog d=ShadowAlertDialog.getLatestAlertDialog();
        assertNotNull(d);assertTrue(d.isShowing());
        d.getButton(ok?DialogInterface.BUTTON_POSITIVE:DialogInterface.BUTTON_NEGATIVE).performClick();
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
    }
    @Test public void firstRun()throws Exception{
        assertEquals("kr.hiddentech.airbuds",a.getPackageName());
        assertNotNull(a.getDrawable(R.drawable.ic_signal));
        assertNotNull(a.getDrawable(R.mipmap.ic_launcher));
        assertNotNull(a.getDrawable(R.drawable.ic_fg));
        assertNotNull(a.getDrawable(R.drawable.ic_bg));
        draw("01-start");
        assertFalse(Features.on(a,Features.SPEAKER));assertFalse(Features.on(a,Features.BUDS3));
        tap("권한 설정으로");draw("02-permissions");
        tap("알림 접근");confirm(false);
        tap("나중에 설정하고 둘러보기");
        draw("03-home");
        assertTrue(Features.on(a,Features.SETUP));assertFalse(WearService.running);
        tap("착용 감지 자동화");confirm(false);assertFalse(Features.on(a,WearService.KEY_AUTO));
        tap("둘 다 빼면 스피커로");confirm(false);assertFalse(Features.on(a,Features.SPEAKER));
        tap("설정 및 도움말");draw("04-options");
        tap("버즈3 · 3 프로 실험 기능");confirm(false);assertFalse(Features.on(a,Features.BUDS3));
        tap("버즈3 · 3 프로 실험 기능");confirm(true);assertTrue(Features.on(a,Features.BUDS3));
        assertFalse(Features.on(a,Features.SPEAKER));tap("뒤로");
        ctl.recreate();a=ctl.get();
        assertNotNull(find(root(),"착용 감지 자동화"));assertTrue(Features.on(a,Features.BUDS3));
        IntentChecks.noAuto(a);
    }
    @Test @Config(qualifiers="ko-rKR-w320dp-h690dp-port-xhdpi") public void narrow()throws Exception{
        draw("05-narrow");tap("권한 설정으로");draw("06-narrow-permissions");
    }
    @Test @Config(qualifiers="ko-rKR-w848dp-h670dp-land-xhdpi") public void unfolded()throws Exception{
        draw("07-wide");tap("권한 설정으로");tap("나중에 설정하고 둘러보기");draw("08-wide-home");
    }
    @Test public void skippedOrReopenedGuideDoesNotStartAnything(){
        assertNull(shadowOf(a).getLastRequestedPermission());
        tap("버즈3 · 3 프로 실험 기능");
        confirm(false);
        tap("권한 설정으로");
        tap("나중에 설정하고 둘러보기");
        tap("설정 및 도움말");
        tap("처음부터 설정하기");
        assertNotNull(find(root(),"권한 설정으로"));
        tap("권한 설정으로");
        tap("나중에 설정하고 둘러보기");
        assertFalse(Features.on(a,Features.BUDS3));
        assertFalse(Features.on(a,Features.SPEAKER));
        assertFalse(Features.on(a,WearService.KEY_AUTO));
        assertNull(shadowOf(a.getApplication()).getNextStartedService());
        assertNull(shadowOf(a).getLastRequestedPermission());
    }
    static class IntentChecks{static void noAuto(MainActivity a){assertFalse(Features.on(a,WearService.KEY_AUTO));}}
    org.robolectric.android.controller.ServiceController<WearService> service;
    WearService svc;
    Sim sim;
    String connect=android.Manifest.permission.BLUETOOTH_CONNECT,scan=android.Manifest.permission.BLUETOOTH_SCAN;
    void advance(long milliseconds){
        ShadowLooper.idleMainLooper(milliseconds,java.util.concurrent.TimeUnit.MILLISECONDS);
    }
    void drain()throws Exception{
        java.util.concurrent.ExecutorService q=ReflectionHelpers.getField(svc,"worker");
        q.submit(()->{}).get(5,java.util.concurrent.TimeUnit.SECONDS);
        advance(350);
    }
    void configure(){
        tap("권한 설정으로");tap("주변 기기");
        ShadowActivity.PermissionsRequest req=shadowOf(a).getLastRequestedPermission();
        assertArrayEquals(new String[]{connect,scan},req.requestedPermissions);
        shadowOf(a.getApplication()).grantPermissions(connect,scan);
        shadowOf(a.getSystemService(NotificationManager.class)).setNotificationListenerAccessGranted(new ComponentName(a,MediaListener.class),true);
        ctl.pause().resume();advance(100);
        tap("설정 마치기");
        assertFalse(Features.on(a,WearService.KEY_AUTO));assertFalse(Features.on(a,Features.SPEAKER));
    }
    void start(Sim fixture,boolean speaker)throws Exception{
        configure();sim=fixture;
        if(speaker){tap("둘 다 빼면 스피커로");confirm(true);}
        tap("착용 감지 자동화");
        assertTrue(Features.on(a,WearService.KEY_AUTO));
        Intent launch=shadowOf(a.getApplication()).getNextStartedService();
        assertNotNull(launch);
        assertEquals(WearService.class.getName(),launch.getComponent().getClassName());
        service=Robolectric.buildService(WearService.class,launch);
        svc=service.get();
        sim.attach(svc);
        service.create().startCommand(0,1);advance(350);
        assertTrue(WearService.running);
        Notification f=shadowOf(svc).getLastForegroundNotification();
        assertNotNull(f);
        assertEquals("AirBuds · 1.0 베타",f.extras.getCharSequence(Notification.EXTRA_TITLE));
        assertTrue(sim.calls.isEmpty());
    }
    void raw(byte[] fields){
        BroadcastReceiver receiver=ReflectionHelpers.getField(svc,"receiver");
        receiver.onReceive(svc,new Intent("com.samsung.bluetooth.device.action.META_DATA_CHANGED")
              .putExtra(BluetoothDevice.EXTRA_DEVICE,sim.bud).putExtra("com.samsung.bluetooth.device.extra.META_DATA",fields));
    }
    void wear(int l,int r)throws Exception{
        raw(new byte[]{6,2,1,(byte)l,7,2,1,(byte)r});advance(160);drain();advance(420);
    }
    void calls(String... names){assertEquals(WearService.notice,java.util.Arrays.asList(names),sim.calls);}
    @Test @Config(shadows=Sim.class) public void firstWearSwitchAndReturn()throws Exception{
        start(new Sim(),true);
        assertEquals(WearLogic.Model.FOUR_PRO,WearService.model);
        wear(2,2);calls();
        wear(1,1);advance(900);draw("09-simulated");
        wear(1,2);calls();
        wear(2,2);calls("phone");assertTrue(sim.atPhone);
        advance(1100);draw("10-sim-speaker");
        wear(2,2);advance(30000);calls("phone");
        wear(2,1);calls("phone","buds");assertFalse(sim.atPhone);
        assertEquals("버즈로 돌아왔어요",WearService.notice);
        wear(1,1);calls("phone","buds");
        tap("착용 감지 자동화");assertFalse(Features.on(a,WearService.KEY_AUTO));
    }
    @Test @Config(shadows=Sim.class) public void offRequiresFreshEdge()throws Exception{
        start(new Sim(),false);wear(1,1);wear(2,2);calls();
        tap("둘 다 빼면 스피커로");confirm(true);advance(650);calls();
        wear(1,1);wear(2,2);calls("phone");
        tap("둘 다 빼면 스피커로");advance(700);calls("phone","buds");
        wear(1,1);wear(2,2);calls("phone","buds");
    }
    @Test @Config(shadows=Sim.class) public void manualChangePersists()throws Exception{
        start(new Sim(),true);wear(1,1);wear(2,2);calls("phone");
        sim.external=true;sim.client.notifySessionInfoChanged(sim.state());advance(200);
        wear(1,1);calls("phone");
    }
    @Test @Config(shadows=Sim.class) public void blockActiveMusic()throws Exception{
        start(new Sim(),true);wear(1,1);
        shadowOf(sim.audio).setIsMusicActive(true);wear(2,2);advance(2200);calls();
        shadowOf(sim.audio).setIsMusicActive(false);advance(2000);calls();
    }
    @Test @Config(shadows=Sim.class) public void skipOnCall()throws Exception{
        start(new Sim(),true);wear(1,1);
        sim.audio.setMode(AudioManager.MODE_IN_COMMUNICATION);wear(2,2);calls();
        sim.audio.setMode(AudioManager.MODE_NORMAL);advance(900);calls();
    }
    @Test @Config(shadows=Sim.class) public void partialBudAndStopRestore()throws Exception{
        Sim test=new Sim();test.type=AudioDeviceInfo.TYPE_BLE_HEADSET;
        start(test,true);
        raw(new byte[]{6,2,1,1});raw(new byte[]{7,2,1,1});
        assertEquals(1,WearService.l);assertEquals(1,WearService.r);
        raw(new byte[]{6,2,1,2});drain();calls();
        raw(new byte[]{7,2,1,2});advance(160);drain();advance(500);calls("phone");
        service.destroy();service=null;advance(900);calls("phone","buds");assertFalse(WearService.running);
    }
    @Test @Config(shadows=Sim.class) public void manualOnlyNoAutomaticRoute()throws Exception{
        Sim test=new Sim();test.status=MediaRoute2Info.SUITABILITY_STATUS_SUITABLE_FOR_MANUAL_TRANSFER;
        start(test,true);wear(1,1);wear(2,2);advance(700);calls();
    }
    @Test @Config(shadows=Sim.class) public void multipleOrUnknown()throws Exception{
        Sim test=new Sim();test.others=true;start(test,true);wear(1,1);wear(2,2);calls();
        sim.others=false;sim.sync();wear(1,1);raw(new byte[]{6,2,1,2,7});wear(2,2);calls();
    }
    @Test @Config(shadows=Sim.class) public void unsupportedDeviceName()throws Exception{
        Sim test=new Sim();test.model="Galaxy Buds3 FE";
        start(test,true);Features.set(a,Features.BUDS3,true);advance(400);
        wear(1,1);wear(2,2);calls();assertEquals(WearLogic.Model.OTHER,WearService.model);
    }
    @Test @Config(shadows=Sim.class) public void beta3RequiresOptIn()throws Exception{
        Sim test=new Sim();test.model="Galaxy Buds3";
        start(test,true);wear(1,1);wear(2,2);calls();assertEquals(-1,WearService.l);
        tap("설정 및 도움말");tap("버즈3 · 3 프로 실험 기능");confirm(true);tap("뒤로");
        assertFalse(Features.on(a,Features.SPEAKER));assertTrue(Features.on(a,Features.BUDS3));
        wear(1,1);assertEquals(WearLogic.Model.THREE,WearService.model);wear(2,2);calls();
        tap("둘 다 빼면 스피커로");confirm(true);
        wear(1,1);wear(2,2);wear(1,1);calls("phone","buds");
    }
    @Test @Config(shadows=Sim.class) public void missingOriginalAndTimeout()throws Exception{
        Sim test=new Sim();test.hideBuds=true;
        start(test,true);wear(1,1);wear(2,2);wear(1,1);advance(4200);calls("phone");
        assertTrue(WearService.notice.contains("미확인"));
    }
    @Test @Config(shadows=Sim.class) public void noOwnerOrAddressMismatch()throws Exception{
        start(new Sim(),true);wear(1,1);wear(2,2);sim.changeAddress=true;wear(1,1);advance(6500);
        calls("phone","buds");assertFalse(WearService.notice.contains("돌아왔어요"));
    }
    @Test @Config(shadows=Sim.class) public void stopBeforeSwitch()throws Exception{
        start(new Sim(),true);wear(1,1);raw(new byte[]{6,2,1,2,7,2,1,2});
        service.destroy();service=null;advance(2000);calls();
    }
    @Test @Config(shadows=Sim.class) public void revokedScan()throws Exception{
        start(new Sim(),true);wear(1,1);
        shadowOf(a.getApplication()).denyPermissions(scan);wear(2,2);advance(700);calls();
    }
    @Test public void migration()throws Exception{
        for(boolean wasAll:new boolean[]{true,false}){
            Features.prefs(a).edit().putBoolean("f_speaker",true).putBoolean("f_all_media",wasAll).apply();
            Features.migrate(a);
            assertFalse(Features.on(a,Features.SPEAKER));
            assertEquals(!wasAll,Features.on(a,Features.SEPARATE));
            assertFalse(Features.prefs(a).contains("f_all_media"));
        }
    }
    @Test @Config(shadows=Sim.class) public void foregroundProbe()throws Exception{
        configure();sim=new Sim();sim.attach(a);
        tap("내 기기 전환 테스트");confirm(false);advance(600);calls();
        tap("내 기기 전환 테스트");confirm(true);advance(950);calls("phone");
        advance(2200);calls("phone","buds");assertFalse(sim.atPhone);
        assertFalse(Features.on(a,Features.SPEAKER));assertFalse(Features.on(a,WearService.KEY_AUTO));
        assertNull(ReflectionHelpers.getField(a,"check"));
        assertTrue(ShadowAlertDialog.getLatestAlertDialog().isShowing());
    }
    @Test @Config(shadows=Sim.class) public void foregroundProbeClose()throws Exception{
        configure();sim=new Sim();sim.attach(a);
        tap("내 기기 전환 테스트");confirm(true);advance(950);calls("phone");
        ctl.pause();advance(500);calls("phone","buds");ctl.resume();
    }
    @Test @Config(shadows=Sim.class) public void noTransferAck()throws Exception{
        Sim fixture=new Sim();fixture.skip=true;
        start(fixture,true);wear(1,1);wear(2,2);advance(6000);calls("phone");
        assertTrue(WearService.notice.contains("미확인"));
        wear(1,1);calls("phone");
    }
    @Test @Config(shadows=Sim.class) public void quickRemoval()throws Exception{
        start(new Sim(),true);wear(1,1);
        raw(new byte[]{6,2,1,2,7,2,1,2});raw(new byte[]{6,2,1,1,7,2,1,2});
        drain();advance(800);calls();
    }
    Player playing()throws Exception{
        start(new Sim(),true);wear(1,1);
        shadowOf(svc.getSystemService(NotificationManager.class)).setNotificationListenerAccessGranted(new ComponentName(svc,MediaListener.class),true);
        return new Player(svc,sim);
    }
    @Test @Config(shadows=Sim.class) public void oneOutAndBackResumesJustOnce()throws Exception{
        start(new Sim(),false);wear(1,1);
        shadowOf(svc.getSystemService(NotificationManager.class)).setNotificationListenerAccessGranted(new ComponentName(svc,MediaListener.class),true);
        Player p=new Player(svc,sim);
        wear(2,1);drain();assertEquals(1,p.pauses.get());
        wear(1,1);drain();wear(1,1);drain();
        assertEquals(1,p.plays.get());assertFalse(p.leaked);calls();
        wear(1,2);drain();wear(1,1);drain();
        assertEquals(2,p.pauses.get());assertEquals(2,p.plays.get());calls();
        assertNull(ShadowAlertDialog.getLatestAlertDialog());
    }
    @Test @Config(shadows=Sim.class) public void lastOutCancelsResumeWithoutCancellingRouting()throws Exception{
        Player p=playing();
        wear(1,2);drain();wear(2,2);drain();calls("phone");
        wear(2,1);drain();calls("phone","buds");wear(1,1);drain();
        assertEquals(1,p.pauses.get());assertEquals(0,p.plays.get());
        p.state(true);wear(2,2);drain();wear(1,1);drain();
        calls("phone","buds","phone","buds");assertEquals(2,p.pauses.get());assertEquals(0,p.plays.get());
    }
    @Test @Config(shadows=Sim.class) public void newVideoReturnsToBudsWithoutRestartingSong()throws Exception{
        Player music=playing();wear(2,2);drain();calls("phone");
        Player video=new Player(svc,sim);video.track("video");
        wear(1,2);drain();wear(1,1);drain();calls("phone","buds");
        assertEquals(1,music.pauses.get());assertEquals(0,music.plays.get());
        assertEquals(0,video.pauses.get());assertEquals(0,video.plays.get());
        assertTrue(sim.audio.isMusicActive());assertFalse(sim.atPhone);
    }
    @Test @Config(shadows=Sim.class) public void transientSensorChangeDoesNothing()throws Exception{
        Player p=playing();
        // Advance only the signal clock here. Running the entire UI looper can also
        // run frame and worker delays, so measure the actual simulated gap.
        raw(new byte[]{6,2,1,2});
        long start=android.os.SystemClock.uptimeMillis();
        ShadowSystemClock.advanceBy(java.time.Duration.ofMillis(95));
        long gap=android.os.SystemClock.uptimeMillis()-start;
        raw(new byte[]{6,2,1,1});
        System.out.println("Sensor bounce received after "+gap+" ms");
        assertEquals(95,gap);
        advance(200);drain();drain();calls();
        assertEquals(0,p.pauses.get());assertEquals(0,p.plays.get());
        raw(new byte[]{6,2,1,2});advance(160);drain();drain();
        assertEquals(1,p.pauses.get());assertEquals(0,p.plays.get());
        raw(new byte[]{6,2,1,1});advance(160);drain();drain();calls();
        assertEquals(1,p.plays.get());
    }
    @Test @Config(shadows=Sim.class) public void keepPlayingOnOneAndPauseOnLast()throws Exception{
        Player p=playing();Features.set(a,Features.PAUSE_ONE,false);
        wear(1,2);drain();assertEquals(0,p.pauses.get());calls();
        wear(2,2);drain();assertEquals(1,p.pauses.get());calls("phone");
        wear(1,1);drain();assertEquals(0,p.plays.get());calls("phone","buds");
    }
    @Test @Config(shadows=Sim.class) public void manualSeekOrPlayPauseCancelsResume()throws Exception{
        Player p=playing();wear(1,2);drain();p.state(true);advance(30);p.state(false);
        wear(1,1);drain();assertEquals(0,p.plays.get());
        p.state(true);wear(2,1);drain();
        android.media.session.PlaybackState prior=p.controller.getPlaybackState();
        p.shadow.setPlaybackState(new android.media.session.PlaybackState.Builder(prior)
            .setState(prior.getState(),40000,0f,prior.getLastPositionUpdateTime()).build());
        wear(1,1);drain();assertEquals(2,p.pauses.get());assertEquals(0,p.plays.get());calls();
    }
    @Test @Config(shadows=Sim.class) public void shorterAndUnlimitedResumeWindow()throws Exception{
        Player p=playing();Features.windowMinutes(a,2);wear(2,1);drain();
        ctl.pause();advance(121000);wear(1,1);drain();assertEquals(0,p.plays.get());
        Features.windowMinutes(a,0);p.state(true);wear(2,1);drain();
        advance(720000);wear(1,1);drain();ctl.resume();assertEquals(1,p.plays.get());calls();
    }
    @Test @Config(shadows=Sim.class) public void togglingOffCancelsPendingAutoPlay()throws Exception{
        Player p=playing();wear(1,2);drain();Features.set(a,Features.RESUME,false);
        Features.set(a,Features.RESUME,true);wear(1,1);drain();calls();
        assertEquals(1,p.pauses.get());assertEquals(0,p.plays.get());
    }
    @Test @Config(shadows=Sim.class) public void resumeOnlyAfterOriginalConfirmed()throws Exception{
        Player p=playing();Features.set(a,Features.AFTER_BOTH,true);
        wear(1,2);drain();assertEquals(1,p.pauses.get());calls();
        wear(2,2);drain();calls("phone");assertEquals(0,p.plays.get());
        wear(1,2);drain();calls("phone","buds");assertEquals(1,p.plays.get());assertFalse(p.leaked);
        wear(1,1);drain();assertEquals(1,p.plays.get());
    }
    @Test @Config(shadows=Sim.class) public void trackChanged()throws Exception{
        Player p=playing();Features.set(a,Features.AFTER_BOTH,true);
        wear(2,2);drain();calls("phone");assertEquals(1,p.pauses.get());
        p.track("two");wear(1,1);drain();calls("phone","buds");assertEquals(0,p.plays.get());
    }
    @Test @Config(shadows=Sim.class) public void noResumeWhenOriginalLost()throws Exception{
        Player p=playing();Features.set(a,Features.AFTER_BOTH,true);sim.hideBuds=true;
        wear(2,2);drain();calls("phone");assertEquals(1,p.pauses.get());
        wear(1,1);advance(4000);drain();calls("phone");assertEquals(0,p.plays.get());assertFalse(p.leaked);
    }
    @Test @Config(shadows=Sim.class) public void noResumeAfterWindow()throws Exception{
        Player p=playing();Features.set(a,Features.AFTER_BOTH,true);
        wear(2,2);drain();calls("phone");assertEquals(1,p.pauses.get());
        ctl.pause();advance(601000);wear(1,1);drain();ctl.resume();
        calls("phone","buds");assertEquals(0,p.plays.get());
    }

    @Test @Config(shadows=Sim.class) public void unsupportedOutputPreservesPlayback()throws Exception{
        Sim t=new Sim();t.status=MediaRoute2Info.SUITABILITY_STATUS_SUITABLE_FOR_MANUAL_TRANSFER;
        start(t,true);wear(1,1);
        shadowOf(svc.getSystemService(NotificationManager.class)).setNotificationListenerAccessGranted(new ComponentName(svc,MediaListener.class),true);
        Player p=new Player(svc,sim);Features.set(a,Features.AFTER_BOTH,true);
        wear(2,2);drain();assertEquals(1,p.pauses.get());calls();
        wear(1,1);drain();assertEquals(1,p.plays.get());assertFalse(p.leaked);calls();
    }
    @Test @Config(shadows=Sim.class) public void oneShotCallNoChange()throws Exception{
        configure();sim=new Sim();sim.attach(a);
        tap("내 기기 전환 테스트");confirm(true);
        sim.audio.setMode(AudioManager.MODE_IN_COMMUNICATION);advance(800);calls();
        sim.audio.setMode(AudioManager.MODE_NORMAL);
        assertNull(ReflectionHelpers.getField(a,"check"));
        assertFalse(Features.on(a,Features.SPEAKER));
    }

    @Test @Config(shadows=Sim.class) public void disconnectNeverRestarts()throws Exception{
        Player p=playing();Features.set(a,Features.AFTER_BOTH,true);wear(2,2);drain();calls("phone");
        BroadcastReceiver rc=ReflectionHelpers.getField(svc,"receiver");
        rc.onReceive(svc,new Intent(BluetoothDevice.ACTION_ACL_DISCONNECTED).putExtra(BluetoothDevice.EXTRA_DEVICE,sim.bud));
        drain();wear(1,1);drain();calls("phone");assertEquals(0,p.plays.get());
    }
    @Test @Config(shadows=Sim.class) public void buds3ProAndFreshConnection()throws Exception{
        Sim fixture=new Sim();fixture.model="홍길동의 Buds3 Pro (0000)";
        start(fixture,true);assertEquals(-1,WearService.r);
        Features.set(a,Features.BUDS3,true);advance(350);
        assertEquals(WearLogic.Model.THREE_PRO,WearService.model);
        wear(1,1);wear(2,2);wear(1,1);calls("phone","buds");
    }
    @Test @Config(shadows=Sim.class) public void twoInsertsResumeOnce()throws Exception{
        Player p=playing();Features.set(a,Features.AFTER_BOTH,true);wear(2,2);drain();calls("phone");
        raw(new byte[]{6,2,1,1});raw(new byte[]{7,2,1,1});advance(160);drain();drain();
        calls("phone","buds");assertFalse(p.leaked);assertEquals(1,p.plays.get());
    }
    @Test @Config(shadows=Sim.class) public void unrelatedBluetoothEventIgnored()throws Exception{
        start(new Sim(),true);wear(1,1);
        BroadcastReceiver rc=ReflectionHelpers.getField(svc,"receiver");
        rc.onReceive(svc,new Intent("com.samsung.bluetooth.device.action.META_DATA_CHANGED")
             .putExtra(BluetoothDevice.EXTRA_DEVICE,ShadowBluetoothDevice.newInstance("10:10:20:20:30:30"))
             .putExtra("com.samsung.bluetooth.device.extra.META_DATA",new byte[]{6,2,1,2,7,2,1,2}));
        drain();calls();assertEquals(1,WearService.l);assertEquals(1,WearService.r);
    }
    void home(){
        tap("권한 설정으로");tap("나중에 설정하고 둘러보기");
    }
    void palette(boolean dark){
        Appearance current=ReflectionHelpers.getField(a,"theme");
        assertEquals(dark,current.dark);
        assertEquals(current.bg,((android.graphics.drawable.ColorDrawable)root().getBackground()).getColor());
        android.util.TypedValue v=new android.util.TypedValue();
        assertTrue(a.getTheme().resolveAttribute(android.R.attr.alertDialogTheme,v,true));
        assertEquals(dark?R.style.AirDarkDialog:R.style.AirLightDialog,v.resourceId);
        assertEquals(dark,Appearance.isDark(a));
    }
    @Test public void playbackPageDefaultsAndRestoration()throws Exception{
        home();tap("착용과 재생 설정");draw("29-playback");
        for(String s:new String[]{"일시정지","멈춤 유지","10분"})assertTrue(find(root(),s).isSelected());
        tap("계속 듣기");tap("이어 듣기");tap("2분");
        assertFalse(Features.on(a,Features.PAUSE_ONE));assertTrue(Features.on(a,Features.AFTER_BOTH));
        assertEquals(2,Features.windowMinutes(a));assertFalse(Features.on(a,Features.SPEAKER));
        ctl.recreate();a=ctl.get();advance(300);
        for(String s:new String[]{"계속 듣기","이어 듣기","2분"})assertTrue(find(root(),s).isSelected());
        tap("제한 없음");assertEquals(0,Features.windowMinutes(a));
        tap("멈춤 유지");tap("뒤로");tap("세부 조절");assertNull(find(root(),"다시 끼면 이어 재생"));
        tap("착용과 재생 설정");tap("일시정지");tap("뒤로");
        assertNotNull(find(root(),"다시 끼면 이어 재생"));
        assertNull(shadowOf(a.getApplication()).getNextStartedService());
        assertNull(ShadowAlertDialog.getLatestAlertDialog());
    }
    @Test @Config(qualifiers="ko-rKR-w320dp-h690dp-port-night-xhdpi") public void narrowPlayback()throws Exception{
        home();Features.set(a,Features.RESUME_LIMIT,false);tap("착용과 재생 설정");
        assertTrue(find(root(),"제한 없음").isSelected());
        tap("10분");assertEquals(10,Features.windowMinutes(a));draw("30-playback-narrow");
        for(String s:new String[]{"일시정지","계속 듣기","멈춤 유지","이어 듣기","2분","10분","제한 없음"}){
            View cell=find(root(),s);assertTrue(cell.isClickable());assertTrue(cell.getWidth()>=96);assertTrue(cell.getHeight()>=96);
        }
    }
    @Test @Config(qualifiers="ko-rKR-w848dp-h670dp-land-night-xhdpi") public void widePlayback()throws Exception{
        home();tap("착용과 재생 설정");tap("계속 듣기");tap("이어 듣기");tap("2분");
        draw("31-playback-wide");tap("블루투스 설정 열기");
        assertEquals(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS,shadowOf(a).getNextStartedActivity().getAction());
    }
    @Test @Config(qualifiers="ko-rKR-w384dp-h830dp-port-night-xhdpi") public void darkPlayback()throws Exception{
        home();tap("착용과 재생 설정");draw("32-playback-dark");
    }
    @Test public void presetsAndDock()throws Exception{
        home();
        assertTrue(find(root(),"간편 설정").isSelected());assertTrue(find(root(),"기본 재생 방식").isSelected());
        tap("한쪽 듣기");assertFalse(Features.on(a,Features.PAUSE_ONE));assertTrue(Features.on(a,Features.AFTER_BOTH));
        tap("이어 듣기");assertTrue(Features.on(a,Features.PAUSE_ONE));assertTrue(Features.on(a,Features.AFTER_BOTH));
        tap("기본");assertTrue(Features.on(a,Features.PAUSE_ONE));assertFalse(Features.on(a,Features.AFTER_BOTH));
        tap("세부 조절");draw("33-detail-light");
        assertNotNull(find(root(),"다시 끼면 이어 재생"));
        tap("착용과 재생 설정");tap("2분");tap("뒤로");assertTrue(find(root(),"세부 조절").isSelected());
        tap("간편 설정");tap("이어 듣기");assertEquals(2,Features.windowMinutes(a));
        assertFalse(Features.on(a,Features.SPEAKER));assertNull(shadowOf(a.getApplication()).getNextStartedService());
        assertFalse(Features.on(a,WearService.KEY_AUTO));assertNull(ShadowAlertDialog.getLatestAlertDialog());
    }
    @Test @Config(shadows=Sim.class) public void activeStyleAndRouting()throws Exception{
        Player p=playing();report(95,89,75);advance(1000);draw("34-quick-light");
        tap("한쪽 듣기");wear(1,2);drain();assertEquals(0,p.pauses.get());
        wear(2,2);drain();calls("phone");assertEquals(1,p.pauses.get());
        wear(1,2);drain();calls("phone","buds");assertEquals(1,p.plays.get());
        assertTrue(Features.on(a,Features.SPEAKER));assertFalse(p.leaked);
        tap("세부 조절");tap("설정 및 도움말");tap("다크");advance(300);tap("뒤로");draw("35-detail-dark");
        assertTrue(find(root(),"세부 조절").isSelected());
    }
    @Test @Config(shadows=Sim.class,qualifiers="ko-rKR-w901dp-h742dp-land-xhdpi")
    public void motionFold()throws Exception{
        start(new Sim(),false);report(79,82,35);wear(1,1);advance(1100);draw("36-quick-fold");
        tap("세부 조절");draw("37-detail-fold");tap("간편 설정");
        assertTrue(find(root(),"착용 감지 자동화").isShown());
    }
    @Test @Config(qualifiers="ko-rKR-w320dp-h690dp-port-xhdpi",fontScale=1.35f)
    public void largeType()throws Exception{
        home();draw("38-quick-large");tap("세부 조절");draw("39-detail-large");
        tap("착용과 재생 설정");draw("40-playback-large");
    }
    @Test @Config(shadows=Sim.class) public void latePauseCantStartAfterRemovingBoth()throws Exception{
        Player p=playing();
        java.util.concurrent.CountDownLatch hold=new java.util.concurrent.CountDownLatch(1);
        java.util.concurrent.ExecutorService queue=ReflectionHelpers.getField(svc,"worker");
        queue.execute(()->{try{hold.await(5,java.util.concurrent.TimeUnit.SECONDS);}catch(InterruptedException e){Thread.currentThread().interrupt();}});
        try{
            raw(new byte[]{7,2,1,2});advance(170);
            assertTrue((Boolean)ReflectionHelpers.getField(svc,"pausing"));
            raw(new byte[]{6,2,1,2});advance(170);
        }finally{hold.countDown();}
        drain();drain();advance(500);calls("phone");
        wear(1,1);drain();calls("phone","buds");assertEquals(1,p.pauses.get());assertEquals(0,p.plays.get());
    }
    @Test @Config(shadows=Sim.class) public void videoInterruptedBySystemDuringReturn()throws Exception{
        Player p=playing();tap("이어 듣기");wear(2,2);drain();calls("phone");
        Player video=new Player(svc,sim);video.track("phone video");
        sim.atReturn=()->video.state(false);
        wear(1,2);drain();calls("phone","buds");assertEquals(0,p.plays.get());assertEquals(0,video.plays.get());
    }
    @Test @Config(shadows=Sim.class) public void popupFreeAndSpeakerOffOnNormalLaunch()throws Exception{
        start(new Sim(),false);wear(1,1);report(88,76,64);advance(1200);draw("41-home-normal");
        wear(1,2);advance(1000);draw("42-home-removed");
        wear(2,2);advance(1000);wear(1,1);calls();assertNull(ShadowAlertDialog.getLatestAlertDialog());
        assertFalse(Features.on(a,Features.SPEAKER));
    }
    @Test @Config(qualifiers="ko-rKR-w384dp-h830dp-port-night-xhdpi")
    public void widgetFollowsNightPalette()throws Exception{
        String k=Charge.key(WearLogic.Model.FOUR_PRO,Sim.DEVICE);Charge.focus(a,k);
        Charge.save(a,k,new int[]{88,95,76},System.currentTimeMillis(),false);
        widgetSize(332,152,"43-night-widget","76%");
        assertEquals(0xff191a1e,a.getColor(R.color.widget_panel));
    }
    @Test public void appearancePersists()throws Exception{
        assertEquals(Appearance.SYSTEM,Appearance.read(a));palette(false);
        home();tap("설정 및 도움말");tap("다크");advance(350);
        assertEquals(Appearance.DARK,Appearance.read(a));
        palette(true);draw("11-night-options");
        assertTrue(find(root(),"다크 모드").isSelected());
        ctl.recreate();a=ctl.get();advance(200);
        palette(true);assertNotNull(find(root(),"화면 모드"));
        tap("뒤로");palette(true);draw("12-night-home");
        tap("둘 다 빼면 스피커로");
        AlertDialog dlg=ShadowAlertDialog.getLatestAlertDialog();
        assertTrue(dlg.isShowing());
        android.util.TypedValue v=new android.util.TypedValue();
        assertTrue(dlg.getContext().getTheme().resolveAttribute(android.R.attr.colorBackground,v,true));
        assertEquals(0xff191a1e,v.data);
        confirm(false);
        tap("설정 및 도움말");tap("라이트");advance(100);palette(false);
        assertEquals(Appearance.LIGHT,Appearance.read(a));
        tap("시스템");advance(100);palette(false);
        assertEquals(Appearance.SYSTEM,Appearance.read(a));assertFalse(Features.on(a,Features.SPEAKER));
        assertNull(shadowOf(a.getApplication()).getNextStartedService());
    }
    @Test @Config(qualifiers="ko-rKR-w384dp-h830dp-port-night-xhdpi") public void followsNight()throws Exception{
        palette(true);draw("13-night-start");tap("권한 설정으로");palette(true);draw("14-night-permissions");
        tap("나중에 설정하고 둘러보기");tap("설정 및 도움말");palette(true);
        assertTrue(find(root(),"시스템 설정 따르기").isSelected());
        tap("라이트");advance(400);palette(false);tap("시스템");advance(400);
        assertEquals(Appearance.SYSTEM,Appearance.read(a));palette(true);
    }
    @Test @Config(qualifiers="ko-rKR-w320dp-h690dp-port-night-xhdpi") public void darkNarrow()throws Exception{
        home();tap("설정 및 도움말");palette(true);draw("15-night-narrow-options");
        for(String s:new String[]{"시스템 설정 따르기","라이트 모드","다크 모드"}){
            View cell=find(root(),s);
            assertTrue(cell.isClickable());assertTrue(cell.getWidth()>=96);assertTrue(cell.getHeight()>=96);
        }
    }
    @Test @Config(qualifiers="ko-rKR-w848dp-h670dp-land-night-xhdpi") public void darkInsideScreen()throws Exception{
        palette(true);draw("16-night-wide-start");home();draw("17-night-wide-home");
        tap("설정 및 도움말");draw("18-night-wide-options");palette(true);
    }
    @Test @Config(shadows=Sim.class) public void darkSwitchWhileActive()throws Exception{
        start(new Sim(),true);wear(1,1);advance(1100);calls();
        tap("설정 및 도움말");tap("다크");advance(200);palette(true);
        assertTrue(Features.on(a,Features.SPEAKER));assertTrue(Features.on(a,WearService.KEY_AUTO));
        tap("뒤로");report(88,91,76);advance(1200);draw("19-four-pro");
        wear(1,2);advance(1000);draw("20-night-one");calls();
        wear(2,2);advance(1000);calls("phone");draw("21-night-removed");
        tap("설정 및 도움말");tap("라이트");advance(200);palette(false);calls("phone");
        wear(1,1);advance(1000);calls("phone","buds");
    }
    @Test @Config(shadows=Sim.class,qualifiers="ko-rKR-w384dp-h830dp-port-night-xhdpi") public void drawBuds3()throws Exception{
        Sim fixture=new Sim();fixture.model="Galaxy Buds3";
        Features.set(a,Features.BUDS3,true);start(fixture,false);
        report(92,90,64);wear(1,1);advance(1100);assertEquals(WearLogic.Model.THREE,WearService.model);draw("22-three");
    }
    @Test @Config(shadows=Sim.class,qualifiers="ko-rKR-w384dp-h830dp-port-night-xhdpi") public void drawBuds3Pro()throws Exception{
        Sim fixture=new Sim();fixture.model="Galaxy Buds3 Pro";
        Features.set(a,Features.BUDS3,true);start(fixture,false);
        report(71,66,15);wear(1,1);advance(1100);assertEquals(WearLogic.Model.THREE_PRO,WearService.model);draw("23-three-pro");
    }
    @Test public void distinctArtAndSignals(){
        BudsView art=new BudsView(a,false,true);
        art.layout(0,0,752,388);
        Bitmap old=null;
        for(WearLogic.Model model:new WearLogic.Model[]{WearLogic.Model.FOUR_PRO,WearLogic.Model.THREE,WearLogic.Model.THREE_PRO}){
            art.wear(model,-1,-1);
            Bitmap img=Bitmap.createBitmap(752,388,Bitmap.Config.ARGB_8888);
            art.draw(new Canvas(img));
            if(old!=null)assertFalse(old.sameAs(img));
            old=img;
            Bitmap cached=ReflectionHelpers.getField(art,"layer");
            art.wear(model,1,2);
            Bitmap status=Bitmap.createBitmap(752,388,Bitmap.Config.ARGB_8888);
            art.draw(new Canvas(status));
            assertSame(cached,ReflectionHelpers.getField(art,"layer"));
            assertEquals(0xff7ce3c4,status.getPixel(264,354));assertEquals(0xffffbf90,status.getPixel(488,354));
            assertNotEquals(status.getPixel(264,354),img.getPixel(264,354));
        }
    }

    ChargeMonitor monitor(){return ReflectionHelpers.getStaticField(ChargeMonitor.class,"current");}
    void battery(BluetoothDevice device,byte[] payload){
        assertNotNull(monitor());
        monitor().onReceive(a,new Intent(WearService.META_ACTION).putExtra(BluetoothDevice.EXTRA_DEVICE,device)
            .putExtra(WearService.META_EXTRA,payload));
    }
    void report(int left,int right,int cradle){
        battery(sim.bud,new byte[]{8,2,1,(byte)left,9,2,1,(byte)right,10,2,1,(byte)cradle});
    }
    @Test @Config(shadows=Sim.class) public void keepChargeThroughExitAndMissingReadings()throws Exception{
        start(new Sim(),false);
        assertNotNull(find(root(),"미확인"));
        report(86,96,73);advance(1200);
        Charge charge=new Charge(a);
        assertEquals(86,charge.percent(0));assertEquals(96,charge.percent(1));assertEquals(73,charge.percent(2));
        long seen=charge.at(2);
        assertTrue(seen>0);
        assertNotNull(find(root(),"73%"));
        assertNotNull(find(root(),"왼쪽   확인 중, 마지막 배터리 86%, "+charge.when(0,true)+" 확인"));
        assertNotNull(find(root(),"오른쪽   확인 중, 마지막 배터리 96%, "+charge.when(1,true)+" 확인"));
        draw("24-remembered");
        wear(1,1);report(78,74,255);advance(1200);
        assertEquals(73,new Charge(a).percent(2));assertEquals(seen,new Charge(a).at(2));
        assertEquals(78,new Charge(a).percent(0));
        monitor().onReceive(a,new Intent(BluetoothDevice.ACTION_ACL_DISCONNECTED).putExtra(BluetoothDevice.EXTRA_DEVICE,sim.bud));
        service.destroy();service=null;
        Features.prefs(a).edit().putBoolean(WearService.KEY_AUTO,false).apply();
        ctl.recreate();a=ctl.get();advance(1100);
        assertEquals(73,new Charge(a).percent(2));assertEquals(seen,new Charge(a).at(2));
        assertNotNull(find(root(),"73%"));tap("충전 케이스");
        AlertDialog dialog=ShadowAlertDialog.getLatestAlertDialog();
        assertNotNull(dialog);
        String msg=((TextView)dialog.findViewById(android.R.id.message)).getText().toString();
        assertTrue(msg.contains("73%")&&msg.contains("78%")&&msg.contains("74%"));
        dialog.dismiss();calls();
        assertFalse(Charge.history(a).getAll().toString().contains(Sim.DEVICE));
    }
    @Test @Config(shadows=Sim.class) public void rejectsBadChargePackets()throws Exception{
        start(new Sim(),true);wear(1,1);report(12,24,98);
        battery(sim.bud,new byte[]{10,2,1,40,8,2,1});
        battery(sim.bud,new byte[]{10,2,1,26,10,2,1,23});
        battery(ShadowBluetoothDevice.newInstance("10:10:20:20:30:30"),new byte[]{10,2,1,22});
        report(-1,-1,127);advance(1200);
        assertEquals(98,new Charge(a).percent(2));
        assertEquals(1,WearService.l);assertEquals(1,WearService.r);calls();
        report(15,11,0);advance(1200);assertNotNull(find(root(),"0%"));calls();
        shadowOf(a.getApplication()).denyPermissions(connect);report(11,12,93);
        assertEquals(0,new Charge(a).percent(2));
    }
    @Test public void separateHistoryAndAge(){
        String first=Charge.key(WearLogic.Model.FOUR_PRO,"02:00:00:00:00:01");
        String second=Charge.key(WearLogic.Model.FOUR_PRO,"02:00:00:00:00:02");
        Charge.focus(a,first);
        Charge.save(a,first,new int[]{25,22,86},5000,false);
        Charge.save(a,first,new int[]{11,10,34},2000,true);
        Charge.save(a,first,new int[]{25,22,86},9000,true);
        assertEquals(5000,new Charge(a).at(2));assertEquals(86,new Charge(a).percent(2));
        Charge.focus(a,second);assertEquals(-1,new Charge(a).percent(2));
        Charge.save(a,first,new int[]{20,21,40},11000,false);
        assertEquals(-1,new Charge(a).percent(2));
        Charge.save(a,second,new int[]{20,21,40},12000,true);
        assertEquals(40,new Charge(a).percent(2));
        Charge.focus(a,first);assertEquals(86,new Charge(a).percent(2));
    }
    @Test @Config(shadows=Sim.class) public void listenWhileVisibleWithoutStartingAutomation(){
        configure();sim=new Sim();sim.attach(a);
        report(64,66,35);advance(1100);
        assertNotNull(find(root(),"35%"));assertFalse(WearService.running);calls();
        ctl.pause();assertNull(monitor());ctl.resume();advance(1100);
        assertEquals(35,new Charge(a).percent(2));
        assertNull(shadowOf(a.getApplication()).getNextStartedService());
    }
    @Test @Config(shadows=Sim.class) public void listenWhileAutomationEnabled()throws Exception{
        start(new Sim(),false);ctl.pause();
        report(29,41,32);assertEquals(32,new Charge(a).percent(2));calls();
        ctl.resume();advance(1300);assertNotNull(find(root(),"32%"));
        sim.model="Galaxy Buds3 FE";
        shadowOf(sim.bud).setName(sim.model);report(84,85,88);assertEquals(32,new Charge(a).percent(2));
        shadowOf(sim.bud).setName("Galaxy Buds3");report(50,53,80);assertEquals(32,new Charge(a).percent(2));
        Features.set(a,Features.BUDS3,true);report(50,53,80);advance(1100);
        assertEquals(80,new Charge(a).percent(2));assertEquals(WearLogic.Model.THREE,new Charge(a).model);
    }
    void widgetSize(int w,int h,String tag,String text)throws Exception{
        View v=ChargeWidget.render(a).apply(a,new FrameLayout(a));
        v.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));
        v.layout(0,0,w,h);
        assertTrue(((TextView)v.findViewById(R.id.case_percent)).getText().toString().equals(text));
        assertNotNull(((ImageView)v.findViewById(R.id.cradle)).getDrawable());
        Bitmap img=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(img));
        try(OutputStream out=new FileOutputStream("build/runtime/output/"+tag+".png")){
            assertTrue(img.compress(Bitmap.CompressFormat.PNG,100,out));
        }
    }
    @Test public void widgetKeepsDateWithoutService()throws Exception{
        widgetSize(286,140,"25-widget-empty","미확인");
        String k=Charge.key(WearLogic.Model.FOUR_PRO,Sim.DEVICE);Charge.focus(a,k);
        Charge.save(a,k,new int[]{88,95,76},System.currentTimeMillis(),false);
        widgetSize(332,152,"26-widget","76%");
        widgetSize(220,104,"27-widget-small","76%");
        assertFalse(WearService.running);
    }
    @Test @Config(shadows=Sim.class,qualifiers="ko-rKR-w320dp-h690dp-port-night-xhdpi") public void caseSmall()throws Exception{
        start(new Sim(),false);report(90,85,100);advance(1200);
        assertNotNull(find(root(),"100%"));draw("28-case-narrow");
    }

    @Test @Config(shadows=Sim.class) public void caseArrivesBeforeAudioPort(){
        configure();sim=new Sim();sim.attach(a);
        ShadowAudioManager am=Shadow.extract(sim.audio);
        am.setOutputDevices(Collections.emptyList());
        report(64,66,48);assertEquals(-1,new Charge(a).percent(2));
        sim.sync();advance(800);assertEquals(48,new Charge(a).percent(2));
        am.setOutputDevices(Collections.emptyList());report(60,65,40);advance(6200);
        sim.sync();advance(800);ChargeMonitor.checkNow();
        assertEquals(48,new Charge(a).percent(2));calls();
    }
    @Test public void pinFromSettings(){
        home();tap("설정 및 도움말");
        tap("케이스 배터리 위젯 추가");
        AlertDialog d=ShadowAlertDialog.getLatestAlertDialog();
        if(d!=null&&d.isShowing())d.dismiss();
        assertFalse(WearService.running);assertFalse(Features.on(a,Features.SPEAKER));
    }

    @Test @Config(shadows=Sim.class) public void widgetHostReceivesUpdates(){
        Application app=a.getApplication();
        android.appwidget.AppWidgetManager manager=android.appwidget.AppWidgetManager.getInstance(app);
        ShadowAppWidgetManager host=Shadow.extract(manager);
        int id=host.createWidget(ChargeWidget.class,R.layout.charge_widget);
        assertNotNull(find(host.getViewFor(id),"미확인"));
        configure();sim=new Sim();sim.attach(a);report(86,73,47);advance(1200);
        assertNotNull(find(host.getViewFor(id),"47%"));
        report(85,72,255);advance(1200);
        assertNotNull(find(host.getViewFor(id),"47%"));
        report(85,72,48);advance(1200);
        assertNotNull(find(host.getViewFor(id),"48%"));
        assertFalse(WearService.running);calls();
    }
}
