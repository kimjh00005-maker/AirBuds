package kr.hiddentech.airbuds;

import android.content.Context;
import android.media.*;
import android.media.session.*;
import android.os.Binder;
import android.os.SystemClock;
import org.robolectric.shadows.*;
import org.robolectric.shadow.api.Shadow;
import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicInteger;

/** Simulates player acknowledgement only, with the platform MediaController controls and token. */
final class Player {
    final AtomicInteger pauses=new AtomicInteger(),plays=new AtomicInteger();
    final MediaController controller;
    final ShadowMediaController shadow;
    final ShadowAudioManager am;
    final Sim routes;
    volatile boolean leaked;
    Player(Context c, Sim sim){
        routes=sim;am=Shadow.extract(sim.audio);
        Binder endpoint=new Binder();
        ISessionController control=(ISessionController)Proxy.newProxyInstance(getClass().getClassLoader(),new Class<?>[]{ISessionController.class},
            (proxy,method,args)->{
                switch(method.getName()){
                    case "hashCode":return System.identityHashCode(proxy);
                    case "equals":return proxy==args[0];
                    case "toString":return "Simulated "+method.getDeclaringClass().getSimpleName();
                    case "asBinder":return endpoint;
                    case "getPackageName":return "example.player";
                    case "pause":pauses.incrementAndGet();state(false);return null;
                    case "play":plays.incrementAndGet();leaked=routes.atPhone;state(true);return null;
                    default:return null;
                }
            });
        endpoint.attachInterface(control,"android.media.session.ISessionController");
        controller=new MediaController(c,new MediaSession.Token(10012,control));
        shadow=Shadow.extract(controller);shadow.setPackageName("example.player");track("one");state(true);
        ShadowMediaSessionManager manager=Shadow.extract(c.getSystemService(MediaSessionManager.class));
        manager.addController(controller);
    }
    void state(boolean playing){
        am.setIsMusicActive(playing);
        shadow.setPlaybackState(new PlaybackState.Builder().setState(playing?PlaybackState.STATE_PLAYING:PlaybackState.STATE_PAUSED,11,1f,SystemClock.elapsedRealtime()).build());
    }
    void track(String id){shadow.setMetadata(new MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_MEDIA_ID,id).build());}
}
