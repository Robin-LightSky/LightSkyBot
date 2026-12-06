package com.yis;

import com.yis.Memory;

public class DeMemorize extends Action{
    int index;
    public DeMemorize(int index) {
        this.minlevel=3;
        this.index=index;
    }
    @Override
    public String run() {
        if(!existscr()){
            return noidhint;
        }
        if(!checklevel()){
            return lowlevelhint;
        }
        Memory.memories.remove(index);
        Memory.saveMemory();
        return "";
    }

}
