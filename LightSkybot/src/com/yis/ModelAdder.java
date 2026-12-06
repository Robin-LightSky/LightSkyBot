package com.yis;

import com.yis.DataBridge;

public class ModelAdder extends Action{
    String name;
    String modelname;
    String Key;
    String APIprovider;
    int modellevel;
    boolean imageable;
    public ModelAdder(String name,String provider,String modelname,String API_KEY,int level,boolean imageable) {
        this.modelname=modelname;
        this.name=name;
        this.APIprovider=provider;
        this.Key=API_KEY;
        this.modellevel=level;
        this.minlevel=5;
        this.imageable=imageable;
    }
    @Override
    public String run() {
        if(!checklevel()){
            return lowlevelhint;
        }
        DataBridge.modelManager.addModel(name,APIprovider,modelname,Key,modellevel,imageable);
        DataBridge.modelManager.SaveModels();
        return "Succeed";
    }

}
