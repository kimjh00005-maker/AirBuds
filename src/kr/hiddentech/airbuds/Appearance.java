package kr.hiddentech.airbuds;

import android.app.UiModeManager;
import android.content.Context;
import android.content.res.Configuration;

/** Independent of automation preferences. Theme changes never start or stop the service. */
final class Appearance {
    static final String KEY="appearance_mode";
    static final int SYSTEM=UiModeManager.MODE_NIGHT_AUTO, LIGHT=UiModeManager.MODE_NIGHT_NO, DARK=UiModeManager.MODE_NIGHT_YES;
    static int read(Context c){
        int mode=Features.prefs(c).getInt(KEY,SYSTEM);
        return mode==LIGHT||mode==DARK?mode:SYSTEM;
    }
    static boolean isDark(Context c){
        int mode=read(c);
        return mode==DARK||(mode==SYSTEM&&(c.getResources().getConfiguration().uiMode
            & Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES);
    }
    static void choose(Context c,int mode){
        if(mode!=SYSTEM&&mode!=LIGHT&&mode!=DARK)return;
        Features.prefs(c).edit().putInt(KEY,mode).apply();
        // Reflect the preference on the next system splash too. AUTO clears the per-app override.
        UiModeManager manager=c.getSystemService(UiModeManager.class);
        if(manager!=null)try{manager.setApplicationNightMode(mode);}catch(RuntimeException ignored){}
    }
    // Motion Lab 0.6.0 assets/theme.css. The activity keeps the existing native view hierarchy.
    final boolean dark;
    final int bg,card,text,sub,line,blue,ice,green,success,button,surface,track,warn,logo;
    final int accentFill,accentText,offTrack,onTrack,switchThumb,ripple;
    Appearance(boolean dark){
        this.dark=dark;
        bg=dark?0xff08090b:0xfff2f3f6;
        card=dark?0xff191a1e:0xffffffff;
        text=dark?0xfff4f5f7:0xff16181e;
        sub=dark?0xffb3b7c1:0xff565c67;
        line=dark?0xff31333a:0xffe5e7eb;
        blue=dark?0xff97bcff:0xff1356cd;
        ice=dark?0xff203252:0xffeaf1ff;
        green=dark?0xff7ce3c4:0xff00735b;
        success=dark?0xff13392e:0xffdff6ed;
        warn=dark?0xffffbf90:0xff8f4109;
        button=dark?0xff235dd6:0xff175ad9;
        surface=dark?0xff25282f:0xffe5e8ee;
        track=dark?0xff3d414c:0xffd7dbe3;
        accentFill=card;accentText=text;
        offTrack=dark?0xff464954:0xffabb2c0;
        onTrack=button;switchThumb=0xffffffff;
        logo=0xff3044cc;
        ripple=dark?0x30bad3ff:0x281e6ee1;
    }
}
