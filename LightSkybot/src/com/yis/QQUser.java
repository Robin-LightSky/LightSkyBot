package com.yis;
import java.io.File;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
public class QQUser {
    String userId;
    String nickname;
    Set<String>alias;
    int level;
    volatile long lastsend=0;
    List<QQUser.Message> willingsend;
    static HashMap<String, QQUser> userMap = new HashMap<>();
    String Setting=" ";
    List<QQUser.TimeRangedData> impression,summary;
    ModelManager.Model model;
    String modelname;
    /** SnowLuma 的最后一条消息 message_id，用作离线同步的已知锚点。 */
    long last_msg_id=0;
    public QQUser(String userId, String nickname, int level,String modelname,long lastMsgId) {
        this.userId = userId;
        this.nickname = nickname;
        this.level = level;
        String requestedModel = modelname == null ? "" : modelname.trim();
        this.model = DataBridge.modelManager == null ? null : DataBridge.modelManager.getModel(requestedModel);
        if (this.model == null) {
            this.model = DataBridge.defaultmodel;
            requestedModel = DataBridge.defaultmodelname;
        }
        this.willingsend=new ArrayList<>();
        this.modelname=requestedModel;
        this.last_msg_id=lastMsgId;
        context=new ArrayList<>();
        impression=new ArrayList<>();
        summary=new ArrayList<>();
        alias=new HashSet<>();
        adduser();
        LoadaliasFromFile();
        loadcontextFromFile();
        loadimpressionFromFile();
        loadsummaryFromFile();
    }
    public List<QQUser.Message> context=new ArrayList<>();
    public void appendContext(long time,String QQid,String message) {
        if(!message.startsWith("QQimage:")){
            message=message.replaceAll("<user>", "&lt user &gt");
            message=message.replaceAll("</user>", "&lt /user &gt");
        }
        context .add(new QQUser.Message(time, QQid, message));
        saveContextToFile();
    }
    public void appendContext(long time,String QQid,String message,String extra) {
        context .add(new QQUser.Message(time, QQid, message,extra));
        saveContextToFile();
    }
    public void appendContext(QQUser.Message qm) {
        context .add(qm);
        saveContextToFile();
    }
    public void clearcontext(){
        context.clear();
        saveContextToFile();
    }
    public void setLastMsgId(long msgId){
        if(msgId==0||msgId==this.last_msg_id)return;
        this.last_msg_id=msgId;
        QQUser.saveUsers();
    }
    public String getAll() {
        StringBuilder sb=new StringBuilder("<user>").append('\t').append('\n');
        sb.append("level:").append(level).append('\t').append("nickname:").append(nickname).append('\t').append("id:").append(userId).append('\t');
        sb.append("Context:").append(context.toString()).append('\t').append('\n');
        sb.append("Summary:").append(summary.toString()).append('\t').append('\n');
        sb.append("Impression:").append(impression.toString()).append('\t').append('\n');
        sb.append("Willingsend").append(willingsend).append('\n');
        sb.append("</user>\n");
        return sb.toString();
    }
    public String getinfo() {
        StringBuilder sb=new StringBuilder("");
        sb.append("level:").append(level).append('\t').append("nickname:").append(nickname).append('\t').append("id:").append(userId).append('\t');
        sb.append("Summary:").append(summary.toString()).append('\t').append('\n');
        sb.append("Impression:").append(impression.toString()).append('\t').append('\n');
        return sb.toString();
    }
    public String getUserId() {
        return userId;
    }
    public String getNickname() {
        return nickname;
    }
    public  void adduser() {
        if (!userMap.containsKey(this.userId)) {
            userMap.put(this.userId, this);
            saveUsers();
        }
    }
    public void loadcontextFromFile() {
        String filename = "user_context_" + userId + ".txt";
        File file = new File(filename);
        context = new ArrayList<>();
        for (String line : DataBridge.ReadFile(file)) {
            try {
                line = line.replaceAll(DataBridge.newline, "\n");
                String[] parts = line.split(DataBridge.spilter);
                if (parts.length < 3) {
                    continue;
                }
                String extra = parts.length > 3 ? parts[3] : " ";
                context.add(new QQUser.Message(Long.parseLong(parts[0].trim()), parts[1], parts[2], extra));
            } catch (Exception e) {
                // 行内容可能包含聊天原文，不写进日志。
                Logger.log("用户上下文行无效，已跳过");
            }
        }
    }

    public void saveContextToFile() {
        String filename = "user_context_" + userId + ".txt";
        List<String> lines = new ArrayList<>();
        for (QQUser.Message tmp : context) {
            lines.add(tmp.toformedString().replaceAll("\n", DataBridge.newline));
        }
        DataBridge.WriteFile(new File(filename), lines);
    }

    public static void loadUsers() {
        File file = new File("qq_users.txt");
        for (String line : DataBridge.ReadFile(file)) {
            try {
                String[] parts = line.split(DataBridge.spilter);
                if (parts.length >= 6) {
                    String userId = parts[0];
                    String nickname = parts[1];
                    int level = Integer.parseInt(parts[2].trim());
                    String modelName = parts[4] == null ? "" : parts[4].trim();
                    long lastId = 0;
                    try {
                        lastId = Long.parseLong(parts[5].trim());
                    } catch (NumberFormatException ignored) {
                        // 旧数据没有 last_msg_id 时按 0 处理
                    }
                    QQUser user = new QQUser(userId, nickname, level, modelName, lastId);
                    user.Setting = parts[3];
                }
            } catch (Exception e) {
                Logger.log("用户数据行无效，已跳过");
            }
        }
    }
    public static void saveUsers() {
        List<String> lines = new ArrayList<>();
        for (QQUser user : userMap.values()) {
            lines.add(user.getUserId() + DataBridge.spilter + user.getNickname() + DataBridge.spilter
                    + user.level + DataBridge.spilter + user.Setting + DataBridge.spilter
                    + user.modelname + DataBridge.spilter + user.last_msg_id);
        }
        DataBridge.WriteFile(new File("qq_users.txt"), lines);
    }

