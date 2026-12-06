package com.yis;

public class MsgSender extends Action {
     String content,extra=" ";
    public MsgSender(String id,String content){
        this.aimid=id;
        this.content=content;
        this.minlevel=2;
    }
    public MsgSender(String id,String content,String extra){
        this.aimid=id;
        this.content=content;
        this.minlevel=2;
        this.extra=extra;
    }
    @Override
    public String run() 
    {
        if(!existscr()||!existaim()){
            return noidhint;
        }
        if(!checklevel()){
            return lowlevelhint;
        }
        QQUser us=DataBridge.userList.get(aimid);
        DataBridge.userList.get(aimid).willingsend.add(us.new Message(System.currentTimeMillis(),DataBridge.botQQid,content,extra));
        return "";
    }
}
