package kr.hiddentech.airbuds;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;


public final class MainActivity extends Activity {
    private Appearance theme;
    private static final int WHITE=Color.WHITE;
    private static final int WELCOME=0,SETUP=1,HOME=2,OPTIONS=3,PLAYBACK=4,DETAIL=5;
    private static final int MATCH=-1, WRAP=-2;
    private static final int NEARBY=8, ALERTS=9;
    private int page,returnTab=HOME;
    private LinearLayout dock;
    private boolean compact;
    private int corner(){return compact?20:24;}
    private boolean tabbed(){return page==HOME||page==DETAIL;}
    private void bluetooth(){
        if(!launch(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)))launch(new Intent(Settings.ACTION_SETTINGS));
    }
    private boolean shown;
    private OutputCheck check;
    private ScrollView scroll;
    private LinearLayout body,second;
    private boolean wide,shortScreen;
    private void columns(){
        if(!wide)return;
        LinearLayout container=stack(true);
        container.setGravity(Gravity.TOP);
        body.addView(container,size(MATCH,WRAP));
        body=stack(false);
        second=stack(false);
        container.addView(body,flex());space(container,20);container.addView(second,flex());
    }
    private void nextColumn(){
        if(second!=null){body=second;second=null;}
    }
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final ArrayList<Runnable> refreshers=new ArrayList<>();
    private final Runnable pulse=new Runnable(){
        public void run(){
            if(!shown)return;
            sync();
            handler.postDelayed(this,900);
        }
    };
    private SharedPreferences prefs(){return Features.prefs(this);}
    private boolean has(String key){return Features.on(this,key);}
    private boolean permission(String key){return checkSelfPermission(key)==PackageManager.PERMISSION_GRANTED;}
    private boolean nearby(){return permission(Manifest.permission.BLUETOOTH_CONNECT);}
    private boolean notification(){return getSystemService(NotificationManager.class).areNotificationsEnabled();}
    private boolean media(){
        try{return getSystemService(NotificationManager.class).isNotificationListenerAccessGranted(new ComponentName(this,MediaListener.class));}
        catch(RuntimeException e){return false;}
    }
    private boolean installed(String id){
        try{getPackageManager().getApplicationInfo(id,0);return true;}catch(PackageManager.NameNotFoundException ex){return false;}
    }
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private LinearLayout.LayoutParams size(int w,int h){return new LinearLayout.LayoutParams(w,h);}
    private LinearLayout.LayoutParams flex(){return new LinearLayout.LayoutParams(0,WRAP,1);}
    private GradientDrawable pill(int color,float radius){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;
    }
    private LinearLayout stack(boolean horizontal){
        LinearLayout a=new LinearLayout(this);a.setOrientation(horizontal?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
        if(horizontal)a.setGravity(Gravity.CENTER_VERTICAL);
        return a;
    }
    private TextView label(String caption,float sp,int color,boolean bold){
        TextView t=new TextView(this);t.setTextSize(sp);t.setTextColor(color);t.setText(caption);
        t.setTypeface(Typeface.create(Typeface.DEFAULT,bold?700:400,false));t.setLetterSpacing(-0.018f);
        if(Build.VERSION.SDK_INT>=33)t.setLineBreakWordStyle(android.graphics.text.LineBreakConfig.LINE_BREAK_WORD_STYLE_PHRASE);
        t.setIncludeFontPadding(false);t.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_BALANCED);t.setLineSpacing(dp(1),1.07f);
        return t;
    }
    private void pad(View v,int horizontal,int vertical){
        v.setPadding(dp(horizontal),dp(vertical),dp(horizontal),dp(vertical));
    }
    private void gap(LinearLayout p,int n){p.addView(new Space(this),size(MATCH,dp(n)));}
    private void space(LinearLayout p,int n){p.addView(new Space(this),size(dp(n),1));}
    private void divider(LinearLayout p){
        if(p.getChildCount()==0)return;
        View d=new View(this);d.setBackgroundColor(theme.line);p.addView(d,size(MATCH,Math.max(1,dp(.65f))));
    }
    private void click(View v,Runnable action){
        v.setFocusable(true);v.setOnClickListener(x->action.run());
        v.setForeground(new RippleDrawable(ColorStateList.valueOf(theme.ripple),null,pill(WHITE,14)));
    }
    private void section(String caption){
        TextView t=label(caption,15,theme.text,true);t.setPadding(dp(4),dp(15),0,dp(9));t.setAccessibilityHeading(true);body.addView(t);
    }
    private LinearLayout panel(){
        LinearLayout box=stack(false);box.setBackground(pill(theme.card,corner()));pad(box,compact?14:17,2);
        body.addView(box,size(MATCH,WRAP));return box;
    }
    private void note(String caption){
        TextView t=label(caption,13,theme.sub,false);t.setPadding(dp(4),dp(10),dp(4),0);body.addView(t);
    }
    private TextView button(String title,boolean primary,Runnable action){
        TextView t=label(title,16,primary?WHITE:theme.text,true);t.setGravity(Gravity.CENTER);
        t.setBackground(pill(primary?theme.button:theme.surface,32));pad(t,10,11);t.setMinHeight(dp(52));
        click(t,action);dock.addView(t,size(MATCH,WRAP));return t;
    }
    private TextView badge(String title){
        TextView t=label(title,12,theme.blue,true);pad(t,10,5);t.setBackground(pill(theme.ice,12));t.setGravity(Gravity.CENTER);return t;
    }
    private void status(TextView t,boolean yes,String fallback){
        String s=yes?"허용됨":fallback;
        if(s.contentEquals(t.getText()))return;
        t.setText(s);t.setTextColor(yes?theme.green:theme.blue);t.setBackground(pill(yes?theme.success:theme.ice,12));
    }
    private View icon(String id,int color,int bg,int edge,int glyph){
        LinearLayout box=stack(false);box.setGravity(Gravity.CENTER);box.setBackground(pill(bg,edge/3f));
        box.addView(new Glyph(this,id,color),size(dp(glyph),dp(glyph)));
        box.setLayoutParams(size(dp(edge),dp(edge)));return box;
    }
    private void top(){
        LinearLayout row=stack(true);
        if(tabbed()||page==WELCOME){
            row.addView(icon("brand",WHITE,theme.logo,35,35));space(row,9);
            TextView name=label("AirBuds",getResources().getConfiguration().fontScale>1.35f&&compact?18:23,theme.text,true);name.setLetterSpacing(-.035f);
            row.addView(name);row.addView(new Space(this),flex());
            if(tabbed()){
                View help=icon("help",theme.text,Color.TRANSPARENT,48,23);
                help.setContentDescription("설정 및 도움말");click(help,()->show(OPTIONS));row.addView(help);
                TextView state=label("",compact?12:13,theme.blue,true);
                state.setMinHeight(dp(48));state.setGravity(Gravity.CENTER);pad(state,3,0);
                click(state,()->{if(nearby())bluetooth();else show(OPTIONS);});row.addView(state);
                refreshers.add(()->{
                    WearLogic.Model m=WearService.running?WearService.model:ChargeMonitor.connected();
                    boolean active=m!=WearLogic.Model.OTHER&&m.allowed(has(Features.BUDS3));
                    String value=active?"연결됨":nearby()?"연결하기":"권한 설정";
                    if(!value.contentEquals(state.getText())){
                        int color=active?theme.green:theme.blue;
                        GradientDrawable dot=pill(color,3);dot.setBounds(0,0,dp(6),dp(6));
                        state.setCompoundDrawablesRelative(dot,null,null,null);state.setCompoundDrawablePadding(dp(6));
                        state.setText(value);state.setTextColor(color);
                    }
                });
            }else row.addView(label("1.0 베타",13,theme.blue,true));
        }else{
            View back=icon("back",theme.text,Color.TRANSPARENT,48,26);
            back.setContentDescription("뒤로");click(back,this::back);
            LinearLayout.LayoutParams inset=size(dp(48),dp(48));inset.leftMargin=-dp(13);
            row.addView(back,inset);space(row,5);
            row.addView(label(page==SETUP?"처음 연결":page==PLAYBACK?"착용과 재생":"설정 및 도움말",18,theme.text,true),flex());
        }
        body.addView(row,size(MATCH,WRAP));gap(body,page==WELCOME?15:wide?20:9);
        if(tabbed()){
            LinearLayout bar=stack(true);bar.setBackground(pill(theme.surface,26));pad(bar,4,4);
            LinearLayout.LayoutParams line=size(wide?dp(430):MATCH,WRAP);line.gravity=Gravity.CENTER_HORIZONTAL;
            body.addView(bar,line);tab(bar,"간편 설정",HOME);tab(bar,"세부 조절",DETAIL);gap(body,wide?24:9);
        }else if(page==WELCOME||page==SETUP){
            LinearLayout progress=stack(true);
            for(int i=0;i<2;i++){
                if(i>0)space(progress,5);
                View bar=new View(this);bar.setBackground(pill(i<=page?theme.blue:theme.track,3));
                progress.addView(bar,new LinearLayout.LayoutParams(0,dp(4),1));
            }
            body.addView(progress,size(MATCH,WRAP));gap(body,15);
            body.addView(label(page==WELCOME?"1 / 2  ·  시작하기":"2 / 2  ·  권한 설정",14,theme.blue,true));
            gap(body,9);
        }
    }
    private void tab(LinearLayout box,String title,int target){
        boolean active=page==target;
        TextView cell=label(title,compact?13:14,active?theme.text:theme.sub,true);
        cell.setGravity(Gravity.CENTER);cell.setMinHeight(dp(37));cell.setSelected(active);pad(cell,2,6);
        if(active)cell.setBackground(pill(theme.card,24));
        click(cell,()->{if(page!=target)show(target);});box.addView(cell,flex());
    }
    private LinearLayout copy(LinearLayout row,String title,String text){
        LinearLayout c=stack(false);
        c.addView(label(title,compact?15:16,theme.text,true));
        if(text!=null){gap(c,4);c.addView(label(text,compact?12:13,theme.sub,false));}
        row.addView(c,flex());space(row,10);return c;
    }
    private LinearLayout row(LinearLayout box){
        divider(box);LinearLayout row=stack(true);row.setMinimumHeight(dp(60));pad(row,0,13);
        box.addView(row,size(MATCH,WRAP));return row;
    }
    private void link(LinearLayout box,String title,String desc,Runnable go){
        LinearLayout r=row(box);copy(r,title,desc);
        r.addView(new Glyph(this,"next",theme.sub),size(dp(19),dp(19)));click(r,go);
    }
    private TextView access(LinearLayout box,String glyph,String title,String desc,Runnable go){
        LinearLayout r=row(box);
        if(getResources().getConfiguration().fontScale<=1.18f){
            r.addView(icon(glyph,theme.blue,Color.TRANSPARENT,23,21));space(r,11);
        }
        copy(r,title,desc);TextView t=badge("");r.addView(t);click(r,go);return t;
    }
    private SignalSwitch toggle(LinearLayout row,String title){
        SignalSwitch s=new SignalSwitch(this,theme);
        row.setAccessibilityDelegate(new View.AccessibilityDelegate(){
            @Override public void onInitializeAccessibilityNodeInfo(View v,android.view.accessibility.AccessibilityNodeInfo node){
                super.onInitializeAccessibilityNodeInfo(v,node);
                node.setClassName("android.widget.Switch");node.setCheckable(true);
                node.setChecked("켜짐".equals(v.getStateDescription()));
                node.setContentDescription(title);
            }
        });
        row.addView(s,size(dp(46),dp(27)));return s;
    }
    private void mark(LinearLayout row,SignalSwitch s,boolean value){
        s.check(value);
        String desc=value?"켜짐":"꺼짐";
        if(!desc.equals(row.getStateDescription()))row.setStateDescription(desc);
    }
    private void feature(LinearLayout box,String key,String title,String desc){
        LinearLayout row=row(box);copy(row,title,desc);
        SignalSwitch s=toggle(row,title);
        click(row,()->{
            boolean v=!has(key);
            if(v&&key.equals(Features.SPEAKER)){speakerDialog();return;}
            if(v&&key.equals(Features.SEPARATE)){
                if(!new MultiSound(this).available()){info("분리 앱 사운드","갤럭시에서 앱과 휴대폰 스피커를 지정하고 분리 앱 사운드를 먼저 꺼 주세요.");return;}
                confirm("지정한 앱만 전환할까요?","기본 미디어 전환은 끄고, 양쪽을 빼면 설정한 앱에서만 스피커를 사용해요. 소리가 밖으로 들릴 수 있어요.","이 방식 사용",()->{Features.enableSpeaker(this,false);sync();});return;
            }
            if(v&&key.equals(Features.BUDS3)){experimental();return;}

            try{Features.set(this,key,v);}
            catch(RuntimeException error){info("기능 설정","기기에서 변경을 허용하지 않았어요. 앱 권한을 확인해 주세요.");}
            sync();
        });
        refreshers.add(()->mark(row,s,has(key)));
    }

    private void welcome(){
        columns();
        TextView h=label("한쪽을 빼면 멈추고\n다시 끼면 이어서",compact?24:27,theme.text,true);
        h.setLetterSpacing(-.04f);h.setAccessibilityHeading(true);body.addView(h);
        gap(body,10);
        body.addView(label("양쪽을 모두 빼면 음악은 멈춘 채로 있어요.\n스피커 전환은 직접 켤 때만 작동해요.",14,theme.sub,false));
        gap(body,10);
        body.addView(new BudsView(this,true,theme.dark),size(MATCH,dp(wide?216:shortScreen?119:164)));
        nextColumn();
        if(wide){body.addView(label("사용할 버즈",17,theme.text,true));gap(body,12);}
        else section("사용할 버즈");
        LinearLayout models=panel();
        LinearLayout four=row(models);copy(four,"버즈4 프로","블루투스로 연결하면 자동으로 인식해요.");
        four.addView(icon("check",theme.green,theme.success,32,18));
        feature(models,Features.BUDS3,"버즈3 · 3 프로 실험 기능","기기별로 착용 감지가 다를 수 있어요.");
        note("블루투스에서 버즈를 먼저 연결하세요.\n버즈 이름은 기본 이름을 사용해 주세요.");
        if(installed("app.foldbuds.autoswitch"))note("기존 FoldBuds가 설치되어 있어요. 두 앱을 함께 쓰면 재생이 겹칠 수 있으니 기존 자동화는 꺼 주세요.");
        gap(body,22);
        button("권한 설정으로",true,()->{Features.set(this,Features.CHOICE,true);show(SETUP);});
    }
    private void experimental(){
        confirm("버즈3 실험 기능을 켤까요?",
            "버즈3와 버즈3 프로의 착용 신호는 아직 실기기에서 검증하지 않았어요. 버즈3 FE는 지원하지 않아요.\n\n처음에는 자동 스피커 전환을 끄고 양쪽 착용 표시가 맞는지 확인해 주세요.",
            "실험 기능 켜기",()->{
                Features.set(this,Features.SPEAKER,false);Features.set(this,Features.SEPARATE,false);
                Features.set(this,Features.BUDS3,true);sync();
            });
    }
    private void permissions(){
        LinearLayout c=panel();
        TextView bt=access(c,"bt","주변 기기",Build.VERSION.SDK_INT>=35?"착용, 배터리와 미디어 출력을 확인해요.":"착용과 배터리 잔량을 확인해요.",this::requestNearby);
        TextView m=access(c,"media","알림 접근","음악을 멈추고 이어서 재생해요.",this::requestMedia);
        TextView n=access(c,"bell","상태 알림","알림창에서 자동화를 꺼요.",this::alertSettings);
        refreshers.add(()->{
            status(bt,nearby()&&(Build.VERSION.SDK_INT<35||Features.scan(this)),nearby()?"추가 허용":"필수");
            status(m,media(),"설정");
            status(n,notification(),"선택");
        });
        note("알림 접근을 허용하면 시스템상 알림 내용을 볼 수 있어요. AirBuds는 미디어 제어에만 사용하며 알림 본문을 저장하거나 전송하지 않아요.");
    }
    private void setup(){
        columns();
        TextView h=label("필요한 권한을 선택하세요",compact?22:25,theme.text,true);h.setAccessibilityHeading(true);body.addView(h);
        gap(body,7);
        body.addView(label("착용 감지에는 주변 기기가 필요해요.\n음악을 제어하려면 알림 접근도 허용하세요.",14,theme.sub,false));
        gap(body,16);permissions();
        nextColumn();
        section("소리 출력");
        LinearLayout output=panel();
        link(output,"스피커 전환 안내",Build.VERSION.SDK_INT>=35?"처음에는 꺼져 있어요. 간편 설정에서 켤 수 있어요.":"자동 전환은 Android 15 이상에서 지원해요.",this::speakerGuide);
        note("기본 착용 감지와 동작이 겹치면 갤럭시 버즈 설정에서 ‘미디어 일시정지 및 이어서 재생’을 꺼 주세요.");
        gap(body,19);
        TextView next=button("나중에 설정하고 둘러보기",true,()->{
            Features.set(this,Features.SETUP,true);show(HOME);
        });
        refreshers.add(()->next.setText(nearby()&&media()?"설정 마치기":"나중에 설정하고 둘러보기"));
        note("권한은 설정에서 다시 변경할 수 있어요. 자동화는 ‘착용 감지 켜기’를 눌러 시작하세요.");
    }
    private void dashboard(){
        columns();
        LinearLayout heading=stack(true);
        TextView model=label("",compact?15:16,theme.text,true);model.setAccessibilityHeading(true);
        heading.addView(model,flex());
        if(Build.VERSION.SDK_INT>=35){
            LinearLayout test=stack(true);test.setMinimumHeight(dp(44));
            test.addView(new Glyph(this,"swap",theme.sub),size(dp(17),dp(17)));space(test,5);
            test.addView(label("전환 테스트",13,theme.sub,true));
            test.setContentDescription("내 기기 전환 테스트");click(test,this::testOutput);heading.addView(test);
        }
        pad(heading,4,0);body.addView(heading,size(MATCH,WRAP));
        BudsView art=new BudsView(this,false,theme.dark);
        if(wide)gap(body,shortScreen?6:15);
        body.addView(art,size(MATCH,dp(wide?(shortScreen?185:211):shortScreen?108:139)));
        if(wide)gap(body,shortScreen?4:12);
        LinearLayout buds=stack(true);
        TextView left=side(buds);space(buds,8);TextView right=side(buds);
        body.addView(buds,size(MATCH,WRAP));gap(body,10);casePanel(body);
        TextView message=label("",13,theme.sub,false);message.setGravity(Gravity.CENTER);pad(message,2,8);
        body.addView(message,size(MATCH,WRAP));
        refreshers.add(()->{
            boolean on=WearService.running;
            WearLogic.Model active=on?WearService.model:ChargeMonitor.connected();
            boolean known=active!=WearLogic.Model.OTHER&&active.allowed(has(Features.BUDS3));
            Charge last=new Charge(this);
            boolean showLast=!known&&last.model!=WearLogic.Model.OTHER&&last.model.allowed(has(Features.BUDS3));
            WearLogic.Model display=known?active:showLast?last.model:WearLogic.Model.FOUR_PRO;
            String caption=known||showLast?display.title+(display.experimental()?"  ·  실험":"")+(showLast?"  ·  최근":""):"내 버즈";
            if(!caption.contentEquals(model.getText()))model.setText(caption);
            art.wear(display,on?WearService.l:-1,on?WearService.r:-1);
            boolean same=(known||showLast)&&display==last.model;
            sideState(left,"왼쪽",on?WearService.l:-1,on,last,Charge.LEFT,same);
            sideState(right,"오른쪽",on?WearService.r:-1,on,last,Charge.RIGHT,same);
            String text=on&&WearLogic.valid(WearService.l,WearService.r)?"":on?WearService.state:
                !nearby()?"주변 기기 권한을 허용하면 버즈를 찾을 수 있어요.":known?"아래 버튼으로 착용 감지를 켜세요.":"블루투스에서 버즈를 연결해 주세요.";
            if(on&&!media()&&(has(Features.PAUSE)||has(Features.RESUME)))text="음악 제어에는 알림 접근이 필요해요.";
            if(on&&!WearService.notice.isEmpty())text=WearService.notice;
            if(on&&has(Features.SPEAKER)&&!Features.scan(this))text="스피커 전환에 주변 기기 권한이 필요해요.";
            if(!text.contentEquals(message.getText()))message.setText(text);
            message.setVisibility(text.isEmpty()?View.GONE:View.VISIBLE);
        });
        nextColumn();
        if(wide)padHeading("재생 방식");
        else section("재생 방식");
        if(Build.VERSION.SDK_INT>=33)styles();
        else{
            feature(panel(),Features.PAUSE,"빼면 일시정지","한쪽을 빼면 음악을 멈춰요.");
            note("이어 재생은 Android 13 이상에서 지원해요.");
        }
        if(Build.VERSION.SDK_INT>=35){
            gap(body,10);LinearLayout output=panel();pad(output,16,0);
            feature(output,Features.SPEAKER,"둘 다 빼면 스피커로",null);
        }
        LinearLayout tip=stack(true);tip.setMinimumHeight(dp(46));pad(tip,5,4);
        tip.addView(new Glyph(this,"info",theme.sub),size(dp(17),dp(17)));space(tip,7);
        TextView title=label("",13,theme.sub,true);tip.addView(title,flex());
        tip.addView(new Glyph(this,"next",theme.sub),size(dp(17),dp(17)));
        click(tip,()->show(OPTIONS));body.addView(tip,size(MATCH,WRAP));
        refreshers.add(()->title.setText(nearby()&&media()?"설정 및 도움말":"권한 설정 이어하기"));
    }
    private void styles(){
        LinearLayout box=panel();pad(box,10,9);
        LinearLayout modes=stack(true);box.addView(modes,size(MATCH,WRAP));
        String[] names={"기본","한쪽 듣기","이어 듣기"};
        String[] icons={"pause","bud","repeat"};
        for(int i=0;i<names.length;i++){
            int index=i;
            LinearLayout cell=stack(false);cell.setGravity(Gravity.CENTER);pad(cell,2,8);
            cell.setMinimumHeight(dp(wide?80:shortScreen?58:66));
            Glyph pic=new Glyph(this,icons[i],theme.sub);
            cell.addView(pic,size(dp(27),dp(27)));gap(cell,4);
            TextView caption=label(names[i],compact?12:14,theme.sub,true);caption.setGravity(Gravity.CENTER);cell.addView(caption);
            String title=names[i]+" 재생 방식";
            radio(cell,title);
            click(cell,()->{
                if(cell.isSelected())return;
                prefs().edit().putBoolean(Features.PAUSE_ONE,index!=1).putBoolean(Features.AFTER_BOTH,index!=0).apply();
                sync();
            });
            modes.addView(cell,flex());
            refreshers.add(()->{
                boolean active=styleIndex()==index;
                if(active==cell.isSelected())return;
                cell.setSelected(active);cell.setBackground(active?pill(theme.ice,16):null);
                pic.tint(active?theme.blue:theme.sub);caption.setTextColor(active?theme.blue:theme.sub);
            });
        }
        LinearLayout explain=stack(true);explain.setContentDescription("착용과 재생 설정");
        pad(explain,6,7);explain.setMinimumHeight(dp(wide?94:70));
        LinearLayout words=stack(false);explain.addView(words,flex());
        TextView title=label("",compact?15:16,theme.text,true);words.addView(title);gap(words,4);
        TextView desc=label("",compact?12:13,theme.sub,false);words.addView(desc);
        space(explain,5);explain.addView(new Glyph(this,"next",theme.sub),size(dp(18),dp(18)));
        click(explain,()->show(PLAYBACK));box.addView(explain,size(MATCH,WRAP));
        refreshers.add(()->{
            int idx=styleIndex();
            String top=idx==0?"한쪽을 빼면 잠시 멈춤":idx==1?"한쪽으로 계속 듣기":idx==2?"다시 끼면 이어 듣기":"직접 설정한 재생 방식";
            String text=idx==0?"한쪽만 뺐다 끼면 자동으로 이어 들어요.":idx==1?"둘 다 빼면 멈추고 한쪽을 끼면 이어 들어요.":idx==2?"한쪽만 빼도 멈추고, 양쪽을 뺐다 껴도 이어 들어요.":"양쪽을 빼면 멈추고 직접 재생할 때까지 기다려요.";
            if(!has(Features.PAUSE)){top="자동 일시정지 꺼짐";text="세부 조절에서 ‘빼면 일시정지’를 켜세요.";}
            else if(!has(Features.RESUME)){top=has(Features.PAUSE_ONE)?"한쪽을 빼면 멈춤":"양쪽을 빼면 멈춤";text="세부 조절에서 이어 재생을 켤 수 있어요.";}
            if(!top.contentEquals(title.getText()))title.setText(top);
            if(!text.contentEquals(desc.getText()))desc.setText(text);
        });
    }
    private int styleIndex(){
        return has(Features.PAUSE_ONE)?has(Features.AFTER_BOTH)?2:0:has(Features.AFTER_BOTH)?1:-1;
    }
    private void radio(View cell,String title){
        cell.setContentDescription(title);
        cell.setAccessibilityDelegate(new View.AccessibilityDelegate(){
            @Override public void onInitializeAccessibilityNodeInfo(View v,android.view.accessibility.AccessibilityNodeInfo n){
                super.onInitializeAccessibilityNodeInfo(v,n);
                n.setClassName("android.widget.RadioButton");n.setCheckable(true);n.setChecked(v.isSelected());
            }
        });
    }
    private void automationDock(){
        LinearLayout action=stack(true);action.setMinimumHeight(dp(52));action.setGravity(Gravity.CENTER);
        if(Build.VERSION.SDK_INT>=35){
            action.addView(new Glyph(this,"speaker",theme.text),size(dp(18),dp(18)));space(action,6);
            action.addView(label("미디어 출력",compact?12:13,theme.text,true));
            action.setContentDescription("미디어 출력 열기");click(action,this::openOutputs);
        }else{
            action.addView(new Glyph(this,"settings",theme.text),size(dp(18),dp(18)));space(action,6);
            action.addView(label("설정",13,theme.text,true));click(action,()->show(OPTIONS));
        }
        dock.addView(action,flex());space(dock,8);
        TextView automate=button("",true,this::master);automate.setContentDescription("착용 감지 자동화");
        automate.setLayoutParams(new LinearLayout.LayoutParams(0,WRAP,wide?1:1.65f));
        refreshers.add(()->{
            boolean on=prefs().getBoolean(WearService.KEY_AUTO,false);
            String text=on?"착용 감지 끄기":"착용 감지 켜기";
            if(!text.contentEquals(automate.getText())){
                automate.setText(text);automate.setStateDescription(on?"켜짐":"꺼짐");
            }
        });
    }
    private void padHeading(String title){
        TextView caption=label(title,17,theme.text,true);
        caption.setAccessibilityHeading(true);caption.setMinHeight(dp(44));caption.setGravity(Gravity.CENTER_VERTICAL);
        body.addView(caption);
    }
    private void details(){
        columns();
        if(wide)padHeading("재생");
        else section("재생");
        LinearLayout ear=panel();
        feature(ear,Features.PAUSE,"빼면 일시정지",has(Features.PAUSE_ONE)?"한쪽만 빼도 음악을 멈춰요.":"양쪽을 모두 빼면 음악을 멈춰요.");
        if(Build.VERSION.SDK_INT>=33){
            if(has(Features.PAUSE_ONE)||has(Features.AFTER_BOTH))
                feature(ear,Features.RESUME,"다시 끼면 이어 재생",has(Features.AFTER_BOTH)?"양쪽을 뺀 뒤에도 한쪽을 끼면 이어 들어요.":"한쪽만 뺐다 다시 꼈을 때 이어 들어요.");
            int minutes=Features.windowMinutes(this);
            link(ear,"착용과 재생 설정",(!has(Features.PAUSE_ONE)&&!has(Features.AFTER_BOTH))?"양쪽을 빼면 직접 재생할 때까지 멈춰요.":
                (has(Features.AFTER_BOTH)?"양쪽도 이어 듣기":"양쪽은 멈춤 유지")+"  ·  "+(minutes==0?"시간 제한 없음":minutes+"분 이내"),()->show(PLAYBACK));
        }else note("Android 12에서는 착용 감지와 일시정지만 사용할 수 있어요. 이어 재생은 Android 13 이상에서 지원해요.");
        if(wide&&Build.VERSION.SDK_INT>=33)musicOptions();
        if(Build.VERSION.SDK_INT>=33){
            nextColumn();if(wide)padHeading("소리 출력");else section("소리 출력");
            LinearLayout out=panel();
            if(Build.VERSION.SDK_INT>=35){
                feature(out,Features.SPEAKER,"둘 다 빼면 스피커로","다시 끼면 원래 버즈로 돌아가요.");
                link(out,"내 기기 전환 테스트","음악을 재생하지 않고 한 번 왕복해요.",this::testOutput);
                link(out,"미디어 출력 열기","현재 소리가 나오는 기기를 확인해요.",this::openOutputs);
            }
            if(has(Features.SEPARATE)||new MultiSound(this).available())
                feature(out,Features.SEPARATE,"지정한 앱만 스피커로","갤럭시의 분리 앱 사운드를 사용해요.");
            link(out,"전환 방법 확인",Build.VERSION.SDK_INT<35?"기본 미디어 자동 전환은 Android 15 이상이 필요해요.":null,this::speakerGuide);
        }
        if(!wide||Build.VERSION.SDK_INT<33){nextColumn();musicOptions();}
    }
    private void musicOptions(){
        section("Apple Music");
        LinearLayout music=panel();
        feature(music,Features.AM_BUTTON,"버즈 버튼으로 재생","Sound Assistant에서 ‘AirBuds · Apple Music’을 선택해 주세요.");
        feature(music,Features.AM_COLD,"앱이 닫혀도 이어 재생","재생 정보가 사라지면 Apple Music의 마지막 대기열을 열어요.");
        link(music,"Sound Assistant 열기","즐겨찾는 미디어 앱 설정",this::soundAssistant);

    }
    private void casePanel(LinearLayout host){
        LinearLayout wrap=stack(true);wrap.setBackground(pill(theme.card,corner()));
        boolean small=getResources().getConfiguration().screenWidthDp<360||getResources().getConfiguration().fontScale>1.18f;
        pad(wrap,small?9:13,10);
        ImageView pic=new ImageView(this);
        pic.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        wrap.addView(pic,size(dp(small?43:54),dp(small?35:44)));space(wrap,small?7:12);
        LinearLayout words=stack(false);wrap.addView(words,flex());
        words.addView(label("충전 케이스",15,theme.text,true));gap(words,4);
        TextView stamp=label("",12,theme.sub,false);words.addView(stamp);
        TextView value=label("",19,theme.blue,true);space(wrap,4);wrap.addView(value);
        space(wrap,4);wrap.addView(new Glyph(this,"next",theme.sub),size(dp(15),dp(15)));
        host.addView(wrap,size(MATCH,WRAP));click(wrap,this::showCharge);
        refreshers.add(()->{
            Charge data=new Charge(this);
            if(pic.getTag()!=data.model){
                pic.setImageBitmap(CaseArt.render(data.model));pic.setTag(data.model);
            }
            if(!stamp.getText().toString().equals(data.caption()))stamp.setText(data.caption());
            int pct=data.percent(Charge.CASE);
            if(!value.getText().toString().equals(data.value(Charge.CASE))){
                value.setText(data.value(Charge.CASE));
                value.setTextSize(pct<0?14:small?18:21);
                value.setTextColor(pct<0?theme.sub:pct<=15?theme.warn:theme.blue);
            }
        });
    }
    private void pinCaseWidget(){
        try{
            android.appwidget.AppWidgetManager m=android.appwidget.AppWidgetManager.getInstance(this);
            if(m!=null&&m.isRequestPinAppWidgetSupported()){
                Bundle extras=new Bundle();
                extras.putParcelable(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_PREVIEW,ChargeWidget.render(this));
                if(m.requestPinAppWidget(new ComponentName(this,ChargeWidget.class),extras,null))return;
            }
        }catch(RuntimeException ignored){}
        info("케이스 배터리 위젯","홈 화면의 빈 곳을 길게 누르고 위젯 → AirBuds → 케이스 배터리를 선택하세요.");
    }
    private void showCharge(){
        Charge data=new Charge(this);
        String device=data.model==WearLogic.Model.OTHER?"버즈":data.model.title;
        String help=nearby()?"한쪽 버즈를 케이스에 넣고 뚜껑을 열어 보세요. 기기에서 새 잔량을 보내야 숫자가 바뀌어요.":"주변 기기 권한을 허용하고 버즈를 연결해 주세요.";
        String msg=data.line(Charge.CASE,"케이스")+"\n"+data.line(Charge.LEFT,"왼쪽")+"\n"+data.line(Charge.RIGHT,"오른쪽")
            +"\n\n각 숫자는 마지막 확인 값이에요. "+help
            +"\n\n앱을 열어 두거나 착용 감지 자동화를 켜 두면 새 신호를 저장해요. 기종과 소프트웨어에 따라 잔량을 받지 못할 수 있어요."
            +"\n\n홈 화면을 길게 눌러 위젯 → AirBuds → 케이스 배터리를 추가할 수 있어요.";
        AlertDialog.Builder dialog=new AlertDialog.Builder(this).setTitle(device+" 배터리").setMessage(msg)
            .setPositiveButton("확인",null);
        if(nearby())dialog.setNeutralButton("다시 확인",(d,i)->ChargeMonitor.checkNow());
        else dialog.setNeutralButton("권한 설정",(d,i)->requestNearby());
        dialog.show();
    }
    private TextView side(LinearLayout box){
        TextView t=label("",13,theme.text,true);pad(t,3,1);t.setGravity(Gravity.CENTER);
        t.setLineSpacing(dp(3),1.04f);box.addView(t,flex());return t;
    }
    private void sideState(TextView t,String side,int value,boolean on,Charge data,int index,boolean same){
        String state=side+"   "+(value==1?"착용":value==2?"빠짐":on?"확인 중":"대기");
        boolean known=same&&data.percent(index)>=0;
        String last=known?data.value(index)+"  ·  "+data.when(index,false):"잔량 미확인";
        String full=state+(same?"\n"+last:"");
        if(full.contentEquals(t.getText()))return;
        android.text.SpannableString text=new android.text.SpannableString(full);
        if(same){
            int start=state.length()+1, style=android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE;
            text.setSpan(new android.text.style.RelativeSizeSpan(.91f),start,text.length(),style);
            text.setSpan(new android.text.style.ForegroundColorSpan(known&&data.percent(index)<=15?theme.warn:theme.sub),start,text.length(),style);
        }
        t.setText(text);
        t.setContentDescription(state+(known?", 마지막 배터리 "+data.value(index)+", "+data.when(index,true)+" 확인":same?", 잔량 미확인":""));
        t.setTextColor(value==1?theme.green:value==2?theme.warn:theme.sub);
    }
    private void updateTheme(){
        theme=new Appearance(Appearance.isDark(this));
        getTheme().applyStyle(theme.dark?R.style.AirDark:R.style.AirLight,true);
        getWindow().setBackgroundDrawable(new ColorDrawable(theme.bg));
        WindowInsetsController bars=getWindow().getDecorView().getWindowInsetsController();
        int flags=WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
        if(bars!=null)bars.setSystemBarsAppearance(theme.dark?0:flags,flags);
    }
    private void pickTheme(int mode){
        if(Appearance.read(this)==mode)return;
        int y=scroll.getScrollY();
        Appearance.choose(this,mode);
        if(isFinishing()||isDestroyed())return;
        updateTheme();
        show(OPTIONS);
        ScrollView selected=scroll;
        selected.post(()->selected.scrollTo(0,y));
    }
    private void appearance(){
        LinearLayout box=panel();pad(box,14,14);
        LinearLayout head=stack(true);
        TextView title=label("화면 모드",16,theme.text,true);
        title.setAccessibilityHeading(true);head.addView(title,flex());
        head.addView(label(theme.dark?"다크 모드 사용 중":"라이트 모드 사용 중",12,theme.sub,false));
        box.addView(head,size(MATCH,WRAP));gap(box,12);
        LinearLayout modes=stack(true);modes.setBackground(pill(theme.surface,24));pad(modes,4,4);
        box.addView(modes,size(MATCH,WRAP));
        int active=Appearance.read(this);
        String[] captions={"시스템","라이트","다크"};
        String[] icons={"auto","sun","moon"};
        boolean compact=getResources().getConfiguration().screenWidthDp<365||getResources().getConfiguration().fontScale>1.1f;
        for(int i=0;i<3;i++){
            final int mode=i;
            boolean chosen=mode==active;
            final String desc=mode==Appearance.SYSTEM?"시스템 설정 따르기":captions[i]+" 모드";
            LinearLayout item=stack(!compact);item.setGravity(Gravity.CENTER);
            item.setMinimumHeight(dp(48));
            radio(item,desc);item.setSelected(chosen);
            if(chosen)item.setBackground(pill(theme.accentFill,24));
            int color=chosen?theme.accentText:theme.sub;
            Glyph icon=new Glyph(this,icons[i],color);
            item.addView(icon,size(dp(17),dp(17)));
            if(compact){gap(item,4);pad(item,2,8);}else space(item,4);
            TextView t=label(captions[i],13,color,true);t.setGravity(Gravity.CENTER);item.addView(t);
            click(item,()->pickTheme(mode));modes.addView(item,flex());
        }
    }
    private void choices(String title,String[] names,java.util.function.IntSupplier selected,java.util.function.IntConsumer choose){
        LinearLayout box=panel();pad(box,14,14);
        TextView head=label(title,16,theme.text,true);head.setAccessibilityHeading(true);
        box.addView(head);gap(box,12);
        LinearLayout bar=stack(true);pad(bar,4,4);bar.setBackground(pill(theme.surface,26));
        box.addView(bar,size(MATCH,WRAP));
        for(int i=0;i<names.length;i++){
            int index=i;
            TextView cell=label(names[i],14,theme.sub,true);cell.setGravity(Gravity.CENTER);
            pad(cell,2,8);cell.setMinHeight(dp(48));radio(cell,title+", "+names[i]);
            click(cell,()->{if(!cell.isSelected()){choose.accept(index);sync();}});
            bar.addView(cell,flex());
            refreshers.add(()->{
                boolean active=selected.getAsInt()==index;
                if(active==cell.isSelected())return;
                cell.setSelected(active);cell.setBackground(active?pill(theme.accentFill,23):null);
                cell.setTextColor(active?theme.accentText:theme.sub);
            });
        }
    }
    private void playbackOptions(){
        columns();
        choices("한쪽만 빼면",new String[]{"일시정지","계속 듣기"},()->has(Features.PAUSE_ONE)?0:1,
            i->Features.set(this,Features.PAUSE_ONE,i==0));
        gap(body,12);
        choices("양쪽을 뺀 뒤 한쪽을 끼면",new String[]{"멈춤 유지","이어 듣기"},()->has(Features.AFTER_BOTH)?1:0,
            i->Features.set(this,Features.AFTER_BOTH,i==1));
        if(wide)nextColumn();else gap(body,12);
        choices("자동으로 이어 들을 수 있는 시간",new String[]{"2분","10분","제한 없음"},
            ()->{int min=Features.windowMinutes(this);return min==2?0:min==10?1:2;},
            i->Features.windowMinutes(this,i==0?2:i==1?10:0));
        TextView summary=label("",14,theme.text,false);pad(summary,4,14);body.addView(summary);
        refreshers.add(()->{
            boolean one=has(Features.PAUSE_ONE),both=has(Features.AFTER_BOTH);
            String current;
            if(!has(Features.PAUSE))current="세부 조절에서 ‘빼면 일시정지’를 켜면 이 설정이 적용돼요.";
            else if(!one&&!both)current="양쪽을 모두 빼면 멈춰요. 다시 끼고 직접 재생해 주세요.";
            else if(!has(Features.RESUME))current="세부 조절에서 ‘다시 끼면 이어 재생’을 켜야 자동으로 재생돼요.";
            else if(!both)current="한쪽만 뺐다 끼면 이어서 재생해요.\n양쪽을 다 뺐다면 직접 재생해 주세요.";
            else current=(one?"한쪽만 빼도 멈춰요. ":"한쪽으로 계속 듣다가 마지막 버즈를 빼면 멈춰요. ")+"양쪽을 뺀 뒤에도 한쪽을 다시 끼면 이어서 재생해요.";
            if(!current.contentEquals(summary.getText()))summary.setText(current);
        });
        LinearLayout help=panel();
        link(help,"블루투스 설정 열기","재생이 겹칠 때 버즈 자체의 착용 감지 설정을 확인하세요.",
            this::bluetooth);
        note("AirBuds가 멈춘 음악만 이어 들어요.\n스피커 전환은 간편 설정에서 켤 수 있어요.");
    }
    private void options(){
        columns();appearance();section("권한");permissions();nextColumn();section("사용 환경");LinearLayout env=panel();
        feature(env,Features.BUDS3,"버즈3 · 3 프로 실험 기능","버즈4 프로는 기본으로 인식해요.");
        feature(env,Features.BOOT,"재부팅 후 자동 시작","자동화를 켜 둔 경우에만 다시 시작해요.");
        link(env,"케이스 배터리 위젯 추가","홈 화면에서 마지막 잔량을 확인해요.",this::pinCaseWidget);
        link(env,"앱 정보 열기","권한과 배터리 설정을 확인해요.",this::systemSettings);
        section("도움말");LinearLayout help=panel();
        link(help,"처음부터 설정하기","기기와 권한 안내 다시 보기",()->show(WELCOME));
        link(help,"착용 감지가 안 될 때",null,()->info("착용 신호 확인",
            "① 갤럭시 설정에서 버즈를 연결하고 미디어 출력을 버즈로 선택하세요.\n\n② 기기 이름을 기본으로 두고 버즈3 · 3 프로는 실험 기능을 켜세요.\n\n③ 자동화를 켜고 양쪽을 한 번씩 뺐다 껴 보세요. 감지가 겹치면 버즈 자체 미디어 일시정지 옵션을 꺼 보세요.\n\n④ 계속 확인 중이라면 현재 기기나 펌웨어에서 착용 신호를 제공하지 않을 수 있어요."));
        link(help,"스피커 전환 안내",null,this::speakerGuide);
        link(help,"오픈소스 고지",null,this::notices);
        note("AirBuds 1.0 베타   ·   빌드 5   ·   히든테크");
    }
    private void info(String title,String message){
        new AlertDialog.Builder(this).setTitle(title).setMessage(message).setPositiveButton("확인",null).show();
    }
    private void confirm(String title,String message,String caption,Runnable ok){
        new AlertDialog.Builder(this).setTitle(title).setMessage(message).setNegativeButton("취소",null)
            .setPositiveButton(caption,(d,w)->ok.run()).show();
    }
    private boolean launch(Intent intent){
        try{startActivity(intent);return true;}catch(RuntimeException e){return false;}
    }
    private void systemSettings(){
        if(!launch(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName()))))
            info("설정 열기","설정에서 애플리케이션 → AirBuds를 선택해 주세요.");
    }
    private void request(String permission,int request){
        if(permission(permission)||has("asked_"+request)&&!shouldShowRequestPermissionRationale(permission)){
            systemSettings();return;
        }
        Features.set(this,"asked_"+request,true);
        requestPermissions(new String[]{permission},request);
    }
    private void requestMedia(){
        Runnable go=()->{
            Intent intent=new Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,new ComponentName(this,MediaListener.class).flattenToString());
            if(!launch(intent)&&!launch(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)))systemSettings();
        };
        if(media()){go.run();return;}
        confirm("알림 접근 허용 안내","다음 화면에서 ‘AirBuds · 미디어 제어’를 허용해 주세요. 재생 중인 앱을 찾고 음악을 제어하는 데 필요해요.\n\n광범위한 권한이므로 원치 않으시면 취소해도 됩니다. 나중에 같은 메뉴에서 해제할 수 있어요.","설정 열기",go);
    }
    private void alertSettings(){
        if(Build.VERSION.SDK_INT>=33&&!permission(Manifest.permission.POST_NOTIFICATIONS))request(Manifest.permission.POST_NOTIFICATIONS,ALERTS);
        else if(!launch(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName())))systemSettings();
    }
    private void requestNearby(){
        if(Build.VERSION.SDK_INT<35){request(Manifest.permission.BLUETOOTH_CONNECT,NEARBY);return;}
        String missing=nearby()?Manifest.permission.BLUETOOTH_SCAN:Manifest.permission.BLUETOOTH_CONNECT;
        if(permission(missing)||(has("asked_route_pair")&&!shouldShowRequestPermissionRationale(missing))){
            systemSettings();return;
        }
        Features.set(this,"asked_route_pair",true);
        requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT,Manifest.permission.BLUETOOTH_SCAN},NEARBY);
    }
    private void testOutput(){
        if(check!=null||!shown)return;
        if(WearService.running||has(WearService.KEY_AUTO)){
            info("자동화를 먼저 꺼 주세요","테스트 중에는 착용 감지를 잠시 꺼 주세요. 평소에는 테스트 없이도 자동 전환을 사용할 수 있어요.");return;
        }
        if(!nearby()||!Features.scan(this)){
            confirm("주변 기기 권한이 필요해요","연결된 버즈와 전환할 기기를 확인할 때 사용해요.","권한 확인",this::requestNearby);return;
        }
        String pair=OutputCheck.pair(this);
        if(pair.isEmpty()){info("버즈를 먼저 선택하세요","통화와 재생을 멈추고 빠른 설정의 미디어 출력에서 버즈를 선택하세요. 버즈3와 3 프로는 실험 기능을 켜 주세요.");return;}
        confirm("출력 전환을 테스트할까요?","휴대폰 스피커로 바꿨다가 약 1초 뒤 같은 버즈로 복귀를 요청해요. 음량을 낮추고 화면을 유지하세요. 시험 중에는 음악을 재생하지 마세요.\n\n복귀하지 않으면 빠른 설정의 ‘미디어 출력’에서 버즈를 선택해 주세요.","테스트 시작",()->{
            if(!shown||check!=null||WearService.running)return;
            check=new OutputCheck(this,()->check=null);check.start(pair);
        });
    }
    private void openOutputs(){
        if(Build.VERSION.SDK_INT>=35){
            try{if(android.media.MediaRouter2.getInstance(this).showSystemOutputSwitcher())return;}
            catch(RuntimeException|LinkageError ignored){}
        }
        info("미디어 출력","화면 상단을 내려 빠른 설정의 ‘미디어 출력’에서 연결된 버즈를 선택하세요.");
    }
    private void speakerGuide(){
        info("스피커 전환 방법","① Android 15 이상에서 주변 기기를 허용하고 미디어 출력을 버즈로 선택하세요.\n\n② 자동화를 켜고 좌우 착용 표시를 확인한 다음 ‘둘 다 빼면 스피커로’를 켜세요. 음악이 계속 재생되면 밖으로 새지 않도록 전환을 보류해요.\n\n③ 양쪽을 빼고 새로 재생하면 휴대폰에서 소리가 날 수 있어요. 한쪽을 다시 끼면 원래 버즈로 돌아가요.\n\n기기에서 자동 전환을 지원하지 않거나 직접 출력을 변경했다면 빠른 설정의 ‘미디어 출력’에서 선택하세요.");
    }
    private void speakerDialog(){
        if(Build.VERSION.SDK_INT<35){speakerGuide();return;}
        if(!nearby()||!Features.scan(this)){
            confirm("주변 기기 권한이 필요해요","버즈 연결과 스피커 전환을 위해 주변 기기를 허용한 뒤 다시 켜 주세요.","권한 확인",this::requestNearby);return;
        }
        confirm("스피커 전환을 켤까요?","양쪽을 빼면 기본 미디어 출력을 휴대폰 스피커로 바꿔요. 다른 사람에게도 소리가 들릴 수 있으니 볼륨을 낮춰 주세요.\n\n한쪽을 다시 끼면 원래 버즈로 돌아가요. 통화 중이나 스피커 자동 전환을 지원하지 않는 기기에서는 전환하지 않아요."+
            (has(Features.SEPARATE)?"\n\n기존 ‘지정한 앱만 스피커로’는 꺼져요.":""),
            "전환 켜기",()->{if(nearby()&&Features.scan(this))Features.enableSpeaker(this,true);sync();});
    }
    private void soundAssistant(){
        Intent i=getPackageManager().getLaunchIntentForPackage("com.samsung.android.soundassistant");
        if(i==null||!launch(i))info("Sound Assistant","갤럭시 스토어에서 Sound Assistant 설치 여부를 확인해 주세요.");
    }
    private void master(){
        if(WearService.running||prefs().getBoolean(WearService.KEY_AUTO,false)){
            prefs().edit().putBoolean(WearService.KEY_AUTO,false).apply();
            stopService(new Intent(this,WearService.class));sync();return;
        }
        if(!nearby()){
            confirm("자동화 준비","설정에서 주변 기기 권한을 허용해 주세요.","권한 설정",()->show(OPTIONS));
            return;
        }
        if(!media()&&(has(Features.PAUSE)||has(Features.RESUME))){
            new AlertDialog.Builder(this).setTitle("음악 제어 권한이 없어요")
                .setMessage("자동 일시정지와 이어 재생에는 알림 접근이 필요해요. 지금은 착용 감지만 켤 수도 있어요.")
                .setNegativeButton("취소",null).setNeutralButton("감지부터 켜기",(d,w)->checkLegacy())
                .setPositiveButton("권한 설정",(d,w)->show(OPTIONS)).show();return;
        }
        checkLegacy();
    }
    private void checkLegacy(){
        if(installed("app.foldbuds.autoswitch")){
            confirm("기존 자동화 확인","기존 FoldBuds에서 자동화를 먼저 끄세요. 두 앱이 동시에 실행되면 음악 제어가 겹칠 수 있어요.","AirBuds 켜기",this::startAutomation);
        }else startAutomation();
    }
    private void startAutomation(){
        if(!nearby())return;
        prefs().edit().putBoolean(WearService.KEY_AUTO,true).apply();
        try{startForegroundService(new Intent(this,WearService.class));}
        catch(RuntimeException e){
            prefs().edit().putBoolean(WearService.KEY_AUTO,false).apply();
            info("자동화 시작 실패","주변 기기 권한과 앱의 배터리 설정을 확인해 주세요.");
        }
    }
    private void notices(){
        StringBuilder all=new StringBuilder();
        try{
            for(String name:new String[]{"AudioRoute.txt","GPLv3.txt"}){
                if(name.startsWith("GPLv3"))all.append("참고 프로젝트 · BudBuddy (GPLv3)\n");
                all.append(name.split("\\.")[0]).append("\n\n");
                try(BufferedReader reader=new BufferedReader(new InputStreamReader(getAssets().open("notice/"+name),"UTF-8"))){
                    String s;while((s=reader.readLine())!=null)all.append(s).append('\n');
                }
                all.append("\n");
            }
        }catch(IOException ex){all.append("고지를 열 수 없어요.");}
        info("오픈소스 고지",all.toString());
    }
    private void sync(){
        if(!isFinishing())for(Runnable r:refreshers)r.run();
    }
    private void show(int current){
        page=current;
        if(tabbed())returnTab=page;
        if(shown&&tabbed())ChargeMonitor.attach(this);
        refreshers.clear();
        scroll=new ScrollView(this);scroll.setBackgroundColor(theme.bg);scroll.setClipToPadding(false);
        LinearLayout frame=stack(false);frame.setGravity(Gravity.CENTER_HORIZONTAL);frame.setBackgroundColor(theme.bg);
        frame.setOnApplyWindowInsetsListener((v,i)->{
            Insets bars=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            v.setPadding(bars.left,bars.top,bars.right,bars.bottom);return i;
        });
        body=stack(false);
        int w=getResources().getConfiguration().screenWidthDp;
        wide=w>=710&&getResources().getConfiguration().fontScale<=1.2f;
        shortScreen=getResources().getConfiguration().screenHeightDp<740;
        second=null;
        compact=w<356;
        int margin=compact?13:Math.min(30,Math.round(w*.048f));
        dock=stack(true);dock.setGravity(Gravity.CENTER);dock.setPadding(dp(margin),dp(10),dp(margin),dp(10));
        body.setPadding(dp(margin),dp(wide?18:shortScreen?4:9),dp(margin),dp(tabbed()?8:20));
        FrameLayout.LayoutParams layout=new FrameLayout.LayoutParams(wide?(w>1000?dp(1000):MATCH):w>580?dp(560):MATCH,WRAP,Gravity.CENTER_HORIZONTAL);
        scroll.addView(body,layout);
        frame.addView(scroll,new LinearLayout.LayoutParams(MATCH,0,1));
        top();
        switch(page){
            case WELCOME:welcome();break;
            case SETUP:setup();break;
            case HOME:dashboard();break;
            case DETAIL:details();break;
            case OPTIONS:options();break;
            case PLAYBACK:playbackOptions();break;
        }
        if(tabbed())automationDock();
        if(dock.getChildCount()!=0)frame.addView(dock,size(wide?(w>1000?dp(1000):MATCH):w>580?dp(560):MATCH,WRAP));
        setContentView(frame);frame.requestApplyInsets();sync();
    }
    private void back(){
        if(page==SETUP){Features.set(this,Features.CHOICE,false);show(WELCOME);return;}
        if(page==OPTIONS||page==PLAYBACK){show(returnTab);return;}
        if(page==DETAIL){show(HOME);return;}
        if(page==WELCOME&&has(Features.SETUP)){show(OPTIONS);return;}
        finish();
    }
    @Override public void onBackPressed(){back();}
    @Override public void onCreate(Bundle saved){
        setTheme(Appearance.isDark(this)?R.style.AirDark:R.style.AirLight);
        super.onCreate(saved);Features.migrate(this);
        updateTheme();
        getWindow().setDecorFitsSystemWindows(false);
        if(Build.VERSION.SDK_INT>=33)getOnBackInvokedDispatcher().registerOnBackInvokedCallback(0,this::back);
        int initial=has(Features.SETUP)?HOME:has(Features.CHOICE)?SETUP:WELCOME;
        if(saved!=null)returnTab=saved.getInt("tab",HOME);
        show(saved==null?initial:saved.getInt("page",initial));
        if(saved!=null){int y=saved.getInt("y");scroll.post(()->scroll.scrollTo(0,y));}
        if(has(Features.SETUP)&&!WearService.running&&prefs().getBoolean(WearService.KEY_AUTO,false)){
            if(nearby())startAutomation();
            else prefs().edit().putBoolean(WearService.KEY_AUTO,false).apply();
        }
    }
    @Override protected void onSaveInstanceState(Bundle bundle){
        super.onSaveInstanceState(bundle);
        bundle.putInt("page",page);bundle.putInt("tab",returnTab);bundle.putInt("y",scroll.getScrollY());
    }
    @Override protected void onDestroy(){
        handler.removeCallbacksAndMessages(null);super.onDestroy();
    }
    @Override protected void onResume(){super.onResume();shown=true;ChargeMonitor.attach(this);handler.post(pulse);}
    @Override protected void onPause(){shown=false;ChargeMonitor.detach(this);if(check!=null)check.stop();handler.removeCallbacks(pulse);super.onPause();}
    @Override public void onRequestPermissionsResult(int req,String[] p,int[] g){
        super.onRequestPermissionsResult(req,p,g);if(shown)ChargeMonitor.attach(this);sync();
    }
}
