package kr.hiddentech.airbuds;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Non-interactive indicator. The whole labelled row is the focus and hit target. */
final class SignalSwitch extends View {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Appearance theme;
    private boolean on;
    SignalSwitch(Context context,Appearance theme){
        super(context);
        this.theme=theme;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    void check(boolean value){
        if(on!=value){on=value;invalidate();}
    }
    @Override protected void onDraw(Canvas c){
        float radius=getHeight()/2f;
        paint.setColor(on?theme.onTrack:theme.offTrack);
        c.drawRoundRect(0,0,getWidth(),getHeight(),radius,radius,paint);
        paint.setColor(theme.switchThumb);
        c.drawCircle(on?getWidth()-radius:radius,radius,radius*.79f,paint);
    }
}
