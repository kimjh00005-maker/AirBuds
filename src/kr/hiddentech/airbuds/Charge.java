package kr.hiddentech.airbuds;

import android.content.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;

/** Levels are last observations. A missing record never means an empty battery. */
final class Charge {
    static final int LEFT=0,RIGHT=1,CASE=2,BASE=0x208;
    private static final String STORE="charge_history",LAST="last_pair";
    private final int[] level={-1,-1,-1};
    private final long[] time={0,0,0};
    final WearLogic.Model model;
    static int[] parse(byte[] packet){
        if(packet==null)return null;
        int[] out={-1,-1,-1};
        boolean[] seen=new boolean[3];
        boolean any=false;
        for(int i=0;i<packet.length;){
            if(packet.length-i<3)return null;
            int index=((packet[i]&255)|((packet[i+1]&255)<<8))-BASE;
            int n=packet[i+2]&255;
            i+=3;
            if(n>packet.length-i)return null;
            if(index>=0&&index<=CASE){
                if(n!=1||seen[index])return null;
                seen[index]=true;
                int pct=packet[i]&255;
                if(pct<=100){out[index]=pct;any=true;}
            }
            i+=n;
        }
        return any?out:null;
    }

    // The local history has one key per paired device. Never persist the address or device name.
    static String key(WearLogic.Model model,String address){
        try{
            byte[] id=MessageDigest.getInstance("SHA-256").digest(
                (model.name()+"/"+address.toUpperCase(Locale.ROOT)).getBytes(StandardCharsets.UTF_8));
            StringBuilder k=new StringBuilder(model.name()).append('.');
            for(int i=0;i<16;i++)k.append(Integer.toHexString((id[i]&255)+256).substring(1));
            return k.toString();
        }catch(NoSuchAlgorithmException impossible){throw new AssertionError(impossible);}
    }
    static SharedPreferences history(Context c){return c.getSharedPreferences(STORE,Context.MODE_PRIVATE);}
    static void focus(Context c,String key){
        SharedPreferences p=history(c);
        if(!key.equals(p.getString(LAST,""))){
            p.edit().putString(LAST,key).apply();
            ChargeWidget.publish(c);
        }
    }
    static void save(Context c,String key,int[] levels,long stamp,boolean snapshot){
        if(levels==null||key.isEmpty()||stamp<=0)return;
        SharedPreferences p=history(c);
        if(!key.equals(p.getString(LAST,"")))return;
        SharedPreferences.Editor edit=p.edit();
        boolean changed=false,updateWidget=false;
        for(int i=0;i<3;i++){
            int v=levels[i];if(v<0||v>100)continue;
            long prior=p.getLong(key+".t"+i,0);
            // Reading the phone's cache twice cannot make an old value current.
            if(snapshot&&(prior>=stamp||p.getInt(key+".v"+i,-1)==v))continue;
            if(prior==stamp&&p.getInt(key+".v"+i,-1)==v)continue;
            edit.putInt(key+".v"+i,v).putLong(key+".t"+i,stamp);
            changed=true;
            if(i==CASE&&(prior/60000!=stamp/60000||p.getInt(key+".v"+i,-1)!=v))updateWidget=true;
        }
        if(changed){edit.apply();if(updateWidget)ChargeWidget.publish(c);}
    }
    Charge(Context c){
        SharedPreferences p=history(c);
        String key=p.getString(LAST,"");
        WearLogic.Model m=WearLogic.Model.OTHER;
        for(WearLogic.Model candidate:WearLogic.Model.values())if(key.startsWith(candidate.name()+"."))m=candidate;
        model=m;
        if(m==WearLogic.Model.OTHER)return;
        for(int i=0;i<3;i++){
            int v=p.getInt(key+".v"+i,-1);
            long stamp=p.getLong(key+".t"+i,0);
            if(stamp>0&&v>=0&&v<=100){level[i]=v;time[i]=stamp;}
        }
    }
    int percent(int which){return level[which];}
    long at(int which){return time[which];}
    String value(int which){return level[which]<0?"미확인":level[which]+"%";}
    String when(int which,boolean absolute){
        if(time[which]==0)return "기록 없음";
        Calendar seen=Calendar.getInstance(),now=Calendar.getInstance();
        seen.setTimeInMillis(time[which]);
        String format=seen.get(Calendar.YEAR)!=now.get(Calendar.YEAR)?"yyyy.MM.dd HH:mm":
            absolute||seen.get(Calendar.DAY_OF_YEAR)!=now.get(Calendar.DAY_OF_YEAR)?"M/d HH:mm":"HH:mm";
        return new SimpleDateFormat(format,Locale.KOREA).format(seen.getTime());
    }
    String caption(){
        return level[CASE]<0?"아직 받은 잔량이 없어요":"마지막 확인  "+when(CASE,false);
    }
    String line(int n,String name){
        return name+"   "+value(n)+(level[n]<0?"":"   ·   "+when(n,true));
    }
}
