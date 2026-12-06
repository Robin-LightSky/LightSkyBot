package com.yis;

import com.yis.ModelManager;

public class ModelGetter extends Action{
    public ModelGetter(){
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
        StringBuilder sb=new StringBuilder("");
        sb.append("In Manager\""+DataBridge.modelsfile+"\":\n");
        for(String name: DataBridge.modelManager.modelNames()){
            ModelManager.Model model=DataBridge.modelManager.getModel(name);
            if(model==null)continue;
            sb.append(name).append(":").append(model.provider+'\\'+model.name+' '+"level"+model.minlevel+" imageable:"+model.imageable).append('\n');
        }
        sb.append("groupmodel:").append(DataBridge.groupmodelname).append(" imageable:").append(DataBridge.groupmodel==null?false:DataBridge.groupmodel.imageable).append('\n');
        return sb.toString();
    }
}
