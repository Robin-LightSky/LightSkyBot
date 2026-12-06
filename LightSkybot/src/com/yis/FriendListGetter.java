package com.yis;

public class FriendListGetter extends Action{
    public FriendListGetter() {
        this.minlevel=3;
        this.isneedresponse=true;
    }
    @Override
    public String run() {
        if(!checklevel()){
            return lowlevelhint;
        }
        StringBuilder sb=new StringBuilder();
        for(String id:DataBridge.userList.keySet()){
            sb.append(DataBridge.userList.get(id).toString()).append("\n");
        }
        return sb.toString();
    }
}
