package kr.hiddentech.airbuds;

import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.widget.RemoteViews;

public final class ChargeWidget extends AppWidgetProvider {
    static RemoteViews render(Context c){
        Charge data=new Charge(c);
        RemoteViews w=new RemoteViews(c.getPackageName(),R.layout.charge_widget);
        w.setImageViewBitmap(R.id.cradle,CaseArt.render(data.model));
        w.setTextViewText(R.id.case_percent,data.value(Charge.CASE));
        w.setTextViewText(R.id.case_stamp,data.percent(Charge.CASE)<0?"앱 열기":data.when(Charge.CASE,true)+" 확인");
        w.setOnClickPendingIntent(R.id.case_panel,PendingIntent.getActivity(c,22,
            new Intent(c,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));
        return w;
    }
    static void publish(Context c){
        try{
            AppWidgetManager m=AppWidgetManager.getInstance(c);
            int[] ids=m.getAppWidgetIds(new ComponentName(c,ChargeWidget.class));
            if(ids!=null&&ids.length>0)m.updateAppWidget(ids,render(c));
        }catch(RuntimeException ignored){}
    }
    @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){
        m.updateAppWidget(ids,render(c));
    }
}
