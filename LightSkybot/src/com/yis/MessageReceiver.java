package com.yis;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Base64;

import com.google.gson.JsonObject;

/**
 * SnowLuma / OneBot v11 事件处理。
 *
 * <p>消息正文统一用 {@link CQ#text(JsonObject)} 取（实时事件是 CQ 字符串，
 * 历史消息是 segment 数组 + raw_message），不再依赖任何 NapCat 扩展字段。</p>
 */
public class MessageReceiver {
    private final JsonObject messageJson;

    public MessageReceiver(String raw) {
        this(com.google.gson.JsonParser.parseString(raw).getAsJsonObject());
    }

    public MessageReceiver(JsonObject json) {
        this.messageJson = json == null ? new JsonObject() : json;
    }

    // ───────────────────────── 私聊 ─────────────────────────

    public void processMessage() {
        JsonObject sender = messageJson.getAsJsonObject("sender");
        // 用字符串取，电脑会话的 user_id 是 “PC”，不是数字
        String senderId = CQ.str(sender, "user_id");
        if (senderId.isEmpty()) {
            senderId = Long.toString(CQ.num(sender, "user_id", 0));
        }
        String content = CQ.text(messageJson);
        long time = CQ.timeMs(messageJson);

        if (!QQUser.userMap.containsKey(senderId) && !senderId.equals(DataBridge.masterQQid)) {
            if (Main.server != null) {
                Main.server.sendQQMessage("你无权", senderId);
            }
            return;
        }

        QQUser user = DataBridge.userList.get(senderId);
        if (user == null) {
            return;
        }
        if (content.isEmpty()) {
            content = " ";
        }
        if (content.charAt(0) == '/') {
            String result = Action.Progressusercmd(senderId, content.substring(1));
            if (Main.server != null) {
                Main.server.sendQQMessage(result, senderId);
            }
            return;
        }

        // 电脑会话（QQ 1）也是普通用户，上下文里就记它自己的 QQ 号
        String speaker = user.userId;
        if (CQ.isCQ(content)) {
            CQcoder coder = new CQcoder(content, user.userId, speaker);
            coder.get();
            coder.appendContext();
        } else {
            user.appendContext(time, speaker, content);
        }
        user.setLastMsgId(CQ.id(messageJson));
        DataBridge.messageQueue.addmsg(senderId, time);
        DataBridge.messageQueue.progress();
    }

    /** 自己发出的私聊消息回显（reportSelfMessage）：只推进本地锚点。 */
    public void progresssend() {
        long target = CQ.num(messageJson, "target_id", 0);
        String userId;
        if (target > 0) {
            userId = Long.toString(target);
        } else {
            userId = Long.toString(CQ.num(messageJson.getAsJsonObject("sender"), "user_id", 0));
        }
        QQUser user = DataBridge.userList.get(userId);
        if (user != null) {
            user.setLastMsgId(CQ.id(messageJson));
        }
    }

    // ───────────────────────── 群聊 ─────────────────────────

    public void processGroupMessage(JsonObject msg) {
        String groupId = Long.toString(CQ.num(msg, "group_id", 0));
        GroupContext groupContext = DataBridge.groupContextMap.get(groupId);
        if (groupContext == null) {
            return;
        }

        JsonObject sender = msg.has("sender") && msg.get("sender").isJsonObject()
                ? msg.getAsJsonObject("sender") : new JsonObject();
        String senderId = Long.toString(CQ.num(sender, "user_id", 0));
        String nickname = CQ.str(sender, "card");
        if (nickname.isEmpty()) {
            nickname = CQ.str(sender, "nickname");
        }
        String content = CQ.text(msg);
        long time = CQ.timeMs(msg);

        if (content.length() < 2) {
            groupContext.setLastMsgId(CQ.id(msg));
            return;
        }

        if (content.charAt(0) == '/' && DataBridge.userList.containsKey(senderId)) {
            String command = content.substring(1);
            String result = Action.Progressusercmd(senderId, command);
            // /help 的要求是把命令名和参数格式发到用户 QQ：群聊里也走私聊回复。
            if (BotCommands.isHelp(command) && result != null && !result.isEmpty()
                    && Main.server != null) {
                Main.server.sendQQMessage(result, senderId);
            }
            groupContext.setLastMsgId(CQ.id(msg));
            return;
        }

        String cqType = CQ.type(content);
        if (cqType.equals("image") || cqType.equals("file")) {
            GroupCQcoder coder = new GroupCQcoder(content, groupId, senderId, nickname, time);
            coder.get();
            coder.appendContext();
        } else {
            groupContext.appendContext(time, senderId, nickname, content);
        }
        groupContext.setLastMsgId(CQ.id(msg));

        boolean mentioned = content.contains("[CQ:at,qq=" + DataBridge.botQQid + "]");
        if ((groupContext.level == 2 && mentioned) || groupContext.level >= 3) {
            groupContext.sendtime.offer(time);
            groupContext.progress();
        }
    }

    /** 自己发出的群消息回显（reportSelfMessage）：只推进本地锚点。 */
    public void processGroupSentMessage(JsonObject msg) {
        String groupId = Long.toString(CQ.num(msg, "group_id", 0));
        GroupContext groupContext = DataBridge.groupContextMap.get(groupId);
        if (groupContext != null) {
            groupContext.setLastMsgId(CQ.id(msg));
        }
    }

    // ───────────────────────── 文件下载 ─────────────────────────

    /**
     * 处理 {@code get_file} 的响应，把文件落到对应目录。
     *
     * @param group   群文件还是私聊文件
     * @param convId  群号 / QQ 号
     * @param name    本地文件名
     */
    public void receiveFile(boolean group, String convId, String name) {
        String status = CQ.str(messageJson, "status");
        if (!"ok".equals(status)) {
            Logger.log((group ? "群文件" : "私聊文件") + "获取失败：" + CQ.str(messageJson, "wording"));
            return;
        }
        JsonObject data = messageJson.has("data") && messageJson.get("data").isJsonObject()
                ? messageJson.getAsJsonObject("data") : new JsonObject();

        String url = CQ.str(data, "url");
        if (url.isEmpty()) {
            url = CQ.str(data, "file");
        }
        String base64 = CQ.str(data, "base64");

        String dir = group ? DataBridge.GroupFilePath : DataBridge.FilePath;
        Path target = Paths.get(dir, convId, name);
        try {
            Files.createDirectories(target.getParent());
        } catch (IOException e) {
            Logger.log("创建目录失败" + e);
            return;
        }

        if (!url.isEmpty()) {
            if (url.startsWith("file:///")) {
                url = url.substring(8);
            }
            if (url.startsWith("http://") || url.startsWith("https://")) {
                DataBridge.download(url, target.toString());
            } else {
                try {
                    Files.copy(Paths.get(url), target, StandardCopyOption.REPLACE_EXISTING);
                } catch (IOException e) {
                    Logger.log("文件复制失败" + e);
                }
            }
            return;
        }

        if (!base64.isEmpty()) {
            if (base64.startsWith("base64://")) {
                base64 = base64.substring(9);
            }
            try {
                Files.write(target, Base64.getDecoder().decode(base64));
            } catch (Exception e) {
                Logger.log("base64 文件写入失败" + e);
            }
            return;
        }

        Logger.log((group ? "群文件" : "私聊文件") + "响应里没有 url/base64：" + name);
    }
}
