package com.yis;

import java.io.File;
import java.util.List;

public class GroupFileReader extends GroupAction{
    String filename;
    public GroupFileReader(String aimid,String filename){
        this.minlevel=2;
        this.aimid=aimid;
        this.filename=filename;
        this.isneedresponse=true;
    }
    @Override
    public String run() {
        if(!existaim()){
            return nogroupidhint;
        }
        List<String> lines=DataBridge.ReadFile(new File(DataBridge.FilePath+"\\Group"+"\\"+aimid+"\\"+filename));
        if(lines==null||lines.size()==0){
            return "There is no such file \""+filename+"\"";
        }
        StringBuilder sb=new StringBuilder();
        for(String line:lines){
            sb.append(line).append('\n');
        }
        return sb.toString();
    }

}
