package kr.hiddentech.airbuds;
import android.app.*;
import android.bluetooth.*;
import android.content.*;
import android.media.*;
import android.os.*;
import java.util.List;

/** A one-off, explicitly confirmed output check. No music or preferences are changed. */
final class OutputCheck {
    private final Activity owner;
    private final Runnable done;
    private final Handler main=new Handler(Looper.getMainLooper());
    private MediaOutput output;
    private AlertDialog dialog;
    private boolean stopped,sawSpeaker;
    OutputCheck(Activity a,Runnable done){owner=a;this.done=done;}
    static String pair(Context c){
        try{
            AudioManager audio=c.getSystemService(AudioManager.class);
            if(audio.getMode()!=AudioManager.MODE_NORMAL||audio.isMusicActive())return "";
            List<AudioDeviceInfo> out=audio.getAudioDevicesForAttributes(WearService.MUSIC);
            if(out.size()!=1||!MediaOutput.bt(out.get(0).getType()))return "";
            String addr=out.get(0).getAddress();
            for(BluetoothDevice device:c.getSystemService(BluetoothManager.class).getAdapter().getBondedDevices()){
                if(device.getAddress().equalsIgnoreCase(addr)&&WearLogic.model(device.getName())
                    .allowed(Features.on(c,Features.BUDS3)))return addr;
            }
        }catch(RuntimeException ignored){}
        return "";
    }
    void start(String original){
        dialog=new AlertDialog.Builder(owner).setTitle("미디어 출력 테스트")
            .setMessage("스피커와 버즈를 확인하고 있어요.").setCancelable(false)
            .setNegativeButton("중단 및 복귀",(d,id)->stop()).show();
        output=new MediaOutput(owner,this::changed,true);
        main.postDelayed(()->{
            if(stopped)return;
            if(original.isEmpty()||!original.equals(pair(owner))||WearService.running){
                finish(false,"기기 연결이나 재생 상태가 바뀌었어요.");return;
            }
            output.take(original);
        },500);
    }
    private void changed(RouteCycle.Action action,String message){
        if(stopped)return;
        if(action==RouteCycle.Action.NONE){
            sawSpeaker=true;
            dialog.setMessage("스피커 출력을 확인했어요. 원래 버즈로 돌아갈게요.");
            main.postDelayed(()->{if(!stopped)output.release();},1200);
        }else if(action==RouteCycle.Action.BACK){
            finish(sawSpeaker,sawSpeaker?"안드로이드가 스피커와 원래 버즈 양쪽의 출력을 확인했어요. 실제 소리는 작은 음량으로 확인하세요. 자동 전환 설정은 그대로예요.":"버즈로 복귀했지만 스피커 출력을 확인하지 못했어요.");
        }else if(action==RouteCycle.Action.UNAVAILABLE||action==RouteCycle.Action.FAILED||action==RouteCycle.Action.EXTERNAL){
            finish(false,message+"\n\n빠른 설정의 ‘미디어 출력’에서 현재 기기를 확인하세요.");
        }else dialog.setMessage(message);
    }
    private void finish(boolean pass,String text){
        stop();
        if(!owner.isFinishing()&&!owner.isDestroyed())new AlertDialog.Builder(owner)
            .setTitle(pass?"버즈 왕복 확인":"출력을 확인해 주세요")
            .setMessage(text).setPositiveButton("확인",null).show();
    }
    void stop(){
        if(stopped)return;
        stopped=true;main.removeCallbacksAndMessages(null);
        if(dialog!=null)dialog.dismiss();
        if(output!=null)output.close();
        done.run();
    }
}
