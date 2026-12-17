package kr.hiddentech.airbuds;
import android.content.*;
import android.media.session.*;
import android.os.*;
import android.util.Log;
import android.view.KeyEvent;

// Former "AM++ Media Bridge" (R1.3), merged into AirBuds without media3.
//  1. Apple Music has a live media session -> control it directly (notification-listener access).
//  2. No session (process closed)          -> hand a MEDIA_BUTTON intent to Apple Music's exported
//     MediaPlaybackService; media3 dispatches it to the session and resumes the last queue.
// (A plain MediaBrowser connection is refused by Apple Music: "No root for client".)
// Apple Music itself is never modified; only its public media service is used.
final class AppleMusicLink{
    static final String PKG="com.apple.android.music";
    static final ComponentName SERVICE=new ComponentName(PKG,"com.apple.android.music.player.MediaPlaybackService");
    private static final String TAG="AirBuds";
    interface Done{void done(String result);}

    static boolean supported(int code){
        switch(code){
            case KeyEvent.KEYCODE_MEDIA_PLAY:case KeyEvent.KEYCODE_MEDIA_PAUSE:case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:
            case KeyEvent.KEYCODE_HEADSETHOOK:case KeyEvent.KEYCODE_MEDIA_STOP:case KeyEvent.KEYCODE_MEDIA_NEXT:
            case KeyEvent.KEYCODE_MEDIA_PREVIOUS:case KeyEvent.KEYCODE_MEDIA_FAST_FORWARD:case KeyEvent.KEYCODE_MEDIA_REWIND:return true;
            default:return false;
        }
    }
    private static boolean playing(PlaybackState p){return p!=null&&p.getState()==PlaybackState.STATE_PLAYING;}

    private static MediaController session(Context c){
        try{
            for(MediaController mc:c.getSystemService(MediaSessionManager.class).getActiveSessions(new ComponentName(c,MediaListener.class)))
                if(PKG.equals(mc.getPackageName()))return mc;
        }catch(RuntimeException ignored){} // no notification access
        return null;
    }

    // Runs synchronously; safe on any thread (no blocking waits on the caller's looper).
    static String sendNow(Context ctx,int code){
        Context c=ctx.getApplicationContext();
        MediaController mc=session(c);
        if(mc!=null){
            boolean was=playing(mc.getPlaybackState());
            MediaController.TransportControls t=mc.getTransportControls();String action;
            switch(code){
                case KeyEvent.KEYCODE_MEDIA_PLAY:t.play();action="play";break;
                case KeyEvent.KEYCODE_MEDIA_PAUSE:t.pause();action="pause";break;
                case KeyEvent.KEYCODE_MEDIA_STOP:t.stop();action="stop";break;
                case KeyEvent.KEYCODE_MEDIA_NEXT:t.skipToNext();action="next";break;
                case KeyEvent.KEYCODE_MEDIA_PREVIOUS:t.skipToPrevious();action="previous";break;
                case KeyEvent.KEYCODE_MEDIA_FAST_FORWARD:t.fastForward();action="fast-forward";break;
                case KeyEvent.KEYCODE_MEDIA_REWIND:t.rewind();action="rewind";break;
                default:if(was){t.pause();action="pause";}else{t.play();action="play";}
            }
            return "OK "+action+" (session, wasPlaying="+was+")";
        }
        // No live session: only "play" makes sense (resume the last queue). Everything else is a no-op.
        boolean wantsPlay=code==KeyEvent.KEYCODE_MEDIA_PLAY||code==KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE||code==KeyEvent.KEYCODE_HEADSETHOOK;
        if(!wantsPlay)return "SKIP no Apple Music session for "+keyName(code);
        long now=SystemClock.uptimeMillis();
        Intent i=new Intent(Intent.ACTION_MEDIA_BUTTON).setComponent(SERVICE)
            .putExtra(Intent.EXTRA_KEY_EVENT,new KeyEvent(now,now,KeyEvent.ACTION_DOWN,KeyEvent.KEYCODE_MEDIA_PLAY,0));
        try{c.startForegroundService(i);return "OK play (cold start)";}
        catch(RuntimeException e){
            try{c.startService(i);return "OK play (service start)";}catch(RuntimeException e2){return "ERROR "+e.getClass().getSimpleName()+": "+e.getMessage();}
        }
    }

    // Asynchronous wrapper for receivers/UI: work runs on a background thread, callback on main.
    static void send(Context ctx,int code,Done done){
        final Handler main=new Handler(Looper.getMainLooper());
        new Thread(()->{String r;try{r=sendNow(ctx,code);}catch(Throwable t){r="ERROR "+t;}
            Log.i(TAG,"AppleMusic "+keyName(code)+": "+r);final String fr=r;main.post(()->done.done(fr));},"am-link").start();
    }

    static String keyName(int code){return KeyEvent.keyCodeToString(code).replace("KEYCODE_","");}
}
