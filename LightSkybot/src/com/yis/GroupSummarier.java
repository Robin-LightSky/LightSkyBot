package com.yis;

import com.yis.DataBridge;
import com.yis.GroupContext;

public class GroupSummarier  extends GroupAction{
    long starttime;
    long endtime;
    String content;
    public GroupSummarier(String aimid,String content,long starttime,long endtime){
        this.aimid=aimid;
        this.content=content;
        this.starttime=starttime;
        this.endtime=endtime;
        this.minlevel=4;
    }
    @Override
    public String run() {
        if(!checklevel()){ 
            return lowlevelhint;
        }
        if(!existaim()){
            return nogroupidhint;
        }
        if(!checkid()){
            return "This group is not the target group";
        }
        GroupContext gc=DataBridge.groupContextMap.get(aimid);
        gc.appendSummary(starttime,endtime,content);
        gc.clearContext();

        return "";
    }

}
