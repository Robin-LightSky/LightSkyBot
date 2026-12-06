package com.yis;

public class Requester extends Action {
    public Requester(){
        this.minlevel=2;
    }
    @Override
    public String run() {
        if(!existscr()){
            return noidhint;
        }
        if(!checklevel()){
            return lowlevelhint;
        }
        DataBridge.messageQueue.addmsg(sourceid, System.currentTimeMillis());
        DataBridge.messageQueue.progress();
        return "Succeed";
    }
    

}
