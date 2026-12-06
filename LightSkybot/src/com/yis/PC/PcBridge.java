package com.yis.PC;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

import com.google.gson.JsonObject;
import com.yis.BotAdmin;
import com.yis.Logger;
import com.yis.MessageReceiver;
import com.yis.QQUser;

/**
 * 电脑本地会话。
 *
 * <p>电脑在 bot 眼里就是一个普通的 QQ 用户：QQ 号 {@value #PC_ID}，昵称“电脑”，
 * 有正常的用户记录、上下文、等级和模型（可在管理页里改）。窗口里发的每一条消息都会被
 * 包装成一条普通私聊事件（sender = {@value #PC_ID}），走和 QQ 私聊完全相同的处理链路。</p>
 *
 * <p>唯一的特殊点在发送侧：{@code BotServer.sendQQMessage} 发现目标是 {@value #PC_ID} 时
 * 不往 QQ 发，而是投到窗口里显示。</p>
 */
public final class PcBridge {
    public static final String PC_ID = "1";
    public static final String PC_NAME = "电脑";

    private static final int MAX_ENTRIES = 400;
    private static final List<Entry> ENTRIES = new ArrayList<>();
    private static final List<Runnable> LISTENERS = new CopyOnWriteArrayList<>();
    private static final AtomicInteger SEQ = new AtomicInteger();
    private static volatile long waitingSince = 0;

    private static QQUser pcUser;

    private PcBridge() {
    }

    public static final class Entry {
        public final boolean fromBot;
        public final String text;
        public final long time;

        Entry(boolean fromBot, String text, long time) {
            this.fromBot = fromBot;
            this.text = text;
            this.time = time;
        }
    }

    public static synchronized void init() {
        if (pcUser != null) {
            return;
        }
        pcUser = BotAdmin.ensurePcUser(PC_ID, PC_NAME);
        Logger.log("电脑本地会话已就绪：QQ " + PC_ID + "（" + PC_NAME + "）");
    }

    private static QQUser user() {
        if (pcUser == null) {
            init();
        }
        return pcUser;
    }

    public static boolean isPcId(String id) {
        return PC_ID.equals(id);
    }

    /** 窗口里发消息（GUI 调用）。 */
    public static void sendUserText(String text) {
        if (text == null) {
            return;
        }
        String content = text.trim();
        if (content.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        addEntry(new Entry(false, content, now));
        waitingSince = now;

        JsonObject event = new JsonObject();
        event.addProperty("time", now / 1000);
        event.addProperty("self_id", BotAdmin.botId());
        event.addProperty("post_type", "message");
        event.addProperty("message_type", "private");
        event.addProperty("sub_type", "friend");
        event.addProperty("message_id", 900000000L + SEQ.incrementAndGet());
        event.addProperty("message", content);
        event.addProperty("raw_message", content);
        JsonObject sender = new JsonObject();
        sender.addProperty("user_id", PC_ID);
        sender.addProperty("nickname", PC_NAME);
        event.add("sender", sender);

        Thread thread = new Thread(() -> {
            try {
                new MessageReceiver(event).processMessage();
            } catch (Throwable e) {
                Logger.log("电脑消息处理失败" + e);
                Logger.log(e.toString());
                onBotMessage("（本地消息处理失败：" + e + "）");
            }
        }, "pc-message");
        thread.setDaemon(true);
        thread.start();
    }

    /** bot 回复（BotServer 路由过来）。 */
    public static void onBotMessage(String text) {
        if (text == null || text.isEmpty()) {
            return;
        }
        waitingSince = 0;
        addEntry(new Entry(true, text, System.currentTimeMillis()));
    }

    public static boolean isWaiting() {
        return waitingSince > 0;
    }

    public static void clear() {
        synchronized (PcBridge.class) {
            ENTRIES.clear();
            waitingSince = 0;
            QQUser user = user();
            if (user != null) {
                user.context.clear();
            }
        }
        notifyListeners();
    }

    public static List<Entry> snapshot() {
        synchronized (PcBridge.class) {
            return new ArrayList<>(ENTRIES);
        }
    }

    public static void addListener(Runnable listener) {
        if (listener != null) {
            LISTENERS.add(listener);
        }
    }

    private static synchronized void addEntry(Entry entry) {
        ENTRIES.add(entry);
        while (ENTRIES.size() > MAX_ENTRIES) {
            ENTRIES.remove(0);
        }
        notifyListeners();
    }

    private static void notifyListeners() {
        for (Runnable listener : LISTENERS) {
            try {
                listener.run();
            } catch (Exception e) {
                Logger.log("GUI 监听器出错" + e);
            }
        }
    }
}
