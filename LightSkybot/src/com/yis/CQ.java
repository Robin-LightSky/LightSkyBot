package com.yis;

import java.util.HashMap;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * SnowLuma / OneBot v11 消息工具。
 *
 * <p>SnowLuma 在 WS 客户端配置为 {@code messageFormat = string} 时，实时事件的
 * {@code message} 字段就是 CQ 码字符串（等价于 {@code raw_message}）。
 * 但 {@code get_friend_msg_history} / {@code get_group_msg_history} 返回的历史消息
 * 是 segment 数组，只有 {@code raw_message} 一定是 CQ 字符串，所以这里统一处理两种形态。</p>
 */
public final class CQ {
    private CQ() {
    }

    /** CQ 实体反转义（SnowLuma 的 cqEscape 顺序反过来）。 */
    public static String unescape(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&#91;", "[").replace("&#93;", "]")
                .replace("&#44;", ",").replace("&amp;", "&");
    }

    /** CQ 实体转义。 */
    public static String escape(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&", "&amp;").replace("[", "&#91;")
                .replace("]", "&#93;").replace(",", "&#44;");
    }

    public static boolean isCQ(String s) {
        return s != null && s.startsWith("[CQ:");
    }

    /**
     * 取消息正文：优先 string 形态的 {@code message}，其次 {@code raw_message}，
     * 最后才从 segment 数组拼 CQ 码。
     */
    public static String text(JsonObject msg) {
        if (msg == null) {
            return "";
        }
        JsonElement m = msg.get("message");
        if (m != null && m.isJsonPrimitive() && m.getAsJsonPrimitive().isString()) {
            return m.getAsString();
        }
        JsonElement raw = msg.get("raw_message");
        if (raw != null && raw.isJsonPrimitive()) {
            return raw.getAsString();
        }
        if (m != null && m.isJsonArray()) {
            return toCQ(m.getAsJsonArray());
        }
        if (m != null && m.isJsonPrimitive()) {
            return m.getAsString();
        }
        return "";
    }

    /** segment 数组转 CQ 字符串（与 SnowLuma 的 raw_message 生成规则一致）。 */
    public static String toCQ(JsonArray segments) {
        StringBuilder sb = new StringBuilder();
        for (JsonElement el : segments) {
            if (el == null || !el.isJsonObject()) {
                continue;
            }
            JsonObject seg = el.getAsJsonObject();
            String type = str(seg, "type");
            JsonObject d = seg.has("data") && seg.get("data").isJsonObject()
                    ? seg.getAsJsonObject("data") : new JsonObject();
            switch (type) {
                case "text":
                    sb.append(escape(str(d, "text")));
                    break;
                case "at":
                    sb.append("[CQ:at,qq=").append(str(d, "qq")).append(']');
                    break;
                case "face":
                    sb.append("[CQ:face,id=").append(str(d, "id")).append(']');
                    break;
                case "image":
                    sb.append("[CQ:image,file=").append(escape(str(d, "file")))
                            .append(",url=").append(escape(str(d, "url"))).append(']');
                    break;
                case "record":
                    sb.append("[CQ:record,file=").append(escape(str(d, "file")))
                            .append(",url=").append(escape(str(d, "url"))).append(']');
                    break;
                case "video":
                    sb.append("[CQ:video,file=").append(escape(str(d, "file")))
                            .append(",url=").append(escape(str(d, "url"))).append(']');
                    break;
                case "reply":
                    sb.append("[CQ:reply,id=").append(str(d, "id")).append(']');
                    break;
                case "file":
                    sb.append("[CQ:file,name=").append(escape(str(d, "name")))
                            .append(",size=").append(str(d, "size"))
                            .append(",id=").append(escape(str(d, "id")))
                            .append(",url=").append(escape(str(d, "url"))).append(']');
                    break;
                case "json":
                    sb.append("[CQ:json,data=").append(escape(str(d, "data"))).append(']');
                    break;
                case "xml":
                    sb.append("[CQ:xml,data=").append(escape(str(d, "data"))).append(']');
                    break;
                case "forward":
                    sb.append("[CQ:forward,id=").append(escape(str(d, "id"))).append(']');
                    break;
                case "poke":
                    sb.append("[CQ:poke,type=").append(str(d, "type")).append(']');
                    break;
                case "mface":
                    sb.append("[CQ:mface,name=").append(escape(str(d, "name"))).append(']');
                    break;
                default:
                    sb.append("[CQ:").append(type).append(']');
                    break;
            }
        }
        return sb.toString();
    }

    /** 解析 CQ 码里的类型，非 CQ 码返回空串。 */
    public static String type(String cq) {
        if (!isCQ(cq)) {
            return "";
        }
        int comma = cq.indexOf(',');
        int close = cq.indexOf(']');
        int end = (comma < 0 || (close >= 0 && close < comma)) ? close : comma;
        if (end < 0) {
            return cq.substring(4);
        }
        return cq.substring(4, end);
    }

    /** 解析 CQ 码参数（值已反转义）。 */
    public static Map<String, String> params(String cq) {
        Map<String, String> out = new HashMap<>();
        if (!isCQ(cq)) {
            return out;
        }
        int comma = cq.indexOf(',');
        int close = cq.lastIndexOf(']');
        if (comma < 0 || close <= comma) {
            return out;
        }
        for (String kv : cq.substring(comma + 1, close).split(",", -1)) {
            int eq = kv.indexOf('=');
            if (eq <= 0) {
                continue;
            }
            out.put(kv.substring(0, eq).trim(), unescape(kv.substring(eq + 1)));
        }
        return out;
    }

    /** 消息的 message_id（SnowLuma 用它做历史翻页锚点），没有则返回 0。 */
    public static long id(JsonObject msg) {
        if (msg == null) {
            return 0;
        }
        for (String key : new String[]{"message_id", "real_id"}) {
            JsonElement e = msg.get(key);
            if (e != null && e.isJsonPrimitive()) {
                try {
                    return e.getAsLong();
                } catch (Exception ignored) {
                    // 非数字，继续找
                }
            }
        }
        return 0;
    }

    /** 消息时间（毫秒）。OneBot 的 time 是秒。 */
    public static long timeMs(JsonObject msg) {
        if (msg == null) {
            return 0;
        }
        JsonElement t = msg.get("time");
        if (t == null || !t.isJsonPrimitive()) {
            return 0;
        }
        try {
            long v = t.getAsLong();
            return v > 0 ? v * 1000L : 0L;
        } catch (Exception e) {
            return 0;
        }
    }

    /** 安全取字符串字段。 */
    public static String str(JsonObject o, String key) {
        if (o == null) {
            return "";
        }
        JsonElement e = o.get(key);
        if (e == null || e.isJsonNull() || !e.isJsonPrimitive()) {
            return "";
        }
        return e.getAsString();
    }

    /** 安全取 long 字段。 */
    public static long num(JsonObject o, String key, long fallback) {
        if (o == null) {
            return fallback;
        }
        JsonElement e = o.get(key);
        if (e == null || !e.isJsonPrimitive()) {
            return fallback;
        }
        try {
            return e.getAsLong();
        } catch (Exception ignored) {
            return fallback;
        }
    }
}
