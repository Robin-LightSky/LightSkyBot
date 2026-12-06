package com.yis;

import com.yis.DataBridge;
import com.yis.GroupContext;
import com.yis.GroupContext.Message;

public class GroupMsgSender extends GroupAction{
    String content,extra;
    public GroupMsgSender(String aimid,String content,String extra){
        this.minlevel=2;
        this.aimid=aimid;
        this.extra=extra;
        this.content=content;
    }
    public GroupMsgSender(String aimid,String content){
        this.minlevel=2;
        this.aimid=aimid;
        this.extra=" ";
        this.content=content;
    }
    @Override
    public String run() {
        if(!existaim()){
            return noidhint;
        }
        GroupContext gc=DataBridge.groupContextMap.get(aimid);
        gc.willingsend.add(gc.new Message(DataBridge.botQQid, DataBridge.botname, content, extra, System.currentTimeMillis()));
        return "";
    }
    
}
