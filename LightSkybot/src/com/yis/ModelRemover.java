package com.yis;

public class ModelRemover extends Action {
    String name;
    public ModelRemover(String name){
        this.name=name;
        this.minlevel=5;
    }
    @Override
    public String run() {
        if(!checklevel()){
            return lowlevelhint;
        }
        ModelManager. Model newmodel=DataBridge.modelManager.modelMap.get(name);
        if(newmodel==null){
            return "There is no such model in the mamager\""+DataBridge.modelsfile+"\"";
        }else{
            DataBridge.modelManager.modelMap.remove(name);
            DataBridge.modelManager.SaveModels();
        }
        return "Succeed";
    }
}
