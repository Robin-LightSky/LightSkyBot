package com.yis;

import java.io.File;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
public class GroupContext {
    static String groupContextFile = "group_context.txt"; 
    static Map<String, GroupContext> groupContextMap;
    public  List<GroupContext.Message> context;
    public List<GroupContext.TimeRangedData>summary;
    String groupid;
    String name;
    String introduction;
    int level;
    /** SnowLuma 的最后一条群消息 message_id，用作离线同步的已知锚点。 */
    long last_msg_id=0;
    boolean at=false;
    volatile boolean isprogressing=false;
    ConcurrentLinkedQueue<Long> sendtime=new ConcurrentLinkedQueue<>();
    List<GroupContext.Message> willingsend=new ArrayList<>();
    public GroupContext(String groupid,String name,int level,String introduce) {
        this(groupid, name, level, introduce, 0);
    }
    public GroupContext(String groupid,String name,int level,String introduce,long lastMsgId) {
        this.groupid = groupid;
        this.name=name;
        this.level=level;
        this.introduction=introduce;
        this.last_msg_id=lastMsgId;
        this.context = new ArrayList<>();
        this.summary=new ArrayList<>();
        this.addGroup();
        this.loadContextfromFile();
    }
    public void setLastMsgId(long msgId){
        if(msgId==0||msgId==this.last_msg_id)return;
        this.last_msg_id=msgId;
        GroupContext.SaveGroupMaptoFile();
    }
    public void appendContext(long time,String userId, String nickname, String content,String extra) {
        if(!content.startsWith("QQimage:")){
            content=content.replaceAll("<group>", "&ltgroup&gt");
            content=content.replaceAll("</group>", "&lt/group&gt");
        }
        context.add(new GroupContext.Message(userId, nickname, content,extra,time));
        saveContexttoFile();
    }
    public void appendContextNoSave(long time,String userId, String nickname, String content,String extra) {
        if(!content.startsWith("QQimage:")){
            content=content.replaceAll("<group>", "&ltgroup&gt");
            content=content.replaceAll("</group>", "&lt/group&gt");
        }
        context.add(new GroupContext.Message(userId, nickname, content,extra,time));
    }
    public void appendContext(long time,String userId, String nickname, String content) {
        if(!content.startsWith("QQimage:")){
            content=content.replaceAll("<group>", "&ltgroup&gt");
            content=content.replaceAll("</group>", "&lt/group&gt");
        }
        context.add(new GroupContext.Message(userId, nickname, content,time));
        saveContexttoFile();
    }
    public void addGroup() {
        if (!groupContextMap.containsKey(this.groupid)) {
            groupContextMap.put(this.groupid, this);
            GroupContext.SaveGroupMaptoFile();
        }
    }
    public void appendSummary(long timeb,long timee,String content){
        this.summary.add(new GroupContext.TimeRangedData(timeb,timee,content));
        SaveSummary();
    }
    public void loadContextfromFile() {
        File file = new File("context_" + groupid + ".txt");
        for (String line : DataBridge.ReadFile(file)) {
            try {
                line = line.replaceAll(DataBridge.newline, "\n");
                String[] parts = line.split(DataBridge.spilter);
                if (parts.length == 5) {
                    long time = Long.parseLong(parts[0].trim());
                    String userId = parts[1];
                    String nickname = parts[2];
                    String content = parts[3];
                    appendContextNoSave(time, userId, nickname, content, parts[4]);
                } else if (parts.length == 4) {
                    long time = Long.parseLong(parts[0].trim());
                    String userId = parts[1];
                    String nickname = parts[2];
                    String content = parts[3];
                    appendContextNoSave(time, userId, nickname, content, " ");
                }
            } catch (Exception e) {
                Logger.log("群消息读取错（" + e.getClass().getSimpleName() + "）");
            }
        }
    }

