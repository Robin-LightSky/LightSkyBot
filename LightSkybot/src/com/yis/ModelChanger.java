package com.yis;

import com.yis.DataBridge;
import com.yis.ModelManager;
import com.yis.QQUser;
import com.yis.ModelManager.Model;

public class ModelChanger extends Action{
    String model;
    public ModelChanger(String model){
        this.model=model;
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
        ModelManager. Model newmodel=DataBridge.modelManager.modelMap.get(model);
        if(newmodel==null){
            return "There is no such model in the mamager\""+DataBridge.modelsfile+"\"";
        }else{
            
            QQUser user=DataBridge.userList.get(sourceid);
            if(newmodel.minlevel<=user.level){
                user.model=newmodel;
                user.modelname=this.model;
                QQUser.saveUsers();
            }
            else
                return "等级不够,需要level"+newmodel.minlevel;
        }
        return "Succeed";
    }

}
