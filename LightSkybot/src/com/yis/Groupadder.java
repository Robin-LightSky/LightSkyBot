package com.yis;

public class Groupadder extends Action{
    String ind;int level;
    String name;
    public Groupadder(String aimid,String name,String ind,int level){
        this.minlevel=5;
        this.aimid=aimid;
        this.ind=ind;
        this.level=level;
        this.name=name;
    }
    @Override
    public String run() {
        if(!existscr()){
            return noidhint;
        }
        if(!checkmaster()){
            return lowlevelhint;
        }
        GroupContext gc=new GroupContext(aimid, name, level, ind);
        gc.addGroup();
        return "Succceed";
    }
}
