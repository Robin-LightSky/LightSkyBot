package com.yis;

public class Clear extends Action {

    public Clear(){
        this.minlevel=2;
    }
    @Override
    public String run() {
        if(!existscr()){
            return noidhint;
        }
        if(!checklevel()){
            return lowlevelhint;
        }
        String st="";
        st+= new ContextClear(sourceid).run();
           st+= new ImpressionClear(sourceid).run();
            st+=new SummaryClear(sourceid).run();
            if(st.length()==0)st="Succeed";
        return st;
    }
}
