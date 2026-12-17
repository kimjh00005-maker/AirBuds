package kr.hiddentech.airbuds;
import android.bluetooth.*;
import android.media.*;
import android.content.*;
import android.os.*;
import java.util.*;
import java.lang.reflect.Proxy;
import com.google.common.collect.ImmutableList;
import org.robolectric.shadows.*;
import org.robolectric.shadow.api.Shadow;
import org.robolectric.annotation.*;
import org.robolectric.util.ReflectionHelpers;

/** In-process stand-in only for the system service. The client is Android 15's MediaRouter2.
 * No test-only platform API is referenced in the APK. */
@Implements(value=ServiceManager.class,isInAndroidSdk=false)
public class Sim extends ShadowServiceManager {
    static Binder endpoint;
    static final String DEVICE="10:20:30:40:50:60";
    final List<String> calls=new ArrayList<>();
    final String provider="com.android/.InternalOutput";
    boolean atPhone,external,skip,others,hideBuds,changeAddress;
    int type=AudioDeviceInfo.TYPE_BLUETOOTH_A2DP;
    int status;
    Runnable atReturn;
    IMediaRouter2 client;
    String model="Galaxy Buds4 Pro (0000)";
    BluetoothDevice bud;
    AudioManager audio;
    Context context;
    @Implementation protected static IBinder getService(String id){
        if("media_router".equals(id)&&endpoint!=null)return endpoint;
        return ShadowServiceManager.getService(id);
    }
    @Resetter public static void clear(){endpoint=null;}
    MediaRoute2Info make(String id,int kind){
        return new MediaRoute2Info.Builder(id,id).setSystemRoute(true).setProviderId(provider)
            .addFeature(MediaRoute2Info.FEATURE_LIVE_AUDIO).setType(kind).setSuitabilityStatus("phone".equals(id)?status:0).build();
    }
    List<MediaRoute2Info> choices(){
        return Arrays.asList(make("buds",type),make("phone",MediaRoute2Info.TYPE_BUILTIN_SPEAKER));
    }
    RoutingSessionInfo state(){
        RoutingSessionInfo.Builder b=new RoutingSessionInfo.Builder("music","").setSystemSession(true)
            .addSelectedRoute(atPhone?"phone":"buds")
            .setProviderId(provider);
        if(!hideBuds||!atPhone)b.addTransferableRoute(atPhone?"buds":"phone");
        if(!calls.isEmpty()&&!external)b.setTransferInitiator(android.os.Process.myUserHandle(),context.getPackageName());
        return b.build();
    }
    void sync(){
        ShadowAudioManager am=Shadow.extract(audio);
        AudioDeviceInfo out=AudioDeviceInfoBuilder.newBuilder().setType(atPhone?AudioDeviceInfo.TYPE_BUILTIN_SPEAKER:type).build();
        ReflectionHelpers.setField(ReflectionHelpers.getField(out,"mPort"),"mAddress",atPhone?"":changeAddress?"20:20:30:40:50:60":DEVICE);
        AudioAttributes music=ReflectionHelpers.getStaticField(WearService.class,"MUSIC");
        am.setAudioDevicesForAttributes(music, others?ImmutableList.of(out,out):ImmutableList.of(out));
        if(!atPhone&&!changeAddress)am.setOutputDevices(Collections.singletonList(out));
    }
    void attach(Context c){
        context=c;
        audio=c.getSystemService(AudioManager.class);
        BluetoothAdapter adapter=c.getSystemService(BluetoothManager.class).getAdapter();
        ShadowBluetoothAdapter bluetooth=Shadow.extract(adapter);
        bluetooth.setEnabled(true);
        bud=adapter.getRemoteDevice(DEVICE);
        ShadowBluetoothDevice fake=Shadow.extract(bud);
        fake.setName(model);
        bluetooth.setBondedDevices(Collections.singleton(bud));
        sync();
        endpoint=new Binder();
        IMediaRouterService system=(IMediaRouterService)Proxy.newProxyInstance(getClass().getClassLoader(),new Class<?>[]{IMediaRouterService.class},
            (proxy,method,args)->{
                switch(method.getName()){
                    case "hashCode":return System.identityHashCode(proxy);
                    case "equals":return proxy==args[0];
                    case "toString":return "Simulated "+method.getDeclaringClass().getSimpleName();
                case "asBinder":return endpoint;
                case "getSystemRoutes":return choices();
                case "getSystemSessionInfo":return state();
                case "registerRouter2":client=(IMediaRouter2)args[0];client.notifyRouterRegistered(choices(),state());return null;
                case "transferToRouteWithRouter2":
                    String route=((MediaRoute2Info)args[2]).getOriginalId();
                    calls.add(route);
                    if(skip)return null;
                    atPhone="phone".equals(route);
                    if(!atPhone&&atReturn!=null)atReturn.run();
                    sync();
                    ((IMediaRouter2)args[0]).notifySessionInfoChanged(state());return null;
                case "requestCreateSessionWithRouter2":throw new AssertionError("Expected transfer in the system session");
                default:return method.getReturnType()==boolean.class?Boolean.FALSE:null;
                }
            });
        endpoint.attachInterface(system,"android.media.IMediaRouterService");
    }
}
