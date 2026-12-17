package kr.hiddentech.airbuds;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Static artwork and live wear state are separate, so changes do not redraw the metal or grille. */
final class BudsView extends View {
    private final boolean welcome,night;
    private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG|Paint.DITHER_FLAG);
    private final RectF dest=new RectF();
    private final int[] bars={12,25,42,27,14};
    private Bitmap layer;
    private WearLogic.Model model=WearLogic.Model.FOUR_PRO;
    private int left=-1,right=-1;

    BudsView(Context c,boolean welcome,boolean night){
        super(c);this.welcome=welcome;this.night=night;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    void wear(WearLogic.Model device,int l,int r){
        if(device==WearLogic.Model.OTHER)device=WearLogic.Model.FOUR_PRO;
        if(device==model&&l==left&&r==right)return;
        if(device!=model){layer=null;model=device;}
        left=l;right=r;invalidate();
    }
    @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){
        super.onSizeChanged(w,h,oldW,oldH);layer=null;
    }
    @Override protected void onDetachedFromWindow(){layer=null;super.onDetachedFromWindow();}
    private void indicator(Canvas c,float x,int state){
        if(state!=1&&state!=2)return;
        int accent=state==1?(night?0xff7ce3c4:0xff00735b):(night?0xffffbf90:0xff8f4109);
        ink.setColor(accent);
        c.drawRoundRect(x-10,175.5f,x+10,178.5f,2,2,ink);
    }
    @Override protected void onDraw(Canvas c){
        float s=Math.min(getWidth()/BudsArt.W,getHeight()/BudsArt.H);
        if(s<=0)return;
        if(layer==null)layer=BudsArt.render(model,night,Math.min(4,Math.max(2,s*1.45f)));
        c.save();c.translate((getWidth()-BudsArt.W*s)/2,(getHeight()-BudsArt.H*s)/2);c.scale(s,s);
        dest.set(0,0,BudsArt.W,BudsArt.H);ink.setColor(Color.WHITE);
        c.drawBitmap(layer,null,dest,ink);
        int color=welcome||left==1||right==1?(night?0xff97bcff:0xff1356cd):(night?0xff3d414c:0xffb9bfca);
        ink.setColor(color);
        for(int i=0;i<bars.length;i++){
            float x=BudsArt.W/2+(i-2)*7.7f,h=bars[i]/2f;
            c.drawRoundRect(x-2.2f,92-h,x+2.2f,92+h,2.2f,2.2f,ink);
        }
        if(!welcome){indicator(c,132,left);indicator(c,244,right);}
        c.restore();
    }
}
