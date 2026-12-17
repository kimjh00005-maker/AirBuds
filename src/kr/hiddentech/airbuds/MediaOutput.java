package kr.hiddentech.airbuds;

import android.content.Context;
import android.media.*;
import android.os.*;
import java.util.*;
import static kr.hiddentech.airbuds.RouteCycle.*;

/** API 35+. Registers a local media router only while output switching is enabled. */
final class MediaOutput {
    interface Listener { void changed(Action result,String message); }
    private final Listener listener;
    private final boolean oneShot;
    private final Context context;
    private final AudioManager audio;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final RouteCycle cycle=new RouteCycle();
    private MediaRouter2 router;
    private boolean closing;
    private final Runnable poll=()->check(false);
    private final MediaRouter2.RouteCallback routes=new MediaRouter2.RouteCallback(){
        @Override public void onRoutesUpdated(List<MediaRoute2Info> list){wake();}
    };
    private final MediaRouter2.ControllerCallback controllers=new MediaRouter2.ControllerCallback(){
        @Override public void onControllerUpdated(MediaRouter2.RoutingController c){wake();}
    };
    private void wake(){
        if(active()){main.removeCallbacks(poll);main.post(poll);}
    }
    MediaOutput(Context c,Listener l){this(c,l,false);}
    MediaOutput(Context c,Listener l,boolean test){
        oneShot=test;
        context=c.getApplicationContext();audio=c.getSystemService(AudioManager.class);listener=l;
        try{
            router=MediaRouter2.getInstance(context);
            router.registerRouteCallback(context.getMainExecutor(),routes,new RouteDiscoveryPreference.Builder(
                    Collections.singletonList(MediaRoute2Info.FEATURE_LIVE_AUDIO),false).build());
            router.registerControllerCallback(context.getMainExecutor(),controllers);
        }catch(RuntimeException|LinkageError ex){detach();}
    }
    boolean active(){return cycle.active();}
    boolean registered(){return router!=null;}
    static boolean bt(int type){
        return type==MediaRoute2Info.TYPE_BLUETOOTH_A2DP||type==MediaRoute2Info.TYPE_BLE_HEADSET;
    }
    static boolean automatic(MediaRoute2Info r){
        return r.isSystemRoute()&&r.getSuitabilityStatus()==MediaRoute2Info.SUITABILITY_STATUS_SUITABLE_FOR_DEFAULT_TRANSFER;
    }
    private Snapshot read(){
        Snapshot s=new Snapshot();
        if(router==null||!Features.scan(context)||audio.getMode()!=AudioManager.MODE_NORMAL)return s;
        s.normal=true;s.quiet=!audio.isMusicActive();
        MediaRouter2.RoutingController rc=router.getSystemController();
        List<MediaRoute2Info> selection=rc.getSelectedRoutes();
        List<AudioDeviceInfo> physical=audio.getAudioDevicesForAttributes(WearService.MUSIC);
        if(selection.size()!=1||!selection.get(0).isSystemRoute()||physical.size()!=1)return s;
        MediaRoute2Info source=selection.get(0);
        s.single=true;s.selected=source.getId();s.self=rc.wasTransferInitiatedBySelf();
        AudioDeviceInfo d=physical.get(0);
        s.speakerOutput=d.getType()==AudioDeviceInfo.TYPE_BUILTIN_SPEAKER;
        s.bluetooth=bt(source.getType())&&automatic(source)&&source.getType()==d.getType();
        if(s.bluetooth)s.address=d.getAddress();
        int speakers=0;
        for(MediaRoute2Info r:rc.getTransferableRoutes()){
            if(!automatic(r))continue;
            if(r.getType()==MediaRoute2Info.TYPE_BUILTIN_SPEAKER){s.speaker=r.getId();speakers++;}
            if(bt(r.getType())&&r.getId().equals(cycle.buds))s.listed=true;
        }
        if(speakers!=1)s.speaker="";
        return s;
    }
    String availability(String target){
        try{
            Snapshot s=read();
            if(router==null||!s.normal)return "통화 상태와 주변 기기 권한을 확인해 주세요.";
            if(!s.single||!s.bluetooth||!target.equalsIgnoreCase(s.address))return "미디어 출력에서 연결한 버즈 한 대만 선택하세요.";
            if(s.speaker.isEmpty())return "이 기기에서는 스피커 자동 전환을 사용할 수 없어요.";
            if(!s.quiet)return "재생 중에는 스피커로 전환하지 않아요.";
            return "";
        }catch(RuntimeException|LinkageError e){return "시스템 미디어 출력을 확인할 수 없어요.";}
    }
    void take(String target){
        if(active()||closing)return;
        try{
            Snapshot s=read();
            Action action=cycle.begin(s,target,SystemClock.elapsedRealtime());
            if(action==Action.NONE){
                String reason=availability(target);
                listener.changed(Action.UNAVAILABLE,reason.isEmpty()?"미디어 출력이 바뀌어 전환을 보류했어요.":reason);
            }else dispatch(action);
        }catch(RuntimeException|LinkageError e){fail();}
    }
    void release(){if(active())check(true);}
    void abandon(){
        if(active()){cycle.end(Action.EXTERNAL);dispatch(Action.EXTERNAL);}
    }
    private void check(boolean restore){
        if(!active())return;
        try{
            Phase old=cycle.phase;
            Action a=cycle.update(read(),SystemClock.elapsedRealtime(),restore);
            if(old!=cycle.phase&&cycle.phase==Phase.AT_PHONE)listener.changed(Action.NONE,"휴대폰 스피커 사용 중 · 버즈를 끼면 돌아가요");
            dispatch(a);
        }catch(RuntimeException|LinkageError e){fail();}
    }
    private void fail(){cycle.end(Action.FAILED);dispatch(Action.FAILED);}
    private void dispatch(Action a){
        main.removeCallbacks(poll);
        if(a==Action.PHONE||a==Action.BUDS){
            if(!send(a==Action.PHONE)){fail();return;}
            listener.changed(a,a==Action.PHONE?"스피커 전환 확인 중":"원래 버즈로 돌아가는 중");
        }else if(a==Action.BACK)listener.changed(a,"버즈로 돌아왔어요");
        else if(a==Action.EXTERNAL)listener.changed(a,"출력 변경 감지 · 미디어 출력을 확인해 주세요.");
        else if(a==Action.FAILED)listener.changed(a,"전환 미확인 · 빠른 설정에서 미디어 출력을 확인하세요.");
        if(cycle.waiting())main.postDelayed(poll,130);
        if(!active()&&closing)detach();
    }
    private boolean send(boolean out){
        if(router==null||!Features.scan(context)||audio.getMode()!=AudioManager.MODE_NORMAL)return false;
        if(out){
            if(oneShot?WearService.running:!Features.on(context,Features.SPEAKER))return false;
            if(!read().ready(cycle.address))return false;
        }
        MediaRouter2.RoutingController rc=router.getSystemController();
        List<MediaRoute2Info> source=rc.getSelectedRoutes();
        if(source.size()!=1||!source.get(0).getId().equals(out?cycle.buds:cycle.phone))return false;
        if(!out&&(!rc.wasTransferInitiatedBySelf()||(oneShot&&audio.isMusicActive())))return false;
        for(MediaRoute2Info r:rc.getTransferableRoutes()){
            if(!automatic(r)||!r.getId().equals(out?cycle.phone:cycle.buds))continue;
            if(out?r.getType()!=MediaRoute2Info.TYPE_BUILTIN_SPEAKER:!bt(r.getType()))continue;
            if(out&&audio.isMusicActive())return false;
            router.transferTo(r);return true;
        }
        return false;
    }
    void close(){
        closing=true;
        if(active())release();else detach();
    }
    private void detach(){
        main.removeCallbacksAndMessages(null);
        if(router==null)return;
        try{router.unregisterControllerCallback(controllers);}catch(RuntimeException ignored){}
        try{router.unregisterRouteCallback(routes);}catch(RuntimeException ignored){}
        router=null;
    }
}
