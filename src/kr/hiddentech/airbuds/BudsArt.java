package kr.hiddentech.airbuds;

import android.graphics.*;

/** Hand-built silhouettes in a 376 x 194 coordinate space. No external image assets. */
final class BudsArt {
    static final float W=376f,H=194f;
    private static final Shader.TileMode CLAMP=Shader.TileMode.CLAMP;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.DITHER_FLAG);
    private final Canvas c;
    private final boolean night;
    private final WearLogic.Model model;
    private BudsArt(Canvas c,WearLogic.Model model,boolean night){
        this.c=c;this.model=model;this.night=night;
    }
    static Bitmap render(WearLogic.Model model,boolean night,float scale){
        Bitmap b=Bitmap.createBitmap(Math.round(W*scale),Math.round(H*scale),Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(b);
        canvas.scale(b.getWidth()/W,b.getHeight()/H);
        new BudsArt(canvas,model,night).scene();
        return b;
    }
    private void fill(int color){p.setStyle(Paint.Style.FILL);p.setShader(null);p.setColor(color);}
    private void linear(float x,float y,float u,float v,int... colors){
        fill(Color.WHITE);p.setShader(new LinearGradient(x,y,u,v,colors,null,CLAMP));
    }
    private void radial(float x,float y,float r,int... colors){
        fill(Color.WHITE);p.setShader(new RadialGradient(x,y,r,colors,null,CLAMP));
    }
    private void stroke(float width,int color){
        fill(color);p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(width);
    }
    private void oval(float x,float y,float w,float h){c.drawOval(x-w,y-h,x+w,y+h,p);}
    private void capsule(float x,float y,float u,float v,float r){c.drawRoundRect(x,y,u,v,r,r,p);}
    private void aura(float x,float y,float rx,float ry,int color){
        c.save();c.translate(x,y);c.scale(rx,ry);
        radial(0,0,1,color,(color&0xffffff)|((color>>>26)<<24),color&0xffffff);
        c.drawCircle(0,0,1,p);c.restore();
    }
    private void scene(){
        for(int side=-1;side<=1;side+=2){
            float x=188+side*80;
            aura(x+2,88,74,80,night?0x182f64ba:0x30213462);
            aura(188+side*56,177,52,7,night?0xb800091b:0x5433344c);
            c.save();c.translate(x,57);c.scale(-side,1);c.rotate(-13);
            if(model==WearLogic.Model.FOUR_PRO)fourPro();
            else three(model==WearLogic.Model.THREE_PRO);
            c.restore();
        }
    }
    // A translucent silicone skirt curls up behind the glazed body.
    private void tip(boolean pro4){
        c.save();c.translate(pro4?-32:-38,pro4?25:22);c.rotate(-36);
        Path dome=new Path();
        dome.moveTo(-26,1);dome.cubicTo(-26,-18,-15,-27,2,-28);
        dome.lineTo(21,-27);dome.lineTo(21,26);
        dome.cubicTo(-9,30,-26,23,-26,1);dome.close();
        linear(-15,-25,-7,28,0xffffffff,0xffe8eef6,0xffd3dce9,0xffa7b5c9);
        c.drawPath(dome,p);
        c.save();c.clipPath(dome);
        aura(-18,-9,16,22,0xcfffffff);
        aura(11,1,30,41,0xc140536b);
        stroke(1.35f,0xaaffffff);c.drawArc(-25,-24,10,24,146,105,false,p);
        linear(-16,1,14,-1,0xffb4bfd0,0xff677789,0xffd1d8e5);oval(10,0,16,28);
        linear(-8,-29,-7,30,0xfff9fcff,0xff99a6b6,0xff546786,0xffd3dde5);oval(13,-1,16,28);
        c.restore();stroke(.7f,0x86f4faff);c.drawPath(dome,p);
        c.restore();
    }
    private void body(boolean four){
        Path shell=new Path();
        shell.moveTo(-40,-10);
        shell.cubicTo(-33,-28,-10,-44,10,-43);
        shell.cubicTo(32,-43,46,-26,45,-6);
        shell.cubicTo(44,12,28,27,8,36);
        shell.cubicTo(-10,44,-30,39,-39,25);
        shell.cubicTo(-45,16,-46,2,-40,-10);shell.close();
        radial(-14,-32,82,0xffffffff,0xfffdfefe,0xffedf1f8,0xffc2cde0,0xff99aac2);
        c.drawPath(shell,p);
        c.save();c.clipPath(shell);
        // Cool fill under the porcelain shell and a softbox reflection across the upper edge.
        aura(29,21,44,25,0x96edf7ff);
        aura(-18,33,44,21,0x66354567);
        Path gloss=new Path();
        gloss.moveTo(-44,2);gloss.cubicTo(-31,-13,9,-23,42,-17);
        gloss.cubicTo(31,-68,-35,-49,-44,2);gloss.close();
        linear(-5,-37,3,-12,0xeaffffff,0x99ffffff,0x06ffffff);
        c.drawPath(gloss,p);
        Path lip=new Path();lip.moveTo(-42,-9);lip.cubicTo(-49,34,-15,57,31,23);
        stroke(2.4f,0x9cfbffff);c.drawPath(lip,p);
        c.translate(0,-1.5f);stroke(.9f,0x7061708c);c.drawPath(lip,p);c.translate(0,1.5f);
        aura(four?2:13,9,29,42,0x9a526688);
        aura(four?4:16,31,20,13,0x95374564);
        c.restore();
        stroke(.8f,0xb8f8fdff);c.drawPath(shell,p);
    }
    private void fourPro(){
        tip(true);body(true);
        // The top of the silver blade is embedded in the shell. A narrow bevel catches the rim light.
        linear(-16,0,16,0,0xff7c8a9c,0xffeff5ff,0xff929fb1,0xffeef3fb,0xff748196);
        capsule(-15.4f,-33.5f,15.4f,111,15.4f);
        linear(-14,-29,12,108,0xffeaf0fa,0xff8d98ad,0xfff3f7ff,0xff8692a5);
        capsule(-14.25f,-32.5f,14.25f,109.9f,14.25f);
        Path face=new Path();face.addRoundRect(-13.6f,-32,13.6f,109,13.6f,13.6f,Path.Direction.CW);
        c.save();c.clipPath(face);
        fill(Color.WHITE);
        p.setShader(new LinearGradient(0,-32,1.2f,110,
            new int[]{0xffb8c2cd,0xffe0e6eb,0xfffafbff,0xffadb5c0,0xff7a8496,0xffb8c0cc,0xffd3dae3,0xffb8c1cf,0xffe3e9f2},
            new float[]{0,.12f,.225f,.276f,.319f,.373f,.47f,.88f,1},CLAMP));
        c.drawRect(-15,-34,15,111,p);
        linear(-14,0,14,0,0x7a53617a,0x4fffffff,0x24ffffff,0x06000816,0x25344564,0x99ffffff,0x6a778391);
        c.drawRect(-15,-33,15,110,p);
        // Deterministic brushed grain. Painted only when the size or model changes.
        for(int i=0;i<60;i++){
            float x=-13.5f+i*.46f;
            int a=7+(i*37%24);
            stroke(.27f,(a<<24)|((i%2==0)?0xffffff:0x455366));
            c.drawLine(x,-31,x,110,p);
        }
        c.restore();
        stroke(.7f,0x99ffffff);c.drawPath(face,p);
        stroke(.65f,0x9bfcfeff);c.drawLine(-14.6f,-17,-14.6f,94,p);
        // Concentric milled rim and offset rows of individual grille apertures.
        c.save();c.translate(0,-20.1f);c.scale(1,.94f);
        linear(0,-12,0,12,0xff7c879a,0xffbcc4cf,0xfff9fbff);oval(0,0,11.8f,11.8f);
        linear(0,-10,0,11,0xff687382,0xffd0d6de);oval(0,0,10.65f,10.65f);
        radial(-4,-7,19,0xffe6ebee,0xffbcc5d0,0xffadb6c0);oval(0,0,10,10);
        for(int y=-7;y<=7;y++)for(int i=-7;i<=7;i++){
            float x=i*1.52f+(y&1)*.76f,v=y*1.31f;
            if(x*x+v*v>91)continue;
            fill(0xcbf5f8ff);c.drawCircle(x,v+.24f,.57f,p);
            fill(0xff56606d);c.drawCircle(x,v,.49f,p);
        }
        stroke(.55f,0x9af9fbff);c.drawArc(-11,-11,11,11,15,145,false,p);c.restore();
    }
    private void three(boolean pro){
        c.save();c.translate(-8,0);
        if(pro)tip(false);
        body(false);
        if(!pro){
            c.save();c.translate(-16,-26);c.rotate(-32);
            fill(0x5affffff);capsule(-12,-2,12,4,3);
            linear(0,-4,0,4,0xff101829,0xff414d60);capsule(-11,-3,11,3,3);
            stroke(.6f,0x9e8999a6);for(int i=-9;i<=9;i+=2)c.drawLine(i,-1.6f,i,1.6f,p);
            c.restore();
        }
        c.save();c.translate(31,-17);c.rotate(-29);
        linear(-4,0,4,0,0xff121c2c,0xff454f62,0xff172033);capsule(-4,-7.5f,4,7.5f,2.5f);
        c.restore();
        c.translate(18,0);
        Path blade=new Path();
        blade.moveTo(-16,-3);blade.quadTo(-14,-12,2,-11);blade.quadTo(15,-10,15,0);
        blade.lineTo(15,99);blade.lineTo(3,110);blade.lineTo(-16,101);blade.close();
        linear(-16,0,16,0,0xff94a1b7,0xffd4dce6,0xfff1f5fc,0xfffdfdff,0xffbbc7d8,0xff8294ad,0xffd9e5f6);
        c.drawPath(blade,p);
        c.save();c.clipPath(blade);
        linear(-18,-14,-14,26,0xfffdfdfd,0x7cffffff,0x00ffffff);
        c.drawRect(-17,-18,16,31,p);
        fill(0x95ffffff);c.drawRect(-13,10,-12,104,p);
        linear(-5,98,-5,110,0xffd9dde8,0xff677998,0xffd4dae7);
        Path foot=new Path();foot.moveTo(-16,96);foot.lineTo(3,105);foot.lineTo(15,96);foot.lineTo(15,111);foot.lineTo(-17,111);foot.close();
        c.drawPath(foot,p);
        fill(0xff172539);capsule(0,-9,5,106,2.5f);
        if(pro){
            linear(1,4,1,100,0xff5c708e,0xfff3f9ff,0xff95aecc);
            capsule(1.55f,-5,3.45f,100,1);
        }
        c.restore();
        stroke(.68f,0xaee6eeff);c.drawPath(blade,p);
        c.restore();
    }
}
