package kr.hiddentech.airbuds;
import android.content.Context;
import android.graphics.*;
import android.view.View;

final class Glyph extends View {
    private final String kind;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    Glyph(Context c,String type,int color){
        super(c);kind=type;p.setColor(color);p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);p.setStrokeWidth(1.8f);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    void tint(int value){
        if(p.getColor()!=value){p.setColor(value);invalidate();}
    }
    private void lines(Canvas c,float... pts){
        for(int i=2;i<pts.length;i+=2)c.drawLine(pts[i-2],pts[i-1],pts[i],pts[i+1],p);
    }
    @Override protected void onDraw(Canvas c){
        float s=Math.min(getHeight(),getWidth())/24f;
        c.save();c.scale(s,s);
        switch(kind){
            case "brand":
                p.setStrokeWidth(2.2f);p.setColor(Color.WHITE);
                lines(c,4,17.3f,10.2f,6.6f,16.5f,17.3f);
                p.setColor(0xff7ff0d2);lines(c,9,17.3f,11.4f,13.2f);
                lines(c,16.2f,7,20.3f,14.2f);break;
            case "help":
                c.drawCircle(12,12,9.5f,p);
                Path ask=new Path();ask.moveTo(9,9.2f);ask.cubicTo(9.1f,5.6f,15.2f,5.9f,15.2f,9.2f);
                ask.cubicTo(15.2f,11.6f,12,11.6f,12,14);c.drawPath(ask,p);
                c.drawPoint(12,17,p);break;
            case "pause":
                c.drawCircle(12,12,9,p);lines(c,9.5f,8.5f,9.5f,15.5f);lines(c,14.5f,8.5f,14.5f,15.5f);break;
            case "bud":
                c.drawRoundRect(3,4,14,13,4.5f,4.5f,p);
                lines(c,8,8,9.8f,8);lines(c,14,8.6f,14,19);
                c.drawArc(10,17,14,21,0,180,false,p);lines(c,10,19,10,13);
                c.drawArc(7,4.5f,18,14,-37,74,false,p);c.drawArc(5,1.4f,21.5f,17.1f,-38,76,false,p);break;
            case "repeat":
                c.drawArc(3,3,21,21,-130,293,false,p);lines(c,6,2.7f,6,7,1.8f,7);
                lines(c,10,8.6f,15.5f,12,10,15.4f,10,8.6f);break;
            case "swap":
                lines(c,3,8,20,8,16,4);lines(c,21,16,4,16,8,20);break;
            case "info":
                c.drawCircle(12,12,9,p);lines(c,12,10.5f,12,16);c.drawPoint(12,7.5f,p);break;
            case "auto":
                c.drawCircle(12,12,9,p);
                p.setStyle(Paint.Style.FILL);c.drawArc(3,3,21,21,-90,180,true,p);
                p.setStyle(Paint.Style.STROKE);break;
            case "sun":
                c.drawCircle(12,12,4.3f,p);
                c.save();for(int i=0;i<8;i++){c.drawLine(12,2,12,4.2f,p);c.rotate(45,12,12);}c.restore();break;
            case "moon":
                Path moon=new Path();
                moon.moveTo(20.8f,14.9f);moon.cubicTo(14,17.4f,6.8f,10.6f,9.9f,3.2f);
                moon.cubicTo(1,5.5f,1.2f,18.5f,10.1f,20.5f);moon.cubicTo(14.6f,21.6f,19.2f,19.4f,20.8f,14.9f);
                c.drawPath(moon,p);break;
            case "settings":
                lines(c,3,8,7,8);c.drawCircle(10,8,3,p);lines(c,13,8,21,8);
                lines(c,3,16,11,16);c.drawCircle(14,16,3,p);lines(c,17,16,21,16);break;
            case "back":lines(c,15,5,8,12,15,19);break;
            case "next":lines(c,9,6,15,12,9,18);break;
            case "check":lines(c,5,12,10,17,19,7);break;
            case "bt":lines(c,6,7,17.5f,16,11,21,11,3,17.5f,8,6,17);break;
            case "media":c.drawCircle(12,12,9,p);lines(c,10,8,16,12,10,16,10,8);break;
            case "bell":c.drawArc(6,4,18,16,180,180,false,p);
                lines(c,6,10,6,13,4,17,20,17,18,13,18,10);lines(c,11,20,13,20);break;
            case "speaker":lines(c,3,10,7,10,12,5,12,19,7,14,3,14,3,10);
                c.drawArc(8,6,17,18,-45,90,false,p);c.drawArc(4,3,21,21,-45,90,false,p);break;
            default:
                p.setStrokeWidth(2.6f);
                for(int i=-2;i<=2;i++){float h=9-3*Math.abs(i);lines(c,12+i*4.2f,12-h,12+i*4.2f,12+h);}
        }
        c.restore();
    }
}
