package com.yis;

public class AliasAdder extends Action{
    String newalias;
    public AliasAdder(String id,String newalias) {
        this.aimid=id;
        this.newalias=newalias;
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
        DataBridge.userList.get(aimid).addalias(newalias);
        return "Succeed";
    }

}
