package com.yis;

import java.io.File;
import java.util.Map;

import com.google.gson.JsonObject;

/**
 * 私聊 CQ 码处理器。
 *
 * <p>SnowLuma 的 CQ 码格式为 {@code [CQ:image,file=...&comma;url=...]} /
 * {@code [CQ:file,name=...&comma;size=...&comma;id=...&comma;url=...]}，
 * 图片与文件都自带 {@code url} 时直接下载；文件没有 url 时才发 {@code get_file}。</p>
 */
public class CQcoder {
    private final String ownerId;
    private final QQUser user;
    private final String sender;
    private final long time;
    private final String type;
    private final String url;
    private final String fileId;
    private final String filename;
    private final String filepath;

    public CQcoder(String cq, String userid, String senderid) {
        this.ownerId = userid;
        this.sender = senderid;
        this.user = DataBridge.userList.get(userid);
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
        this.time = System.currentTimeMillis();
        this.filename = time + safeName(name);
        String dir = DataBridge.FilePath + "\\" + userid;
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
                Logger.log("私聊" + type + "既没有 url 也没有 file_id，跳过下载");
            }
        }
    }

    private void requestFile() {
        JsonObject params = new JsonObject();
        params.addProperty("file_id", fileId);
        JsonObject request = new JsonObject();
        request.addProperty("action", "get_file");
        request.add("params", params);
        request.addProperty("echo", "file#u#" + ownerId + "#" + filename);
        BotServer.send(request.toString());
    }

    public void appendContext() {
        if (user == null) {
            return;
        }
        user.appendContext(time, sender, "QQ" + type + ":" + filename);
    }

    public static String getBase64(String path) {
        try {
            return java.util.Base64.getEncoder().encodeToString(
                    java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(path)));
        } catch (Exception e) {
            Logger.log("图片读取失败" + e);
            return "";
        }
    }

    private static String safeName(String name) {
        if (name == null || name.isEmpty()) {
            return "file";
        }
        String cleaned = name.replaceAll("[\\\\/:*?\"<>|]", "_");
        return cleaned.isEmpty() ? "file" : cleaned;
    }
}
