package com.yis;

import com.yis.Memory;

public class Memorize extends Action{
    long time;
    String content;
    public Memorize(long time,String content) {
        this.time=time;
        this.minlevel=3;
        this.content=content;
    }
    @Override
    public String run() {
        if(!existscr()){
            return noidhint;
        }
        if(!checklevel()){
            return lowlevelhint;
        }
        Memory.addMemory(time, sourceid, content);
        return "";
    }

}
