package kr.hiddentech.airbuds;
import android.content.*;
import android.content.pm.PackageManager;

final class Features {
    static final String PAUSE="f_pause", RESUME="f_resume", RESUME_LIMIT="f_resume_limit",
        PAUSE_ONE="pause_on_one", AFTER_BOTH="resume_after_both", WINDOW_MIN="resume_minutes",
        SPEAKER="f_route_v2", SEPARATE="f_speaker", LEGACY_ALL="f_all_media", BOOT="f_boot", AM_BUTTON="f_am_button", AM_COLD="f_am_cold",
        BUDS3="f_buds3", SETUP="setup_1", CHOICE="model_step_1";
    static SharedPreferences prefs(Context c){return c.getSharedPreferences(WearService.PREFS,Context.MODE_PRIVATE);}
    static boolean defaultValue(String key){
        return PAUSE.equals(key)||PAUSE_ONE.equals(key)||RESUME.equals(key)||RESUME_LIMIT.equals(key)||BOOT.equals(key);
    }
    static boolean on(Context c,String key){return prefs(c).getBoolean(key,defaultValue(key));}
    // Switching every app needs its own consent. A legacy single-app choice stays single-app.
    static void migrate(Context c){
        SharedPreferences p=prefs(c);
        if(p.contains(LEGACY_ALL)){
            SharedPreferences.Editor e=p.edit().remove(LEGACY_ALL);
            if(p.getBoolean(LEGACY_ALL,false))e.putBoolean(SEPARATE,false);
            e.apply();
        }
    }
    static void enableSpeaker(Context c,boolean system){
        prefs(c).edit().putBoolean(SEPARATE,!system).putBoolean(SPEAKER,system).apply();
    }
    static int windowMinutes(Context c){
        if(!on(c,RESUME_LIMIT))return 0;
        return prefs(c).getInt(WINDOW_MIN,10)==2?2:10;
    }
    static void windowMinutes(Context c,int minutes){
        if(minutes==0||minutes==2||minutes==10)
            prefs(c).edit().putBoolean(RESUME_LIMIT,minutes!=0).putInt(WINDOW_MIN,minutes).apply();
    }
    static boolean scan(Context c){
        return c.checkSelfPermission(android.Manifest.permission.BLUETOOTH_SCAN)==PackageManager.PERMISSION_GRANTED;
    }
    static void set(Context c,String key,boolean v){
        if(AM_BUTTON.equals(key)) applyButtonReceiver(c,v);
        prefs(c).edit().putBoolean(key,v).apply();
    }
    static void applyButtonReceiver(Context c,boolean enabled){
        ComponentName target=new ComponentName(c,MediaButtonReceiver.class);
        int state=enabled?PackageManager.COMPONENT_ENABLED_STATE_ENABLED:PackageManager.COMPONENT_ENABLED_STATE_DEFAULT;
        if(c.getPackageManager().getComponentEnabledSetting(target)!=state)
            c.getPackageManager().setComponentEnabledSetting(target,state,PackageManager.DONT_KILL_APP);
    }
}
