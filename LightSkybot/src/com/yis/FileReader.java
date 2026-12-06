package com.yis;

import java.io.File;
import java.util.List;

public class FileReader extends Action{
    String filename;
    public FileReader(String userid, String filename){
        this.filename=filename;
        this.minlevel=3;
        this.aimid=userid;
        this.isneedresponse=true;
    }
    @Override
    public String run() {
        if(!existaim()){
            return noidhint;
        }
        List<String> content=DataBridge.ReadFile(new File(DataBridge.FilePath+"\\"+aimid+"\\"+filename));
        if(content==null||content.size()==0){
            return "There is no such file \""+filename+"\"";
        }
        StringBuilder sb=new StringBuilder();
        for(String line:content){
            sb.append(line).append("\n");
        }
        return sb.toString();
    }

}
