package com.yis;

import java.net.InetSocketAddress;

import org.java_websocket.WebSocket;
import org.java_websocket.handshake.ClientHandshake;
import org.java_websocket.server.WebSocketServer;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * SnowLuma OneBot v11 反向 WebSocket 服务端。
 *
 * <p>SnowLuma 以「WS 客户端 / Universal 角色」连到这里：事件上行，动作下行。
 * 所有动作都带 {@code echo}，响应按 {@code echo} 前缀分发。</p>
 *
 * <p>echo 约定：</p>
 * <ul>
 *   <li>{@code history#u#<QQ号>#<页号>} / {@code history#g#<群号>#<页号>}：历史翻页响应</li>
 *   <li>{@code file#u#<QQ号>#<文件名>} / {@code file#g#<群号>#<文件名>}：文件下载响应</li>
 * </ul>
 */
public class BotServer extends WebSocketServer {
    /** 当前连接（SnowLuma 断开重连会替换）。 */
    static volatile WebSocket connection;

    /** 本次连接是否已经跑过离线同步。 */
    private volatile boolean synced = false;
    /** 同步失败过，等下一个心跳重试。 */
    private volatile boolean resyncAllowed = false;

    public BotServer(int port) {
        super(new InetSocketAddress(port));
    }

    // ───────────────────────── 连接生命周期 ─────────────────────────

    @Override
    public void onOpen(WebSocket ws, ClientHandshake handshake) {
        System.out.println("SnowLuma connected: " + ws.getRemoteSocketAddress()
                + " role=" + handshake.getFieldValue("X-Client-Role")
                + " self=" + handshake.getFieldValue("X-Self-ID"));
        connection = ws;
        synced = false;
        resyncAllowed = false;
    }

    @Override
    public void onClose(WebSocket ws, int code, String reason, boolean remote) {
        System.out.println("SnowLuma disconnected: " + ws.getRemoteSocketAddress() + " " + code + " " + reason);
        if (connection == ws) {
            connection = null;
        }
        HistorySync.reset();
        synced = false;
    }

    @Override
    public void onError(WebSocket ws, Exception e) {
        System.err.println("SnowLuma socket error: " + e);
        e.printStackTrace();
    }

    @Override
    public void onStart() {
        System.out.println("OneBot reverse-WS server started on port: " + getPort());
    }

    // ───────────────────────── 帧分发 ─────────────────────────

    @Override
    public void onMessage(WebSocket ws, String raw) {
        if (raw == null) {
            return;
        }
        String text = raw.trim();
        // OneBot 帧一定是 JSON 对象；空帧/心跳文本帧（如果有）直接忽略。
        if (text.isEmpty() || text.charAt(0) != '{') {
            return;
        }
        try {
            dispatch(text);
        } catch (Throwable e) {
            System.err.println("处理帧失败: " + text);
            e.printStackTrace();
        }
    }

    private void dispatch(String text) {
        JsonObject json = JsonParser.parseString(text).getAsJsonObject();
        if (json == null) {
            return;
        }

        String postType = CQ.str(json, "post_type");
        if (postType.isEmpty()) {
            // 没有 post_type 的帧就是动作响应
            onActionResponse(json);
            return;
        }

        if (postType.equals("meta_event")) {
            onMetaEvent(json);
            return;
        }

        MessageReceiver receiver = new MessageReceiver(json);
        if (postType.equals("message")) {
            if (CQ.str(json, "message_type").equals("group")) {
                runAsync("group-msg", () -> receiver.processGroupMessage(json));
            } else {
                runAsync("private-msg", receiver::processMessage);
            }
        } else if (postType.equals("message_sent")) {
            // 已开启 reportSelfMessage：只用来推进本地锚点，不重复写上下文
            if (CQ.str(json, "message_type").equals("group")) {
                receiver.processGroupSentMessage(json);
            } else {
                runAsync("private-sent", receiver::progresssend);
            }
        }
        // notice / request 事件当前不处理
    }

    private void onActionResponse(JsonObject json) {
        String echo = CQ.str(json, "echo");
        if (echo.isEmpty()) {
            return;
        }
        String head = echo;
        int hash = echo.indexOf('#');
        if (hash >= 0) {
            head = echo.substring(0, hash);
        }
        switch (head) {
            case "history":
                HistorySync.onResponse(this, echo, json);
                break;
            case "file":
                handleFileResponse(echo, json);
                break;
            default:
                Logger.log("未处理的动作响应 echo=" + echo
                        + " status=" + CQ.str(json, "status")
                        + " retcode=" + CQ.num(json, "retcode", 0)
                        + " wording=" + CQ.str(json, "wording"));
                break;
        }
    }

    private void handleFileResponse(String echo, JsonObject json) {
        String[] parts = echo.split("#", 4);
        if (parts.length < 4) {
            return;
        }
        boolean group = "g".equals(parts[1]);
        new MessageReceiver(json).receiveFile(group, parts[2], parts[3]);
    }

    private void onMetaEvent(JsonObject json) {
        String type = CQ.str(json, "meta_event_type");
        if (type.equals("heartbeat")) {
            JsonObject status = json.has("status") && json.get("status").isJsonObject()
                    ? json.getAsJsonObject("status") : null;
            boolean online = status == null || !status.has("online")
                    || status.get("online").getAsBoolean();
            if (online) {
                scheduleSync();
            }
        } else if (type.equals("lifecycle") && CQ.str(json, "sub_type").equals("connect")) {
            // 兜底触发：SnowLuma 建立连接时也会发 lifecycle connect
            scheduleSync();
        }
    }

    /** 稍等片刻再同步：刚连上时 QQ 侧可能还没完全就绪。 */
    private void scheduleSync() {
        if (synced && !resyncAllowed) {
            return;
        }
        synchronized (this) {
            if (synced && !resyncAllowed) {
                return;
            }
            synced = true;
            resyncAllowed = false;
        }
        runAsync("history-sync", () -> {
            try {
                Thread.sleep(2000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
            Logger.log("开始离线消息同步");
            HistorySync.startAll(this);
        });
    }

    /** 由 HistorySync 在同步失败时调用，允许下一个心跳再试一次。 */
    void allowResync() {
        resyncAllowed = true;
    }

    private static void runAsync(String name, Runnable task) {
        Thread thread = new Thread(() -> {
            try {
                task.run();
            } catch (Throwable e) {
                Logger.log(name + " 线程出错" + e);
                e.printStackTrace();
            }
        }, name);
        thread.start();
    }

    // ───────────────────────── 下行动作 ─────────────────────────

    /**
     * 请求一页历史。
     *
     * @param anchor 0 表示「最新一页」；非 0 时作为 {@code message_id} 锚点、含锚点、向更旧方向翻。
     */
    void requestHistory(boolean group, String convId, long anchor, int page) {
        JsonObject params = new JsonObject();
        params.addProperty(group ? "group_id" : "user_id", convId);
        params.addProperty("count", HistorySync.PAGE_SIZE);
        if (anchor != 0) {
            params.addProperty("message_id", anchor);
            params.addProperty("reverse_order", true);
        }
        JsonObject request = new JsonObject();
        request.addProperty("action", group ? "get_group_msg_history" : "get_friend_msg_history");
        request.add("params", params);
        request.addProperty("echo", "history#" + (group ? "g" : "u") + "#" + convId + "#" + page);
        if (!send(request.toString())) {
            Logger.log("未连接，历史请求丢弃：" + convId);
        }
    }

    public void sendQQMessage(String message, String qqid) {
        if (message == null || message.isEmpty()) {
            return;
        }
        // 电脑本地会话：回复直接进桌面窗口，不发到 QQ
        if (com.yis.PC.PcBridge.isPcId(qqid)) {
            com.yis.PC.PcBridge.onBotMessage(message);
            return;
        }
        JsonObject params = new JsonObject();
        params.addProperty("user_id", qqid);
        params.addProperty("message", message);
        sendAction("send_private_msg", params);
    }

    public void sendGroupMessage(String message, String groupid) {
        if (message == null || message.isEmpty()) {
            return;
        }
        JsonObject params = new JsonObject();
        params.addProperty("group_id", groupid);
        params.addProperty("message", message);
        sendAction("send_group_msg", params);
    }

    public static void sendAction(String action, JsonObject params) {
        JsonObject request = new JsonObject();
        request.addProperty("action", action);
        request.add("params", params);
        send(request.toString());
    }

    /** 原始 JSON 下行；未连接时返回 false。 */
    public static boolean send(String rawJson) {
        WebSocket ws = connection;
        if (ws == null || !ws.isOpen()) {
            return false;
        }
        try {
            ws.send(rawJson);
            return true;
        } catch (Exception e) {
            Logger.log("发送失败" + e);
            return false;
        }
    }
}
