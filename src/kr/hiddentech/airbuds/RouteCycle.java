package kr.hiddentech.airbuds;

/** One consented, reversible switch. All transitions run on the main looper. */
final class RouteCycle {
    enum Phase { IDLE, TO_PHONE, AT_PHONE, WAIT_FOR_BUDS, TO_BUDS }
    enum Action { NONE, PHONE, BUDS, BACK, EXTERNAL, FAILED, UNAVAILABLE }
    static final class Snapshot {
        String selected="", speaker="", address="";
        boolean bluetooth, speakerOutput, self, listed, quiet, normal, single;
        boolean ready(String target){
            return normal && quiet && single && bluetooth && !speakerOutput
                    && !target.isEmpty() && target.equalsIgnoreCase(address)
                    && !selected.isEmpty() && !speaker.isEmpty() && !selected.equals(speaker);
        }
    }
    Phase phase=Phase.IDLE;
    String buds="",phone="",address="";
    boolean restore;
    private long deadline;
    boolean active(){return phase!=Phase.IDLE;}
    boolean waiting(){return active()&&phase!=Phase.AT_PHONE;}
    Action begin(Snapshot s,String target,long now){
        if(active()||!s.ready(target))return Action.NONE;
        buds=s.selected;phone=s.speaker;address=target;restore=false;
        phase=Phase.TO_PHONE;deadline=now+4000;
        return Action.PHONE;
    }
    Action end(Action action){
        phase=Phase.IDLE;restore=false;buds=phone=address="";
        return action;
    }
    Action update(Snapshot s,long now,boolean release){
        if(!active())return Action.NONE;
        restore|=release;
        if(!s.normal)return end(Action.FAILED);
        if(!s.single||s.selected.isEmpty()){
            if(phase==Phase.AT_PHONE||now>=deadline)return end(Action.EXTERNAL);
            return Action.NONE;
        }
        boolean isPhone=phone.equals(s.selected),isBuds=buds.equals(s.selected);
        if(!isPhone&&!isBuds)return end(Action.EXTERNAL);
        if(phase==Phase.TO_PHONE){
            if(isPhone&&s.self&&s.speakerOutput){
                phase=Phase.AT_PHONE;
            }else if(now>=deadline){
                if(isPhone&&s.self){phase=Phase.AT_PHONE;restore=true;}
                else return end(isPhone?Action.EXTERNAL:Action.FAILED);
            }else return Action.NONE;
        }
        if(phase==Phase.AT_PHONE||phase==Phase.WAIT_FOR_BUDS){
            if(!isPhone||!s.self)return end(Action.EXTERNAL);
            if(!restore)return Action.NONE;
            if(phase!=Phase.WAIT_FOR_BUDS){phase=Phase.WAIT_FOR_BUDS;deadline=now+2800;}
            if(!s.listed)return now>=deadline?end(Action.FAILED):Action.NONE;
            phase=Phase.TO_BUDS;deadline=now+5000;
            return Action.BUDS;
        }
        if(phase==Phase.TO_BUDS){
            if(!s.self)return end(Action.EXTERNAL);
            if(isBuds&&s.bluetooth&&address.equalsIgnoreCase(s.address))return end(Action.BACK);
            if(now>=deadline)return end(Action.FAILED);
        }
        return Action.NONE;
    }
}
