package kr.hiddentech.airbuds;

import java.util.Locale;
import java.util.regex.Pattern;

/** Hardware-independent interpretation of Samsung wear records. */
final class WearLogic {
    enum Model {
        FOUR_PRO("버즈4 프로"), THREE("버즈3"), THREE_PRO("버즈3 프로"), OTHER("");
        final String title;
        Model(String title) { this.title = title; }
        boolean experimental(){ return this == THREE || this == THREE_PRO; }
        boolean allowed(boolean optIn) { return this == FOUR_PRO || (optIn && experimental()); }
    }
    // Default device names often have a four-digit pairing suffix or a user's name.
    private static Pattern device(String suffix) {
        return Pattern.compile("(?<![a-z0-9])(?:buds|버즈)\\s*" + suffix +
            "(?:\\s*\\([^()]*\\))?$");
    }
    private static final Pattern B4 = device("4\\s*(?:pro|프로)");
    private static final Pattern B3P = device("3\\s*(?:pro|프로)");
    private static final Pattern B3 = device("3");

    static Model model(String raw) {
        if(raw != null) {
            String n = raw.trim().toLowerCase(Locale.ROOT);
            if(B4.matcher(n).find()) return Model.FOUR_PRO;
            if(B3P.matcher(n).find()) return Model.THREE_PRO;
            if(B3.matcher(n).find()) return Model.THREE;
        }
        return Model.OTHER;
    }

    static boolean valid(int l,int r){return (l==1||l==2)&&(r==1||r==2);}
    static int count(int l,int r){return (l==1?1:0)+(r==1?1:0);}
    static boolean pause(int pl,int pr,int l,int r) {
        return valid(pl,pr)&&valid(l,r)&&count(l,r)<count(pl,pr);
    }
    // 0 cancels the previous play request, 1 or 2 is the number required for resuming.
    static int resumeThreshold(int worn,boolean resumeAfterBoth){
        if(worn==1)return 2;
        if(worn==0&&resumeAfterBoth)return 1;
        return 0;
    }
    static boolean withinWindow(long pausedAt,long now,int minutes){
        return pausedAt>=0&&now>=pausedAt&&(minutes==0||now-pausedAt<=minutes*60000L);
    }
    static boolean switchOnRemoval(boolean optIn, boolean connected, boolean selected,
                                   int pl, int pr, int l, int r) {
        return optIn && connected && selected && pause(pl,pr,l,r) && count(l,r)==0;
    }
    // -1 means field absent, -2 means discard the state. Never infer removal
    // from a corrupt packet, an unfamiliar value, or an incomplete record.
    static int[] read(byte[] raw) {
        int[] result={-1,-1};
        if(raw==null)return result;
        for(int p=0;p<raw.length;) {
            if(p+3>raw.length)return new int[]{-2,-2};
            int key=(raw[p]&255)|((raw[p+1]&255)<<8),n=raw[p+2]&255;
            if(p+3+n>raw.length)return new int[]{-2,-2};
            if(key==0x206||key==0x207) {
                int v=n==1?(raw[p+3]&255):-1;
                if(v<0||v>2||result[key-0x206]!=-1)return new int[]{-2,-2};
                result[key-0x206]=v==1?1:2; // 1 worn, 0 in case, 2 removed
            }
            p+=3+n;
        }
        return result;
    }
}
