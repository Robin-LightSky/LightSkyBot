package com.yis;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

public class State {
    static volatile int light;
    static volatile double temperature;
    static volatile double humidity;
    static volatile long lastreadtime = -1;
    static EspGetter espgetter;
    private static volatile boolean started = false;

    /** 启动（或确保）ESP 轮询线程；没配 IP 时线程会等待，配置后自动开始。 */
    static synchronized void startESPGetter(){
        if(started)return;
        started=true;
        if(EspGetter.getIp().isEmpty()){
            Logger.log("尚未配置 ESP32 IP，传感器轮询等待配置（可在 GUI 设置里填写）");
        }
        espgetter=new EspGetter();
        Thread t=new Thread(new Runnable() {
            @Override
            public void run() {
                while(true){
                    try{
                        Thread.sleep(10000);
                        String currentIp=EspGetter.getIp();
                        if(currentIp.isEmpty())continue;
                        String data=espgetter.getSensorData(currentIp);
                        if(espgetter.vaild){
                            JsonObject json=new Gson().fromJson(data, JsonObject.class).getAsJsonObject();
                            light=json.get("light").getAsInt();
                            temperature=json.get("temperature").getAsDouble();
                            humidity=json.get("humidity").getAsDouble();
                            lastreadtime=System.currentTimeMillis();
                            //Logger.log("读取传感器数据成功,光照:"+light+",温度:"+temperature+",湿度:"+humidity);
                        }
                    }catch(Exception e){
                        //Logger.log("读取传感器数据出错"+e.toString());
                    }
                }
            }
        },"esp-poller");
        t.setDaemon(true);
        t.start();  
    }
}
