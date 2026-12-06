package com.yis;

import com.yis.DataBridge;
import com.yis.QQUser;

public class Summarier extends Action{
    String summary,impression;long timeb,timee;
public Summarier(long timeb,long timee,String id,String summary,String impression){
        this.aimid=id;
        this.minlevel=2;
        this.impression=impression;
        this.summary=summary;
        this.timeb=timeb;
        this.timee=timee;
    }
    @Override
    public String run() {
       if(!existscr()){
            return noidhint;
        }
        if(!checklevel()){
            return lowlevelhint;
        }
        if(!checkid()){
            return diffid;
        }
        QQUser a= DataBridge.userList.get(aimid);
        a.appendSummary(timeb,timee,aimid,summary);
        a.appendImpression(timeb, timee, aimid, impression);
        a.clearcontext();
        return "";
    }
}