    public void LoadaliasFromFile() {
        alias = new HashSet<>();
        for (String line : DataBridge.ReadFile(new File("user_alias_" + userId + ".txt"))) {
            alias.add(line);
        }
    }

    public void SavealiasToFile() {
        DataBridge.WriteFile(new File("user_alias_" + userId + ".txt"), new ArrayList<>(alias));
    }
    public void addalias(String newalias){
        alias.add(newalias);
        SavealiasToFile();
    }
    public void removealias(String oldalias){
        alias.remove(oldalias);
        SavealiasToFile();
    }
    @Override
    public String toString() {
        return "QQUser{" +
                "userId='" + userId + '\'' +
                ", nickname='" + nickname + '\'' +
                ", alias=" + alias.toString() +
                ", level=" + level +
                '}';
    }
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        QQUser qqUser = (QQUser) obj;
        return userId.equals(qqUser.userId);
    }
    class Message{
        long time;
        String message;
        String QQid;
        String extra=" ";
        public Message(long time,String QQid,String message){
            this.time=time;
            this.message=message;
            this.QQid=QQid;
        }
        public Message(long time,String QQid,String message,String extra){
            this.time=time;
            this.message=message;
            this.QQid=QQid;
            this.extra=extra;
        }
        public String toformedString(){
            String formmessage=this.message.replaceAll("\n", DataBridge.newline);
            return time+DataBridge.spilter+QQid+DataBridge.spilter+formmessage+DataBridge.spilter+extra+" ";
        }
        @Override
        public String toString(){
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        String dateStr = Instant.ofEpochMilli(time)
                               .atZone(ZoneId.systemDefault()) 
                               .format(formatter);
            return "time: "+dateStr+"time(ms)"+time+" senderid: "+QQid+" content: "+message+" extra: "+extra;
        }
    }
    class TimeRangedData{
        long timeb,timee;
        String content;
        String QQid;
        public TimeRangedData(long timeb,long timee,String QQid,String content){
            this.timeb=timeb;
            this.timee=timee;
            this.content=content;
            this.QQid=QQid;
        }
        public String toformedString(){
            String formcontent=this.content.replaceAll("\n", DataBridge.newline);
            return timeb+DataBridge.spilter+timee+DataBridge.spilter+QQid+DataBridge.spilter+formcontent;
        }
        @Override
        public String toString(){
             DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        String dateStrb = Instant.ofEpochMilli(timeb)
                               .atZone(ZoneId.systemDefault()) 
                               .format(formatter);
        String dateStre = Instant.ofEpochMilli(timee)
                               .atZone(ZoneId.systemDefault()) 
                               .format(formatter);
        return "begintime: "+dateStrb+"endtime"+dateStre+ "senderid: "+QQid+" content: "+content;
        }
    }

    public void clearimpression(){
        impression.clear();
        saveimpressionToFile();
    }
    public void clearsummary(){
        summary.clear();
        savesummaryToFile();
    }
    public void loadimpressionFromFile() {
        String filename = "user_impression_" + userId + ".txt";
        impression = new ArrayList<>();
        for (String line : DataBridge.ReadFile(new File(filename))) {
            try {
                String[] parts = line.split(DataBridge.spilter);
                if (parts.length < 4) {
                    continue;
                }
                String content = parts[3].replaceAll(DataBridge.newline, "\n");
                impression.add(new QQUser.TimeRangedData(Long.parseLong(parts[0].trim()),
                        Long.parseLong(parts[1].trim()), parts[2], content));
            } catch (Exception e) {
                Logger.log("用户印象行无效，已跳过");
            }
        }
    }

    public void saveimpressionToFile() {
        String filename = "user_impression_" + userId + ".txt";
        List<String> lines = new ArrayList<>();
        for (QQUser.TimeRangedData tmp : impression) {
            lines.add(tmp.toformedString());
        }
        DataBridge.WriteFile(new File(filename), lines);
    }

    public void loadsummaryFromFile() {
        String filename = "user_summary_" + userId + ".txt";
        summary = new ArrayList<>();
        for (String line : DataBridge.ReadFile(new File(filename))) {
            try {
                String[] parts = line.split(DataBridge.spilter);
                if (parts.length < 4) {
                    continue;
                }
                String content = parts[3].replaceAll(DataBridge.newline, "\n");
                summary.add(new QQUser.TimeRangedData(Long.parseLong(parts[0].trim()),
                        Long.parseLong(parts[1].trim()), parts[2], content));
            } catch (Exception e) {
                Logger.log("用户总结行无效，已跳过");
            }
        }
    }

    public void savesummaryToFile() {
        String filename = "user_summary_" + userId + ".txt";
        List<String> lines = new ArrayList<>();
        for (QQUser.TimeRangedData tmp : summary) {
            lines.add(tmp.toformedString());
        }
        DataBridge.WriteFile(new File(filename), lines);
    }
    public void appendSummary(long timeb,long timee,String QQid,String message) {
        summary.add(new QQUser.TimeRangedData(timeb,timee,QQid, message));
        savesummaryToFile();
    }
    public void appendImpression(long timeb,long timee,String QQid,String message) {
        impression.add(new QQUser.TimeRangedData(timeb,timee,QQid, message));
        saveimpressionToFile();
    }
    
}