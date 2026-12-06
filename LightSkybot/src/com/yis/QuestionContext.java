package com.yis;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

public class QuestionContext {
    QQUser user;
    GroupContext gc;
    StringBuilder sb = new StringBuilder();
    List<JsonObject>messages,syshint;
    public QuestionContext(QQUser user){
        messages=new ArrayList<>();
        syshint=new ArrayList<>();
    this.user = user;
    messages=QQUserHeadBuilder();
    }  

    public QuestionContext(GroupContext gc){
        messages=new ArrayList<>();
        syshint=new ArrayList<>();
        this.gc=gc;
        messages=GroupContextHeadBuilder();
    }
    public void quest(){
        StringBuilder sysmsg=new StringBuilder("");
        int maxtime=20;
        while (maxtime-->0) { 
            System.out.println(messages.toString());
            List<JsonObject> messagesWithHints = new ArrayList<>(messages);
            messagesWithHints.addAll(syshint);
            String[] res=Main.deepseekAI.chat(messagesWithHints, user.model,user.Setting);
            if(res==null){
                Main.server.sendQQMessage("出错了喵", user.userId);
                break;
            }
            String response=res[0];
            messages.add(getmessage("assistant", response));
            System.out.println(res[1]);
            System.out.println("response:"+response);
            List<Action> actions=new ArrayList<>();
            if(response==null||response==""){
                Main.server.sendQQMessage("出错了喵", user.userId);
                break;
            }
           try{ actions=Action.toActions(response,user.userId);}catch(NumberFormatException e){
                    sysmsg.append("请用毫秒数表示时间").append('\n');
                    syshint.add(getmessage("system",sysmsg.toString()));
                sysmsg=new StringBuilder();
                    continue;
                } catch(java.util.NoSuchElementException ne){
                    sysmsg.append("无输出").append('\n');
                    syshint.add(getmessage("system",sysmsg.toString()));
                    sysmsg=new StringBuilder();
                    continue;
                }catch(Action.IllegalActionException iae){
                    sysmsg.append("动作不合法").append('\n');
                    syshint.add(getmessage("system",sysmsg.toString()));
                    sysmsg=new StringBuilder(); 
                    continue;
                }if(actions.size()==0){
                    sysmsg.append("无效Action,请检查输入分割符；或无输出").append('\n');
                    syshint.add(getmessage("system",sysmsg.toString()));
                    sysmsg=new StringBuilder();
                    continue;
                }
            if(!actions.getLast().isneedresponse && !(actions.getLast() instanceof Ender)){
                sysmsg.append("动作结尾不合法").append('\n');
                syshint.add(getmessage("system",sysmsg.toString()));
                sysmsg=new StringBuilder();
                continue;
            }
            for(Action a:actions){
                
                sysmsg.append(a.run()).append('\n');
                
            }
            if(actions.getLast() instanceof Ender){
                break;
            }else{
                Logger.log("sysmsg:"+sysmsg.toString());
            }
            syshint.add(getmessage("system",sysmsg.toString()));
            sysmsg=new StringBuilder();
        }
        System.out.println("finish");
    }
    public void questgroup(){
        if(gc.level==2){
            messages=GroupContextHeadBuilder();
        }
        StringBuilder sysmsg=new StringBuilder("");
        int maxtime=20;
        while (maxtime-->0) { 
            System.out.println(messages);
            String[] res;
            List<JsonObject> messagesWithHints = new ArrayList<>(messages);
            messagesWithHints.addAll(syshint);
            res=Main.deepseekAI.chat(messagesWithHints, DataBridge.groupmodel, " ");
            if(res==null){
                Main.server.sendQQMessage("出错了喵,in "+gc.name,DataBridge.masterQQid );
                break;
            }
            String response=res[0];
            messages.add(getmessage("assistant", response));

            List<Action> actions=new ArrayList<>();
            if(response==null||response==""){
                Main.server.sendQQMessage("出错了喵,in "+gc.name,DataBridge.masterQQid );
                break;
            }
           try{ actions=Action.GrouptogActions(response,gc.groupid);}catch(NumberFormatException e){
                    sysmsg.append("请用毫秒数表示时间").append('\n');
                    syshint.add(getmessage("system",sysmsg.toString()));
                    sysmsg=new StringBuilder();
                    continue;
                } catch(java.util.NoSuchElementException ne){
                    sysmsg.append("无输出").append('\n');
                    syshint.add(getmessage("system",sysmsg.toString()));
                sysmsg=new StringBuilder();
                    continue;
                }catch(Action.IllegalActionException iae){
                    sysmsg.append("动作不合法").append('\n');
                    syshint.add(getmessage("system",sysmsg.toString()));
                sysmsg=new StringBuilder();
                    continue;
                }
                if(actions.size()==0){
                    sysmsg.append("无效Action,请检查输入分割符；或无输出").append('\n');
                   syshint.add(getmessage("system",sysmsg.toString()));
                    sysmsg=new StringBuilder();
                    continue;
                }
            if(!actions.getLast().isneedresponse && !(actions.getLast() instanceof Ender)){
                sysmsg.append("动作结尾不合法,检查输入分割符或动作格式或可解决问题").append('\n');
                syshint.add(getmessage("system",sysmsg.toString()));
                sysmsg=new StringBuilder();
                continue;
            }
            for(Action a:actions){
                sysmsg.append(a.run()).append('\n');
            }
            if(actions.getLast() instanceof Ender){
                break;
            }else{
                System.out.println(sysmsg);
            }
            syshint.add(getmessage("system",sysmsg.toString()));
                sysmsg=new StringBuilder();
        }
        System.out.println("finish ");
    }
    public JsonArray getImagejson(String content,String image){
        JsonArray ja=new JsonArray();
        JsonObject text=new JsonObject();
        text.addProperty("type", "text");
        text.addProperty("text", content);
        JsonObject image_url=new JsonObject();
        JsonObject url=new JsonObject();String base64 ;
        if(user!=null){
            base64=CQcoder.getBase64(DataBridge.FilePath+"\\"+user.userId+"\\"+image);
        }else{
            base64=CQcoder.getBase64(DataBridge.GroupFilePath+"\\"+gc.groupid+"\\"+image);
        }
        if(base64==""){
            image_url.addProperty("type", "text");
            image_url.addProperty("text", "图片读取失败");    
        }else{
        url.addProperty("url", "data:image/jpeg;base64," + base64);
        image_url.addProperty("type", "image_url");
        image_url.add("image_url", url);
        }
        ja.add(text);
        ja.add(image_url);
        return ja;
    }
    public JsonObject getmessage(String role,String content){
        JsonObject js=new JsonObject();
        js.addProperty("role",role);
        js.addProperty("content", content);
        return js;
    }
    public JsonObject getmessage(String role,JsonArray content){
        JsonObject js=new JsonObject();
        js.addProperty("role",role);
        js.add("content", content);
        return js;
    }
    public List<JsonObject> GroupContextHeadBuilder(){
        List<JsonObject> messages = new ArrayList<>();
        messages.add(getmessage("system", "<group>"));
        messages.add(getmessage("system", "<context>"));
        for(GroupContext.Message msg:gc.context){
        if(msg.content.startsWith("QQimage:")&&DataBridge.groupmodel!=null&&DataBridge.groupmodel.imageable){
            messages.add(getmessage("user", getImagejson(msg.toString(),msg.content.split(":")[1])));        
        }else{
            String role = msg.userId.equals(DataBridge.botQQid) ? "assistant" : "user";
            messages.add(getmessage(role, msg.toString()));
        }
        }
        messages.add(getmessage("system", "</context>"));
        messages.add(getmessage("system", gc.getinfo()));
        messages.add(getmessage("system", "Willingsend"+gc.willingsend.toString()));
        messages.add(getmessage("system", "</group>"));
        sb.append("Memory:").append(Memory.memories.toString()).append('\n');
        messages.add(getmessage("system", sb.toString()));
        sb=new StringBuilder();
        String timeStr = Instant.ofEpochMilli(System.currentTimeMillis())
                           .atZone(ZoneId.systemDefault())
                           .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    sb.append("【系统信息】\n");
    sb.append("当前时间：").append(timeStr).append("毫秒数为").append(System.currentTimeMillis()).append("\n");
    sb.append("消息条数为"+gc.context.size()+"\n");
    messages.add(getmessage("system", sb.toString()));
    sb=new StringBuilder();
        return messages;
    }
    public List<JsonObject> QQUserHeadBuilder(){
        List<JsonObject> messages = new ArrayList<>();
        messages.add(getmessage("system", "<user>"));
    
    messages.add(getmessage("system", "<context>"));
    for(QQUser.Message msg:user.context){
        if(msg.message.startsWith("QQimage:")&&user.model!=null&&user.model.imageable){
            messages.add(getmessage("user", getImagejson(msg.toString(),msg.message.split(":")[1])));        
        }else{
            String role = msg.QQid.equals(DataBridge.botQQid) ? "assistant" : "user";
            messages.add(getmessage(role, msg.toString()));
        }
    }
    messages.add(getmessage("system", "</context>"));
    messages.add(getmessage("system", user.getinfo()));
    messages.add(getmessage("system", "Willingsend"+user.willingsend.toString()));
    messages.add(getmessage("system", "</user>"));
    sb.append("Memory:").append(Memory.memories.toString()).append('\n');
    messages.add(getmessage("system", sb.toString()));
    sb=new StringBuilder();
    String timeStr = Instant.ofEpochMilli(System.currentTimeMillis())
                           .atZone(ZoneId.systemDefault())
                           .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    sb.append("【系统信息】\n");
    sb.append("当前时间：").append(timeStr).append("毫秒数为").append(System.currentTimeMillis()).append("\n");
    if(State.lastreadtime>0){
        sb.append("传感器数据更新时间：").append(DataBridge.toformedtime(State.lastreadtime)).append("\n");
        sb.append("传感器数据：光照").append(State.light).append("lx,温度").append(State.temperature).append("°C,湿度").append(State.humidity).append("%RH\n");
    }
    messages.add(getmessage("system", sb.toString()));
    sb=new StringBuilder("");
    return messages;
    }
    
}
