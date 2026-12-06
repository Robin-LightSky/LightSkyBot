package com.yis;

public class Namechanger extends  Action {
    String content;
    public Namechanger(String id,String content){
        this.aimid=id;
        this.content=content;
        this.minlevel=2;
    }
    @Override
    public String run() {
        if(!existscr()){
            return noidhint;
        }
        if(!checkid()){
            return diffid;
        }
        if(!checklevel()){
            return lowlevelhint;
        }else{
            DataBridge.userList.get(aimid).nickname=content;
            return "";
        }
    }
}
