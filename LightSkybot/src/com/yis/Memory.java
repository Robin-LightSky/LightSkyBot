package com.yis;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class Memory {
    String sourceid;
    long time;
    String content;
    static String filename="Memories.txt";
    static List<Memory> memories;
    public Memory(long time,String sourceid,String content) {
        this.content=content.replaceAll(DataBridge.newline, "\n");
        this.time=time;
        this.sourceid=sourceid;
        
    }
    public String toString () {
        return "time:"+DataBridge.toformedtime(time)+" sourceid: "+sourceid+" content: "+content;
    }
    public String toformedString() {
        return time+DataBridge.spilterf+sourceid+DataBridge.spilterf+content.replaceAll("\n", DataBridge.newline);
    }
    public static void addMemory(long time,String sourceid,String content){
        memories.add(new Memory(time,sourceid,content));
        saveMemory();
    }
    public  static void loadMemory(){
        memories=new ArrayList<>();
        File f=new File(Memory.filename);
        if(!f.exists()){
            try {
                f.createNewFile();
            } catch (IOException ex) {
                System.getLogger(Memory.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
            }
        }
        memories=new ArrayList<>();
        List<String>tmp=DataBridge.ReadFile(f);
        for(String s:tmp){
            String[] param=s.split(DataBridge.spilterf);
            memories.add(new Memory(Long.parseLong(param[0]),param[1],param[2]));
        }
    }
    public  static void saveMemory(){
        File f=new File(Memory.filename);
        if(!f.exists()){
            try {
                f.createNewFile();
            } catch (IOException ex) {
                System.getLogger(Memory.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
            }
        }
        List<String>tmp=new ArrayList<>();
        for(Memory m:memories){
            tmp.add(m.toformedString());
        }
        DataBridge.WriteFile(f, tmp);
    }
    static {
        loadMemory();
    }
}

