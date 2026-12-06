package com.yis;

import com.yis.Memory;

public class MemoryGetter extends Action{
    

    public MemoryGetter() {
        this.isneedresponse=true;
    }
    @Override
    public String run() {
        return Memory.memories.toString();
    }

}
