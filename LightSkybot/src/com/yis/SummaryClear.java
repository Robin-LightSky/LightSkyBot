package com.yis;

import com.yis.DataBridge;
import com.yis.QQUser;

public class SummaryClear extends Action{
public SummaryClear(String id){
    this.sourceid=id;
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
        QQUser a=DataBridge.userList.get(sourceid);
        a.clearsummary();
        return "";
    }
}
