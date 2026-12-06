package com.yis;

public class GroupModelChanger extends Action{
    String model;
    public GroupModelChanger(String model){
        this.model=model;
        this.minlevel=5;
    }
    @Override
    public String run() {
        if(!checkmaster()){
            return lowlevelhint;
        }
        ModelManager.Model newmodel=DataBridge.modelManager.modelMap.get(model);
        if(newmodel==null){
            return "There is no such model in the manager\""+DataBridge.modelsfile+"\"";
        }else{
            DataBridge.groupmodelname=model;
            DataBridge.groupmodel=newmodel;
            DataBridge.Saveini();
            return "群聊模型已切换为 "+model+" (imageable="+newmodel.imageable+")";
        }
    }
}
