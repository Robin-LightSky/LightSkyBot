package com.yis;

import com.yis.DataBridge;
import com.yis.QQUser;

public class SettingSeter extends  Action{
    String setting;
    public SettingSeter(String setting){
        this.setting=setting;
        this.minlevel=3;
    }
    @Override
    public String run() {
        if(!existscr()){
            return noidhint;
        }
        if(!checklevel()){
            return lowlevelhint;
        }
        DataBridge.userList.get(sourceid).Setting=setting;
        QQUser.saveUsers();
        return "Succeed";
    }
}
