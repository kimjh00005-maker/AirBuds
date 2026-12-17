package kr.hiddentech.airbuds;
import android.content.*;

// Restarts automation after reboot, but only if the user left it enabled. (Background app updates cannot start
// a foreground service, so MainActivity restores it when the app is next opened.)
public final class BootReceiver extends BroadcastReceiver{
    @Override public void onReceive(Context c,Intent i){
        String a=i==null?null:i.getAction();
        if(!Intent.ACTION_BOOT_COMPLETED.equals(a))return;
        if(!c.getSharedPreferences(WearService.PREFS,Context.MODE_PRIVATE).getBoolean(WearService.KEY_AUTO,false))return;
        if(!Features.on(c,Features.BOOT)||!Features.on(c,Features.SETUP)||c.checkSelfPermission(android.Manifest.permission.BLUETOOTH_CONNECT)!=android.content.pm.PackageManager.PERMISSION_GRANTED)return;
        try{c.startForegroundService(new Intent(c,WearService.class));}
        catch(Exception e){android.util.Log.w(WearService.TAG,"boot restore failed: "+e);}
    }
}
