package com.yis;

import com.yis.DataBridge;

public class AliasRemover extends Action{
    String alias;
    public AliasRemover(String id,String alias) {
        this.aimid=id;
        this.alias=alias;
    }
    @Override
    public String run() {
        if(!checkmaster()){
            return lowlevelhint;
        }
        if(!existscr()){
            return noidhint;
        }
        if(!DataBridge.userList.get(aimid).alias.contains(alias)){
            return "Alias not found";
        }
        DataBridge.userList.get(aimid).removealias(alias);
        return "Succeed";
    }

}
