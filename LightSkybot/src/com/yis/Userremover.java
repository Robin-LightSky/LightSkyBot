package com.yis;

import com.yis.DataBridge;
import com.yis.QQUser;

public class Userremover extends Action{
    public Userremover(String id) {
        this.aimid=id;
    }
    @Override
    public String run() {
        if(!checkmaster()){
            return lowlevelhint;
        }
        if(!existscr()){
            return noidhint;
        }
        DataBridge.userList.remove(aimid);
        QQUser.saveUsers();
        return "Succeed";
    }
    
}
