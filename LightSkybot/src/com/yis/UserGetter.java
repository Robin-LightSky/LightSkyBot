package com.yis;

import com.yis.DataBridge;

public class UserGetter extends Action{
    public UserGetter(String id) {
        this.aimid=id;
        this.isneedresponse=true;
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
        return DataBridge.userList.get(aimid).getAll();
    }

}