    public void saveContexttoFile() {
        List<String> lines = new ArrayList<>();
        for (GroupContext.Message msg : context) {
            try {
                String s = msg.time + DataBridge.spilter + msg.userId + DataBridge.spilter
                        + msg.nickname + DataBridge.spilter + msg.content + DataBridge.spilter + msg.extra;
                lines.add(s.replaceAll("\n", DataBridge.newline));
            } catch (Exception e) {
                Logger.log("群消息写入错" + e.toString());
            }
        }
        DataBridge.WriteFile(new File("context_" + groupid + ".txt"), lines);
    }
    public void clearContext() {
        context.clear();
        saveContexttoFile();
    }
    public void LoadSummary(){
        File f=new File("summary_" + groupid + ".txt");
        List<String>l=DataBridge.ReadFile(f);
        for(String s:l){
            try{
                String [] st=s.split(DataBridge.spilterf);
                if(st.length<3)continue;
                st[2]=st[2].replaceAll(DataBridge.newline, "\n");  
                this.summary.add(new GroupContext.TimeRangedData(Long.parseLong(st[0].trim()),Long.parseLong(st[1].trim()),st[2]));
            }catch(Exception e){
                Logger.log("群总结行无效，已跳过");
            }
        }
    }
    public void SaveSummary(){
        File f=new File("summary_" + groupid + ".txt");
        List<String>l=new ArrayList<>();
        for(GroupContext.TimeRangedData t:this.summary){
            l.add(t.toformedString());
        }
        DataBridge.WriteFile(f, l);
    }
    class Message {
        long time;
        String userId;
        String nickname;
        String content;
        String extra;
        public Message(String userId, String nickname, String content,String extra,long time) {
            this.time=time;
            this.userId = userId;
            this.nickname = nickname;
            this.content = content;
            this.extra=extra;
        }
        public Message(String userId, String nickname, String content,long time) {
            this.time=time;
            this.userId = userId;
            this.nickname = nickname;
            this.content = content;
            this.extra=" ";
        }
        @Override
        public String toString() {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            String dateStr = Instant.ofEpochMilli(time)
                               .atZone(ZoneId.systemDefault()) 
                               .format(formatter);
            return "time: "+dateStr+", userId: " + userId + ", nickname: " + nickname + ", content: " + content+", extra: "+extra;
        }
        public String toformedString() {
            return time+DataBridge.spilterf + userId + DataBridge.spilterf + nickname + DataBridge.spilterf + content+DataBridge.spilterf+extra;
        }

    }
    class TimeRangedData{
        long timeb,timee;
        String content;
        public TimeRangedData(long timeb,long timee,String content){
            this.timeb=timeb;
            this.timee=timee;
            this.content=content;
        }
        public String toformedString(){
            content=content.replaceAll("\n", DataBridge.newline);
            return timeb+DataBridge.spilterf+timee+DataBridge.spilterf+DataBridge.spilter+content;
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
        return "begintime: "+dateStrb+"endtime"+dateStre+" content: "+content;
        }
    }
    public String getinfo() {
        StringBuilder sb=new StringBuilder();
        sb.append("group id:").append(groupid).append('\n');
        sb.append("group name:").append(name).append('\n');
        sb.append("introduction").append(introduction);
        sb.append("summary").append(summary).append('\n');
        return sb.toString();
    }
    public static void LoadGroupMapfromFile() {
        groupContextMap = new java.util.HashMap<>();
        File file = new File(groupContextFile);
        for (String line : DataBridge.ReadFile(file)) {
            try {
                String group = line.trim();
                if (group.isEmpty()) {
                    continue;
                }
                group = group.replaceAll(DataBridge.newline, "\n");
                String[] st = group.split(DataBridge.spilterf);
                if (st.length < 4) {
                    continue;
                }
                GroupContext groupContext;
                if (st.length >= 5 && !st[4].trim().isEmpty()) {
                    groupContext = new GroupContext(st[0], st[1], Integer.parseInt(st[2].trim()), st[3], Long.parseLong(st[4].trim()));
                } else {
                    groupContext = new GroupContext(st[0], st[1], Integer.parseInt(st[2].trim()), st[3]);
                }
                groupContext.LoadSummary();
            } catch (Exception e) {
                Logger.log("群数据行无效，已跳过");
            }
        }
    }

    public static void SaveGroupMaptoFile() {
        List<String> lines = new ArrayList<>();
        for (String groupId : groupContextMap.keySet()) {
            GroupContext gc = GroupContext.groupContextMap.get(groupId);
            String s = groupId + DataBridge.spilterf + gc.name + DataBridge.spilterf + gc.level
                    + DataBridge.spilterf + gc.introduction + DataBridge.spilterf + gc.last_msg_id;
            lines.add(s.replaceAll("\n", DataBridge.newline));
        }
        DataBridge.WriteFile(new File(groupContextFile), lines);
    }
    static {
        LoadGroupMapfromFile();
    }
    public void progress(){
        if(isprogressing)return;isprogressing=true;
        System.out.println("run");
        System.out.println("sendtime size:"+sendtime.size());
        Runnable task = new Runnable() {
            @Override
            public void run() {try{
                while(sendtime.size()>0){
                    willingsend.clear();
                    sendtime.clear();
                    System.out.println("progressing");
                    new QuestionContext(DataBridge.groupContextMap.get(groupid)).questgroup();
                    if(level==2){
                        for(Message msg:willingsend){
                        Main.server.sendGroupMessage(msg.content, groupid);
                        Thread.sleep(500);
                        appendContext(msg.time,msg.userId,msg.nickname,msg.content,msg.extra);
                        }
                    }
                System.out.println("progressed");
            }
            if(level>2){
                for(Message msg:willingsend){
                    Main.server.sendGroupMessage(msg.content, groupid);
                    Thread.sleep(500);
                    appendContext(msg.time,msg.userId,msg.nickname,msg.content,msg.extra);
                }
                willingsend.clear();
            }
            for(String user:DataBridge.userList.keySet()){
                System.out.println("Sending willing messages to user: "+user);
                for(QQUser.Message content:DataBridge.userList.get(user).willingsend){
                    if(!content.message.equals(""))
                    {
                        Main.server.sendQQMessage(content.message, user);
                        Thread.sleep(500);
                        DataBridge.userList.get(user).appendContext(content);
                        System.out.println("Sent a message ");
                    }
                }
                DataBridge.userList.get(user).willingsend.clear();
            }
        }catch(Exception e){
                Logger.log("群消息处理错"+e.toString());
                e.printStackTrace();
            }finally{
                isprogressing=false;
            }
        };
    };
    Thread thread = new Thread(task);
    thread.start();

}
}