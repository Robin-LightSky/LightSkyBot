package com.yis;

public abstract class GroupAction  extends Action{
    final String nogroupidhint="This group is not exist";
    String groupid;
    @Override
    public abstract String run() ;
    @Override
    boolean existaim() {
        return DataBridge.groupContextMap.containsKey(aimid);
    }
    @Override
    boolean checkid() {
        if(groupid==null){
            return checklevel();
        }
        return groupid.equals(aimid);
    }
}
