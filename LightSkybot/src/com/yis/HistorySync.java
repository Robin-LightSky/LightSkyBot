package com.yis;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * SnowLuma 离线消息同步。
 *
 * <p>SnowLuma 没有 NapCat 的 {@code real_seq}，所以不能再用「最新序号 - 已读序号」当条数。
 * 这里改成 SnowLuma 原生支持的锚点翻页：</p>
 * <ol>
 *   <li>不带锚点拉最新一页（私聊走漫游、群聊从本地最新权威 seq 取最近 N 条）；</li>
 *   <li>用本地上下文最后一条消息的时间戳（毫秒）当水位，只收比水位新的；</li>
 *   <li>如果整页都比水位新，说明断档超过一页：拿这一页最老一条的 {@code message_id}
 *       当锚点、{@code reverse_order=true} 继续往更旧的方向翻，直到接上水位或空页；</li>
 *   <li>按时间升序写回上下文，并把最新一条的 {@code message_id} 存成下一轮的已知锚点。</li>
 * </ol>
 */
public final class HistorySync {
    /** 每页条数，SnowLuma 单次上限 200。 */
    public static final int PAGE_SIZE = 50;
    /** 单个会话最多往前翻多少页，避免异常情况下无限翻页。 */
    private static final int MAX_PAGES = 20;
    /** 接口失败后的重试次数。 */
    private static final int MAX_RETRY = 2;
    private static final long RETRY_DELAY_MS = 3000L;

    private static final Map<String, Session> SESSIONS = new ConcurrentHashMap<>();
    private static final AtomicInteger PENDING = new AtomicInteger();
    private static final AtomicInteger FAILED = new AtomicInteger();

    private HistorySync() {
    }

    private static final class Session {
        final String key;
        final String convId;
        final boolean group;
        final long cutoff;
        final long knownId;
        final List<JsonObject> buffer = new ArrayList<>();
        final Set<Long> seen = new HashSet<>();
        int page = 0;
        int retries = 0;
        long anchor = 0;
        boolean finished = false;

        Session(boolean group, String convId, long cutoff, long knownId) {
            this.group = group;
            this.convId = convId;
            this.cutoff = cutoff;
            this.knownId = knownId;
            this.key = (group ? "g#" : "u#") + convId;
        }
    }

    /** 启动一次全量离线同步，返回启动的会话数。 */
    public static int startAll(BotServer server) {
        SESSIONS.clear();
        PENDING.set(0);
        FAILED.set(0);
        int started = 0;
        for (String uid : new ArrayList<>(DataBridge.userList.keySet())) {
            if (start(server, false, uid)) {
                started++;
            }
        }
        for (String gid : new ArrayList<>(DataBridge.groupContextMap.keySet())) {
            if (start(server, true, gid)) {
                started++;
            }
        }
        if (started == 0) {
            Logger.log("离线同步：没有需要同步的会话");
        } else {
            Logger.log("离线同步：共 " + started + " 个会话");
        }
        return started;
    }

    private static boolean start(BotServer server, boolean group, String convId) {
        long cutoff;
        long knownId;
        if (group) {
            GroupContext gc = DataBridge.groupContextMap.get(convId);
            if (gc == null) {
                return false;
            }
            cutoff = lastGroupTime(gc);
            knownId = gc.last_msg_id;
        } else {
            QQUser user = DataBridge.userList.get(convId);
            if (user == null || com.yis.PC.PcBridge.isPcId(convId)) {
                // 电脑会话（QQ 1）不是真实 QQ 好友，没有历史可拉
                return false;
            }
            cutoff = lastUserTime(user);
            knownId = user.last_msg_id;
        }
        Session session = new Session(group, convId, cutoff, knownId);
        SESSIONS.put(session.key, session);
        PENDING.incrementAndGet();
        Logger.log("离线同步：" + (group ? "群 " : "") + convId
                + (cutoff <= 0 ? " 从头开始" : " 水位 " + DataBridge.toformedtime(cutoff)));
        request(server, session);
        return true;
    }

