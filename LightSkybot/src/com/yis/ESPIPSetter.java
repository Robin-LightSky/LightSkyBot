package com.yis;

import java.io.File;

public class ESPIPSetter extends Action{
    String ip;
    File file=new File("ESPIP.txt");
    public ESPIPSetter(String ip) {
        this.ip=ip;
        this.minlevel=5;
    }
    @Override
    public String run() {
        if(!existscr()){
            return noidhint;
        }
        if(!checklevel()){
            return lowlevelhint;
        }
        EspGetter.ip=ip;
        DataBridge.espIP=ip;
        if(!file.exists()){
            try {
                file.createNewFile();
            } catch (Exception e) {
                return "Failed to create file";
            }
        }
        EspGetter.saveIPtoFile();
        DataBridge.Saveini();
        State.startESPGetter();
        return "Succeed";
    }

}
