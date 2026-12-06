package com.yis;

public class LevelChanger extends Action {
    int newlevel;
    public LevelChanger(String id,int newlevel){
        this.aimid=id;
        this.newlevel=newlevel;
    }
    @Override
    public String run() {
        if(Action.isMaster(sourceid)){
            if(!DataBridge.userList.containsKey(aimid)){
                return "不存在";
            } 
            QQUser a=DataBridge.userList.get(aimid);
            a.level=newlevel;
            QQUser.saveUsers();
            return "Success";
        }
        return lowlevelhint;
    }
}
