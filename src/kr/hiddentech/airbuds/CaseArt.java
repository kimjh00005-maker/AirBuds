package kr.hiddentech.airbuds;

import android.graphics.*;

/** Low-profile Buds4 cradle or the taller Buds3 case. Static artwork, no status inference. */
final class CaseArt {
    private static final Shader.TileMode CLAMP=Shader.TileMode.CLAMP;
    static Bitmap render(WearLogic.Model model){
        Bitmap b=Bitmap.createBitmap(240,192,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(b);c.scale(2,2);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.DITHER_FLAG);
        boolean three=model.experimental();
        float x=three?15:5,w=120-2*x,top=three?5:12,bottom=three?90:82,join=three?44:48;
        c.save();c.translate(60,bottom);c.scale(56,6);
        p.setShader(new RadialGradient(0,0,1,0x80020917,0x00020917,CLAMP));
        c.drawCircle(0,0,1,p);c.restore();
        RectF bounds=new RectF(x,top,x+w,bottom);
        Path shell=new Path();shell.addRoundRect(bounds,three?23:27,three?23:27,Path.Direction.CW);
        c.save();c.clipPath(shell);
        p.setShader(new LinearGradient(x,0,x+w,0,new int[]{0xffa1b2c9,0xffe6effd,0xfffefefe,0xffeaf2ff,0xffa2b3d0},new float[]{0,.12f,.43f,.81f,1},CLAMP));
        c.drawPath(shell,p);
        p.setShader(new LinearGradient(0,join,0,bottom,new int[]{0x75ffffff,0x00ffffff,0x6159688f,0xc3455978},new float[]{0,.40f,.87f,1},CLAMP));
        c.drawRect(x,join,x+w,bottom,p);
        // Translucent lid with a recessed tray and two curved earbud wells.
        p.setShader(new LinearGradient(0,top,0,join,0xffb9cade,0xff465977,CLAMP));
        c.drawRect(x,top,x+w,join,p);
        p.setShader(new LinearGradient(x,top+6,x+w,join,0xfff2f6fc,0xff93a9c3,CLAMP));
        c.drawRoundRect(x+4,top+4,x+w-4,join+1,18,18,p);
        for(int sign:new int[]{-1,1}){
            float cx=60+sign*w*.215f,cy=top+(join-top)*.58f;
            c.save();c.rotate(three?-sign*12:sign*22,cx,cy);
            p.setShader(new LinearGradient(cx,cy-12,cx,cy+11,new int[]{0xff4a5c79,0xff93aac8,0xffeaf1fd},null,CLAMP));
            c.drawRoundRect(cx-14,cy-11,cx+14,cy+11,11,11,p);
            p.setShader(null);p.setColor(0x9c7287a5);
            c.drawRoundRect(cx-4,cy-1,cx+4,cy+13,4,4,p);c.restore();
        }
        p.setShader(new LinearGradient(x,top,x+w*.86f,join,new int[]{0xbbe4f0ff,0x93f6ffff,0x25d9ebff,0x77d0e2f3},new float[]{0,.31f,.32f,1},CLAMP));
        c.drawRect(x,top,x+w,join,p);
        p.setShader(null);p.setColor(0xaef9ffff);
        c.drawRoundRect(x+16,top+3,x+w-17,top+5,1,1,p);
        p.setColor(0x99415770);c.drawRect(x,join-1.8f,x+w,join,p);
        p.setColor(0x99ffffff);c.drawRect(x,join,x+w,join+1.2f,p);
        p.setColor(0xff66758d);c.drawRoundRect(57,join+9,63,join+12,1.5f,1.5f,p);
        p.setColor(0xffa0b6c9);c.drawRoundRect(58,join+9.5f,62,join+10.3f,.4f,.4f,p);
        c.restore();p.setStyle(Paint.Style.STROKE);p.setColor(0xbbeeffff);p.setStrokeWidth(1.2f);
        c.drawPath(shell,p);
        return b;
    }
}
