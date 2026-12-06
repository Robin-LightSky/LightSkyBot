package com.yis;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;
public class EspGetter  extends Action{
    static volatile String ip;
     boolean vaild=false;
    public EspGetter() {
        this.minlevel=3;
        this.isneedresponse=true;
    }

    /** GUI/配置入口：设置 ESP32 地址（空字符串表示不启用）。 */
    public static void setIp(String newIp) {
        ip = newIp == null ? "" : newIp.trim();
    }

    public static String getIp() {
        return ip == null ? "" : ip;
    }
    
    @Override
    public String run() {
        if(!existscr()){
            return noidhint;
        }
        if(!checklevel()){
            return lowlevelhint;
        }
        return getSensorData(ip);
    }
    public String getSensorData(final String ip) {
        if (ip == null || ip.trim().isEmpty()) {
            vaild = false;
            return "Fail to ESP32";
        }
        try{
                        String urlStr = "http://" + ip + "/api/sensors";
                        URL url = new URL(urlStr);
                        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                        conn.setRequestMethod("GET");
                        conn.setConnectTimeout(5000);
                        conn.setReadTimeout(5000);
                        BufferedReader reader = new BufferedReader(
                            new InputStreamReader(conn.getInputStream()));
                        StringBuilder response = new StringBuilder();
                        String line;
                        while ((line = reader.readLine()) != null) {
                            response.append(line);
                        }
                        vaild=true;
                        reader.close();
                        conn.disconnect();
                        return response.toString();

                    } catch (final Exception e) {
                       // e.printStackTrace();
                        vaild=false;
                        return "Fail to ESP32";
                    }
                
                    
    }
    public static void loadIPfromFile() {
        try {
            File file = new File("ESPIP.txt");
            List<String> lines = DataBridge.ReadFile(file);
            if (!lines.isEmpty()) {
                String line = lines.get(0);
                if (line != null) {
                    ip = line.trim();
                }
            }
        } catch (Exception e) {
            Logger.log("读取 ESPIP.txt 失败：" + e);
        }
    }

    public static void saveIPtoFile() {
        try {
            File file = new File("ESPIP.txt");
            List<String> lines = new java.util.ArrayList<>();
            lines.add(ip == null ? "" : ip);
            DataBridge.WriteFile(file, lines);
        } catch (Exception e) {
            Logger.log("写入 ESPIP.txt 失败：" + e);
        }
    }
    static {
        loadIPfromFile();
    }
}
