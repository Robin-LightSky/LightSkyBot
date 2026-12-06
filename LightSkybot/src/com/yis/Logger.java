package com.yis;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/** 写 log.txt，同时把每一行广播给注册过的监听者（GUI 日志面板）。 */
public class Logger {
    static BufferedWriter writer;
    private static final List<Consumer<String>> LISTENERS = new CopyOnWriteArrayList<>();
    static{
        File file=new File("log.txt");
        if(!file.exists()){
            try{
                file.createNewFile();
            }catch(Exception e){
                e.printStackTrace();
            }
        }
        try {
            writer=Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND,
                    StandardOpenOption.WRITE);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    /** 注册日志监听（GUI 用），不会影响文件日志。 */
    public static void addListener(Consumer<String> listener){
        if(listener!=null){
            LISTENERS.add(listener);
        }
    }
    public static void log(String content){
        String line=DeepseekAI.toformedtime(System.currentTimeMillis()) + ":" + content;
        try {
            writer.write(line);
            writer.newLine();
            writer.flush();
        } catch (IOException e) {
            e.printStackTrace();
        }
        for(Consumer<String> listener:LISTENERS){
            try{
                listener.accept(line);
            }catch(Exception ignored){
                // 监听者出错不能影响日志本身
            }
        }
    }
}
