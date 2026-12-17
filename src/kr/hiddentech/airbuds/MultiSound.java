package kr.hiddentech.airbuds;
import android.content.*;
import android.media.AudioManager;
import android.provider.Settings;
import java.lang.reflect.Method;

/** Optional Samsung path. Respect the normal system API policy. */
final class MultiSound implements SeparateSound.Device {
    private final AudioManager am;
    private final ContentResolver cr;
    private final SeparateSound change=new SeparateSound(this);
    private Method set, is;
    MultiSound(Context c) {
        am=c.getSystemService(AudioManager.class);
        cr=c.getContentResolver();
        try {
            set=AudioManager.class.getMethod("setMultiSoundOn",boolean.class);
            is=AudioManager.class.getMethod("isMultiSoundOn");
        }catch(ReflectiveOperationException|SecurityException ignored){}
    }
    boolean accessible(){
        if(set==null||is==null)return false;
        try { enabled();return true; } catch(Exception ignored){return false;}
    }
    public String speakerApp(){
        String a=Settings.System.getString(cr,"multisound_app");
        return Settings.System.getInt(cr,"multisound_devicetype",-1)==0 ? a : null;
    }
    public boolean enabled() throws Exception {return (Boolean)is.invoke(am);}
    public void enable(boolean on) throws Exception {set.invoke(am,on);}
    boolean available(){
        try { String a=speakerApp();return accessible()&&a!=null&&!a.isEmpty()&&!enabled(); }
        catch(Exception e){return false;}
    }
    boolean ownsChange(){return change.ownsChange();}
    String speakerOn() throws Exception {
        return accessible()&&change.take()?"OK separate sound on":"SKIP separate sound unavailable";
    }
    boolean release() throws Exception {return change.restore();}
}
