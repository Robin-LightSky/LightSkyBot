package com.yis;

import com.yis.DataBridge;
import com.yis.QQUser;

public class Useradder extends Action {
    String nickname;
    int level;
    public Useradder(String id,String nickname,int level){
        this.aimid=id;
        this.nickname=nickname;
        this.level=level;
    }
    @Override
    public String run() {
        if(Action.isMaster(sourceid)){
            if(DataBridge.userList.containsKey(aimid)){
                return "已存在";
            }else{
                new QQUser(aimid,nickname,level,DataBridge.defaultmodelname,-100000000000000000l).adduser();
                return "Succeed";
            }
        }else
        return lowlevelhint;
    }

}
