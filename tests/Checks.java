package kr.hiddentech.airbuds;
class Checks {
    static class Fake implements SeparateSound.Device{
        String target="music"; boolean on,fail; int writes;
        public String speakerApp(){return target;}
        public boolean enabled(){return on;}
        public void enable(boolean value)throws Exception{
            if(fail)throw new Exception();
            on=value;writes++;
        }
    }
    public static void main(String[] args)throws Exception{
        assert !Features.defaultValue(Features.SPEAKER);
        assert !Features.defaultValue(Features.BUDS3);
        assert !Features.defaultValue(Features.AM_BUTTON);
        assert !Features.defaultValue(Features.SETUP);
        assert Features.defaultValue(Features.PAUSE);
        assert Features.defaultValue(Features.PAUSE_ONE);
        assert Features.defaultValue(Features.RESUME);
        assert !Features.defaultValue(Features.AFTER_BOTH);
        for(int n=-1;n<=3;n++)for(boolean opted:new boolean[]{false,true})
            assert WearLogic.resumeThreshold(n,opted)==(n==1?2:n==0&&opted?1:0);
        for(int min:new int[]{0,2,10}){
            assert !WearLogic.withinWindow(-1,1,min);
            assert !WearLogic.withinWindow(50,40,min);
            assert WearLogic.withinWindow(1,1+min*60000L,min);
            assert WearLogic.withinWindow(1,2+min*60000L,min)==(min==0);
            assert WearLogic.withinWindow(0,Long.MAX_VALUE,min)==(min==0);
        }
        for(String n:new String[]{"홍길동의 Buds4 Pro","Galaxy Buds4 Pro (ABCD)","Buds4Pro","버즈4 프로"}){
            assert WearLogic.model(n).allowed(false):n;
            assert WearLogic.model(n).allowed(true);
        }
        for(String n:new String[]{"Galaxy Buds3 (ABCD)","Buds3 Pro","Galaxy Buds 3 Pro","BUDS3","갤럭시 버즈3 프로"}){
            assert !WearLogic.model(n).allowed(false):n;
            assert WearLogic.model(n).allowed(true):n;
        }
        for(String n:new String[]{null,"","Buds3 FE","Buds3FE","Earbuds3","Buds30","버즈3 FE","Buds2","Galaxy Buds4","Buds3 Pro Max","Buds4 Pro FE"})
            assert !WearLogic.model(n).allowed(true):n;
        for(int i=0;i<256;i++){
            int[] w=WearLogic.read(new byte[]{6,2,1,(byte)i,7,2,1,2});
            assert WearLogic.valid(w[0],w[1])==(i<=2);
            if(i<=2)assert WearLogic.count(w[0],w[1])==(i==1?1:0);
        }
        assert WearLogic.read(new byte[]{6,2,1,1})[1]==-1;
        assert WearLogic.read(new byte[]{6,2,1})[0]==-2;
        assert WearLogic.read(new byte[]{6,2,1,2,7,2,1,2,6})[0]==-2;
        assert WearLogic.pause(1,1,1,2);
        assert !WearLogic.pause(1,2,1,1);
        for(int n=0;n<3;n++) for(int value=0;value<=255;value++){
            int[] result=Charge.parse(new byte[]{(byte)(8+n),2,1,(byte)value});
            assert value>100?result==null:result!=null&&result[n]==value;
        }
        assert Charge.parse(new byte[]{10,2,1,82,10,2,1,44})==null;
        assert Charge.parse(new byte[]{10,2,1,82,8,2,1})==null;
        assert Charge.parse(new byte[]{10,2,2,82,91})==null;
        assert Charge.parse(new byte[]{8,2,1,-1,10,2,1,19})[2]==19;
        assert Charge.parse(new byte[]{6,2,1,1,7,2,1,0})==null;
        assert Charge.parse(null)==null;
        assert Charge.parse(new byte[]{10,2,1,0})[2]==0;
        int total=0;
        for(int pl=-2;pl<=2;pl++) for(int pr=-2;pr<=2;pr++) for(int l=-2;l<=2;l++) for(int r=-2;r<=2;r++) for(int flags=0;flags<8;flags++){
            boolean expected=flags==7&&pl>0&&pr>0&&(pl==1||pr==1)&&l==2&&r==2;
            assert WearLogic.switchOnRemoval((flags&1)!=0,(flags&2)!=0,(flags&4)!=0,pl,pr,l,r)==expected;
            total++;
        }
        Fake f=new Fake(); SeparateSound m=new SeparateSound(f);
        f.on=true;assert !m.take()&&!m.restore()&&f.on&&f.writes==0;
        f.on=false;assert m.take()&&f.on&&m.restore()&&!f.on&&f.writes==2;
        assert !m.restore()&&f.writes==2;
        assert m.take();f.target="other";assert !m.restore()&&f.on&&f.writes==3;
        f.on=false;assert m.take();f.on=false;assert !m.restore()&&f.writes==4;
        f.fail=true;try{m.take();throw new AssertionError();}catch(Exception ok){}
        assert !m.ownsChange();
        System.out.println("PASS: defaults, resume rules and deadlines, model gates, 256 wear and 768 charge values, "+total+" switching states, ownership/rollback");
    }
}
