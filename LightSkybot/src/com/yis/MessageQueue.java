package com.yis;

import java.util.HashSet;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
public class MessageQueue {
    class Msg{
        String id;
        long time;
        public Msg(String id, long time) {
            this.id=id;
            this.time=time;
        }
    }
    Queue<Msg> ids;
    volatile boolean isprogressing=false;
    public MessageQueue(){
        this.ids=new ConcurrentLinkedQueue <Msg>();
    }
    public void addmsg(String id,long time){
        System.out.println("push:"+id);
        ids.offer(new Msg(id,time));
        DataBridge.userList.get(id).lastsend=Long.max(time,DataBridge.userList.get(id).lastsend);
    }
    public void progress(){
        if(isprogressing)return;
        new Thread(new Runnable() {
            @Override
            public void run() {
                isprogressing=true;
                while(DataBridge.messageQueue.ids.size()>0){
                    MessageQueue.Msg msg=DataBridge.messageQueue.ids.poll();
                    if(msg.time==DataBridge.userList.get(msg.id).lastsend){
                        DataBridge.userList.get(msg.id).willingsend.clear();
                        try{
                        new QuestionContext(DataBridge.userList.get(msg.id)).quest();
                        }catch(Exception e){
                            Main.server.sendQQMessage("出错了喵", msg.id);
                            Logger.log("消息处理错"+e.toString());
                            e.printStackTrace();
                        }
                    }
                }
                isprogressing=false;
                for(String id:DataBridge.userList.keySet()){
                    if(DataBridge.userList.get(id).willingsend.size()==0)continue;
                for(QQUser.Message content:DataBridge.userList.get(id).willingsend){
                    if(!content.message.equals("")){
                    Main.server.sendQQMessage(content.message, id);
                    try {
                        Thread.sleep(500);
                    } catch (InterruptedException e) {
                        // TODO Auto-generated catch block
                        Logger.log("线程休眠出错"+e.toString());
                        
                    }
                    DataBridge.userList.get(id).appendContext(content);
                }}DataBridge.userList.get(id).willingsend.clear();
        }}
            
        }).start();
        
    }
}
