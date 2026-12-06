package com.yis;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;


public class ModelManager { 
    File Modelfile;
    HashMap<String, Model> modelMap ;
    public ModelManager(String inifile){
        this.Modelfile=new File(inifile == null || inifile.trim().isEmpty()
                ? BotConfig.DEFAULT_MODELS_FILE : inifile.trim());
        modelMap= new HashMap<>();
        LoadModelsfromFile();
    }
    class Model{
        String name;
        String provider;
        String APIKey;
        int minlevel;
        boolean imageable;
        public Model(String provider,String name,String APIKey,int minlevel,boolean imageable){
            this.name=name;
            this.provider=provider;
            this.APIKey=APIKey;
            this.minlevel=minlevel;
            this.imageable=imageable;
        }
        public Model(String s){
            String[] st=s.split(DataBridge.spilterf,-1);
            if(st.length<5){
                throw new IllegalArgumentException("模型配置字段不足："+s);
            }
            this.provider=st[0];
            this.name=st[1];
            this.APIKey=st[2];
            this.minlevel=Integer.parseInt(st[3].trim());
            this.imageable=Boolean.parseBoolean(st[4].trim());
        }

        @Override
        public String toString() {
            return provider+DataBridge.spilterf+name+DataBridge.spilterf+APIKey+DataBridge.spilterf+minlevel+DataBridge.spilterf+imageable;
        }
        
    }
    public void addModel(String name,String provider,String modelname,String APIKey,int minelvel,boolean imageable){
        if(name==null||name.trim().isEmpty())return;
        modelMap.put(name.trim(),new ModelManager.Model(provider,modelname,APIKey,minelvel,imageable));
    }
    public Model getModel(String name){
        if(name==null)return null;
        return modelMap.get(name);
    }
    public boolean hasModel(String name){
        return name!=null&&modelMap.containsKey(name);
    }
    public String describe(String name){
        Model model=getModel(name);
        if(model==null)return name;
        return name+" ("+model.name+", Lv"+model.minlevel+(model.imageable?", 图片":"")+")";
    }
    public File file(){
        return Modelfile;
    }
    /** 第一张模型的“注册名”（模型表第一列），不是请求体里的实际模型名。 */
    public String firstModelName(){
        List<String> names=modelNames();
        return names.isEmpty()?null:names.get(0);
    }
    public List<String> modelNames(){
        List<String> names=new ArrayList<>(modelMap.keySet());
        names.sort(String.CASE_INSENSITIVE_ORDER);
        return names;
    }
    public void removeModel(String name){
        if(name!=null)modelMap.remove(name);
    }
    public void LoadModelsfromFile(){
        List<String>l=DataBridge.ReadFile(Modelfile);
        for(String s:l){
            if(s==null||s.trim().isEmpty())continue;
            try{
                String[] st=s.split(DataBridge.spilterf,2);
                if(st.length<2)continue;
                String key=st[0].trim();
                if(key.isEmpty())continue;
                modelMap.put(key, new ModelManager.Model(st[1]));
            }catch(Exception e){
                // 不要把整行写进日志：模型行里包含 API Key。
                Logger.log("模型配置行无效，已跳过（" + e.getClass().getSimpleName() + "）");
            }
        }
    }
    public void SaveModels(){
        List<String>l=new ArrayList<>();
        for(String name:modelNames()){
            l.add(name+DataBridge.spilterf+modelMap.get(name).toString());
        }
        DataBridge.WriteFile(Modelfile, l);
    }
}
