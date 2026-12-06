package com.yis;

import java.util.ArrayList;
import java.util.List;

import com.yis.DataBridge;
import com.yis.Logger;



public abstract  class Action {
    final String lowlevelhint="level is too low";
    final String noidhint="the QQid is not existed";
    final String nogrouphint="the Groupid is not existed";
    final String diffid="cannot act others context";
    public abstract String run();
    int minlevel;String aimid,sourceid;
    boolean isneedresponse=false;
    boolean checklevel(){
        // 主人（以及电脑本地会话）拥有最高权限，不受具体动作的等级门槛限制。
        if(isMaster(sourceid))return true;
        QQUser user = DataBridge.userList.get(sourceid);
        return user != null && user.level >= minlevel;
    }
    boolean existscr(){
        return DataBridge.userList.containsKey(sourceid);
    }
    boolean existaim(){
        return DataBridge.userList.containsKey(aimid);
    }
    boolean checkid(){
        if(isMaster(sourceid))return true;
        return sourceid!=null&&sourceid.equals(aimid);
    }
    boolean checkmaster(){
        return isMaster(sourceid);
    }
    /** 主人身份：主人的 QQ 号，或电脑本地会话（等价于主人在电脑前操作）。 */
    public static boolean isMaster(String id){
        if(id==null)return false;
        String master = DataBridge.masterQQid;
        return (master != null && !master.isEmpty() && id.equals(master))
                || com.yis.PC.PcBridge.isPcId(id);
    }
    public static List<Action> toActions(String actions,String sourceid) throws IllegalActionException {
        List<Action>acts=new  ArrayList<>();
        String[]actarr=actions.split(DataBridge.spilter);
        for (String tmp : actarr) {
            String[]param=tmp.split(DataBridge.spilter2);
            for(int i=0;i<param.length;i++){
                param[i]=param[i].trim();
            }
            if(param[0].equals("Namechanger")){
                acts.add(new Namechanger(param[1],param[2]));
            }else
            if(param[0].equals("Summarier")){
                acts.add(new Summarier(Long.parseLong(param[1]),Long.parseLong(param[2]),param[3],param[4],param[5]));
            }else
            if(param[0].equals("MsgSender")){
                if(param.length==3)
                acts.add(new MsgSender(param[1],param[2]));
                if(param.length==4)
                acts.add(new MsgSender(param[1],param[2],param[3]));
            }else
            if(param[0].equals("Ender")){
                acts.add(new Ender());
            }else if(param[0].equals("UserGetter")){
                acts.add(new UserGetter(param[1]));
            }else if("Memorize".equals(param[0])){
                acts.add(new Memorize(Long.parseLong(param[1]),param[2]));
            }
            else if("DeMemorize".equals(param[0])){
                acts.add(new DeMemorize(Integer.parseInt(param[1])));
            }else if("EspGetter".equals(param[0])){
                acts.add(new EspGetter());
            }else if("MemoryGetter".equals(param[0])){
                acts.add(new MemoryGetter());
            }else if("FriendListGetter".equals(param[0])){
                acts.add(new FriendListGetter());
            }else if("AliasAdder".equals(param[0])){
                acts.add(new AliasAdder(param[1],param[2]));
            }else if("AliasRemover".equals(param[0])){
                acts.add(new AliasRemover(param[1],param[2]));
            }else if("GroupMsgSender".equals(param[0])){
                if(param.length==4)
                acts.add(new GroupMsgSender(param[1], param[2],param[3]));
            }else if("GroupMsgSenderWithoutextra".equals(param[0])){
                if(param.length==3)
                acts.add(new GroupMsgSender(param[1], param[2]));
            }else if("GroupFileReader".equals(param[0])){
                acts.add(new GroupFileReader(param[1],param[2]));
            }else if("FileReader".equals(param[0])){
                acts.add(new FileReader(param[1],param[2]));

            }else if("GroupSummarier".equals(param[0])){
                acts.add(new GroupSummarier(param[1],param[2],Long.parseLong(param[3]),Long.parseLong(param[4])));
            }else{
                throw new Action.IllegalActionException("Illegal Action:"+param[0]);
            }
            if(acts.isEmpty())continue;
            if(acts.getLast() instanceof GroupAction){

            }else{
                acts.getLast().sourceid=sourceid;
            }
            Logger.log("actionClass:"+acts.getLast().getClass().getName());
        }
        return  acts;
    }
    public static List<Action> GrouptogActions(String actions,String sourceid) throws IllegalActionException {
        List<Action>acts=new  ArrayList<>();
        String[]actarr=actions.split(DataBridge.spilter);
        for (String tmp : actarr) {
            String[]param=tmp.split(DataBridge.spilter2);
            for(int i=0;i<param.length;i++){
                param[i]=param[i].trim();
            }
            if(param[0].equals("Namechanger")){
                acts.add(new Namechanger(param[1],param[2]));
            }else
            if(param[0].equals("Summarier")){
                acts.add(new Summarier(Long.parseLong(param[1]),Long.parseLong(param[2]),param[3],param[4],param[5]));
            }else
            if(param[0].equals("MsgSender")){
                if(param.length==3)
                acts.add(new MsgSender(param[1],param[2]));
                if(param.length==4)
                acts.add(new MsgSender(param[1],param[2],param[3]));
            }else
            if(param[0].equals("Ender")){
                acts.add(new Ender());
            }else if(param[0].equals("UserGetter")){
                acts.add(new UserGetter(param[1]));
            }else if("Memorize".equals(param[0])){
                acts.add(new Memorize(Long.parseLong(param[1]),param[2]));
            }
            else if("DeMemorize".equals(param[0])){
                acts.add(new DeMemorize(Integer.parseInt(param[1])));
            }else if("EspGetter".equals(param[0])){
                acts.add(new EspGetter());
            }else if("MemoryGetter".equals(param[0])){
                acts.add(new MemoryGetter());
            }else if("FriendListGetter".equals(param[0])){
                acts.add(new FriendListGetter());
            }else if("AliasAdder".equals(param[0])){
                acts.add(new AliasAdder(param[1],param[2]));
            }else if("AliasRemover".equals(param[0])){
                acts.add(new AliasRemover(param[1],param[2]));
            }else if("GroupMsgSender".equals(param[0])){
                if(param.length==4)
                acts.add(new GroupMsgSender(param[1], param[2],param[3]));
               
            }else if("GroupMsgSenderWithoutextra".equals(param[0])){
                if(param.length==3)
                acts.add(new GroupMsgSender(param[1], param[2]));
            }else if("GroupFileReader".equals(param[0])){
                acts.add(new GroupFileReader(param[1],param[2]));
            }else if("FileReader".equals(param[0])){
                acts.add(new FileReader(param[1],param[2]));

            }else if("GroupSummarier".equals(param[0])){
                acts.add(new GroupSummarier(param[1],param[2],Long.parseLong(param[3]),Long.parseLong(param[4])));
            }else{
                throw new Action.IllegalActionException("Illegal Action:"+param[0]);
            }
                if(acts.isEmpty())continue;
                acts.getLast().sourceid=DataBridge.botQQid;
                Logger.log("actionClass:"+acts.getLast().getClass().getName());
                if(acts.getLast() instanceof GroupAction){
                    
                    ((GroupAction)acts.getLast()).groupid=sourceid;
                }
        }
        return  acts;
    }
    /**
     * 执行一条用户命令（不带前导 /）。
     * 具体命令表、参数格式和 /help 文本统一由 {@link BotCommands} 维护。
     */
    static String Progressusercmd(String id,String cmd) throws IllegalActionException {
        return BotCommands.execute(id, cmd);
    }
    /**
     * IllegalActionException
     */
    public static class IllegalActionException extends RuntimeException {
        public IllegalActionException(String message) {
            super(message);
        }
    }
}
