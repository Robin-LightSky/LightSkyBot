package com.yis;

import com.yis.DataBridge;
import com.yis.QQUser;

public class ImpressionClear extends  Action {
public ImpressionClear(String id){
        this.minlevel=2;
        this.sourceid=id;
    }
    @Override
    public String run() {
       if(!existscr()){
            return noidhint;
        }
        if(!checklevel()){
            return lowlevelhint;
        }
        QQUser a=DataBridge.userList.get(sourceid);
        a.clearimpression();
        return "";
    }
}
