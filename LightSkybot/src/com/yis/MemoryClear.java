package com.yis;

import com.yis.Memory;

public class MemoryClear extends Action{
    
    public MemoryClear() {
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
        Memory.memories.clear();
        Memory.saveMemory();
        return "Succeed";
    }

}
