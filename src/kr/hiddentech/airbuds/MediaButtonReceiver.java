package kr.hiddentech.airbuds;
import android.content.*;
import android.view.KeyEvent;

// Static MEDIA_BUTTON receiver so Samsung Sound Assistant ("Favorite media apps") can list AirBuds as an
// Apple Music target. Buds play/pause then reaches Apple Music even when it has no active session.
public final class MediaButtonReceiver extends BroadcastReceiver{
    @Override public void onReceive(Context context,Intent intent){
        if(!Features.on(context,Features.AM_BUTTON)||intent==null||!Intent.ACTION_MEDIA_BUTTON.equals(intent.getAction()))return;
        KeyEvent event;
        try{event=intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT);}catch(RuntimeException e){return;}
        if(event==null||event.getAction()!=KeyEvent.ACTION_DOWN||event.getRepeatCount()!=0||!AppleMusicLink.supported(event.getKeyCode()))return;
        final PendingResult result=goAsync();
        AppleMusicLink.send(context,event.getKeyCode(),r->result.finish());
    }
}