    private static long lastUserTime(QQUser user) {
        List<QQUser.Message> ctx = user.context;
        return ctx.isEmpty() ? 0 : ctx.get(ctx.size() - 1).time;
    }

    private static long lastGroupTime(GroupContext gc) {
        List<GroupContext.Message> ctx = gc.context;
        return ctx.isEmpty() ? 0 : ctx.get(ctx.size() - 1).time;
    }

    private static void request(BotServer server, Session session) {
        server.requestHistory(session.group, session.convId, session.anchor, session.page);
    }

    private static void retryLater(BotServer server, Session session) {
        new Thread(() -> {
            try {
                Thread.sleep(RETRY_DELAY_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
            if (!session.finished) {
                request(server, session);
            }
        }, "history-retry-" + session.convId).start();
    }

    /** 处理一条 {@code history#...} 动作响应。 */
    public static void onResponse(BotServer server, String echo, JsonObject resp) {
        String[] parts = echo.split("#");
        if (parts.length < 4) {
            return;
        }
        Session session = SESSIONS.get(parts[1] + "#" + parts[2]);
        if (session == null || session.finished) {
            return;
        }
        int page;
        try {
            page = Integer.parseInt(parts[3]);
        } catch (Exception e) {
            return;
        }
        if (page != session.page) {
            return; // 过期响应
        }

        String status = CQ.str(resp, "status");
        if (!"ok".equals(status)) {
            String wording = CQ.str(resp, "wording");
            if (wording.isEmpty()) {
                wording = "retcode=" + CQ.num(resp, "retcode", -1);
            }
            if (session.retries++ < MAX_RETRY) {
                Logger.log("离线同步：" + session.convId + " 请求失败(" + wording + ")，稍后重试");
                retryLater(server, session);
                return;
            }
            finish(server, session, "失败：" + wording);
            return;
        }

        JsonObject data = resp.has("data") && resp.get("data").isJsonObject()
                ? resp.getAsJsonObject("data") : null;
        JsonArray rawMessages = data != null && data.has("messages") && data.get("messages").isJsonArray()
                ? data.getAsJsonArray("messages") : new JsonArray();

        // SnowLuma 正常按时间升序返回；这里再排一次，避免不同实现/版本给倒序时翻页方向反掉。
        List<JsonObject> messages = new ArrayList<>(rawMessages.size());
        for (JsonElement element : rawMessages) {
            if (element != null && element.isJsonObject()) {
                messages.add(element.getAsJsonObject());
            }
        }
        messages.sort(Comparator.comparingLong(CQ::timeMs));

        int size = messages.size();
        if (size == 0) {
            finish(server, session, null);
            return;
        }

        int firstNew = -1;
        if (session.knownId != 0) {
            for (int i = 0; i < size; i++) {
                if (CQ.id(messages.get(i)) == session.knownId) {
                    firstNew = i + 1;
                    break;
                }
            }
        }
        if (firstNew < 0) {
            firstNew = 0;
            while (firstNew < size && CQ.timeMs(messages.get(firstNew)) <= session.cutoff) {
                firstNew++;
            }
        }

        int added = 0;
        for (int i = firstNew; i < size; i++) {
            added += add(session, messages.get(i));
        }

        // 已经接上本地水位（这一页里既有旧消息也有新消息），不用再往前翻。
        if (firstNew > 0) {
            finish(server, session, null);
            return;
        }
        if (size < PAGE_SIZE) {
            finish(server, session, null);
            return;
        }
        if (added == 0) {
            finish(server, session, "翻页没有拿到新消息，停止");
            return;
        }
        if (session.page + 1 >= MAX_PAGES) {
            finish(server, session, "超过最大翻页数 " + MAX_PAGES);
            return;
        }

        long oldestId = CQ.id(messages.get(0));
        if (oldestId == 0) {
            finish(server, session, "最老一条没有 message_id，无法继续往前翻");
            return;
        }
        session.anchor = oldestId;
        session.page++;
        request(server, session);
    }

    private static int add(Session session, JsonObject message) {
        long id = CQ.id(message);
        if (id != 0 && !session.seen.add(id)) {
            return 0;
        }
        session.buffer.add(message);
        return 1;
    }

    private static void finish(BotServer server, Session session, String note) {
        if (session.finished) {
            return;
        }
        session.finished = true;
        SESSIONS.remove(session.key);
        if (note != null) {
            FAILED.incrementAndGet();
            Logger.log("离线同步：" + (session.group ? "群 " : "") + session.convId + " " + note);
        }

        session.buffer.sort(Comparator.comparingLong(CQ::timeMs));

        int appended = 0;
        if (session.group) {
            GroupContext gc = DataBridge.groupContextMap.get(session.convId);
            if (gc != null) {
                for (JsonObject message : session.buffer) {
                    if (appendGroup(gc, message)) {
                        appended++;
                    }
                }
                if (!session.buffer.isEmpty()) {
                    gc.setLastMsgId(CQ.id(session.buffer.get(session.buffer.size() - 1)));
                }
                if (appended > 0 && gc.at && gc.level >= 2) {
                    new Thread(() -> {
                        try {
                            new QuestionContext(gc).questgroup();
                        } catch (Exception e) {
                            Logger.log("群离线消息处理错误" + e);
                            e.printStackTrace();
                        }
                    }, "history-group-" + session.convId).start();
                }
            }
        } else {
            QQUser user = DataBridge.userList.get(session.convId);
            if (user != null) {
                for (JsonObject message : session.buffer) {
                    if (appendPrivate(user, message)) {
                        appended++;
                    }
                }
                if (!session.buffer.isEmpty()) {
                    user.setLastMsgId(CQ.id(session.buffer.get(session.buffer.size() - 1)));
                }
                if (appended > 0) {
                    DataBridge.messageQueue.progress();
                }
            }
        }

        if (appended > 0) {
            Logger.log("离线同步：" + (session.group ? "群 " : "") + session.convId + " 补入 " + appended + " 条");
        }

        if (PENDING.decrementAndGet() == 0) {
            Logger.log("离线消息同步完成");
            DataBridge.messageQueue.progress();
            if (FAILED.get() > 0) {
                server.allowResync();
            }
        }
    }

    private static boolean appendPrivate(QQUser user, JsonObject message) {
        String content = CQ.text(message);
        long time = CQ.timeMs(message);
        if (time <= 0) {
            time = System.currentTimeMillis();
        }
        JsonObject sender = senderOf(message);
        String senderId = Long.toString(CQ.num(sender, "user_id", 0));
        if (content.isEmpty()) {
            content = " ";
        }
        if (CQ.isCQ(content)) {
            CQcoder coder = new CQcoder(content, user.userId, senderId);
            coder.get();
            coder.appendContext();
        } else {
            user.appendContext(time, senderId, content);
        }
        DataBridge.messageQueue.addmsg(user.userId, time);
        return true;
    }

    private static boolean appendGroup(GroupContext gc, JsonObject message) {
        String content = CQ.text(message);
        long time = CQ.timeMs(message);
        if (time <= 0) {
            time = System.currentTimeMillis();
        }
        JsonObject sender = senderOf(message);
        String senderId = Long.toString(CQ.num(sender, "user_id", 0));
        String nickname = CQ.str(sender, "card");
        if (nickname.isEmpty()) {
            nickname = CQ.str(sender, "nickname");
        }
        if (content.contains("[CQ:at,qq=" + DataBridge.botQQid + "]")) {
            gc.at = true;
        }
        String type = CQ.type(content);
        if (type.equals("image") || type.equals("file")) {
            GroupCQcoder coder = new GroupCQcoder(content, gc.groupid, senderId, nickname, time);
            coder.get();
            coder.appendContext();
        } else {
            gc.appendContext(time, senderId, nickname, content);
        }
        return true;
    }

    private static JsonObject senderOf(JsonObject message) {
        return message.has("sender") && message.get("sender").isJsonObject()
                ? message.getAsJsonObject("sender") : new JsonObject();
    }

    /** 连接断开时丢弃进行中的同步。 */
    public static void reset() {
        for (Session session : SESSIONS.values()) {
            session.finished = true;
        }
        SESSIONS.clear();
        PENDING.set(0);
        FAILED.set(0);
    }
}
