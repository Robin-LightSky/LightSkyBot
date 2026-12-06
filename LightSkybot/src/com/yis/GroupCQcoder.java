package com.yis;

import java.io.File;
import java.util.Map;

import com.google.gson.JsonObject;

/**
 * 群聊 CQ 码处理器。
 *
 * <p>与私聊一致：图片/文件自带 url 时直接下载，文件没有 url 时用 {@code get_file}；
 * 文件落在 {@code DataBridge.GroupFilePath\群号\} 下，echo 为
 * {@code file#g#群号#文件名}。</p>
 */
public class GroupCQcoder {
    private final String groupid;
    private final GroupContext gc;
    private final String sender;
    private final String nickname;
    private final long time;
    private final String type;
    private final String url;
    private final String fileId;
    private final String filename;
    private final String filepath;

    public GroupCQcoder(String cq, String groupid, String senderid, String nickname, long time) {
        this.groupid = groupid;
        this.sender = senderid;
        this.nickname = nickname;
        this.time = time;
        this.gc = DataBridge.groupContextMap.get(groupid);
        this.type = CQ.type(cq);
        Map<String, String> p = CQ.params(cq);
        String u = p.getOrDefault("url", "");
        String id = p.getOrDefault("id", "");
        if (id.isEmpty()) {
            id = p.getOrDefault("file_id", "");
        }
        String name = p.getOrDefault("name", "");
        if (name.isEmpty()) {
            name = p.getOrDefault("file", "");
        }
        if (u.isEmpty() && (name.startsWith("http://") || name.startsWith("https://"))) {
            u = name;
        }
        this.url = u;
        this.fileId = id;
        this.filename = time + safeName(name);
        String dir = DataBridge.GroupFilePath + "\\" + groupid;
        new File(dir).mkdirs();
        this.filepath = dir + "\\" + filename;
    }

    public void get() {
        if (type.equals("image") || type.equals("file")) {
            if (!url.isEmpty()) {
                DataBridge.download(url, filepath);
            } else if (!fileId.isEmpty() && type.equals("file")) {
                requestFile();
            } else {
                Logger.log("群" + type + "既没有 url 也没有 file_id，跳过下载");
            }
        }
    }

    private void requestFile() {
        JsonObject params = new JsonObject();
        params.addProperty("file_id", fileId);
        JsonObject request = new JsonObject();
        request.addProperty("action", "get_file");
        request.add("params", params);
        request.addProperty("echo", "file#g#" + groupid + "#" + filename);
        BotServer.send(request.toString());
    }

    public void appendContext() {
        if (gc == null) {
            return;
        }
        gc.appendContext(time, sender, nickname, "QQ" + type + ":" + filename);
    }

    private static String safeName(String name) {
        if (name == null || name.isEmpty()) {
            return "file";
        }
        String cleaned = name.replaceAll("[\\\\/:*?\"<>|]", "_");
        return cleaned.isEmpty() ? "file" : cleaned;
    }
}
