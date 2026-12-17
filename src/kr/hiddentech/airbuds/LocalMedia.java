package kr.hiddentech.airbuds;
import android.app.NotificationManager;
import android.content.*;
import android.media.MediaMetadata;
import android.media.session.*;
import android.os.SystemClock;
import java.util.*;

// Pause/resume through MediaSessionManager using notification-listener access.
// Pause only when exactly one session is playing; resume only that session,
// only if it is still paused on the same track.
final class LocalMedia{
    private final Context ctx;
    private final MediaSessionManager msm;
    private final NotificationManager nm;
    private final ComponentName listener;
    private MediaSession.Token paused;
    private String pausedTrack;
    private String pausedPkg;
    private long lastUpdate,position,queueItem;
    boolean coldResume;
    LocalMedia(Context c){ctx=c;msm=c.getSystemService(MediaSessionManager.class);nm=c.getSystemService(NotificationManager.class);listener=new ComponentName(c,MediaListener.class);}
    boolean granted(){try{return nm.isNotificationListenerAccessGranted(listener);}catch(Throwable t){return false;}}
    synchronized void clear(){paused=null;pausedTrack=null;pausedPkg=null;}
    private List<MediaController> controllers(){
        return msm.getActiveSessions(listener);
    }
    private static boolean remote(MediaController c){
        MediaController.PlaybackInfo info=c.getPlaybackInfo();
        return info!=null&&info.getPlaybackType()==MediaController.PlaybackInfo.PLAYBACK_TYPE_REMOTE;
    }
    private static String track(MediaController c){MediaMetadata m=c.getMetadata();if(m==null)return "";return m.getString(MediaMetadata.METADATA_KEY_MEDIA_ID)+"|"+m.getString(MediaMetadata.METADATA_KEY_TITLE)+"|"+m.getString(MediaMetadata.METADATA_KEY_ARTIST);}
    private static boolean playing(PlaybackState p){return p!=null&&p.getState()==PlaybackState.STATE_PLAYING;}
    synchronized String pause(){
        try{
            MediaController target=null;
            for(MediaController c:controllers())if(playing(c.getPlaybackState())){if(target!=null&&!target.getSessionToken().equals(c.getSessionToken())){clear();return "SKIP ambiguous playing sessions";}target=c;}
            if(target==null)return "SKIP nothing playing";
            if(remote(target)){clear();return "SKIP remote playback";}
            clear();String before=track(target);long when=SystemClock.elapsedRealtime();target.getTransportControls().pause();
            for(int i=0;i<10;i++){SystemClock.sleep(60);PlaybackState p=target.getPlaybackState();
                if(p!=null&&p.getState()==PlaybackState.STATE_PAUSED&&p.getLastPositionUpdateTime()>=when-1000&&before.equals(track(target))){paused=target.getSessionToken();pausedTrack=before;pausedPkg=target.getPackageName();
                    lastUpdate=p.getLastPositionUpdateTime();position=p.getPosition();queueItem=p.getActiveQueueItemId();
                    return "OK paused (local) "+target.getPackageName();}
            }
            return "WARN pause sent; not confirmed, resume disabled";
        }catch(Throwable t){clear();return "ERROR "+t;}
    }
    synchronized String resume(){
        if(paused==null)return "SKIP no automatic pause to resume";
        try{
            MediaController target=null;
            List<MediaController> active=controllers();
            for(MediaController c:active){
                if(playing(c.getPlaybackState()))return "SKIP already playing";
                if(paused.equals(c.getSessionToken()))target=c;
            }
            if(target==null){
                // Apple Music may drop its session while paused; resume it through its public media service.
                if(coldResume&&active.isEmpty()&&AppleMusicLink.PKG.equals(pausedPkg))return AppleMusicLink.sendNow(ctx,android.view.KeyEvent.KEYCODE_MEDIA_PLAY)+" (Apple Music cold resume)";
                return "SKIP original session gone";
            }
            PlaybackState p=target.getPlaybackState();
            if(remote(target)||p==null||p.getState()!=PlaybackState.STATE_PAUSED||!Objects.equals(track(target),pausedTrack))return "SKIP session changed after pause";
            // A manual play/pause or seek while away supersedes the original automatic pause.
            if(p.getPosition()!=position||p.getLastPositionUpdateTime()!=lastUpdate||p.getActiveQueueItemId()!=queueItem)
                return "SKIP playback was changed";
            target.getTransportControls().play();
            for(int i=0;i<10;i++){SystemClock.sleep(60);if(playing(target.getPlaybackState()))return "OK original session resumed (local)";}
            return "WARN play sent; not yet confirmed";
        }catch(Throwable t){return "ERROR "+t;}finally{clear();}
    }
}
