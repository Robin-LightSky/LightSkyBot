package com.yis;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * 运行期共享状态与文件读写工具。
 *
 * <p>机器人 QQ、主人 QQ、名字、端口、目录等初始化信息全部由 {@link BotConfig} 从 GUI
 * 录入后写入这里；分隔符等架构常量保持固定。任何入口（GUI、QQ 命令、AI 动作）都读取
 * 同一份运行期字段。</p>
 */
public class DataBridge {
    static volatile ModelManager modelManager;
    static volatile String model = "";
    static volatile String modelsfile = BotConfig.DEFAULT_MODELS_FILE;
    static volatile String LLM_API = "";
    static volatile String APIprovider = "";
    public static Map<String, QQUser> userList = new java.util.HashMap<String, QQUser>();
    static Map<String, GroupContext> groupContextMap = new java.util.HashMap<>();
    // 分隔符属于程序与提示词之间的协议，保持固定，不做成可配置项。
    static String spilterf = "#####spiltf#####";
    static String spilter = "#####spilt#####";
    static String spilter2 = "#####spilt2#####";
    static volatile String botQQid = "";
    static volatile String masterQQid = "";
    static String newline = "#####newline#####";
    static volatile MessageQueue messageQueue;
    static volatile String botname = "Bot";
    static volatile String defaultmodelname = "";
    static volatile String groupmodelname = "";
    static volatile ModelManager.Model defaultmodel;
    static volatile ModelManager.Model groupmodel;
    static volatile String FilePath = "";
    static volatile String GroupFilePath = "";
    static volatile int wsPort = BotConfig.DEFAULT_PORT;
    static volatile String espIP = "";

    static void load() {
        userList = QQUser.userMap;
        groupContextMap = GroupContext.groupContextMap;
        if (modelsfile == null || modelsfile.trim().isEmpty()) {
            modelsfile = BotConfig.DEFAULT_MODELS_FILE;
        }
        modelManager = new ModelManager(modelsfile);
        defaultmodel = modelManager.getModel(defaultmodelname);
        if (defaultmodel == null) {
            String firstName = modelManager.firstModelName();
            if (firstName != null) {
                defaultmodelname = firstName;
                defaultmodel = modelManager.getModel(firstName);
            }
        }
        groupmodel = modelManager.getModel(groupmodelname);
        if (groupmodel == null) {
            groupmodel = defaultmodel;
            if (!defaultmodelname.isEmpty()) {
                groupmodelname = defaultmodelname;
            }
        }
        QQUser.loadUsers();
        // 第一次用新配置启动时，确保主人有一条可用的用户记录（/help、命令权限都依赖它）。
        if (masterQQid != null && !masterQQid.trim().isEmpty()
                && !userList.containsKey(masterQQid)) {
            new QQUser(masterQQid, "主人", 5, defaultmodelname, 0);
        }
        messageQueue = new MessageQueue();
        if (FilePath == null || FilePath.trim().isEmpty()) {
            FilePath = Paths.get(System.getProperty("user.dir", ".")).toAbsolutePath().normalize().toString();
        }
        if (GroupFilePath == null || GroupFilePath.trim().isEmpty()) {
            GroupFilePath = new File(FilePath, "Group").getPath();
        }
        new File(FilePath).mkdirs();
        new File(GroupFilePath).mkdirs();
    }

    static List<String> ReadFile(File f) {
        if (!f.exists()) {
            try {
                f.createNewFile();
            } catch (IOException ex) {
                Logger.log(ex.toString());
            }
        }
        return TextIO.readLines(f);
    }

    static List<String> WriteFile(File f, List<String> data) {
        if (!f.exists()) {
            try {
                f.createNewFile();
            } catch (IOException ex) {
                Logger.log(ex.toString());
            }
        }
        TextIO.writeLines(f, data);
        return data;
    }
    public static String toformedtime(long t){
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        return  Instant.ofEpochMilli(t)
                               .atZone(ZoneId.systemDefault()) 
                               .format(formatter);
    }
    static void Saveini() {
        BotConfig.fromDataBridge().saveQuietly();
    }

    public static void download(String url,String file){
        String site=url;
         HttpURLConnection conn = null;
          URL u=null;
        try {
            u=new URL(site);
        } catch (MalformedURLException e){
            Logger.log("URL解析错误"+e.toString());
            return;
        }
        try {
            conn=(HttpURLConnection) u.openConnection();
        } catch (IOException e) {
            Logger.log("下载错误"+e.toString());
            return;
        }
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(30000);
        int response;
        try {
            response = conn.getResponseCode();
            if(response==HttpURLConnection.HTTP_OK){
                InputStream in=conn.getInputStream();
                Files.copy(in, Paths.get(file),StandardCopyOption.REPLACE_EXISTING);
            }else{
                Logger.log("图片下载错误 at "+site);
            }
        }catch (IOException e) {
            e.printStackTrace();
        }
        conn.disconnect();
    } 
}
